package org.imdtv.iptvtv.ui.sports

import kotlinx.coroutines.awaitAll
import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.delay
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.imdtv.iptvtv.IptvApp
import org.imdtv.iptvtv.data.db.ChannelEntity
import org.imdtv.iptvtv.data.repo.GuideProgramme
import org.imdtv.iptvtv.data.settings.AppSettings
import org.imdtv.iptvtv.data.sports.EspnClient
import org.imdtv.iptvtv.data.sports.Fetched
import org.imdtv.iptvtv.data.sports.Game
import org.imdtv.iptvtv.data.sports.GameState
import org.imdtv.iptvtv.data.sports.LEAGUES
import org.imdtv.iptvtv.data.sports.League
import org.imdtv.iptvtv.data.sports.Match
import org.imdtv.iptvtv.data.sports.Side
import org.imdtv.iptvtv.data.sports.Sport
import org.imdtv.iptvtv.data.sports.Table
import org.imdtv.iptvtv.data.sports.favouritesFirst
import org.imdtv.iptvtv.data.sports.teamNames
import org.imdtv.iptvtv.data.sports.WatchEvidence
import org.imdtv.iptvtv.data.sports.sportsCategoryRank
import org.imdtv.iptvtv.data.sports.specificGameTitle
import org.imdtv.iptvtv.data.sports.guideNamesGame
import org.imdtv.iptvtv.data.sports.genericSportsGuideTitle
import org.imdtv.iptvtv.data.sports.broadcasterKey
import org.imdtv.iptvtv.data.sports.isNonGameTitle
import org.imdtv.iptvtv.data.sports.isUninformativeGuideTitle
import org.imdtv.iptvtv.data.sports.usualEnd
import org.imdtv.iptvtv.data.repo.GuideRepository
import org.imdtv.iptvtv.data.model.Kind
import org.imdtv.iptvtv.data.catalogue.isHeaderChannel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate

enum class SportsPage { GAMES, TEAMS, LEAGUES, STANDINGS, SETTINGS }

/** Change sport's first choice, as [AppSettings.sportsSport] keeps it (#68). */
const val ALL_SPORTS = "all"

/** A real playlist channel and the evidence behind its recommendation. Only a matching guide permits autoplay. */
data class OnTv(val ch: ChannelEntity, val p: GuideProgramme, val evidence: WatchEvidence = WatchEvidence.GUIDE,
                val gameStart: Long = p.start, val category: String? = null) {
    fun liveAt(t: Long) = evidence == WatchEvidence.GUIDE && t >= gameStart && p.start <= t && t < p.stop
}

/** Two copies of a channel name can be the same channel unless both name a country and they differ ("VIP:" names none). */
internal fun sameCountry(a: String?, b: String?) = a == null || b == null || a == b

private val RADIO = Regex("""\bradio\b|\btalk\s?sport\b""", RegexOption.IGNORE_CASE)
/** Sound only, and its commentary runs ahead of every TV picture: offered for a game after the TV channels. */
internal fun isRadio(name: String) = RADIO.containsMatchIn(name)

/** Prefer an on-air matched TV channel over an upcoming one; never autoplay unconfirmed or radio feeds. */
internal fun bestGuidePreview(matches: List<OnTv>, now: Long): OnTv? {
    val confirmed = matches.filter { it.evidence == WatchEvidence.GUIDE && !isRadio(it.ch.name) }
    return confirmed.firstOrNull { it.liveAt(now) } ?: confirmed.firstOrNull()
}

/** The preview pane: a game, and the channel playing it (null = the score card). */
data class Pane(val game: Game, val tv: OnTv?, val looked: Boolean)

/** The box's big cards: the favourite teams' games, then the game [picked] below them. */
internal fun boxGames(heroes: List<Game>, picked: Game?) = if (picked == null || heroes.any { it.id == picked.id }) heroes else heroes + picked

/** Game reminders (#96) pop up this long before kick-off. */
const val REMIND_BEFORE_GAME = 5 * 60_000L

