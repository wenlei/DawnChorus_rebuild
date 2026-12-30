package com.dawnchorus.alarm

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import com.dawnchorus.MainActivity
import com.dawnchorus.R
import com.dawnchorus.model.AlarmItem
import com.dawnchorus.model.Bird
import com.dawnchorus.settings.AppSettings
import com.dawnchorus.settings.AppStrings
import java.util.Calendar
import java.util.concurrent.CopyOnWriteArraySet
import kotlin.math.sqrt

class AlarmPlaybackService : Service(), SensorEventListener {

    companion object {
        private const val ALARM_CHANNEL_ID = "dawn_chorus_ringing_v2"
        private const val NOTIF_ID = 4201
        private const val AUTO_STOP_TIMEOUT_MS = 5 * 60 * 1000L

        @Volatile
        var activeAlarmId: Int? = null
            private set

        @Volatile
        var isSnoozedState: Boolean = false
            private set

        private val audibleBirdUuids = CopyOnWriteArraySet<String>()
        private val stateListeners = CopyOnWriteArraySet<() -> Unit>()

        fun isBirdAudible(uuid: String): Boolean = audibleBirdUuids.contains(uuid)

        fun addStateListener(listener: () -> Unit) {
            stateListeners.add(listener)
        }

        fun removeStateListener(listener: () -> Unit) {
            stateListeners.remove(listener)
        }

        private fun notifyStateListeners() {
            stateListeners.forEach { it.invoke() }
        }

        fun requestSnooze(context: Context, alarmId: Int) {
            val intent = Intent(context, AlarmPlaybackService::class.java).apply {
                action = AlarmScheduler.ACTION_ALARM_SNOOZE
                putExtra(AlarmScheduler.EXTRA_ALARM_ID, alarmId)
            }
            context.startService(intent)
        }

        fun requestStop(context: Context, alarmId: Int) {
            val intent = Intent(context, AlarmPlaybackService::class.java).apply {
                action = AlarmScheduler.ACTION_ALARM_STOP
                putExtra(AlarmScheduler.EXTRA_ALARM_ID, alarmId)
            }
            context.startService(intent)
        }
    }

    private val handler = Handler(Looper.getMainLooper())
    private val players = mutableListOf<MediaPlayer>()
    private val scheduledRunnables = mutableListOf<Runnable>()

    private var wakeLock: PowerManager.WakeLock? = null
    private var audioFocusRequest: AudioFocusRequest? = null
    private var originalAlarmStreamVolume: Int? = null
    private var currentGain: Float = 0.16f
    private var lastShakeTimestamp: Long = 0L
    private var wasPreviouslySnoozed: Boolean = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.action
        val alarmId = intent?.getIntExtra(AlarmScheduler.EXTRA_ALARM_ID, -1) ?: -1

