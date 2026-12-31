package com.dawnchorus

import android.Manifest
import android.app.AlertDialog
import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.viewpager.widget.PagerAdapter
import androidx.viewpager.widget.ViewPager
import com.dawnchorus.alarm.AlarmPlaybackService
import com.dawnchorus.alarm.AlarmRepository
import com.dawnchorus.alarm.AlarmScheduler
import com.dawnchorus.model.AlarmItem
import com.dawnchorus.settings.AppSettings
import com.dawnchorus.settings.AppStrings
import com.dawnchorus.ui.AboutBirdsView
import com.dawnchorus.ui.AlarmListView
import com.dawnchorus.ui.AlarmRingingView
import com.dawnchorus.ui.EditAlarmModalView
import com.dawnchorus.ui.InfoCardsModalView
import com.dawnchorus.ui.PreviewSoundManager
import com.dawnchorus.ui.SettingsModalView
import com.dawnchorus.ui.UiStyle
import com.dawnchorus.update.UpdateManager
import kotlin.math.sqrt

class MainActivity : AppCompatActivity(), SensorEventListener {

    companion object {
        @Volatile
        var isActivityResumed: Boolean = false
    }

    private lateinit var previewSoundManager: PreviewSoundManager

    private lateinit var rootFrame: FrameLayout
    private lateinit var tabBarWrapper: FrameLayout
    private lateinit var tabAlarmsTv: TextView
    private lateinit var tabBirdsTv: TextView
    private lateinit var tabIndicator: View
    private lateinit var tabBottomHairline: View
    private lateinit var mainPager: ViewPager

    private lateinit var alarmListView: AlarmListView
    private lateinit var aboutBirdsView: AboutBirdsView
    private lateinit var newAlarmFab: FrameLayout

    private lateinit var editAlarmModal: EditAlarmModalView
    private lateinit var infoCardsModal: InfoCardsModalView
    private lateinit var settingsModal: SettingsModalView
    private lateinit var alarmRingingView: AlarmRingingView

    private var lastPreviewShakeMs = 0L
    private var hasPromptedPopupPermThisSession = false
    private val watchdogHandler = Handler(Looper.getMainLooper())
    private val alarmWatchdogRunnable = object : Runnable {
        override fun run() {
            checkDueAlarmsInProcess()
            watchdogHandler.postDelayed(this, 1_000L)
        }
    }

    private val repoListener: () -> Unit = {
        runOnUiThread { syncUiFromRepository() }
    }

    private val playbackStateListener: () -> Unit = {
        runOnUiThread {
            alarmRingingView.syncBirdStates()
            syncUiFromRepository()
        }
    }