/** A game worth a reminder: still to start, at a known time, one of [keys]' teams playing (race weekends left out: every session would remind). */
internal fun remindable(g: Game, keys: Set<String>) = g.state == GameState.PRE && g.timed && g.race == null && keys.any(g::has)

class SportsViewModel(app: Application) : AndroidViewModel(app) {
    private val c = (app as IptvApp).container
    private val espn by lazy { EspnClient(c.http, c.json, java.io.File(app.cacheDir, "espn")) }
    val settings: StateFlow<AppSettings> = c.settings.settings.stateIn(viewModelScope, SharingStarted.Eagerly, AppSettings())

    // Kept here, so Back from a match page returns to the same page, day and card.
    var page = MutableStateFlow(SportsPage.GAMES)
    val dayOffset = MutableStateFlow(0)
    var lastFocusedGame: String? = null
    /** Set when a match page opens: on return the screen puts focus back on [lastFocusedGame]. */
    var returning = false

    /** The day's games for the sport; null before the first answer. [failed]: no answer and no cache. */
    val games = MutableStateFlow<Fetched<List<Game>>?>(null)
    val failed = MutableStateFlow(false)
    val pane = MutableStateFlow<Pane?>(null)
    /** True once the user picked a preview: auto-play then leaves the pane alone until the day or sport changes. */
    var paneManual by androidx.compose.runtime.mutableStateOf(false)
        private set
    private var shownKey: Pair<List<Sport>, Int>? = null
    private var previewRevision = 0L
    private var selectionJob: kotlinx.coroutines.Job? = null

    val leagueArtwork = MutableStateFlow<Map<Sport, String>>(emptyMap())
    suspend fun loadLeagueArtwork(enabled: Set<Sport>) {
        leagueArtwork.value = leagueArtwork.value + espn.primaryLeagueArtwork(enabled)
    }

    fun sport(s: AppSettings = settings.value): Sport =
        Sport.entries.find { it.key == s.sportsSport && it.key in s.sports } ?: Sport.entries.firstOrNull { it.key in s.sports } ?: Sport.FOOTBALL

    /** The sports Games shows: the one picked, or all of them. */
    fun gameSports(s: AppSettings = settings.value): List<Sport> = if (s.sportsSport == ALL_SPORTS) Sport.entries.filter { it.key in s.sports } else listOf(sport(s))

    /** Today's games from SportsHub's last saved fetch: no network, no channel lookups (Home's event check). */
    suspend fun savedToday(): List<Game> = espn.day(dayLeagues(gameSports()), LocalDate.now(), cacheOnly = true)?.value.orEmpty()

    fun leagues(s: Sport) = LEAGUES.filter { it.sport == s }

    /** The leagues whose games a day shows: opt-in ones only when followed. */
    private fun dayLeagues(s: List<Sport>) = LEAGUES.filter { it.sport in s }.filter { !it.optIn || it.id in settings.value.sportsLeagues }

    fun day(): LocalDate = LocalDate.now().plusDays(dayOffset.value.toLong())

    /** SportsHub › Game reminders (#96): the followed team's game whose popup shows; answering clears it. */
    val dueGame = MutableStateFlow<Game?>(null)
    // shortcut: kept in memory, so a restart before kick-off reminds again; persist it if that annoys anyone.
    private val reminded = HashSet<String>()

    /** While the app is open with reminders on: today's games of followed teams, each one's popup [REMIND_BEFORE_GAME] before it starts. */
    suspend fun watchReminders() {
        while (true) {
            val keys = settings.value.sportsTeams.map { org.imdtv.iptvtv.data.sports.favouriteTeamKey(it) }.toSet()
            val sports = Sport.entries.filter { sp -> keys.any { it.startsWith(sp.key + ":") } }
            val now = System.currentTimeMillis()
            val next = (if (keys.isEmpty()) null else runCatching { espn.day(dayLeagues(sports), LocalDate.now()) }.getOrNull())?.value.orEmpty()
                .filter { g -> remindable(g, keys) && g.id !in reminded }.sortedBy { it.start }
            next.firstOrNull { it.start - REMIND_BEFORE_GAME <= now }?.takeIf { dueGame.value == null }?.let { reminded += it.id; dueGame.value = it }
            val wait = next.firstOrNull { it.id !in reminded }?.let { it.start - REMIND_BEFORE_GAME - now } ?: (30 * 60_000L)
            delay(wait.coerceIn(30_000L, 30 * 60_000L))
        }
    }

