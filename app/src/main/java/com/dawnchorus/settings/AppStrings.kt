package com.dawnchorus.settings

import android.content.Context

object AppStrings {

    fun appDisplayName(ctx: Context) = if (AppSettings.isChinese(ctx)) "闻啼鸟" else "Dawn Chorus"

    fun tabAlarms(ctx: Context) = if (AppSettings.isChinese(ctx)) "闹钟" else "Alarms"
    fun tabBirds(ctx: Context) = if (AppSettings.isChinese(ctx)) "鸟类" else "Birds"
    fun createAnAlarm(ctx: Context) = if (AppSettings.isChinese(ctx)) "创建闹钟" else "CREATE AN ALARM"

    fun onLabel(ctx: Context) = if (AppSettings.isChinese(ctx)) "开" else "ON"
    fun offLabel(ctx: Context) = if (AppSettings.isChinese(ctx)) "关" else "OFF"

    fun delete(ctx: Context) = if (AppSettings.isChinese(ctx)) "删除" else "Delete"
    fun cancel(ctx: Context) = if (AppSettings.isChinese(ctx)) "取消" else "Cancel"
    fun deleteAlarmTitle(ctx: Context) = if (AppSettings.isChinese(ctx)) "删除闹钟" else "Delete Alarm"
    fun deleteAlarmConfirm(ctx: Context) =
        if (AppSettings.isChinese(ctx)) "确定要删除这个闹钟吗？" else "Are you sure you want to delete this alarm?"

    fun alarmLabelHint(ctx: Context) = if (AppSettings.isChinese(ctx)) "闹钟标签" else "Alarm label"
    fun repeatOn(ctx: Context) = if (AppSettings.isChinese(ctx)) "重复开启" else "REPEAT ON"
    fun repeatOff(ctx: Context) = if (AppSettings.isChinese(ctx)) "重复关闭" else "REPEAT OFF"

    fun dayShortLabels(ctx: Context): List<String> =
        if (AppSettings.isChinese(ctx)) listOf("一", "二", "三", "四", "五", "六", "日")
        else listOf("M", "Tu", "W", "Th", "F", "Sat", "Sun")

    fun formatRepeatDays(ctx: Context, days: List<Boolean>): String {
        val zh = AppSettings.isChinese(ctx)
        val symbols = if (zh) {
            listOf("周一", "周二", "周三", "周四", "周五", "周六", "周日")
        } else {
            listOf("M", "Tu", "W", "Th", "F", "Sat", "Sun")
        }
        val activeIdx = (0..6).filter { days.getOrElse(it) { false } }
        if (activeIdx.size == 7) return if (zh) "每天" else "Every day"
        if (activeIdx == listOf(0, 1, 2, 3, 4)) return if (zh) "工作日" else "Weekdays"
        if (activeIdx == listOf(5, 6)) return if (zh) "周末" else "Weekends"
        if (activeIdx.size == 1) {
            val singleEn = listOf("Mondays", "Tuesdays", "Wednesdays", "Thursdays", "Fridays", "Saturdays", "Sundays")
            val singleZh = listOf("每周一", "每周二", "每周三", "每周四", "每周五", "每周六", "每周日")
            return if (zh) singleZh[activeIdx[0]] else singleEn[activeIdx[0]]
        }
        return activeIdx.joinToString(if (zh) "、" else ", ") { symbols[it] }
    }

    fun snoozedUntil(ctx: Context, timeText: String, withPeriodDot: Boolean = false): String {
        return if (AppSettings.isChinese(ctx)) {
            "已贪睡至 $timeText"
        } else {
            if (withPeriodDot) "Snoozed until $timeText." else "Snoozed until $timeText"
        }
    }

    fun shakeToSnoozeHint(ctx: Context): String {
        val shakeOn = AppSettings.isShakeToSnooze(ctx)
        return if (AppSettings.isChinese(ctx)) {
            if (shakeOn) "摇晃手机或轻触飞鸟贪睡" else "轻触飞鸟或下方按钮贪睡"
        } else {
            if (shakeOn) "Shake to snooze" else "Tap to snooze"
        }
    }

