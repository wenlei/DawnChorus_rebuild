# Privacy Policy / 隐私政策 — 闻啼鸟 (Bird Chorus Alarm)

**Last Updated / 最后更新日期**: December 31, 2026

---

## English

**Bird Chorus Alarm** (also distributed in Simplified Chinese as **闻啼鸟 / Wentiniao**, package ID: `io.github.wenlei.wentiniao`, open-source rebuild based on the MIT-licensed Dawn Chorus project) is a completely offline, ad-free, open-source bird-song alarm clock application.

1. **Zero Data Collection & Zero Network Transmission**
   - The Google Play edition of **Bird Chorus Alarm** requests **no `INTERNET` permission** and contains **no analytics SDKs, no advertising SDKs, no crash-reporting trackers, and no user accounts**.
   - We do **not** collect, store, transmit, or share any personal information, device identifiers, location data, usage logs, or diagnostics.
2. **Local Device Storage Only**
   - Your alarm schedules, selected bird chorus preferences, language settings, and scroll theme choices are stored exclusively locally on your device using Android `SharedPreferences`. Uninstalling the app permanently deletes this local data.
3. **Device Permissions Used Strictly for Alarm Clock Functionality**
   - `USE_EXACT_ALARM` / `SCHEDULE_EXACT_ALARM` & `RECEIVE_BOOT_COMPLETED`: Used solely to trigger and restore your scheduled morning wake-up alarms accurately on time.
   - `FOREGROUND_SERVICE_MEDIA_PLAYBACK` & `WAKE_LOCK`: Used solely to play your chosen bird-song alarm chorus reliably while the screen is asleep or locked.
   - `POST_NOTIFICATIONS` & `USE_FULL_SCREEN_INTENT`: Used solely to display the wake-up alarm notification and lockscreen Snooze / Stop controls when an alarm rings.
   - Accelerometer sensor (local, ephemeral): Read locally only while an alarm is actively ringing if "Shake to Snooze" is enabled; sensor readings never leave the device.
4. **Open-Source Transparency & Contact**
   - Full source code and media attributions are publicly inspectable at: https://github.com/wenlei/DawnChorus_rebuild
   - For questions regarding this Privacy Policy, please open an issue at https://github.com/wenlei/DawnChorus_rebuild/issues.

---

## 简体中文

**《闻啼鸟》（Bird Chorus Alarm，包名：`io.github.wenlei.wentiniao`）** 是一款纯本地运行、无广告、无内购的开源自然鸟鸣闹钟应用。

1. **不收集、不上传任何个人数据**
   - Google Play 版本的《闻啼鸟》**不申请网络权限（无 `INTERNET` 权限）**，不包含任何第三方统计、广告、追踪或崩溃上报 SDK，亦无账号体系。
   - 本应用**不会**收集、存储、上传或向任何第三方共享您的个人信息、设备标识符、位置信息或使用记录。
2. **纯本地存储**
   - 您设定的闹钟时间、鸟鸣合唱组合、语言及“宋院腊梅 / 原版水彩”画卷主题偏好仅保存在您手机本地的 `SharedPreferences` 中；卸载应用即可彻底清除。
3. **权限用途说明（仅用于闹钟唤醒核心功能）**
   - 精确闹钟（`USE_EXACT_ALARM`）与开机广播（`RECEIVE_BOOT_COMPLETED`）：仅用于准时触发并在手机重启后恢复您设定的闹钟。
   - 前台媒体播放服务（`FOREGROUND_SERVICE_MEDIA_PLAYBACK`）与唤醒锁（`WAKE_LOCK`）：仅用于在息屏状态下稳定播放晨鸣鸟叫。
   - 通知（`POST_NOTIFICATIONS`）与锁屏全屏意图（`USE_FULL_SCREEN_INTENT`）：仅用于在闹钟到点时展示锁屏唤醒界面及“贪睡 / 停止”按钮。
   - 加速度传感器：仅在开启“摇晃手机贪睡”且闹钟正在响铃时于本地实时判断摇晃动作，不记录、不外传任何传感器数据。
4. **开源透明与联系方式**
   - 完整源代码与开放媒体授权清单公开于：https://github.com/wenlei/DawnChorus_rebuild
   - 如有任何隐私相关疑问，可通过 GitHub Issues 联系开发者：https://github.com/wenlei/DawnChorus_rebuild/issues