    suspend fun warm(strip: List<String>) {
        c.providerRepository.activeProviderId.first()?.let { c.search.warm(it, strip, listOf(org.imdtv.iptvtv.data.model.Kind.LIVE)) }
    }

    fun update(change: (AppSettings) -> AppSettings) { viewModelScope.launch { c.settings.update(change) } }

    /** Polls while the caller (the screen's LaunchedEffect) is alive: every 60 s with a live game, else at the next kick-off or 15 min. */
    suspend fun poll(sports: List<Sport>, offset: Int, strip: List<String>) {
        // Same sport and day as last time (back from a match page or full screen): keep what's shown, refresh in place.
        if (shownKey != sports to offset) {
            previewRevision++; selectionJob?.cancel()
            games.value = null; failed.value = false; paneManual = false; pane.value = null
        }
        // SportsHub opened again: a favourite team's game comes first, not the last game browsed.
        else if (!returning && heroes(games.value?.value.orEmpty()).isNotEmpty()) paneManual = false
        shownKey = sports to offset
        // Nothing shown yet: the last saved games at once ("Updated hh:mm"), and the preview's channel lookup starts from them
        // (teams and kick-off don't change) while ESPN answers.
        if (games.value == null) espn.day(dayLeagues(sports), LocalDate.now().plusDays(offset.toLong()), cacheOnly = true)?.let {
            games.value = it
            viewModelScope.launch { autoPane(strip) }
        }
        while (true) {
            val leagues = dayLeagues(sports)
            // All sports is ~50 leagues: each minute only those playing (or about to) are asked again.
            val soon = System.currentTimeMillis() + 90_000
            val quiet = if (sports.size == 1 || games.value?.stale != false) emptySet() else
                leagues.toSet() - games.value!!.value.filter { it.state == GameState.IN || it.state == GameState.PRE && it.start < soon }.map { it.league }.toSet()
            val asked = System.currentTimeMillis()
            val got = espn.day(leagues, LocalDate.now().plusDays(offset.toLong()), quiet = quiet)
            android.util.Log.i("SportsHub", "day +$offset: ${leagues.size} leagues, ${got?.value?.size} games in ${System.currentTimeMillis() - asked} ms")
            if (got != null) games.value = got
            failed.value = got == null && games.value == null
            autoPane(strip)
            val list = games.value?.value.orEmpty()
            val now = System.currentTimeMillis()
            val nextKickOff = list.filter { it.state == GameState.PRE && it.start > now }.minOfOrNull { it.start }
            val wait = when {
                got == null || got.stale -> 60_000L // offline, or some league refused: try again soon
                list.any { it.state == GameState.IN } -> 60_000L
                nextKickOff != null -> (nextKickOff - now + 30_000).coerceIn(60_000L, 15 * 60_000L)
                else -> 15 * 60_000L
            }
            // Leagues TheSportsDB's limit left out: as soon as it allows.
            val limited = espn.limitedUntil - System.currentTimeMillis()
            delay(if (limited > 0 && leagues.any { it.sdb }) minOf(wait, limited + 500) else wait)
        }
    }

    /** Favourite teams' games: each gets the big card at the top of the favourites box. */
    fun heroes(list: List<Game>, s: AppSettings = settings.value): List<Game> {
        val keys = s.sportsTeams.map { org.imdtv.iptvtv.data.sports.favouriteTeamKey(it) }
        return favouritesFirst(list, s.sportsTeams, emptySet(), s.sportsTeamResults).first.filter { g -> keys.any(g::has) && (s.sportsTeamResults || g.state != GameState.POST) }
    }