    fun exactAlarmBanner(ctx: Context): String =
        if (AppSettings.isChinese(ctx)) "点击此处开启“精确闹钟”权限，确保清晨鸟鸣准时唤醒。"
        else "Tap here to allow Exact Alarms so your morning bird chorus rings right on time."

    fun fullScreenBanner(ctx: Context): String =
        if (AppSettings.isChinese(ctx)) "点击此处开启“锁屏全屏显示”权限，确保锁屏响铃时弹出飞鸟界面。"
        else "Tap here to allow Full-Screen Lockscreen Display so birds appear when your screen is locked."

    fun overlayBanner(ctx: Context): String =
        if (AppSettings.isChinese(ctx)) "重要：点击开启“悬浮窗 / 后台弹出界面”权限，确保闹钟到点能在锁屏或任意界面直接弹出飞鸟晨鸣。"
        else "Important: Tap here to allow Display Over Other Apps so your bird alarm pops up reliably over any screen."

    fun notificationBanner(ctx: Context): String =
        if (AppSettings.isChinese(ctx)) "重要：点击开启“通知提醒”权限，确保闹钟到点弹出全屏晨鸣与贪睡/关闭控制。"
        else "Important: Tap here to allow Notifications so your alarm pops up with Snooze and Stop controls."

    fun quickPreviewRing(ctx: Context): String =
        if (AppSettings.isChinese(ctx)) "立即试听晨鸣响铃界面" else "Preview Ringing Bird Chorus Now"
    fun quickEditAlarm(ctx: Context): String =
        if (AppSettings.isChinese(ctx)) "编辑闹钟" else "Edit Alarm"
    fun quickDeleteAlarm(ctx: Context): String =
        if (AppSettings.isChinese(ctx)) "删除闹钟" else "Delete Alarm"

    fun notifSnooze(ctx: Context): String = if (AppSettings.isChinese(ctx)) "贪睡" else "Snooze"
    fun notifStop(ctx: Context): String = if (AppSettings.isChinese(ctx)) "停止" else "Stop"
    fun notifTapChorus(ctx: Context): String =
        if (AppSettings.isChinese(ctx)) "点击查看晨鸣飞鸟" else "Tap to view bird chorus"
    fun missedAlarmTitle(ctx: Context): String =
        if (AppSettings.isChinese(ctx)) "错过了闹钟提醒" else "You missed an alarm!"
    fun missedAlarmBody(ctx: Context): String =
        if (AppSettings.isChinese(ctx)) "点击打开“闻啼鸟”查看" else "Tap to open Dawn Chorus."

    fun moreAboutGroup(ctx: Context, group: String): String {
        if (!AppSettings.isChinese(ctx)) {
            return when (group) {
                "CMNH" -> "More about Mixed Forest Canopy"
                "Powdermill" -> "More about Woodland Streams & Flyways"
                "EastAsia" -> "More about East Asian Woodlands"
                else -> "More about Forest Floor & Urban Flyways"
            }
        }
        val groupZh = when (group) {
            "CMNH" -> "温带针阔混交林生境"
            "Powdermill" -> "山谷溪流与迁徙林地"
            "EastAsia" -> "东亚林间与园林生境"
            else -> "林床古木与城市绿廊"
        }
        return "进一步了解 $groupZh"
    }

