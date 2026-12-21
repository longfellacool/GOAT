package org.imdtv.iptvtv.data.sports

import org.imdtv.iptvtv.data.logos.compactKey

/** Evidence for a playlist channel, never a claim about decoded video or stream availability. */
enum class WatchEvidence { GUIDE, EVENT_NAME, BROADCAST, CATEGORY }

/** Sport-wide category aliases, with league-specific labels preferred. Whole words avoid NBA matching WNBA. */
private fun sportTerms(sport: Sport): Set<String> = when (sport) {
    Sport.FOOTBALL -> setOf("soccer", "futbol", "football")
    Sport.AMERICAN_FOOTBALL -> setOf("american football", "nfl", "ncaaf", "college football", "nfl sunday ticket", "sunday night football", "monday night football", "thursday night football")
    Sport.BASKETBALL -> setOf("basketball", "nba", "wnba", "ncaab", "fiba")
    Sport.HOCKEY -> setOf("hockey", "nhl", "ice hockey")
    Sport.BASEBALL -> setOf("baseball", "mlb", "mlb extra innings")
    Sport.RUGBY -> setOf("rugby", "rugby union")
    Sport.RUGBY_LEAGUE -> setOf("rugby league", "nrl", "rugby")
    Sport.AUSSIE_RULES -> setOf("afl", "aussie rules", "australian football")
    Sport.CRICKET -> setOf("cricket", "ipl", "t20")
    Sport.F1 -> setOf("f1", "formula 1", "formula one", "motorsports", "racing")
    Sport.GOLF -> setOf("golf", "pga", "lpga", "dp world tour")
    Sport.TENNIS -> setOf("tennis", "atp", "wta")
    Sport.MMA -> setOf("mma", "ufc", "pfl")
    Sport.NASCAR -> setOf("nascar", "motorsports", "racing")
    Sport.MOTORSPORT -> setOf("motorsport", "motorsports", "motogp", "moto gp", "formula e", "supercars", "racing")
    Sport.BOXING -> setOf("boxing", "fight sports")
    Sport.WRESTLING -> setOf("wrestling", "wwe", "aew")
    Sport.DARTS -> setOf("darts", "pdc")
    Sport.HANDBALL -> setOf("handball", "ehf")
    Sport.GAELIC -> setOf("gaelic", "gaa", "hurling")
    Sport.LACROSSE -> setOf("lacrosse", "pll")
}

private fun leagueTerms(g: Game): Set<String> {
    val aliases = when (g.league.slug) {
        "eng.1" -> setOf("epl", "english premier league", "premier league")
        "esp.1" -> setOf("la liga", "laliga")
        "ita.1" -> setOf("serie a")
        "ger.1" -> setOf("bundesliga")
        "fra.1" -> setOf("ligue 1")
        "uefa.champions" -> setOf("ucl", "uefa champions league", "champions league")
        "college-football" -> setOf("ncaa football", "ncaaf", "cfb", "college football")
        "mens-college-basketball", "womens-college-basketball" -> setOf("ncaa basketball", "ncaab", "college basketball")
        else -> emptySet()
    }
    return (listOf(g.league.name, g.leagueName, g.league.slug.takeIf { it.all(Char::isLetter) }.orEmpty()) +
        g.league.sdbWords.orEmpty() + aliases).map(::normTeam).filter { it.length >= 2 }.toSet()
}

private fun hasTerm(text: String, term: String) = " $text ".contains(" $term ")

/** 0 = league, 1 = sport, null = unrelated. Category names are hints, not broadcast proof. */
fun sportsCategoryRank(name: String?, g: Game): Int? {
    val t = normTeam(name.orEmpty())
    if (leagueTerms(g).any { hasTerm(t, it) }) return 0
    if (g.league.sport == Sport.FOOTBALL && setOf("nfl", "ncaaf", "american football", "college football", "afl").any { hasTerm(t, it) }) return null
    val otherLeagues = when (g.league.slug) {
        "nba" -> setOf("wnba", "ncaab", "ncaa", "college basketball", "fiba")
        "nfl" -> setOf("ncaaf", "ncaa", "college football", "cfb")
        "nhl" -> setOf("ncaa", "college hockey")
        "mlb" -> setOf("ncaa", "college baseball")
        else -> emptySet()
    }
    if (otherLeagues.any { hasTerm(t, it) }) return null
    return if (sportTerms(g.league.sport).any { hasTerm(t, it) }) 1 else null
}

