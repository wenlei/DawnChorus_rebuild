# 闻啼鸟 · Dawn Chorus (Modern Android Rebuild)

![Dawn Chorus Overview](./appOverview.png)

A pure native Kotlin Android (`minSdk 24`, `targetSdk 35`, `compileSdk 36`) rebuild of **[CMP-Studio/DawnChorus](https://github.com/CMP-Studio/DawnChorus)** — the beloved bird-song alarm clock originally created by **Carnegie Museum of Natural History**, **BirdSafe Pittsburgh**, and the **Innovation Studio at Carnegie Museums of Pittsburgh**.

> **Download Latest Signed APK**: [**GitHub Releases → Latest**](https://github.com/wenlei/DawnChorus_rebuild/releases/latest)

---

## Why This Rebuild Exists

The upstream 2017–2018 React Native `0.39.2` release (`targetSdkVersion 22`, 32-bit `armeabi-v7a` only) can no longer be installed or trigger background alarms on modern Android 12–16 devices. In addition, when the original repository was open-sourced, its 20 bird call audio files and 23 species/museum photographs were replaced with placeholders due to third-party licensing.

This rebuild restores the full **Dawn Chorus** experience for modern smartphones:

- **Native 64-bit & Android 12–16+ Compatibility**: Pure Kotlin/AndroidX implementation with zero 32-bit legacy `.so` dependencies (compatible with ARMv9 64-bit-only SoCs and Android 15/16 16KB memory page size).
- **Reliable Lockscreen & Doze Alarm Engine**:
  - Schedules exact wake-up alarms via `AlarmManager.setAlarmClock` (`USE_EXACT_ALARM` + `SCHEDULE_EXACT_ALARM`).
  - Plays the staggered 1–5 bird dawn chorus inside a dedicated `mediaPlayback` **Foreground Service** on `AudioAttributes.USAGE_ALARM` (rings gently and ramps up even when Silent / Media Mute is on).
  - Full-screen lockscreen display (`USE_FULL_SCREEN_INTENT`, `showWhenLocked`, `turnScreenOn`), accelerometer **Shake-to-Snooze**, notification **Snooze / Stop** actions, and `BOOT_COMPLETED` / timezone alarm restoration.
- **Studio-Denoised Open-Licensed Bird Calls & Photographs (26 Species in Modular Bird Packs)**:
  - Curates high-SNR Creative Commons (`CC0` / `CC-BY` / `CC-BY-SA`) recordings and photographs for **26 bird species** across modular regional packs — the original 20 northeastern North American species (`NorthAmericanBirdPack`) plus 6 beloved East Asian / Chinese species (`EastAsianBirdPack`: **强脚树莺** Manchurian Bush Warbler, **领鸺鹠** Collared Owlet, **白头鹎** Light-vented Bulbul, **乌鸫** Chinese Blackbird, **栗头织叶莺** Mountain Tailorbird, and **红头长尾山雀** Black-throated Bushtit) — from iNaturalist and Wikimedia Commons.
  - Processed through species-tailored 4th-order zero-phase bandpass filtering, two-stage STFT spectral noise subtraction (`noisereduce`), and smooth syllable-envelope gating so bird notes emerge cleanly from pure silence without ambient wind or microphone hiss. See [MEDIA_ATTRIBUTION.md](./MEDIA_ATTRIBUTION.md).
- **Bilingual Settings & In-App Auto-Update**:
  - Live **English / 简体中文** language switching (including Chinese ornithological names, habitat descriptions, and museum/habitat introductions for all 26 birds), **12h / 24h** clock format, configurable snooze & volume-ramp durations, system permission health check, and built-in **GitHub Releases Auto-Update**.

---

## Credits & Attribution

- **Original Concept, Design & Code**: [Carnegie Museums of Pittsburgh Innovation Studio (`CMP-Studio/DawnChorus`)](https://github.com/CMP-Studio/DawnChorus)
- **Bird Watercolor Illustrations**: [Sam Ticknor](https://www.samt.xyz/)
- **Flora & Branch Scroll Illustrations**: Original watercolor scroll by [Ashley Cecil](https://www.ashleycecil.com/), Artist-in-Residence at Carnegie Museum of Natural History; *Song Court Wintersweet (`宋院腊梅`)* scroll & interactive Song-style wintersweet (`磬口檀心腊梅`) blossoms newly painted for this rebuild
- **Open-Licensed Bird Audio & Photos**: [MEDIA_ATTRIBUTION.md](./MEDIA_ATTRIBUTION.md)

---

## Building from Source

```bash
export JAVA_HOME=$(/usr/libexec/java_home -v 21)
./gradlew assembleRelease
```

Output APK: `app/build/outputs/apk/release/app-release.apk`.