    /** Favourite team's game first; the first favourite whose programme is on now plays, else the first favourite's score card. */
    private suspend fun autoPane(strip: List<String>) {
        val revision = previewRevision
        val key = shownKey
        fun stillCurrent() = revision == previewRevision && key == shownKey
        val s = settings.value
        val favs = favouritesFirst(games.value?.value.orEmpty(), s.sportsTeams, s.sportsLeagues, s.sportsTeamResults).first
        val shown = pane.value
        if (paneManual && shown != null) {
            // Keep the picked game, but recheck its guide when the scores refresh (a channel may have switched programmes).
            val g = games.value?.value?.find { it.id == shown.game.id } ?: shown.game
            val tv = onTv(g, strip)
            if (stillCurrent() && pane.value?.game?.id == g.id && paneManual) pane.value = Pane(g, tv, true)
            return
        }
        val now = System.currentTimeMillis()
        // The first favourite's card at once; a channel lookup only for games on now or about to start (one per game, in turn:
        // every favourite took ~30 s with cups followed, and the preview switched game when one turned up).
        if (shown == null) pane.value = favs.firstOrNull()?.let { Pane(it, null, false) }
        val live = favs.filter { it.state == GameState.IN || it.state == GameState.PRE && it.start - now < 15 * 60_000 }
        for (g in live) {
            val tv = onTv(g, strip)
            if (!stillCurrent() || paneManual) return
            if (tv != null && tv.liveAt(System.currentTimeMillis())) { pane.value = Pane(g, tv, true); return }
        }
        if (stillCurrent() && !paneManual) pane.value = favs.firstOrNull()?.let { Pane(it, null, false) }
    }

    /** Preview button: that game in the pane (playing if a channel shows it now). */
    fun preview(g: Game, strip: List<String>) {
        selectPreview(g, strip, force = true)
    }

    private data class WatchKey(val provider: Long, val league: String, val id: String, val start: Long, val state: GameState,
                                val broadcasts: List<String>, val strip: List<String>, val revisions: List<Long>, val matchLanguage: Boolean)
    private val tvCache = LinkedHashMap<WatchKey, Pair<Long, List<OnTv>>>()
    private val inFlight = HashMap<WatchKey, kotlinx.coroutines.Deferred<List<OnTv>>>()
    // No channel-name-as-guide fallback: only real EPG programmes may confirm a matchup.
    private val watchGuide = GuideRepository(c.db)

    /** The automatic preview must never open an unconfirmed category, broadcaster or event-name guess. */
    suspend fun onTv(g: Game, strip: List<String>): OnTv? = bestGuidePreview(whereToWatch(g, strip), System.currentTimeMillis())

    private inline fun <T> searchOrEmpty(block: () -> List<T>): List<T> =
        try { block() } catch (e: kotlinx.coroutines.CancellationException) { throw e } catch (e: Exception) { emptyList() }

    /** Real channels, best evidence first. Fresh per provider/visibility state and every minute while a game is being watched. */
    suspend fun whereToWatch(g: Game, strip: List<String>): List<OnTv> {
        if (g.state == GameState.POST || g.state == GameState.PRE && !g.timed) return emptyList()
        val pid = c.providerRepository.activeProviderId.first() ?: return emptyList()
        val key = WatchKey(pid, g.league.id, g.id, g.start, g.state, g.broadcasts, strip.toList(),
            listOf("provider", "category", "channel").map { c.search.writesTo(it) }, settings.value.matchTvLanguage)
        val now = System.currentTimeMillis()
        tvCache[key]?.takeIf { now - it.first < 60_000L }?.let { return it.second }
        return inFlight.getOrPut(key) {
            viewModelScope.async(start = kotlinx.coroutines.CoroutineStart.LAZY) {
                try {
                    val found = try { lookup(g, key) }
                        catch (e: kotlinx.coroutines.CancellationException) { throw e }
                        catch (e: Exception) {
                            android.util.Log.w("SportsHub", "Channel lookup unavailable (${e.javaClass.simpleName})")
                            emptyList()
                        }
                    tvCache[key] = System.currentTimeMillis() to found
                    while (tvCache.size > 200) tvCache.remove(tvCache.keys.first())
                    found
                } finally { inFlight.remove(key) }
            }
        }.await()
    }