/** Exact network name after normal IPTV country/quality tags. ESPN, ESPN2 and ESPN+ must remain distinct. */
fun broadcasterKey(name: String): String? = compactKey(name.replace("+", " plus "))
fun isListedBroadcaster(channel: String, broadcasts: List<String>): Boolean =
    broadcasts.isNotEmpty() && broadcasterKey(channel)?.let { k -> broadcasts.any { broadcasterKey(it) == k } } == true

private val NOT_GAME = Regex("""\b(replay|replays|highlights?|recap|review|preview|classic|classics|pregame|pre game|postgame|post game|countdown|sportscenter|news|talk|analysis|redzone|best of|highlights show|wrap up)\b""")
fun isNonGameTitle(title: String): Boolean = NOT_GAME.containsMatchIn(normTeam(title))

/** IPTV guide placeholders provide no evidence either way; do not confuse them with a conflicting actual programme. */
fun isUninformativeGuideTitle(title: String): Boolean = normTeam(title) in setOf(
    "", "no information", "no data", "no guide", "no programme information", "no program information",
    "no epg", "not available", "tba", "tbd", "to be announced", "event channel", "live event"
)

/** Accept short scoreboard-style names only in the relevant sport/league context, with an explicit fixture separator. */
private fun abbreviatedFixture(text: String, g: Game): Boolean {
    val a = normTeam(g.home.abbr)
    val b = normTeam(g.away.abbr)
    if (a.length !in 2..4 || b.length !in 2..4 || a == b || ' ' in a || ' ' in b) return false
    val t = " ${normTeam(text.replace("@", " at "))} "
    val separator = "(?:v|vs|versus|at|x|gegen|contra|contre)"
    return Regex(" (?:${Regex.escape(a)} $separator ${Regex.escape(b)}|${Regex.escape(b)} $separator ${Regex.escape(a)}) ").containsMatchIn(t)
}

/** A specific matchup/session/tournament. Generic sport titles alone are never considered confirmed. */
fun specificGameTitle(text: String, g: Game, categoryRank: Int?): Boolean {
    if (text.isBlank() || isNonGameTitle(text)) return false
    val r = g.race
    val score = when {
        r != null && g.league.sdb -> sdbMatch(text, g)
        r != null && g.league.sport == Sport.NASCAR -> nascarMatch(text, r)
        r != null && g.league.sport == Sport.GOLF -> golfMatch(text, r)
        r != null -> raceMatch(text, r)
        else -> gameMatch(text.replace("@", " at "), g.home, g.away)
    }
    if (score == 0 && (r != null || g.home.id != g.away.id)) return true
    return r == null && g.league.sport !in setOf(Sport.TENNIS, Sport.MMA, Sport.BOXING, Sport.WRESTLING) &&
        g.home.id != g.away.id && (categoryRank != null || sportsCategoryRank(text, g) == 0) &&
        abbreviatedFixture(text, g)
}

/** Broad guide titles such as "NFL Football" can be clarified by a specific matchup in the description.
 * A different fixture, ordinary program or studio show cannot be overridden just because its description mentions the teams. */
fun genericSportsGuideTitle(title: String, g: Game): Boolean {
    if (isNonGameTitle(title)) return false
    val t = normTeam(title)
    val terms = leagueTerms(g) + sportTerms(g.league.sport)
    val permitted = terms.flatMap { it.split(' ') }.toSet() + setOf("live", "sports", "sport", "game", "match", "coverage", "event", "today", "football", "basketball", "hockey", "baseball", "broadcast", "championship", "season", "regular", "playoffs", "national", "league", "association", "major")
    return terms.any { hasTerm(t, it) } && t.split(' ').all { it in permitted || it.all(Char::isDigit) }
}

fun guideNamesGame(title: String, desc: String?, g: Game, categoryRank: Int?): Boolean =
    specificGameTitle(title, g, categoryRank) ||
        (genericSportsGuideTitle(title, g) && specificGameTitle(desc.orEmpty(), g, categoryRank ?: 1))