        when (action) {
            AlarmScheduler.ACTION_ALARM_TRIGGER -> {
                val alarm = AlarmRepository.getAlarmById(this, alarmId)
                if (alarm == null) {
                    stopSelf()
                    return START_NOT_STICKY
                }
                startRinging(alarm)
            }
            AlarmScheduler.ACTION_ALARM_SNOOZE -> {
                val targetId = if (alarmId != -1) alarmId else (activeAlarmId ?: -1)
                if (targetId != -1) {
                    performSnooze(targetId)
                }
            }
            AlarmScheduler.ACTION_ALARM_STOP -> {
                val targetId = if (alarmId != -1) alarmId else (activeAlarmId ?: -1)
                if (targetId != -1) {
                    performStop(targetId)
                } else {
                    teardownAndStopService()
                }
            }
        }
        return START_NOT_STICKY
    }

    private fun startRinging(alarm: AlarmItem) {
        stopActivePlaybackOnly()

        wasPreviouslySnoozed = alarm.snoozed
        activeAlarmId = alarm.id
        isSnoozedState = false

        val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
        if (wakeLock?.isHeld != true) {
            wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "dawnchorus:ringing_wakelock").apply {
                setReferenceCounted(false)
                acquire(AUTO_STOP_TIMEOUT_MS + 30_000L)
            }
        }

        val nextRepeatTime = if (alarm.repeats) {
            AlarmScheduler.computeNextTriggerMillis(alarm, System.currentTimeMillis() + 60_000L)?.also {
                AlarmScheduler.scheduleExactAt(this, alarm.id, it)
            }
        } else {
            null
        }
        val ringingAlarm = alarm.copy(
            sounding = true,
            snoozed = false,
            snoozeHour = null,
            snoozeMinute = null,
            snoozeTimeMillis = null,
            notificationTimeMillis = nextRepeatTime
        )
        updateAlarmInRepo(ringingAlarm)

        val notification = buildRingingNotification(ringingAlarm)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIF_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
            )
        } else {
            startForeground(NOTIF_ID, notification)
        }

        val activityIntent = Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            putExtra(AlarmScheduler.EXTRA_ALARM_ID, ringingAlarm.id)
        }
        runCatching { startActivity(activityIntent) }

        prepareAudioAndVolumeRamp()
        if (AppSettings.isShakeToSnooze(this)) {
            registerShakeSensor()
        }
        startChorus(ringingAlarm.chorusBirds, staggerMs = if (wasPreviouslySnoozed) 2_500L else 10_000L)

        scheduleDelayed(AUTO_STOP_TIMEOUT_MS) {
            val id = activeAlarmId
            if (id != null && !isSnoozedState) {
                RebootReceiver.postMissedAlarmNotification(this, listOf(id))
                performStop(id)
            }
        }

        notifyStateListeners()
    }

    private fun prepareAudioAndVolumeRamp() {
        val am = getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                .setAudioAttributes(attrs)
                .build()
            audioFocusRequest = req
            am.requestAudioFocus(req)
        } else {
            @Suppress("DEPRECATION")
            am.requestAudioFocus(null, AudioManager.STREAM_ALARM, AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
        }

        val curVol = am.getStreamVolume(AudioManager.STREAM_ALARM)
        val maxVol = am.getStreamMaxVolume(AudioManager.STREAM_ALARM)
        if (originalAlarmStreamVolume == null) {
            originalAlarmStreamVolume = curVol
        }
        val targetStreamVol = (maxVol * 0.8f).toInt().coerceAtLeast(2)
        if (curVol < targetStreamVol) {
            runCatching { am.setStreamVolume(AudioManager.STREAM_ALARM, targetStreamVol, 0) }
        }

        // Configurable gentle volume ramp (30 / 45 / 60 seconds)
        val rampTotalSec = AppSettings.getRampSeconds(this).coerceAtLeast(15)
        val steps = (rampTotalSec / 3).coerceAtLeast(3)
        val gainStep = (1.0f - 0.16f) / steps.toFloat()

        currentGain = 0.16f
        val rampTask = object : Runnable {
            override fun run() {
                if (activeAlarmId == null || isSnoozedState) return
                currentGain = (currentGain + gainStep).coerceAtMost(1.0f)
                players.forEach { mp ->
                    runCatching { mp.setVolume(currentGain, currentGain) }
                }
                if (currentGain < 1.0f) {
                    handler.postDelayed(this, 3_000L)
                }
            }
        }
        scheduledRunnables.add(rampTask)
        handler.postDelayed(rampTask, 3_000L)
    }

    private fun startChorus(birds: List<Bird>, staggerMs: Long) {
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        birds.forEachIndexed { index, bird ->
            scheduleDelayed(index * staggerMs) {
                if (activeAlarmId != null && !isSnoozedState) {
                    startSingleBirdLoop(bird, attrs)
                }
            }
        }
    }

    private fun startSingleBirdLoop(bird: Bird, attrs: AudioAttributes) {
        val resId = resources.getIdentifier(bird.soundResName, "raw", packageName)
        if (resId == 0) return
        val afd = resources.openRawResourceFd(resId) ?: return

        try {
            val mp = MediaPlayer()
            mp.setAudioAttributes(attrs)
            mp.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
            afd.close()
            mp.isLooping = false
            mp.setVolume(currentGain, currentGain)
            mp.setOnPreparedListener { player ->
                if (activeAlarmId == null || isSnoozedState) {
                    runCatching { player.release() }
                    return@setOnPreparedListener
                }
                player.start()
                driveBirdHaloSections(bird)
            }
            mp.setOnCompletionListener { player ->
                if (activeAlarmId != null && !isSnoozedState) {
                    runCatching {
                        player.seekTo(0)
                        player.start()
                        driveBirdHaloSections(bird)
                    }
                }
            }
            players.add(mp)
            mp.prepareAsync()
        } catch (_: Exception) {
            runCatching { afd.close() }
        }
    }

    private fun driveBirdHaloSections(bird: Bird) {
        var elapsed = 0L
        bird.soundSections.forEach { section ->
            scheduleDelayed(elapsed) {
                if (activeAlarmId != null && !isSnoozedState) {
                    if (section.isSong) audibleBirdUuids.add(bird.uuid)
                    else audibleBirdUuids.remove(bird.uuid)
                    notifyStateListeners()
                }
            }
            elapsed += section.lengthMs
        }
        scheduleDelayed(elapsed) {
            audibleBirdUuids.remove(bird.uuid)
            notifyStateListeners()
        }
    }

    private fun performSnooze(alarmId: Int) {
        val alarm = AlarmRepository.getAlarmById(this, alarmId) ?: run {
            teardownAndStopService()
            return
        }
        if (alarm.snoozed) return

        stopActivePlaybackOnly()
        unregisterShakeSensor()

        val snoozeMins = AppSettings.getSnoozeMinutes(this)
        val snoozeCal = Calendar.getInstance().apply {
            add(Calendar.MINUTE, snoozeMins)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        AlarmScheduler.scheduleExactAt(this, alarm.id, snoozeCal.timeInMillis)

        val snoozedAlarm = alarm.copy(
            sounding = false,
            snoozed = true,
            snoozeHour = snoozeCal.get(Calendar.HOUR_OF_DAY),
            snoozeMinute = snoozeCal.get(Calendar.MINUTE),
            snoozeTimeMillis = snoozeCal.timeInMillis
        )
        updateAlarmInRepo(snoozedAlarm)

        isSnoozedState = true
        notifyStateListeners()
        teardownAndStopService(keepActiveAlarmIdForUi = false)
    }

    private fun performStop(alarmId: Int) {
        val alarm = AlarmRepository.getAlarmById(this, alarmId)
        AlarmScheduler.cancel(this, alarmId)

        if (alarm != null) {
            val nextTime = if (alarm.repeats) {
                AlarmScheduler.computeNextTriggerMillis(alarm)
            } else {
                null
            }
            if (nextTime != null) {
                AlarmScheduler.scheduleExactAt(this, alarm.id, nextTime)
            }
            val stoppedAlarm = alarm.copy(
                on = alarm.repeats && nextTime != null,
                sounding = false,
                snoozed = false,
                snoozeHour = null,
                snoozeMinute = null,
                snoozeTimeMillis = null,
                notificationTimeMillis = nextTime
            )
            updateAlarmInRepo(stoppedAlarm)
        }

        isSnoozedState = false
        teardownAndStopService()
    }

    private fun updateAlarmInRepo(updated: AlarmItem) {
        val list = AlarmRepository.getAlarms(this).toMutableList()
        val idx = list.indexOfFirst { it.id == updated.id }
        if (idx >= 0) {
            list[idx] = updated
            AlarmRepository.saveAlarms(this, list)
        }
    }

    private fun buildRingingNotification(alarm: AlarmItem): Notification {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                ALARM_CHANNEL_ID,
                "Dawn Chorus Alarm",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Active bird chorus wake-up alarm"
                setSound(null, null)
                enableVibration(false)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }
            nm.createNotificationChannel(channel)
        }

        val fullScreenIntent = Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            putExtra(AlarmScheduler.EXTRA_ALARM_ID, alarm.id)
        }
        val fullScreenPending = PendingIntent.getActivity(
            this,
            alarm.id + 20_000,
            fullScreenIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val snoozeIntent = Intent(this, AlarmReceiver::class.java).apply {
            action = AlarmScheduler.ACTION_ALARM_SNOOZE
            putExtra(AlarmScheduler.EXTRA_ALARM_ID, alarm.id)
        }
        val snoozePending = PendingIntent.getBroadcast(
            this,
            alarm.id + 30_000,
            snoozeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = Intent(this, AlarmReceiver::class.java).apply {
            action = AlarmScheduler.ACTION_ALARM_STOP
            putExtra(AlarmScheduler.EXTRA_ALARM_ID, alarm.id)
        }
        val stopPending = PendingIntent.getBroadcast(
            this,
            alarm.id + 40_000,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val formattedTime = AlarmItem.formatPlainTime(this, alarm.hour, alarm.minute)
        val subtitle = if (alarm.label.isNotBlank()) {
            "$formattedTime · ${alarm.label}"
        } else {
            "$formattedTime · ${AppStrings.notifTapChorus(this)}"
        }

        return NotificationCompat.Builder(this, ALARM_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_alarm)
            .setContentTitle("Dawn Chorus")
            .setContentText(subtitle)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setAutoCancel(false)
            .setContentIntent(fullScreenPending)
            .setFullScreenIntent(fullScreenPending, true)
            .addAction(0, AppStrings.notifSnooze(this), snoozePending)
            .addAction(0, AppStrings.notifStop(this), stopPending)
            .build()
    }

    private fun registerShakeSensor() {
        val sm = getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val accel = sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) ?: return
        sm.registerListener(this, accel, SensorManager.SENSOR_DELAY_UI)
    }

    private fun unregisterShakeSensor() {
        val sm = getSystemService(Context.SENSOR_SERVICE) as SensorManager
        runCatching { sm.unregisterListener(this) }
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event?.sensor?.type != Sensor.TYPE_ACCELEROMETER) return
        if (!AppSettings.isShakeToSnooze(this)) return
        val gx = event.values[0] / SensorManager.GRAVITY_EARTH
        val gy = event.values[1] / SensorManager.GRAVITY_EARTH
        val gz = event.values[2] / SensorManager.GRAVITY_EARTH
        val gForce = sqrt(gx * gx + gy * gy + gz * gz)
        if (gForce > 2.35f) {
            val now = System.currentTimeMillis()
            if (now - lastShakeTimestamp > 1_200L) {
                lastShakeTimestamp = now
                val id = activeAlarmId
                if (id != null && !isSnoozedState) {
                    performSnooze(id)
                }
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    private fun scheduleDelayed(delayMs: Long, block: () -> Unit) {
        val r = Runnable { block() }
        scheduledRunnables.add(r)
        handler.postDelayed(r, delayMs)
    }

    private fun stopActivePlaybackOnly() {
        scheduledRunnables.forEach { handler.removeCallbacks(it) }
        scheduledRunnables.clear()
        audibleBirdUuids.clear()
        players.forEach { mp ->
            runCatching { if (mp.isPlaying) mp.stop() }
            runCatching { mp.release() }
        }
        players.clear()

        val am = getSystemService(Context.AUDIO_SERVICE) as AudioManager
        originalAlarmStreamVolume?.let { orig ->
            runCatching { am.setStreamVolume(AudioManager.STREAM_ALARM, orig, 0) }
            originalAlarmStreamVolume = null
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            audioFocusRequest?.let { am.abandonAudioFocusRequest(it) }
        }
        audioFocusRequest = null
    }

    private fun teardownAndStopService(keepActiveAlarmIdForUi: Boolean = false) {
        stopActivePlaybackOnly()
        unregisterShakeSensor()
        if (!keepActiveAlarmIdForUi) {
            activeAlarmId = null
        }
        notifyStateListeners()
        if (wakeLock?.isHeld == true) {
            runCatching { wakeLock?.release() }
        }
        wakeLock = null
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            stopForeground(STOP_FOREGROUND_REMOVE)
        } else {
            @Suppress("DEPRECATION")
            stopForeground(true)
        }
        stopSelf()
    }

    override fun onDestroy() {
        stopActivePlaybackOnly()
        unregisterShakeSensor()
        activeAlarmId = null
        notifyStateListeners()
        if (wakeLock?.isHeld == true) {
            runCatching { wakeLock?.release() }
        }
        super.onDestroy()
    }
}