    private val settingsListener: () -> Unit = {
        runOnUiThread { refreshAllLocalizedUi() }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        configureLockscreenWakeFlags()
        WindowCompat.setDecorFitsSystemWindows(window, false)

        previewSoundManager = PreviewSoundManager(this).apply {
            var prevSinging = false
            onStateChanged = {
                runOnUiThread {
                    val nowSinging = hasAnySingingBird()
                    val newlyStarted = nowSinging && !prevSinging
                    prevSinging = nowSinging
                    if (editAlarmModal.visibility == View.VISIBLE) {
                        editAlarmModal.refreshAudioIndicators()
                    }
                    if (infoCardsModal.visibility == View.VISIBLE) {
                        infoCardsModal.refreshPlayButtons()
                        aboutBirdsView.onBirdSongPreviewStateChanged(nowSinging, newlyStarted)
                    } else {
                        aboutBirdsView.onBirdSongPreviewStateChanged(false, false)
                    }
                }
            }
        }

        val rootFrame = buildRootUi()
        setContentView(rootFrame)

        ViewCompat.setOnApplyWindowInsetsListener(rootFrame) { _, insets ->
            val sysBars = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout())
            applySystemInsets(sysBars.top, sysBars.bottom)
            insets
        }

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                when {
                    alarmRingingView.visibility == View.VISIBLE -> {
                        val active = findActiveOrSnoozedAlarm()
                        if (active != null) {
                            AlarmPlaybackService.requestStop(this@MainActivity, active.id)
                        } else {
                            alarmRingingView.hideAlarm()
                            updateNewAlarmFabVisibility()
                        }
                    }
                    settingsModal.visibility == View.VISIBLE -> {
                        settingsModal.visibility = View.GONE
                        updateNewAlarmFabVisibility()
                    }
                    infoCardsModal.visibility == View.VISIBLE -> {
                        previewSoundManager.stopAll()
                        infoCardsModal.visibility = View.GONE
                        updateNewAlarmFabVisibility()
                    }
                    editAlarmModal.visibility == View.VISIBLE -> {
                        previewSoundManager.stopAll()
                        editAlarmModal.visibility = View.GONE
                        updateNewAlarmFabVisibility()
                    }
                    mainPager.currentItem == 1 -> {
                        mainPager.setCurrentItem(0, true)
                    }
                    else -> {
                        isEnabled = false
                        onBackPressedDispatcher.onBackPressed()
                        isEnabled = true
                    }
                }
            }
        })

        cleanUpStaleMissedAlarmsOnLaunch()
        handleIncomingAlarmIntent(intent)
        syncUiFromRepository()
        watchdogHandler.postDelayed(alarmWatchdogRunnable, 1_000L)
        UpdateManager.maybeAutoCheckOnLaunch(this) {
            if (settingsModal.visibility == View.VISIBLE) {
                settingsModal.rebuildContent()
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        configureLockscreenWakeFlags()
        handleIncomingAlarmIntent(intent)
        syncUiFromRepository()
    }

    override fun onStart() {
        super.onStart()
        AlarmRepository.addListener(repoListener)
        AlarmPlaybackService.addStateListener(playbackStateListener)
        AppSettings.addListener(settingsListener)
        syncUiFromRepository()
    }

    override fun onResume() {
        super.onResume()
        isActivityResumed = true
        val sm = getSystemService(Context.SENSOR_SERVICE) as SensorManager
        sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)?.let {
            sm.registerListener(this, it, SensorManager.SENSOR_DELAY_UI)
        }
        if (settingsModal.visibility == View.VISIBLE) {
            settingsModal.rebuildContent()
        }
        UpdateManager.resumePendingInstallIfPermitted(this)
        syncUiFromRepository()
    }

    override fun onPause() {
        isActivityResumed = false
        val sm = getSystemService(Context.SENSOR_SERVICE) as SensorManager
        runCatching { sm.unregisterListener(this) }
        previewSoundManager.stopAll()
        super.onPause()
    }

    override fun onStop() {
        AlarmRepository.removeListener(repoListener)
        AlarmPlaybackService.removeStateListener(playbackStateListener)
        AppSettings.removeListener(settingsListener)
        super.onStop()
    }

    override fun onDestroy() {
        watchdogHandler.removeCallbacks(alarmWatchdogRunnable)
        previewSoundManager.stopAll()
        super.onDestroy()
    }

    private fun configureLockscreenWakeFlags() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        }
        @Suppress("DEPRECATION")
        window.addFlags(
            WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
                WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
        )
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED
            ) {
                ActivityCompat.requestPermissions(
                    this,
                    arrayOf(Manifest.permission.POST_NOTIFICATIONS),
                    1001
                )
            }
        }
    }

    private fun buildRootUi(): FrameLayout {
        val root = FrameLayout(this).apply {
            setBackgroundColor(UiStyle.headerPaperColor(this@MainActivity))
        }
        rootFrame = root

        val mainColumn = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }

        // 1. Top TabBar ("Alarms" | "Birds" + Settings Gear button on top-right)
        tabBarWrapper = FrameLayout(this).apply {
            setBackgroundColor(UiStyle.headerPaperColor(this@MainActivity))
        }
        val tabsRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        tabAlarmsTv = TextView(this).apply {
            text = AppStrings.tabAlarms(this@MainActivity)
            typeface = UiStyle.serifRegular(this@MainActivity)
            setTextColor(UiStyle.OFFBLACK)
            textSize = 20.5f
            gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f)
            setOnClickListener { mainPager.setCurrentItem(0, true) }
        }
        tabBirdsTv = TextView(this).apply {
            text = AppStrings.tabBirds(this@MainActivity)
            typeface = UiStyle.serifRegular(this@MainActivity)
            setTextColor(UiStyle.OFFBLACK)
            alpha = 0.45f
            textSize = 20.5f
            gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f)
            setOnClickListener { mainPager.setCurrentItem(1, true) }
        }
        tabsRow.addView(tabAlarmsTv)
        tabsRow.addView(tabBirdsTv)
        tabBarWrapper.addView(tabsRow, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))

        // Standard Material Design Outlined Settings icon at top-right of TabBar
        val settingsBtn = FrameLayout(this).apply {
            contentDescription = AppStrings.settingsTitle(this@MainActivity)
            setOnClickListener {
                previewSoundManager.stopAll()
                settingsModal.open()
                updateNewAlarmFabVisibility()
            }
            val gearIv = ImageView(this@MainActivity).apply {
                scaleType = ImageView.ScaleType.FIT_CENTER
                setImageResource(R.drawable.ic_settings)
                alpha = 0.88f
            }
            val iconPx = UiStyle.dp(this@MainActivity, 22f)
            addView(gearIv, FrameLayout.LayoutParams(iconPx, iconPx, Gravity.CENTER))
        }
        val settingsTapPx = UiStyle.dp(this, 48f)
        tabBarWrapper.addView(
            settingsBtn,
            FrameLayout.LayoutParams(settingsTapPx, FrameLayout.LayoutParams.MATCH_PARENT, Gravity.END or Gravity.CENTER_VERTICAL).apply {
                rightMargin = UiStyle.dp(this@MainActivity, 6f)
            }
        )

        val halfWidth = resources.displayMetrics.widthPixels / 2
        tabBottomHairline = View(this).apply {
            setBackgroundColor(UiStyle.hairlineColor(this@MainActivity))
        }
        tabBarWrapper.addView(
            tabBottomHairline,
            FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, UiStyle.dp(this, 1f), Gravity.BOTTOM)
        )
        tabIndicator = View(this).apply {
            setBackgroundColor(UiStyle.tabIndicatorColor(this@MainActivity))
        }
        tabBarWrapper.addView(
            tabIndicator,
            FrameLayout.LayoutParams(halfWidth, UiStyle.dp(this, 4f), Gravity.BOTTOM or Gravity.START)
        )
        syncWindowBarColors()
        mainColumn.addView(
            tabBarWrapper,
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, UiStyle.dp(this, 60f))
        )

        // 2. ViewPager between AlarmListView and AboutBirdsView
        alarmListView = AlarmListView(
            context = this,
            onNewAlarm = { openNewAlarmEditor() },
            onToggleAlarm = { alarm, turnOn ->
                if (turnOn) {
                    requestNotificationPermissionIfNeeded()
                    maybeGuideBackgroundPopupPermissions()
                }
                AlarmRepository.upsertAndSchedule(this, alarm.copy(on = turnOn))
            },
            onSelectAlarm = { alarm ->
                if (alarm.sounding || alarm.snoozed) {
                    alarmRingingView.showAlarm(alarm)
                    updateNewAlarmFabVisibility()
                } else {
                    editAlarmModal.openWith(alarm, isNew = false)
                    updateNewAlarmFabVisibility()
                }
            },
            onLongPressAlarm = { alarm -> showAlarmQuickActions(alarm) },
            onClearHighlight = { alarm ->
                val list = AlarmRepository.getAlarms(this).map {
                    if (it.id == alarm.id) it.copy(highlighted = false) else it
                }
                AlarmRepository.saveAlarms(this, list)
            }
        )

        aboutBirdsView = AboutBirdsView(
            context = this,
            onBirdSelected = { _, index ->
                infoCardsModal.openAt(index)
                updateNewAlarmFabVisibility()
            }
        )

        mainPager = ViewPager(this).apply {
            adapter = object : PagerAdapter() {
                override fun getCount(): Int = 2
                override fun isViewFromObject(view: View, obj: Any): Boolean = view === obj
                override fun instantiateItem(container: ViewGroup, position: Int): Any {
                    val v = if (position == 0) alarmListView else aboutBirdsView
                    if (v.parent != null) (v.parent as ViewGroup).removeView(v)
                    container.addView(v, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))
                    return v
                }
                override fun destroyItem(container: ViewGroup, position: Int, obj: Any) {
                    container.removeView(obj as View)
                }
            }
            addOnPageChangeListener(object : ViewPager.SimpleOnPageChangeListener() {
                override fun onPageScrolled(position: Int, positionOffset: Float, positionOffsetPixels: Int) {
                    val screenHalf = width / 2f
                    tabIndicator.translationX = (position + positionOffset) * screenHalf
                    if (position == 1 || positionOffset > 0.04f) {
                        aboutBirdsView.setPageActive(true)
                    } else if (position == 0 && positionOffset == 0f) {
                        aboutBirdsView.setPageActive(false)
                    }
                }

                override fun onPageSelected(position: Int) {
                    tabAlarmsTv.alpha = if (position == 0) 1.0f else 0.45f
                    tabBirdsTv.alpha = if (position == 1) 1.0f else 0.45f
                    updateNewAlarmFabVisibility()
                }
            })
        }
        mainColumn.addView(mainPager, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))
        root.addView(mainColumn, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))

        // 3. Floating "+" New Alarm FAB
        val fabSize = UiStyle.dp(this, 56f)
        newAlarmFab = FrameLayout(this).apply {
            background = UiStyle.circleBg(UiStyle.OFFBLACK, this@MainActivity)
            elevation = UiStyle.dpF(this@MainActivity, 4f)
            contentDescription = "New Alarm. Button."
            setOnClickListener { openNewAlarmEditor() }
            val plusIv = ImageView(this@MainActivity).apply {
                scaleType = ImageView.ScaleType.FIT_CENTER
                setImageResource(UiStyle.drawableId(this@MainActivity, "ui_new_alarm_button"))
            }
            addView(plusIv, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))
        }
        root.addView(
            newAlarmFab,
            FrameLayout.LayoutParams(fabSize, fabSize, Gravity.BOTTOM or Gravity.END).apply {
                rightMargin = UiStyle.dp(this@MainActivity, 28f)
                bottomMargin = UiStyle.dp(this@MainActivity, 28f)
            }
        )

        // 4. Full-screen modals: EditAlarm, InfoCards, Settings, and AlarmRinging
        editAlarmModal = EditAlarmModalView(
            context = this,
            soundManager = previewSoundManager,
            onCancel = {
                editAlarmModal.visibility = View.GONE
                updateNewAlarmFabVisibility()
            },
            onSave = { savedDraft ->
                editAlarmModal.visibility = View.GONE
                requestNotificationPermissionIfNeeded()
                AlarmRepository.upsertAndSchedule(this, savedDraft)
                updateNewAlarmFabVisibility()
                maybeGuideBackgroundPopupPermissions()
            },
            onDelete = { toDelete ->
                editAlarmModal.visibility = View.GONE
                AlarmRepository.deleteAlarm(this, toDelete.id)
                updateNewAlarmFabVisibility()
            }
        ).apply {
            elevation = UiStyle.dpF(this@MainActivity, 16f)
            visibility = View.GONE
        }
        root.addView(editAlarmModal, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))

        infoCardsModal = InfoCardsModalView(
            context = this,
            soundManager = previewSoundManager,
            onClose = {
                infoCardsModal.visibility = View.GONE
                updateNewAlarmFabVisibility()
            }
        ).apply {
            elevation = UiStyle.dpF(this@MainActivity, 16f)
            visibility = View.GONE
        }
        root.addView(infoCardsModal, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))

        settingsModal = SettingsModalView(
            context = this,
            onClose = {
                settingsModal.visibility = View.GONE
                updateNewAlarmFabVisibility()
            },
            onRequestNotificationPermission = { requestNotificationPermissionIfNeeded() },
            onTestFiveSecLockscreenAlarm = { scheduleRealFiveSecondLockscreenTest() },
            onPreviewChorusAlarm = {
                settingsModal.visibility = View.GONE
                val existing = AlarmRepository.getAlarms(this).firstOrNull()
                if (existing != null) {
                    triggerImmediatePreviewRing(existing)
                } else {
                    val tempAlarm = AlarmRepository.upsertAndSchedule(
                        this,
                        AlarmRepository.createNewDraftAlarm(this).copy(on = false)
                    )
                    triggerImmediatePreviewRing(tempAlarm)
                }
            },
            onCheckForUpdates = { triggerManualUpdateCheck() }
        ).apply {
            elevation = UiStyle.dpF(this@MainActivity, 18f)
            visibility = View.GONE
        }
        root.addView(settingsModal, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))

        alarmRingingView = AlarmRingingView(
            context = this,
            onSnooze = { alarm ->
                AlarmPlaybackService.requestSnooze(this, alarm.id)
            },
            onStop = { alarm ->
                AlarmPlaybackService.requestStop(this, alarm.id)
                alarmRingingView.hideAlarm()
                updateNewAlarmFabVisibility()
            }
        ).apply {
            elevation = UiStyle.dpF(this@MainActivity, 22f)
            visibility = View.GONE
        }
        root.addView(alarmRingingView, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))

        return root
    }

    private fun triggerManualUpdateCheck() {
        UpdateManager.checkForUpdates(this, userInitiated = true) {
            if (settingsModal.visibility == View.VISIBLE) {
                settingsModal.rebuildContent()
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun syncWindowBarColors() {
        val barColor = UiStyle.headerPaperColor(this)
        window.statusBarColor = android.graphics.Color.TRANSPARENT
        window.navigationBarColor = barColor
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = true
            isAppearanceLightNavigationBars = true
        }
    }

    private fun refreshAllLocalizedUi() {
        val headerColor = UiStyle.headerPaperColor(this)
        rootFrame.setBackgroundColor(headerColor)
        tabBarWrapper.setBackgroundColor(headerColor)
        tabBottomHairline.setBackgroundColor(UiStyle.hairlineColor(this))
        tabIndicator.setBackgroundColor(UiStyle.tabIndicatorColor(this))
        syncWindowBarColors()
        tabAlarmsTv.text = AppStrings.tabAlarms(this)
        tabBirdsTv.text = AppStrings.tabBirds(this)
        aboutBirdsView.refreshLocalization()
        editAlarmModal.refreshLocalization()
        infoCardsModal.refreshLocalization()
        alarmRingingView.refreshTheme()
        syncUiFromRepository()
    }

    private fun applySystemInsets(topInsetPx: Int, bottomInsetPx: Int) {
        tabBarWrapper.layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            UiStyle.dp(this, 56f) + topInsetPx
        )
        tabBarWrapper.setPadding(0, topInsetPx, 0, 0)

        (newAlarmFab.layoutParams as FrameLayout.LayoutParams).bottomMargin =
            UiStyle.dp(this, 28f) + bottomInsetPx

        alarmListView.setBottomInset(bottomInsetPx)
        aboutBirdsView.setBottomInset(bottomInsetPx)
        editAlarmModal.setInsets(topInsetPx, bottomInsetPx)
        infoCardsModal.setInsets(topInsetPx, bottomInsetPx)
        settingsModal.setInsets(topInsetPx, bottomInsetPx)
        alarmRingingView.setBottomInset(bottomInsetPx)
    }

    private fun openNewAlarmEditor() {
        val draft = AlarmRepository.createNewDraftAlarm(this)
        editAlarmModal.openWith(draft, isNew = true)
        updateNewAlarmFabVisibility()
    }

    private fun showAlarmQuickActions(alarm: AlarmItem) {
        val title = AlarmItem.formatPlainTime(this, alarm.hour, alarm.minute)
        AlertDialog.Builder(this)
            .setTitle(title)
            .setItems(
                arrayOf(
                    AppStrings.quickPreviewRing(this),
                    AppStrings.quickEditAlarm(this),
                    AppStrings.quickDeleteAlarm(this)
                )
            ) { _, which ->
                when (which) {
                    0 -> triggerImmediatePreviewRing(alarm)
                    1 -> {
                        editAlarmModal.openWith(alarm, isNew = false)
                        updateNewAlarmFabVisibility()
                    }
                    2 -> AlarmRepository.deleteAlarm(this, alarm.id)
                }
            }
            .show()
    }

    private fun triggerImmediatePreviewRing(alarm: AlarmItem) {
        requestNotificationPermissionIfNeeded()
        val serviceIntent = Intent(this, AlarmPlaybackService::class.java).apply {
            action = AlarmScheduler.ACTION_ALARM_TRIGGER
            putExtra(AlarmScheduler.EXTRA_ALARM_ID, alarm.id)
        }
        ContextCompat.startForegroundService(this, serviceIntent)
    }

    private fun cleanUpStaleMissedAlarmsOnLaunch() {
        val now = System.currentTimeMillis()
        val activeServiceId = AlarmPlaybackService.activeAlarmId
        var changed = false
        val updated = AlarmRepository.getAlarms(this).map { alarm ->
            if (alarm.id == activeServiceId) {
                alarm
            } else if (alarm.on && !alarm.snoozed && alarm.notificationTimeMillis != null && alarm.notificationTimeMillis < now - 60_000L) {
                changed = true
                if (alarm.repeats) {
                    val next = AlarmScheduler.computeNextTriggerMillis(alarm, now)
                    if (next != null) AlarmScheduler.scheduleExactAt(this, alarm.id, next)
                    alarm.copy(sounding = false, notificationTimeMillis = next, on = next != null)
                } else {
                    alarm.copy(on = false, sounding = false, notificationTimeMillis = null)
                }
            } else {
                alarm
            }
        }
        if (changed) {
            AlarmRepository.saveAlarms(this, updated)
        }
    }

    private fun scheduleRealFiveSecondLockscreenTest() {
        requestNotificationPermissionIfNeeded()
        val targetAlarm = AlarmRepository.getAlarms(this).firstOrNull()
            ?: AlarmRepository.upsertAndSchedule(
                this,
                AlarmRepository.createNewDraftAlarm(this).copy(on = false)
            )
        val triggerAt = AlarmScheduler.scheduleFiveSecondTestAlarm(this, targetAlarm.id)
        val updatedList = AlarmRepository.getAlarms(this).map {
            if (it.id == targetAlarm.id) it.copy(on = true, snoozeTimeMillis = triggerAt) else it
        }
        AlarmRepository.saveAlarms(this, updatedList)
        settingsModal.visibility = View.GONE
        updateNewAlarmFabVisibility()
        Toast.makeText(this, AppStrings.testFiveSecScheduledToast(this), Toast.LENGTH_LONG).show()
    }

    private fun maybeGuideBackgroundPopupPermissions() {
        if (hasPromptedPopupPermThisSession) return
        val overlayOk = AlarmScheduler.canDrawOverlays(this)
        val batteryOk = AlarmScheduler.isIgnoringBatteryOptimizations(this)
        if (overlayOk && batteryOk) return
        hasPromptedPopupPermThisSession = true

        AlertDialog.Builder(this)
            .setTitle(AppStrings.popupPermGuideTitle(this))
            .setMessage(AppStrings.popupPermGuideMessage(this))
            .setNegativeButton(AppStrings.updateLater(this), null)
            .setPositiveButton(AppStrings.popupPermEnableNow(this)) { _, _ ->
                if (!overlayOk) {
                    AlarmScheduler.openOverlayPermissionSettings(this)
                } else if (!batteryOk) {
                    AlarmScheduler.requestIgnoreBatteryOptimizations(this)
                }
            }
            .show()
    }

    private fun checkDueAlarmsInProcess() {
        val now = System.currentTimeMillis()
        val activeId = AlarmPlaybackService.activeAlarmId
        val alarms = AlarmRepository.getAlarms(this)
        for (alarm in alarms) {
            if (!alarm.on || alarm.sounding || alarm.id == activeId) continue
            val dueAt = alarm.snoozeTimeMillis ?: alarm.notificationTimeMillis ?: continue
            // If AlarmManager broadcast was delayed by >1.5s while process is alive, fire immediately!
            if (now >= dueAt + 1_500L && now - dueAt < 50_000L) {
                triggerImmediatePreviewRing(alarm)
                break
            }
        }
    }

    private fun handleIncomingAlarmIntent(intent: Intent?) {
        val alarmId = intent?.getIntExtra(AlarmScheduler.EXTRA_ALARM_ID, -1) ?: -1
        val fromTrigger = intent?.getBooleanExtra(AlarmScheduler.EXTRA_FROM_ALARM_TRIGGER, false) == true ||
            intent?.action == AlarmScheduler.ACTION_ALARM_TRIGGER
        if (alarmId != -1) {
            val alarm = AlarmRepository.getAlarmById(this, alarmId)
            if (alarm != null) {
                if (fromTrigger || alarm.sounding || alarm.snoozed || AlarmPlaybackService.activeAlarmId == alarmId) {
                    infoCardsModal.visibility = View.GONE
                    editAlarmModal.visibility = View.GONE
                    settingsModal.visibility = View.GONE
                    if (fromTrigger && !alarm.snoozed && AlarmPlaybackService.activeAlarmId != alarmId) {
                        val svc = Intent(this, AlarmPlaybackService::class.java).apply {
                            action = AlarmScheduler.ACTION_ALARM_TRIGGER
                            putExtra(AlarmScheduler.EXTRA_ALARM_ID, alarmId)
                        }
                        ContextCompat.startForegroundService(this, svc)
                    }
                    alarmRingingView.showAlarm(if (fromTrigger && !alarm.snoozed) alarm.copy(sounding = true) else alarm)
                    updateNewAlarmFabVisibility()
                } else {
                    mainPager.setCurrentItem(0, false)
                    val updated = AlarmRepository.getAlarms(this).map {
                        if (it.id == alarmId) it.copy(highlighted = true) else it
                    }
                    AlarmRepository.saveAlarms(this, updated)
                }
            }
        }
    }

    private fun findActiveOrSnoozedAlarm(): AlarmItem? {
        val alarms = AlarmRepository.getAlarms(this)
        val activeId = AlarmPlaybackService.activeAlarmId
        if (activeId != null) {
            alarms.firstOrNull { it.id == activeId }?.let { return it }
        }
        return alarms.firstOrNull { it.sounding || it.snoozed }
    }

    private fun syncUiFromRepository() {
        val alarms = AlarmRepository.getAlarms(this)
        alarmListView.bind(alarms)

        val activeOrSnoozed = findActiveOrSnoozedAlarm()
        if (activeOrSnoozed != null && (activeOrSnoozed.sounding || AlarmPlaybackService.activeAlarmId == activeOrSnoozed.id)) {
            settingsModal.visibility = View.GONE
            alarmRingingView.showAlarm(activeOrSnoozed)
        } else if (alarmRingingView.visibility == View.VISIBLE) {
            val currentShown = alarms.firstOrNull { it.snoozed }
            if (currentShown != null) {
                alarmRingingView.showAlarm(currentShown)
            } else {
                alarmRingingView.hideAlarm()
            }
        }
        updateNewAlarmFabVisibility(alarms)
    }

    private fun updateNewAlarmFabVisibility(alarms: List<AlarmItem> = AlarmRepository.getAlarms(this)) {
        val opaqueModalOpen = (::editAlarmModal.isInitialized && editAlarmModal.visibility == View.VISIBLE) ||
            (::settingsModal.isInitialized && settingsModal.visibility == View.VISIBLE) ||
            (::alarmRingingView.isInitialized && alarmRingingView.visibility == View.VISIBLE)
        val modalOpen = opaqueModalOpen ||
            (::infoCardsModal.isInitialized && infoCardsModal.visibility == View.VISIBLE)
        if (::aboutBirdsView.isInitialized && ::mainPager.isInitialized) {
            aboutBirdsView.setPageActive(mainPager.currentItem == 1 && !opaqueModalOpen)
        }
        val shouldShow = !modalOpen && mainPager.currentItem == 0 && alarms.isNotEmpty()
        newAlarmFab.visibility = if (shouldShow) View.VISIBLE else View.GONE
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event?.sensor?.type != Sensor.TYPE_ACCELEROMETER) return
        if (editAlarmModal.visibility != View.VISIBLE) return
        val gx = event.values[0] / SensorManager.GRAVITY_EARTH
        val gy = event.values[1] / SensorManager.GRAVITY_EARTH
        val gz = event.values[2] / SensorManager.GRAVITY_EARTH
        val gForce = sqrt(gx * gx + gy * gy + gz * gz)
        if (gForce > 2.35f) {
            val now = System.currentTimeMillis()
            if (now - lastPreviewShakeMs > 1_000L && previewSoundManager.isSamplingChorus) {
                lastPreviewShakeMs = now
                previewSoundManager.stopAll()
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
}
