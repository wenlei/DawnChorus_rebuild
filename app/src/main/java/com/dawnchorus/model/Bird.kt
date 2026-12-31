package com.dawnchorus.model

import android.content.Context
import com.dawnchorus.settings.AppSettings
import com.dawnchorus.ui.UiStyle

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

data class BirdMediaCredit(
    val illustrationEn: String,
    val illustrationZh: String,
    val photoCredit: String,
    val audioCredit: String
) {
    fun formatCaption(context: Context): String {
        val isInk = AppSettings.isInkBranchTheme(context)
        return if (AppSettings.isChinese(context)) {
            val ill = if (isInk) "宋院工笔丝毛数字绘本" else illustrationZh
            "插画：$ill · 摄影：$photoCredit · 录音：$audioCredit"
        } else {
            val ill = if (isInk) "Song-Court Gongbi Digital Painting" else illustrationEn
            "Illustration: $ill · Photo: $photoCredit · Audio: $audioCredit"
        }
    }
}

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
    val alarm: AlarmScreenConstants,
    val inkAbout: AboutScreenConstants? = null,
    val credit: BirdMediaCredit = BirdMediaCredit(
        illustrationEn = "Sam Ticknor",
        illustrationZh = "Sam Ticknor",
        photoCredit = "Wikimedia Commons (CC)",
        audioCredit = "iNaturalist (CC)"
    )
) {
    fun layoutForTheme(context: Context): AboutScreenConstants =
        if (AppSettings.isInkBranchTheme(context)) (inkAbout ?: about) else about

    fun themedIconDrawable(context: Context, mirrored: Boolean): String {
        val base = if (mirrored) iconMirroredImage else iconImage
        if (AppSettings.isInkBranchTheme(context)) {
            val inkName = "${base}_ink"
            if (UiStyle.drawableId(context, inkName) != 0) return inkName
        }
        return base
    }

    fun themedFaceDrawable(context: Context): String {
        if (AppSettings.isInkBranchTheme(context)) {
            val inkName = "${faceImage}_ink"
            if (UiStyle.drawableId(context, inkName) != 0) return inkName
        }
        return faceImage
    }

    fun displayName(context: Context): String =
        if (AppSettings.isChinese(context)) nameZh else name

    fun displayText(context: Context): String =
        if (AppSettings.isChinese(context)) textZh else text
}
