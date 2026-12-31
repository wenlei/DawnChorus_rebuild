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
            return if (group == "EastAsia") "More about East Asian Birds" else "More about $group"
        }
        val groupZh = when (group) {
            "CMNH" -> "卡内基自然历史博物馆"
            "Powdermill" -> "保德米尔自然保护区"
            "EastAsia" -> "东亚林间与园林鸣禽"
            else -> "匹兹堡护鸟行动 (BirdSafe)"
        }
        return "进一步了解 $groupZh"
    }

    fun groupIntro(ctx: Context, group: String): String {
        return if (AppSettings.isChinese(ctx)) {
            when (group) {
                "CMNH" -> "卡内基自然历史博物馆（CMNH）的鸟类学家曾深入研究过这一物种。"
                "Powdermill" -> "这一物种经常在保德米尔自然保护区（Powdermill）接受环志监测。"
                "EastAsia" -> "这一物种是东亚山林与城市园林中极具代表性的本土鸟类，常在破晓晨鸣中奏响清亮序曲。"
                else -> "这一物种极易受到玻璃幕墙撞击威胁，匹兹堡护鸟行动（BirdSafe Pittsburgh）正致力于减少此类伤害。"
            }
        } else {
            when (group) {
                "CMNH" -> "Researchers at Carnegie Museum of Natural History have studied this bird."
                "Powdermill" -> "This species of bird is often banded at Powdermill Nature Reserve."
                "EastAsia" -> "This species is an iconic native voice of East Asian woodlands and gardens, celebrated for its distinctive morning calls."
                else -> "This species is heavily affected by window collisions, which BirdSafe Pittsburgh is working to prevent."
            }
        }
    }

    fun orgCardContent(ctx: Context, group: String): Triple<String, String, String> {
        val zh = AppSettings.isChinese(ctx)
        return when (group) {
            "CMNH" -> Triple(
                "cmnh",
                if (zh) "卡内基自然历史博物馆" else "CARNEGIE MUSEUM OF NATURAL HISTORY",
                if (zh) {
                    "位于宾夕法尼亚州匹兹堡的卡内基自然历史博物馆，开展过众多具有开创意义的鸟类学研究项目。首任鸟类馆长 W. E. Clyde Todd 出版了关于宾夕法尼亚州（1940）与拉布拉多半岛（1963）鸟类生态的经典著作；1950 年代至 1990 年代担任馆长的 Kenneth C. Parkes 则是国际公认的鸟类分类学、换羽序列及鸟类杂交研究权威。"
                } else {
                    "Scientists at Carnegie Museum of Natural History, located in Pittsburgh Pennsylvania, have been involved in many groundbreaking avian research projects. The museum’s first curator of birds, W. E. Clyde Todd, published seminal works on the birdlife of Pennsylvania (1940) and the Labrador Peninsula (1963), which he and museum artist and scientist George Miksch Sutton studied for decades. Kenneth C. Parkes, curator of birds from the 1950s through the 1990s, was an internationally recognized authority on avian taxonomy, molt terminology and sequence, and avian hybridization."
                }
            )
            "Powdermill" -> Triple(
                "powdermill",
                if (zh) "保德米尔鸟类研究中心" else "POWDERMILL AVIAN RESEARCH CENTER",
                if (zh) {
                    "保德米尔自然保护区（Powdermill Nature Reserve）位于宾夕法尼亚州雷克托，是卡内基自然历史博物馆旗下的野外研究基地，拥有全美历史最悠久的全年无休鸟类环志站。自 1996 年鸟类学家 Robert S. Mulvihill 启动路易斯安那水鸫森莺繁殖生态长期研究以来，科学家们围绕环境污染、入侵植物对羽毛色泽的影响、气候变化与迁徙节律开展持续观测，并利用北美唯一的鸟类飞行风洞测试防鸟撞图案玻璃。"
                } else {
                    "Powdermill Nature Reserve, Carnegie Museum of Natural History’s research facility in Rector Pennsylvania, is home to the museum’s avian research center. With the United States longest running year-round bird-banding station as its hub, Powdermill scientists research many different aspects of avian ecology. Decades of research on the breeding behaviour of the Louisiana Waterthrush, begun in 1996 by ornithologist Robert S. Mulvihill, have led to a clearer understanding of the impacts of pollution on songbird populations. Current research focuses on stopover ecology of songbirds, climate change impacts on migration timing, and bird-friendly patterned glass testing."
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
                if (zh) "匹兹堡护鸟行动 · BIRDSAFE" else "BIRDSAFE PITTSBURGH",
                if (zh) {
                    "匹兹堡护鸟行动（BirdSafe Pittsburgh）是一项联合志愿者与公民科学家的城市生态保护合作计划。玻璃建筑撞击是导致北美鸟类非自然死亡的首要原因之一，全美每年约有高达十亿只鸟因此丧生。志愿者们在匹兹堡城区巡查记录鸟撞事件，协助建筑采用防鸟撞友好设计，并将幸存鸟类送往野生动物康复中心救治放归。"
                } else {
                    "BirdSafe Pittsburgh is a local partnership that engages volunteer citizen scientists in researching the issue of birds colliding with windows. Window collisions are one of the leading causes of human-induced avian mortality, with estimates of up to 1 billion birds dying each year in the United States alone. Volunteers search around buildings throughout Pittsburgh to find and document birds that have collided with windows, helping buildings adopt bird-safe designs and rehabilitating surviving birds."
                }
            )
        }
    }

    fun orgPhotoCredit(ctx: Context, group: String): String {
        val zh = AppSettings.isChinese(ctx)
        val src = when (group) {
            "CMNH" -> "Andre Carrotflower (Wikimedia Commons, CC BY-SA 4.0)"
            "Powdermill" -> "ThunderRoad14 (Wikimedia Commons, CC BY-SA 4.0)"
            "EastAsia" -> "Wikimedia Commons (CC BY-SA 3.0)"
            else -> "RCraig09 (Wikimedia Commons, CC BY-SA 4.0)"
        }
        return if (zh) "配图摄影：$src" else "Photo: $src"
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
