package org.imdtv.iptvtv.ui.settings

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text
import kotlinx.coroutines.delay
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import org.imdtv.iptvtv.R
import org.imdtv.iptvtv.data.source.qrAddonManifest
import org.imdtv.iptvtv.data.source.penguAddonManifest
import org.imdtv.iptvtv.data.support.PhoneField
import org.imdtv.iptvtv.ui.MenuFrame
import org.imdtv.iptvtv.ui.MenuItem
import java.util.UUID

/** A temporary phone-to-TV form, not a QR containing a private add-on URL. Confirm locally before making any request. */
@Composable
internal fun StremioAddonQrRow(
    titleRes: Int = R.string.goat_addon_qr,
    explanationRes: Int = R.string.goat_addon_qr_expl,
    invalidRes: Int = R.string.goat_addon_qr_invalid,
    validate: (String) -> String? = ::qrAddonManifest,
    onAdd: (String) -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    SettingRow(stringResource(titleRes), stringResource(explanationRes), "›") { open = true }
    if (open) StremioAddonQrDialog(titleRes, invalidRes, validate, onDismiss = { open = false }) { url ->
        open = false
        onAdd(url)
    }
}

/** A preset with user-supplied credentials, never a compiled-in manifest URL. */
@Composable
internal fun PenguPresetRows(onAdd: (String) -> Unit) {
    var invalid by remember { mutableStateOf(false) }
    EditRow(stringResource(R.string.goat_pengu_install), stringResource(R.string.goat_pengu_install_expl),
        null, "", keyboard = androidx.compose.ui.text.input.KeyboardType.Password, secret = true,
        saveLabel = stringResource(R.string.goat_addon_qr_add)) { typed ->
        val url = penguAddonManifest(typed)
        invalid = url == null
        if (url != null) onAdd(url)
    }
    if (invalid) Text(stringResource(R.string.goat_pengu_invalid), fontSize = 14.sp, color = Color.White,
        modifier = Modifier.fillMaxWidth().padding(start = 16.dp))
    StremioAddonQrRow(
        titleRes = R.string.goat_pengu_qr,
        explanationRes = R.string.goat_pengu_install_expl,
        invalidRes = R.string.goat_pengu_invalid,
        validate = ::penguAddonManifest,
    ) { url -> invalid = false; onAdd(url) }
}

@Composable
private fun StremioAddonQrDialog(titleRes: Int, invalidRes: Int, validate: (String) -> String?,
                                 onDismiss: () -> Unit, onAdd: (String) -> Unit) {
    val path = remember { "goat-addon-" + UUID.randomUUID().toString() }
    var pending by remember { mutableStateOf<String?>(null) }
    var invalid by remember { mutableStateOf(false) }
    var expired by remember { mutableStateOf(false) }
    // The URL is deliberately not rememberSaveable. It is discarded on close or after five minutes.
    LaunchedEffect(path) {
        delay(5 * 60_000L)
        pending = null
        expired = true
    }
    val title = stringResource(titleRes)
    MenuFrame(title, onDismiss) { first ->
        val url = pending
        if (url != null) {
            // Do not show the path/query: they can contain the user's access token.
            Text(stringResource(R.string.goat_addon_qr_confirm, url.toHttpUrlOrNull()?.host.orEmpty()),
                fontSize = 15.sp, color = Color.White, modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp))
            MenuItem(stringResource(R.string.goat_addon_qr_add), Modifier) { onAdd(url) }
        } else if (invalid || expired) {
            Text(stringResource(if (expired) R.string.goat_addon_qr_expired else invalidRes),
                fontSize = 15.sp, color = Color.White, modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp))
        } else {
            Text(stringResource(R.string.goat_addon_qr_instructions), fontSize = 14.sp, color = Color.White,
                textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp))
            PhoneFormQr(path, title, emptyList(), "STREMIO",
                listOf(PhoneField("manifesturl", stringResource(R.string.goat_addon_qr_manifest), secret = true)),
                onSubmit = { form ->
                    if (!expired && pending == null && !invalid) {
                        val checked = validate(form["manifesturl"].orEmpty())
                        if (checked == null) invalid = true else pending = checked
                    }
                }, modifier = Modifier.fillMaxWidth(), done = stringResource(R.string.goat_addon_qr_sent), singleUse = true)
        }
        MenuItem(stringResource(R.string.live_cancel), Modifier.focusRequester(first), onClick = onDismiss)
    }
}