    private suspend fun lookup(g: Game, key: WatchKey): List<OnTv> = withContext(Dispatchers.Default) {
        val now = System.currentTimeMillis()
        val pid = key.provider
        val at = if (g.timed) maxOf(now, g.start) else now
        // A stale "live" score should not turn old event-name channels into suggestions indefinitely.
        if (g.timed && now > usualEnd(g) + 6 * 3_600_000L) return@withContext emptyList()
        val categories = c.db.categoryDao().all(pid, Kind.LIVE).filterNot { it.hidden }.associateBy { it.id }
        val ranks = categories.mapValues { (_, cat) -> sportsCategoryRank(cat.name, g) }
        fun categoryRank(id: Long?) = id?.let { ranks[it] }
        val networkKeys = g.broadcasts.mapNotNull(::broadcasterKey).toSet()
        fun isNetwork(name: String) = networkKeys.isNotEmpty() && broadcasterKey(name)?.let { it in networkKeys } == true
        val candidates = LinkedHashSet<Long>()
        val rows = c.db.channelDao().searchable(pid).filterNot { row -> isHeaderChannel(row.name) || row.categoryId?.let { categories[it]?.parentalLock } == true }

        // Prefer the actual NFL/NBA/etc. groups. No cap on name search within those categories, so numbered
        // league feeds and short team abbreviations are not crowded out by unrelated channels.
        for (row in rows) {
            if (categoryRank(row.categoryId) != null || isNetwork(row.name) ||
                row.customName?.let(::isNetwork) == true) candidates += row.id
        }
        // Generic sports/network categories can also carry the game, even when the playlist has no league group.
        val names = when {
            g.race != null && g.league.sdb -> g.league.sdbWords.orEmpty() + teamNames(g.home)
            g.league.sport == Sport.NASCAR -> listOf("nascar")
            g.league.sport == Sport.GOLF -> listOf("golf") + g.race?.place.orEmpty()
            g.league.sport == Sport.TENNIS -> teamNames(g.home) + teamNames(g.away)
            g.race != null -> listOf("formula 1", "f1", "grand prix")
            else -> teamNames(g.home) + teamNames(g.away)
        }.distinct()
        for (q in names) {
            searchOrEmpty { c.search.guide(pid, key.strip, q, at, cap = 300, inDesc = true, startsBy = at + 10 * 60_000) }
                .forEach { candidates += it.ch.id }
            searchOrEmpty { c.search.universal(pid, key.strip, q, cap = 100, vod = { emptyList() }).channels.items }
                .filter { ch -> specificGameTitle(ch.name, g, categoryRank(ch.categoryId)) }
                .forEach { candidates += it.id }
        }
        val allowed = rows.mapTo(HashSet()) { it.id }
        val channels = candidates.filter { it in allowed }.chunked(800).flatMap { c.db.channelDao().byIds(it) }
            .filter { !it.hidden && !it.parentalLock && !isHeaderChannel(it.name) && !Regex("""^\W*(ended|end)\b""", RegexOption.IGNORE_CASE).containsMatchIn(it.name) }
        if (channels.isEmpty()) return@withContext emptyList()

        // Read each candidate's own guide, not a similarly named channel's guide. A title must identify the
        // fixture/session, or a generic league programme must have a specific matchup in its description.
        val programmes = watchGuide.programmes(channels, at, at + 10 * 60_000 + 1)
        val lang = org.imdtv.iptvtv.data.catalogue.tvLanguage()
        val home = java.util.Locale.getDefault().country
        data class Ranked(val tv: OnTv, val rank: Int, val place: Int)
        val result = ArrayList<Ranked>()
        for (ch in channels) {
            val cat = ch.categoryId?.let { categories[it] }
            val rank = categoryRank(ch.categoryId)
            val country = org.imdtv.iptvtv.data.catalogue.detectCountry(ch.name) ?: cat?.let { org.imdtv.iptvtv.data.catalogue.detectCountry(it.name) }
            if (key.matchLanguage && !org.imdtv.iptvtv.data.catalogue.matchesLanguage(country, lang)) continue
            val place = when { country != null && country == home -> 0; org.imdtv.iptvtv.data.catalogue.languageOf(country) == lang -> 1; else -> 2 }
            val guide = programmes[ch.id].orEmpty().filter { !it.fromName && !isUninformativeGuideTitle(it.title) && it.start <= at + 10 * 60_000 && it.stop > at }
            val matching = guide.filter { (!g.timed || it.start >= g.start - 2 * 3_600_000L) && guideNamesGame(it.title, it.desc, g, rank) }
                .minWithOrNull(compareBy({ it.start > at }, { it.start }))
            val network = isNetwork(ch.name) || ch.customName?.let(::isNetwork) == true
            val named = specificGameTitle(ch.name, g, rank)
            val current = guide.filter { it.start <= at }
            // A real guide that says a different programme is on overrides a name/network/category guess.
            // A generic "NFL Football" listing is not itself a confirmed matchup.
            val canSuggest = current.isEmpty() || current.all { genericSportsGuideTitle(it.title, g) }
            val evidence = when {
                isNonGameTitle(ch.name) -> null // recap/replay/RedZone/studio feed is not the full live fixture
                matching != null -> WatchEvidence.GUIDE
                !canSuggest -> null
                named -> WatchEvidence.EVENT_NAME
                network -> WatchEvidence.BROADCAST
                rank != null -> WatchEvidence.CATEGORY
                else -> null
            } ?: continue
            val p = matching ?: GuideProgramme(ch.name, null, null, g.start, maxOf(usualEnd(g), at + 60_000L), fromName = true)
            result += Ranked(OnTv(ch, p, evidence, if (g.timed) g.start else now, cat?.name), rank ?: 2, place)
        }
        val ordered = result.sortedWith(compareBy<Ranked>({ isRadio(it.tv.ch.name) }, { it.tv.evidence.ordinal }, { it.tv.p.start > at }, { it.rank }, { it.place }, { it.tv.ch.name }))
        // When no matchup is identified, expose a bounded set of likely league feeds to inspect manually.
        // Never present every NFL/NBA channel as though they were all playing the same game.
        val specific = ordered.filter { it.tv.evidence != WatchEvidence.CATEGORY }
        val hasFixture = specific.any { it.tv.evidence == WatchEvidence.GUIDE || it.tv.evidence == WatchEvidence.EVENT_NAME }
        return@withContext (specific + if (hasFixture) emptyList() else ordered.filter { it.tv.evidence == WatchEvidence.CATEGORY }.take(12)).map { it.tv }
    }