    fun groupIntro(ctx: Context, group: String): String {
        return if (AppSettings.isChinese(ctx)) {
            when (group) {
                "CMNH" -> "这一物种主要栖息或繁殖于温带针阔混交林的茂密树冠与林间层次中。"
                "Powdermill" -> "这一物种常活跃于山谷溪流岸畔、林缘灌丛及春秋候鸟迁徙停歇的森林廊道中。"
                "EastAsia" -> "这一物种是东亚山林与城市园林中极具代表性的本土鸟类，常在破晓晨鸣中奏响清亮序曲。"
                else -> "这一物种依赖落叶林床或古木树干微生境觅食，并在夜间迁徙途中停歇于城市公园与庭院绿廊。"
            }
        } else {
            when (group) {
                "CMNH" -> "This species thrives across the layered broadleaf crowns and conifers of temperate mixed forests."
                "Powdermill" -> "This species frequents woodland stream corridors, forest-edge thickets, and seasonal migration stopovers."
                "EastAsia" -> "This species is an iconic native voice of East Asian woodlands and gardens, celebrated for its distinctive morning calls."
                else -> "This species forages along leaf-litter forest floors or furrowed tree trunks, pausing in urban greenways during seasonal migration."
            }
        }
    }

    fun orgCardContent(ctx: Context, group: String): Triple<String, String, String> {
        val zh = AppSettings.isChinese(ctx)
        return when (group) {
            "CMNH" -> Triple(
                "cmnh",
                if (zh) "温带针阔混交林与林冠生态" else "TEMPERATE MIXED FOREST & CANOPY",
                if (zh) {
                    "从温带阔叶林延伸至北方针叶林过渡带的针阔混交林，由高大的橡树、糖槭、山毛榉与铁杉、松柏、云杉交织出丰富的垂直生态层次。破晓时分，羽色夺目的丽唐纳雀与拟鹂在阳光初照的最高树冠层鸣唱领地，金翅雀与森莺穿梭于针叶球果与嫩芽间捕食昆虫，山雀与冠蓝鸦在中层枝干间结伴巡游，而夜鸫则从幽静的苔藓针叶林下送来螺旋上升的空灵笛音。"
                } else {
                    "Stretching from deciduous hardwood hills to the boreal transition zone, temperate mixed forests weave towering oaks, maples, and beeches with hemlocks, pines, and spruces into richly stratified vertical habitats. At daybreak, Scarlet Tanagers and Baltimore Orioles project rich melodies from sunlit upper crowns, Pine Siskins and warblers glean seeds and insects among conifer needles, titmice and jays patrol mid-story branches, and Swainson’s Thrushes fill mossy understories with upward-spiraling flute songs."
                }
            )
            "Powdermill" -> Triple(
                "powdermill",
                if (zh) "山谷溪流林地与候鸟迁徙廊道" else "WOODLAND STREAMS & MIGRATION CORRIDORS",
                if (zh) {
                    "清澈的山谷溪流、布满苔藓的岩石涧谷与向阳的林缘灌丛，是森林中最富生机的昆虫繁衍带与候鸟迁徙补给站。清晨水雾未散时，水鸫森莺已在潺潺溪石上轻晃尾羽寻觅水生昆虫，歌带鹀在岸畔灌丛间亮开歌喉，红眼绿鹃在阔叶树冠持续吟唱；每逢春秋迁徙季，戴菊与各式森莺更沿着河谷森林廊道停歇补充能量，奏响层次分明的林涧晨曲。"
                } else {
                    "Clear mountain brooks, mossy ravines, and sunlit forest-edge thickets form some of the richest insect nurseries and migratory refueling corridors in temperate woodlands. As morning mist rises off the water, waterthrushes bob along mossy stream boulders, Song Sparrows sing from streamside thickets, and vireos chant from leafy crowns above—joined each spring and autumn by waves of kinglets and warblers pausing along valley flyways to replenish energy."
                }
            )
            "EastAsia" -> Triple(
                "eastasia",
                if (zh) "东亚林间与园林晨鸣生态" else "EAST ASIAN WOODLAND & GARDEN CHORUS",
                if (zh) {
                    "从云雾缭绕的山地竹林与常绿阔叶林，到江南庭院、校园与城市公园，东亚地区孕育了层次极其丰富的黎明鸟鸣图景。密灌深处的强脚树莺与栗头织叶莺以高亢清越的哨音划破山谷晨雾，拳头大小的昼行性领鸺鹠吹响陶笛般的四音节慢哨，成群结队的红头长尾山雀在枝梢轻盈跳跃呼应，而熟悉的白头鹎与被誉为“百舌歌王”的乌鸫则在窗前树顶交织出亲切悠扬的晨曲——与北美林间的二十种鸣禽跨越山海、共谱自然晨歌。"
                } else {
                    "From misty montane bamboo groves and evergreen broadleaf forests to courtyard gardens and city parks, East Asia hosts a richly layered dawn chorus. Deep in hillside thickets the Manchurian Bush Warbler and jewel-like Mountain Tailorbird project crystalline whistles, fist-sized diurnal Collared Owlets float soft four-note ocarina calls through woodland canopies, acrobatic flocks of Black-throated Bushtits exchange silvery contact trills, and beloved garden singers like the Light-vented Bulbul and melodious Chinese Blackbird greet daybreak from city treetops—harmonizing across continents with North America’s twenty forest birds."
                }
            )
            else -> Triple(
                "birdsafe",
                if (zh) "林床古木微生境与城市护鸟绿廊" else "FOREST FLOOR, BARK & URBAN FLYWAYS",
                if (zh) {
                    "厚实的落叶腐殖层与粗糙的古木树皮构成了森林隐秘而精巧的微生境：林鸫、灶巢森莺与白喉带鹀在湿润落叶间翻寻甲虫与草籽，旋木雀、黑白森莺与啄木鸟则沿着树干裂隙螺旋攀爬。由于众多森林鸣禽在夜间借助星月导航长途迁徙，黎明降临时常落脚于城市公园与庭院绿廊休整；减少夜间强光干扰、采用带视觉标记的鸟类友好玻璃并保留本土灌木落叶层，能让这些林间歌手安全穿越城市生态走廊。"
                } else {
                    "Deep leaf litter and furrowed tree trunks sustain intricate woodland microhabitats: Wood Thrushes, Ovenbirds, and White-throated Sparrows rustle through fallen leaves on the damp forest floor, while Brown Creepers, Black-and-white Warblers, and Sapsuckers spiral along textured bark crevices. Because most woodland songbirds migrate at night by starlight, they regularly descend into city parks and garden greenways at dawn—where native understory plantings, dimmed nighttime lights, and bird-friendly patterned glass help wild migrants navigate urban landscapes safely."
                }
            )
        }
    }

