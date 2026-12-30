package com.dawnchorus.model

import android.content.Context
import com.dawnchorus.settings.AppSettings

data class SoundSection(
    val isSong: Boolean,
    val lengthMs: Long
)

data class AboutScreenConstants(
    val iconWidth: Float,
    val iconHeight: Float,
    val mirrored: Boolean,
    val top: Float,
    val left: Float,
    val labelBottomDp: Float,
    val haloLeft: Float,
    val haloTop: Float
)

data class AlarmScreenConstants(
    val iconWidth: Float,
    val iconHeight: Float,
    val perchLeft: Float,
    val perchTop: Float
)

data class Bird(
    val uuid: String,
    val name: String,
    val nameZh: String,
    val latinName: String,
    val text: String,
    val textZh: String,
    val group: String,
    val soundResName: String,
    val soundSections: List<SoundSection>,
    val chirpLengthMs: Long,
    val infoCardImage: String,
    val faceImage: String,
    val iconImage: String,
    val iconMirroredImage: String,
    val about: AboutScreenConstants,
    val alarm: AlarmScreenConstants
) {
    fun displayName(context: Context): String =
        if (AppSettings.isChinese(context)) nameZh else name

    fun displayText(context: Context): String =
        if (AppSettings.isChinese(context)) textZh else text
}
