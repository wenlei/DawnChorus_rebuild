package com.dawnchorus.model

import android.content.Context
import com.dawnchorus.settings.AppSettings

/**
 * Modular bird pack container so regional / thematic bird collections
 * (e.g. North American original pack, East Asian woodland & garden pack)
 * are cleanly separated and extensible batch by batch.
 */
data class BirdPack(
    val id: String,
    val titleEn: String,
    val titleZh: String,
    val birds: List<Bird>
) {
    fun displayTitle(context: Context): String =
        if (AppSettings.isChinese(context)) titleZh else titleEn
}
