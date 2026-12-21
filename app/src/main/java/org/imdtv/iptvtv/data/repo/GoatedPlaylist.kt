package org.imdtv.iptvtv.data.repo

import org.imdtv.iptvtv.data.db.ProviderEntity
import org.imdtv.iptvtv.data.db.ProviderType
import org.imdtv.iptvtv.data.model.StreamFormat

/** Public USA and Mexico channels; the remote playlist defines the five channel groups. */
internal object GoatedPlaylist {
    const val NAME = "GOATED"
    const val URL = "https://usa-mexico-iptv-4ozkfj.oakflamingo512.chatgpt.site/playlist.m3u"
    const val EPG = "https://usa-mexico-iptv-4ozkfj.oakflamingo512.chatgpt.site/guide.xml.gz"

    fun matches(provider: ProviderEntity): Boolean =
        provider.type == ProviderType.M3U && provider.url.trim().trimEnd('/') == URL

    fun provider() = ProviderEntity(
        name = NAME,
        type = ProviderType.M3U,
        url = URL,
        username = null,
        password = null,
        userAgent = null,
        streamFormat = StreamFormat.TS,
        epgOverrideUrls = listOf(EPG),
        lastSync = null,
        mergeOn = false,
    )
}
