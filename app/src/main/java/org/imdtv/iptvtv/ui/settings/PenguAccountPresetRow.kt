package org.imdtv.iptvtv.ui.settings

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.imdtv.iptvtv.AppContainer
import org.imdtv.iptvtv.IptvApp
import org.imdtv.iptvtv.R
import org.imdtv.iptvtv.data.db.ProviderType
import org.imdtv.iptvtv.data.source.PenguAccountLink
import org.imdtv.iptvtv.data.source.addonUrls
import org.imdtv.iptvtv.ui.MenuFrame
import org.imdtv.iptvtv.ui.MenuItem

// These hold private account keys in memory only, with no generated toString containing the key.
private class AccountChoice(val name: String, val key: String)
private sealed interface PenguRequest {
    data object Discover : PenguRequest
    data object Link : PenguRequest
    class Import(val key: String, val rememberLink: Boolean) : PenguRequest
}

/** One-click when a Stremio account is linked. Otherwise link using a short, one-time code (no manifest or QR). */
@Composable
internal fun PenguAccountPresetRow(onAdd: (String) -> Unit) {
    val context = LocalContext.current.applicationContext
    val container = (context as IptvApp).container
    val store = remember(context) { PenguAccountLink(context) }
    val scope = rememberCoroutineScope()
    var open by remember { mutableStateOf(false) }
    var linked by remember { mutableStateOf(false) }
    var forget by remember { mutableStateOf(false) }
    LaunchedEffect(store) { linked = withContext(Dispatchers.IO) { store.read() != null } }

    SettingRow(stringResource(R.string.goat_pengu_install), stringResource(R.string.goat_pengu_install_expl), "›") { open = true }
    if (linked) SettingRow(stringResource(R.string.goat_pengu_forget), stringResource(R.string.goat_pengu_forget_expl), "›") { forget = true }
    if (forget) MenuFrame(stringResource(R.string.goat_pengu_forget), { forget = false }) { first ->
        MenuItem(stringResource(R.string.live_cancel), Modifier.focusRequester(first)) { forget = false }
        MenuItem(stringResource(R.string.goat_pengu_forget), Modifier) {
            forget = false
            scope.launch { withContext(Dispatchers.IO) { store.forget() }; linked = false }
        }
    }
    if (open) PenguAccountDialog(container, store, onDismiss = { open = false }, onRemembered = { linked = true }) { manifest ->
        open = false
        onAdd(manifest)
    }
}

@Composable
private fun PenguAccountDialog(container: AppContainer, store: PenguAccountLink, onDismiss: () -> Unit,
                               onRemembered: () -> Unit, onAdd: (String) -> Unit) {
    val latestAdd by rememberUpdatedState(onAdd)
    val latestRemembered by rememberUpdatedState(onRemembered)
    var request by remember { mutableStateOf<PenguRequest>(PenguRequest.Discover) }
    var retry by remember { mutableStateOf(0) }
    var choices by remember { mutableStateOf<List<AccountChoice>>(emptyList()) }
    var code by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<Int?>(null) }
    var busy by remember { mutableStateOf(true) }

    LaunchedEffect(request, retry) {
        choices = emptyList()
        code = null
        error = null
        busy = true
        try {
            when (val r = request) {
                PenguRequest.Discover -> {
                    val saved = withContext(Dispatchers.IO) { store.read() }
                    if (saved != null) request = PenguRequest.Import(saved, false)
                    else {
                        val accounts = container.db.providerDao().all().mapNotNull { p ->
                            val key = p.password?.takeIf { it.isNotBlank() && addonUrls(it) == null }
                            if (p.type == ProviderType.STREMIO && p.url != STREMIO_ADDONS_URL && key != null)
                                AccountChoice(p.name, key) else null
                        }.distinctBy { it.key }
                        when (accounts.size) {
                            0 -> request = PenguRequest.Link
                            1 -> request = PenguRequest.Import(accounts.single().key, false)
                            else -> { choices = accounts; busy = false }
                        }
                    }
                }
                PenguRequest.Link -> {
                    val link = container.stremioAuth.createLink()
                    if (link.code.isBlank()) { error = R.string.goat_pengu_account_error; busy = false; return@LaunchedEffect }
                    code = link.code
                    val key = withTimeoutOrNull(10 * 60_000L) {
                        var found: String? = null
                        while (found == null) {
                            delay(2_000)
                            found = container.stremioAuth.readLink(link.code)?.takeIf { it.isNotBlank() && addonUrls(it) == null }
                        }
                        found
                    }
                    if (key == null) { code = null; error = R.string.goat_pengu_link_expired; busy = false }
                    else request = PenguRequest.Import(key, true)
                }
                is PenguRequest.Import -> {
                    val manifest = container.stremioAuth.accountPenguManifest(r.key)
                    if (r.rememberLink) {
                        val saved = withContext(Dispatchers.IO) { store.save(r.key) }
                        if (saved) latestRemembered()
                        else { error = R.string.goat_pengu_link_storage; busy = false; return@LaunchedEffect }
                    }
                    if (manifest == null) {
                        error = R.string.goat_pengu_not_found
                        busy = false
                    } else latestAdd(manifest)
                }
            }
        } catch (e: CancellationException) { throw e }
        catch (_: Exception) { // Never log an account key, personalized manifest or provider response.
            code = null
            error = R.string.goat_pengu_account_error
            busy = false
        }
    }

    MenuFrame(stringResource(R.string.goat_pengu_install), onDismiss) { first ->
        val currentCode = code
        val currentError = error
        when {
            currentCode != null -> {
                Text(stringResource(R.string.goat_pengu_link_code_expl), color = Color.White, fontSize = 15.sp,
                    modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp))
                Text(currentCode, color = Color.White, fontSize = 38.sp, textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp))
            }
            choices.isNotEmpty() -> {
                Text(stringResource(R.string.goat_pengu_choose_account), color = Color.White, fontSize = 15.sp,
                    modifier = Modifier.padding(bottom = 8.dp))
                choices.forEachIndexed { index, account ->
                    MenuItem(stringResource(R.string.goat_pengu_account_choice, index + 1, account.name), Modifier) {
                        request = PenguRequest.Import(account.key, false)
                    }
                }
            }
            currentError != null -> {
                Text(stringResource(currentError), color = Color.White, fontSize = 15.sp,
                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp))
                MenuItem(stringResource(R.string.goat_pengu_try_again), Modifier) { retry++ }
            }
            busy -> Text(stringResource(R.string.goat_pengu_checking), color = Color.White, fontSize = 15.sp,
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp))
        }
        if (!busy) MenuItem(stringResource(R.string.goat_pengu_link_other), Modifier) { request = PenguRequest.Link; retry++ }
        MenuItem(stringResource(R.string.live_cancel), Modifier.focusRequester(first), onClick = onDismiss)
    }
}