    fun orgPhotoCredit(ctx: Context, group: String): String {
        val zh = AppSettings.isChinese(ctx)
        val src = when (group) {
            "CMNH" -> "Farid Ait Chaalal (Wikimedia Commons, CC BY-SA 4.0)"
            "Powdermill" -> "ThunderRoad14 (Wikimedia Commons, CC BY-SA 4.0)"
            "EastAsia" -> "Wikimedia Commons (CC BY-SA 3.0)"
            else -> "Thomas Nugent (Wikimedia Commons, CC BY-SA 2.0)"
        }
        return if (zh) "生境摄影：$src" else "Habitat Photo: $src"
    }

    // Settings screen strings
    fun settingsTitle(ctx: Context) = if (AppSettings.isChinese(ctx)) "设置" else "Settings"
    fun sectionLanguage(ctx: Context) = if (AppSettings.isChinese(ctx)) "语言 / Language" else "Language"
    fun langSystem(ctx: Context) = if (AppSettings.isChinese(ctx)) "跟随系统" else "System"
    fun langZh() = "简体中文"
    fun langEn() = "English"

    fun sectionBranchTheme(ctx: Context) =
        if (AppSettings.isChinese(ctx)) "画卷树枝背景" else "Scroll Branch Style"
    fun themeInkWash(ctx: Context) =
        if (AppSettings.isChinese(ctx)) "宋院腊梅" else "Song Court Wintersweet"
    fun themeWatercolor(ctx: Context) =
        if (AppSettings.isChinese(ctx)) "原版水彩" else "Original Watercolor"