    /** Keep the highlighted game selected, including a favourite, until another game takes focus. */
    fun focusHero(g: Game, strip: List<String>) = selectPreview(g, strip)

    fun focusPreview(g: Game, strip: List<String>) = selectPreview(g, strip)

    private fun selectPreview(g: Game, strip: List<String>, force: Boolean = false) {
        val previous = pane.value
        // Taking focus must invalidate an older autoplay lookup even if the same game is already visible.
        paneManual = true
        val revision = ++previewRevision
        selectionJob?.cancel()
        if (!force && previous?.game?.id == g.id && previous.looked && previous.tv?.liveAt(System.currentTimeMillis()) == true) return
        pane.value = Pane(g, null, false)
        selectionJob = viewModelScope.launch {
            val tv = onTv(g, strip)
            if (previewRevision == revision && pane.value?.game?.id == g.id) pane.value = Pane(g, tv, true)
        }
    }

    /** Top card's game: whether ESPN has its lineups yet. */
    val lineupsOut = MutableStateFlow<Map<String, Boolean>>(emptyMap())

    /** Asks until [g]'s lineups are out or it has kicked off. Runs while its card shows, followed or only browsed. */
    suspend fun watchLineups(g: Game) {
        while (lineupsOut.value[g.id] != true) {
            delay(nextLineupCheck(g, System.currentTimeMillis()) ?: return)
            val m = runCatching { espn.match(g) }.getOrNull()
            if (m?.value?.teams?.any { it.starters.isNotEmpty() } == true) lineupsOut.value = lineupsOut.value + (g.id to true)
            else delay(2 * 60_000L)
        }
    }

