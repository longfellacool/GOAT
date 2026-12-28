package org.imdtv.iptvtv.data.source

import android.content.Context
import android.util.AtomicFile
import org.imdtv.iptvtv.data.security.Secrets
import java.io.File

/** A dedicated Stremio link for Pengu imports, not a shared or backed-up preference.
 * Fail closed if the Android Keystore cannot encrypt the account key. */
internal class PenguAccountLink(context: Context) {
    private val file = AtomicFile(File(context.applicationContext.noBackupFilesDir, "goat_pengu_account"))

    fun read(): String? = runCatching {
        val sealed = file.readFully().toString(Charsets.UTF_8)
        if (!Secrets.isEncrypted(sealed)) null
        else Secrets.decrypt(sealed)?.takeIf { it.isNotBlank() && addonUrls(it) == null }
    }.getOrNull()

    fun save(key: String): Boolean {
        if (key.isBlank() || addonUrls(key) != null) return false
        val sealed = Secrets.encrypt(key)?.takeIf { Secrets.isEncrypted(it) } ?: return false
        return runCatching {
            val out = file.startWrite()
            try {
                out.write(sealed.toByteArray(Charsets.UTF_8))
                file.finishWrite(out)
            } catch (e: Exception) {
                file.failWrite(out)
                throw e
            }
        }.isSuccess
    }

    fun forget() { file.delete() }
}