    fun sectionTimeFormat(ctx: Context) = if (AppSettings.isChinese(ctx)) "时间格式" else "Time Format"
    fun time12h(ctx: Context) = if (AppSettings.isChinese(ctx)) "12 小时制" else "12-Hour (am/pm)"
    fun time24h(ctx: Context) = if (AppSettings.isChinese(ctx)) "24 小时制" else "24-Hour"

    fun sectionSnooze(ctx: Context) = if (AppSettings.isChinese(ctx)) "贪睡时长" else "Snooze Duration"
    fun minutesOption(ctx: Context, mins: Int) = if (AppSettings.isChinese(ctx)) "${mins} 分钟" else "${mins} min"

    fun sectionRamp(ctx: Context) = if (AppSettings.isChinese(ctx)) "音量渐强时长" else "Gentle Volume Ramp"
    fun secondsOption(ctx: Context, secs: Int) = if (AppSettings.isChinese(ctx)) "${secs} 秒" else "${secs} sec"

    fun sectionShake(ctx: Context) = if (AppSettings.isChinese(ctx)) "摇晃手机贪睡" else "Shake to Snooze"
    fun enabledText(ctx: Context) = if (AppSettings.isChinese(ctx)) "开启" else "Enabled"
    fun disabledText(ctx: Context) = if (AppSettings.isChinese(ctx)) "关闭" else "Disabled"

    fun sectionPermissions(ctx: Context) =
        if (AppSettings.isChinese(ctx)) "系统闹钟与后台权限状态" else "System Alarm Permissions"
    fun permNotifications(ctx: Context) = if (AppSettings.isChinese(ctx)) "通知提醒权限" else "Notifications"
    fun permOverlay(ctx: Context) = if (AppSettings.isChinese(ctx)) "悬浮窗 / 后台弹出界面（关键）" else "Background Popup / Overlay"
    fun permExactAlarm(ctx: Context) = if (AppSettings.isChinese(ctx)) "精确闹钟唤醒" else "Exact Alarms"
    fun permFullScreen(ctx: Context) = if (AppSettings.isChinese(ctx)) "锁屏全屏弹出" else "Lockscreen Wake"
    fun permBattery(ctx: Context) = if (AppSettings.isChinese(ctx)) "后台省电无限制（关键）" else "Unrestricted Battery"
    fun permGranted(ctx: Context) = if (AppSettings.isChinese(ctx)) "✓ 已就绪" else "✓ Ready"
    fun permConfigure(ctx: Context) = if (AppSettings.isChinese(ctx)) "去开启 >" else "Enable >"

    fun testFiveSecAlarmButton(ctx: Context) =
        if (AppSettings.isChinese(ctx)) "5 秒后测试锁屏 / 后台弹出闹钟" else "Test Lockscreen Alarm in 5 Seconds"
    fun testFiveSecScheduledToast(ctx: Context) =
        if (AppSettings.isChinese(ctx)) "已设定 5 秒后真实系统闹钟！请立即按电源键锁屏或退到桌面体验弹出唤醒…"
        else "Real system alarm set for 5s! Lock your screen or go to Home now to test wakeup..."

    fun popupPermGuideTitle(ctx: Context) =
        if (AppSettings.isChinese(ctx)) "开启后台与锁屏弹出权限" else "Enable Background & Lockscreen Popup"
    fun popupPermGuideMessage(ctx: Context) =
        if (AppSettings.isChinese(ctx)) "在 ColorOS / Android 14+ 系统中，为确保闹钟到点能在锁屏或任意界面自动亮屏并弹出飞鸟晨鸣（而不被系统后台拦截），建议开启“悬浮窗 / 后台弹出界面”与“省电无限制”权限。"
        else "On ColorOS / Android 14+, please allow 'Display over other apps' and 'Unrestricted battery' so your bird alarm wakes the screen and pops up reliably from the background."
    fun popupPermEnableNow(ctx: Context) =
        if (AppSettings.isChinese(ctx)) "立即去开启" else "Enable Now"