    // --- Match page ---
    val match = MutableStateFlow<Fetched<Match>?>(null)
    val matchFailed = MutableStateFlow(false)

    suspend fun pollMatch(g: Game) {
        match.value = null; matchFailed.value = false
        while (true) {
            // F1, golf, tennis, UFC and TheSportsDB have no summary: the session, tournament, match or fight comes back with its day.
            val m = runCatching {
                if (g.race == null && g.league.sport != org.imdtv.iptvtv.data.sports.Sport.MMA && g.league.sport != org.imdtv.iptvtv.data.sports.Sport.TENNIS && !g.league.sdb) espn.match(g)
                else espn.day(listOf(g.league), java.time.Instant.ofEpochMilli(g.start).atZone(java.time.ZoneId.systemDefault()).toLocalDate())
                    ?.let { f -> f.value.find { it.id == g.id }?.let { Fetched(org.imdtv.iptvtv.data.sports.Match(it, emptyList(), emptyList(), null), f.updatedAt, f.stale) } }
            }.getOrNull()
            if (m != null) match.value = m
            matchFailed.value = m == null && match.value == null
            val shown = m?.value?.game ?: g
            delay(when {
                shown.state == GameState.IN -> 60_000L
                shown.state == GameState.PRE && m?.value?.teams?.any { it.starters.isNotEmpty() } != true && nextLineupCheck(shown, System.currentTimeMillis()) == LINEUP_SETTLE -> 2 * 60_000L
                shown.state == GameState.PRE -> (shown.start - System.currentTimeMillis() + 30_000).coerceIn(60_000L, 15 * 60_000L) // wake at kick-off
                else -> 15 * 60_000L
            })
        }
    }

    // --- Standings and team picker: fetched when their page opens. ---
    suspend fun standings(l: League): Fetched<List<Table>>? = runCatching { espn.standings(l) }.getOrNull()

    /**
     * Each team's last five (oldest first) from its latest result; the standings feed has no form. A week at a time, up to
     * four, until every team in [teams] has one (European cups play every other week).
     */
    suspend fun form(l: League, teams: Set<String>): Map<String, String> = kotlinx.coroutines.coroutineScope {
        val found = LinkedHashMap<String, String>()
        for (week in 0 until 4) {
            (week * 7 until week * 7 + 7).map { d -> async { runCatching { espn.day(listOf(l), LocalDate.now().minusDays(d.toLong()))?.value }.getOrNull().orEmpty() } }.awaitAll()
                .flatten().filter { it.state == GameState.POST }.sortedByDescending { it.start }
                .flatMap { listOf(it.home, it.away) }.filter { !it.form.isNullOrEmpty() && it.id !in found }
                .forEach { found.putIfAbsent(it.id, it.form!!.take(5).reversed()) }
            if (found.keys.containsAll(teams)) break
        }
        found
    }
    suspend fun teams(l: League): List<Side>? = runCatching { espn.teams(l) }.getOrNull()

    /** F1 drivers' teams: fetched once, when an F1 page first needs them. */
    val driverTeams = MutableStateFlow<List<org.imdtv.iptvtv.data.sports.DriverTeam>>(emptyList())
    private var driverTeamsAsked = false
    fun loadDriverTeams() {
        if (driverTeamsAsked) return
        driverTeamsAsked = true
        viewModelScope.launch { runCatching { espn.driverTeams() }.onSuccess { driverTeams.value = it }.onFailure { driverTeamsAsked = false } }
    }
}