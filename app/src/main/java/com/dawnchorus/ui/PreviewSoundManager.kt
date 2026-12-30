package com.dawnchorus.ui

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.os.Handler
import android.os.Looper
import com.dawnchorus.model.Bird
import java.util.concurrent.CopyOnWriteArraySet

/**
 * Manages interactive bird song previews in InfoCards and ChorusEditor (single bird + sample chorus).
 */
class PreviewSoundManager(private val context: Context) {

    private val handler = Handler(Looper.getMainLooper())
    private val activePlayers = HashMap<String, MediaPlayer>()
    private val audibleUuids = CopyOnWriteArraySet<String>()
    private val pendingRunnables = mutableListOf<Runnable>()

    var isSamplingChorus: Boolean = false
        private set

    var onStateChanged: (() -> Unit)? = null

    fun isBirdSinging(uuid: String): Boolean = activePlayers.containsKey(uuid)

    fun hasAnySingingBird(): Boolean = activePlayers.isNotEmpty()

    fun isBirdAudibleHalo(uuid: String): Boolean = audibleUuids.contains(uuid)

    fun toggleSingleBird(bird: Bird, maxDurationMs: Long? = null) {
        if (isSamplingChorus) {
            stopAll()
        }
        if (activePlayers.containsKey(bird.uuid)) {
            stopBird(bird.uuid)
            onStateChanged?.invoke()
            return
        }
        stopAll()
        playBirdInternal(bird, loopWithPause = false, maxDurationMs = maxDurationMs)
        onStateChanged?.invoke()
    }

    fun playSingleBirdOnce(bird: Bird) {
        if (isSamplingChorus) return
        stopAll()
        playBirdInternal(bird, loopWithPause = false, maxDurationMs = null)
        onStateChanged?.invoke()
    }

    fun startSampleChorus(birds: List<Bird>) {
        stopAll()
        if (birds.isEmpty()) return
        isSamplingChorus = true
        birds.forEach { bird ->
            playBirdInternal(bird, loopWithPause = true, maxDurationMs = null)
        }
        onStateChanged?.invoke()
    }

    fun syncSampleChorus(birds: List<Bird>) {
        if (!isSamplingChorus) return
        if (birds.isEmpty()) {
            stopAll()
            return
        }
        val targetSet = birds.map { it.uuid }.toSet()
        val toRemove = activePlayers.keys.filter { it !in targetSet }
        toRemove.forEach { stopBird(it) }
        birds.forEach { bird ->
            if (!activePlayers.containsKey(bird.uuid)) {
                playBirdInternal(bird, loopWithPause = true, maxDurationMs = null)
            }
        }
        onStateChanged?.invoke()
    }

    private fun playBirdInternal(bird: Bird, loopWithPause: Boolean, maxDurationMs: Long?) {
        val rawId = UiStyle.rawId(context, bird.soundResName)
        if (rawId == 0) return
        val afd = context.resources.openRawResourceFd(rawId) ?: return

        try {
            val mp = MediaPlayer()
            mp.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
            )
            mp.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
            afd.close()
            activePlayers[bird.uuid] = mp

            mp.setOnPreparedListener { player ->
                if (activePlayers[bird.uuid] !== player) {
                    runCatching { player.release() }
                    return@setOnPreparedListener
                }
                player.start()
                scheduleHaloSections(bird)
                if (maxDurationMs != null && maxDurationMs > 0L) {
                    postDelayed(maxDurationMs) {
                        if (activePlayers[bird.uuid] === player) {
                            stopBird(bird.uuid)
                            onStateChanged?.invoke()
                        }
                    }
                }
            }

            mp.setOnCompletionListener { player ->
                if (activePlayers[bird.uuid] !== player) return@setOnCompletionListener
                audibleUuids.remove(bird.uuid)
                if (loopWithPause && isSamplingChorus) {
                    onStateChanged?.invoke()
                    postDelayed(500L) {
                        if (isSamplingChorus && activePlayers[bird.uuid] === player) {
                            runCatching {
                                player.seekTo(0)
                                player.start()
                                scheduleHaloSections(bird)
                            }
                        }
                    }
                } else {
                    stopBird(bird.uuid)
                    onStateChanged?.invoke()
                }
            }

            mp.prepareAsync()
        } catch (_: Exception) {
            runCatching { afd.close() }
            activePlayers.remove(bird.uuid)
        }
    }

    private fun scheduleHaloSections(bird: Bird) {
        var offset = 0L
        bird.soundSections.forEach { sec ->
            postDelayed(offset) {
                if (activePlayers.containsKey(bird.uuid)) {
                    if (sec.isSong) audibleUuids.add(bird.uuid) else audibleUuids.remove(bird.uuid)
                    onStateChanged?.invoke()
                }
            }
            offset += sec.lengthMs
        }
        postDelayed(offset) {
            audibleUuids.remove(bird.uuid)
            onStateChanged?.invoke()
        }
    }

    private fun postDelayed(delayMs: Long, action: () -> Unit) {
        val r = Runnable { action() }
        pendingRunnables.add(r)
        handler.postDelayed(r, delayMs)
    }

    fun stopBird(uuid: String) {
        audibleUuids.remove(uuid)
        activePlayers.remove(uuid)?.let { mp ->
            runCatching { if (mp.isPlaying) mp.stop() }
            runCatching { mp.release() }
        }
    }

    fun stopAll() {
        isSamplingChorus = false
        pendingRunnables.forEach { handler.removeCallbacks(it) }
        pendingRunnables.clear()
        audibleUuids.clear()
        val copy = activePlayers.values.toList()
        activePlayers.clear()
        copy.forEach { mp ->
            runCatching { if (mp.isPlaying) mp.stop() }
            runCatching { mp.release() }
        }
        onStateChanged?.invoke()
    }
}