    fun testChorusButton(ctx: Context) =
        if (AppSettings.isChinese(ctx)) "立即试听纯净晨鸣合唱" else "Preview Studio-Clean Dawn Chorus"

    // Version, Original Author GitHub & Auto-Update strings
    fun originalAuthorIntro(ctx: Context) =
        if (AppSettings.isChinese(ctx)) "原作者开源仓库（卡内基博物馆创新工作室 CMP-Studio）："
        else "Original open-source project by Carnegie Museums Innovation Studio (CMP-Studio):"

    fun modernForkIntro(ctx: Context) =
        if (AppSettings.isChinese(ctx)) "Android 现代化重构与自动更新仓库："
        else "Modern Android rebuild & auto-update repository:"

    fun versionAndUpdateHeader(ctx: Context) =
        if (AppSettings.isChinese(ctx)) "版本与自动更新" else "Version & Auto-Update"

    fun currentVersionLabel(ctx: Context, verDisplay: String) =
        if (AppSettings.isChinese(ctx)) "当前版本：$verDisplay" else "Current Version: $verDisplay"

    fun autoCheckUpdatesLabel(ctx: Context) =
        if (AppSettings.isChinese(ctx)) "启动时自动检查新版本" else "Auto-check updates on launch"

    fun checkUpdatesNowBtn(ctx: Context) =
        if (AppSettings.isChinese(ctx)) "检查更新" else "Check for Updates"

    fun updateChecking(ctx: Context) =
        if (AppSettings.isChinese(ctx)) "正在连接 GitHub 检查最新版本…" else "Checking GitHub for updates…"

    fun updateUpToDate(ctx: Context, ver: String) =
        if (AppSettings.isChinese(ctx)) "当前已是最新版本 (v$ver)" else "You are on the latest version (v$ver)"

    fun updateFoundNew(ctx: Context, ver: String) =
        if (AppSettings.isChinese(ctx)) "发现新版本 v$ver，点击立即更新" else "New version v$ver available!"

    fun updateCheckFailedShort(ctx: Context) =
        if (AppSettings.isChinese(ctx)) "检查更新失败，请稍后重试" else "Update check failed"

    fun updateCheckFailed(ctx: Context, err: String) =
        if (AppSettings.isChinese(ctx)) "检查更新失败：$err" else "Update check failed: $err"

    fun updateDialogTitle(ctx: Context, ver: String) =
        if (AppSettings.isChinese(ctx)) "发现新版本 v$ver" else "Update Available: v$ver"

    fun updateDownloadInstall(ctx: Context) =
        if (AppSettings.isChinese(ctx)) "下载并安装" else "Download & Install"

    fun updateViewGithub(ctx: Context) =
        if (AppSettings.isChinese(ctx)) "前往 GitHub" else "View on GitHub"

    fun updateLater(ctx: Context) =
        if (AppSettings.isChinese(ctx)) "稍后" else "Later"

    fun updateDownloadingTitle(ctx: Context, ver: String) =
        if (AppSettings.isChinese(ctx)) "正在下载 闻啼鸟 v$ver…" else "Downloading Dawn Chorus v$ver…"

    fun updateDownloadFailed(ctx: Context, err: String) =
        if (AppSettings.isChinese(ctx)) "下载更新包失败：$err" else "Download failed: $err"

    fun installPermTitle(ctx: Context) =
        if (AppSettings.isChinese(ctx)) "允许安装应用更新" else "Allow App Update Installation"

    fun installPermMessage(ctx: Context) =
        if (AppSettings.isChinese(ctx)) "新版本安装包已下载完成，请在接下来的设置页面允许“闻啼鸟”安装应用更新，返回后将自动调起安装。"
        else "The update APK is downloaded. Please allow Dawn Chorus to install unknown apps on the next screen to complete the upgrade."
}
