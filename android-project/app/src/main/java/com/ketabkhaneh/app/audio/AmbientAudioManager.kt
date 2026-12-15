package com.ketabkhaneh.app.audio

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.os.Build
import android.os.Process
import androidx.core.content.ContextCompat
import com.ketabkhaneh.app.R
import com.ketabkhaneh.app.database.AmbientSoundId
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.tanh

/**
 * Single-AudioTrack multi-channel offline PCM mixer for all bundled Reading World soundscapes.
 * Mixes preloaded 22.05 kHz 16-bit mono WAV assets with per-sample smooth gain transitions,
 * AudioFocus + noisy-output handling, and zero loop or slider-drag artifacts.
 */
class AmbientAudioManager(
    context: Context,
    private val onExternalPauseRequested: () -> Unit = {}
) {
    companion object {
        private const val SAMPLE_RATE_HZ = 22050
        private const val MIX_CHUNK_FRAMES = 1024
    }

    private val appContext = context.applicationContext
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager

    private val pcmCache = ConcurrentHashMap<AmbientSoundId, ShortArray>()
    private val soundEntries = AmbientSoundId.entries
    private val playPositions = IntArray(soundEntries.size)
    private val currentGains = FloatArray(soundEntries.size)
    private val targetGains = FloatArray(soundEntries.size)

    @Volatile private var desiredPlay = false
    @Volatile private var hasFocus = false
    @Volatile private var waitingDelayedFocus = false
    @Volatile private var duckMultiplier = 1.0f
    @Volatile private var shouldFadeOutAndPause = false

    private val released = AtomicBoolean(false)
    private val wakeLockMonitor = Object()

    private var mixerThread: Thread? = null
    private var noisyReceiverRegistered = false

    private val noisyReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == AudioManager.ACTION_AUDIO_BECOMING_NOISY && desiredPlay) {
                desiredPlay = false
                shouldFadeOutAndPause = true
                wakeMixer()
                onExternalPauseRequested()
            }
        }
    }

    private val focusChangeListener = AudioManager.OnAudioFocusChangeListener { change ->
        when (change) {
            AudioManager.AUDIOFOCUS_LOSS -> {
                hasFocus = false
                waitingDelayedFocus = false
                desiredPlay = false
                shouldFadeOutAndPause = true
                wakeMixer()
                abandonFocus()
                onExternalPauseRequested()
            }
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> {
                hasFocus = false
                shouldFadeOutAndPause = true
                wakeMixer()
            }
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> {
                duckMultiplier = 0.28f
                wakeMixer()
            }
            AudioManager.AUDIOFOCUS_GAIN -> {
                hasFocus = true
                waitingDelayedFocus = false
                duckMultiplier = 1.0f
                if (desiredPlay) {
                    shouldFadeOutAndPause = false
                    ensureMixerRunning()
                    wakeMixer()
                }
            }
        }
    }

    private val focusRequest: AudioFocusRequest? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
            )
            .setAcceptsDelayedFocusGain(true)
            .setOnAudioFocusChangeListener(focusChangeListener)
            .build()
    } else {
        null
    }

    fun syncState(
        isPlaying: Boolean,
        isMuted: Boolean,
        isForeground: Boolean,
        masterVolume: Float,
        enabledMap: Map<AmbientSoundId, Boolean>,
        volumeMap: Map<AmbientSoundId, Float>
    ) {
        if (released.get()) return

        val clampedMaster = masterVolume.coerceIn(0f, 1f)
        val shouldPlayAny = isPlaying && !isMuted && isForeground && clampedMaster > 0.004f &&
            soundEntries.any { id -> (enabledMap[id] == true) && (volumeMap[id] ?: 0f) > 0.004f }

        synchronized(wakeLockMonitor) {
            for (i in soundEntries.indices) {
                val id = soundEntries[i]
                val enabled = enabledMap[id] == true
                val channelVol = (volumeMap[id] ?: 0f).coerceIn(0f, 1f)
                targetGains[i] = if (shouldPlayAny && enabled) clampedMaster * channelVol else 0f
            }
        }

        if (!shouldPlayAny) {
            desiredPlay = false
            waitingDelayedFocus = false
            shouldFadeOutAndPause = true
            wakeMixer()
            if (!isForeground || !isPlaying) {
                abandonFocus()
            }
            return
        }

        desiredPlay = true
        registerNoisyReceiverIfNeeded()

        if (!requestFocus()) {
            // If delayed focus was granted wait for AUDIOFOCUS_GAIN; otherwise stay paused cleanly.
            shouldFadeOutAndPause = true
            wakeMixer()
            return
        }

        shouldFadeOutAndPause = false
        ensureMixerRunning()
        wakeMixer()
    }

    private fun ensureMixerRunning() {
        synchronized(wakeLockMonitor) {
            if (released.get()) return
            if (mixerThread?.isAlive == true) return
            val thread = Thread({
                Process.setThreadPriority(Process.THREAD_PRIORITY_AUDIO)
                runMixerLoop()
            }, "KetabkhanehAmbientMixer")
            thread.isDaemon = true
            mixerThread = thread
            thread.start()
        }
    }

    private fun wakeMixer() {
        synchronized(wakeLockMonitor) {
            wakeLockMonitor.notifyAll()
        }
    }

    private fun runMixerLoop() {
        var audioTrack: AudioTrack? = null
        val mixAccum = FloatArray(MIX_CHUNK_FRAMES)
        val outPcm = ShortArray(MIX_CHUNK_FRAMES)
        val smoothedGains = FloatArray(soundEntries.size)
        val localTargets = FloatArray(soundEntries.size)

        try {
            while (!released.get()) {
                var shouldExit = false
                var activePlayback = false
                synchronized(wakeLockMonitor) {
                    while (!released.get() && !hasActiveAudioWorkLocked()) {
                        audioTrack?.let { track ->
                            runCatching {
                                if (track.playState == AudioTrack.PLAYSTATE_PLAYING) {
                                    track.pause()
                                    track.flush()
                                }
                            }
                        }
                        wakeLockMonitor.wait(500L)
                    }
                    if (released.get()) {
                        shouldExit = true
                    } else {
                        val duck = duckMultiplier
                        val fadingOut = shouldFadeOutAndPause || !desiredPlay || !hasFocus
                        for (i in soundEntries.indices) {
                            localTargets[i] = if (fadingOut) 0f else targetGains[i] * duck
                        }
                        activePlayback = !fadingOut || currentGains.any { it > 0.0008f }
                    }
                }

                if (shouldExit) break
                if (!activePlayback) continue

                // Lazily decode any newly enabled channel before mixing
                for (i in soundEntries.indices) {
                    if ((localTargets[i] > 0.001f || currentGains[i] > 0.001f) && !pcmCache.containsKey(soundEntries[i])) {
                        loadWavPcm(soundEntries[i])?.let { pcmCache[soundEntries[i]] = it }
                    }
                }

                val track = audioTrack ?: createAudioTrack().also { audioTrack = it }
                if (track == null) {
                    Thread.sleep(100L)
                    continue
                }

                if (track.playState != AudioTrack.PLAYSTATE_PLAYING) {
                    runCatching { track.play() }
                }

                mixAccum.fill(0f)

                synchronized(wakeLockMonitor) {
                    for (i in soundEntries.indices) {
                        smoothedGains[i] = currentGains[i]
                    }
                }

                // Per-sample gain smoothing step (~220ms fade-in/crossfade, ~160ms fade-out)
                val stepPerSample = 1f / (SAMPLE_RATE_HZ * 0.22f)

                for (i in soundEntries.indices) {
                    val pcm = pcmCache[soundEntries[i]] ?: continue
                    if (pcm.isEmpty()) continue
                    var gain = smoothedGains[i]
                    val target = localTargets[i]
                    if (gain <= 0.0004f && target <= 0.0004f) {
                        smoothedGains[i] = 0f
                        continue
                    }

                    var pos = playPositions[i]
                    val len = pcm.size
                    for (frame in 0 until MIX_CHUNK_FRAMES) {
                        val diff = target - gain
                        if (abs(diff) <= stepPerSample) {
                            gain = target
                        } else {
                            gain += if (diff > 0f) stepPerSample else -stepPerSample * 1.35f
                        }
                        mixAccum[frame] += pcm[pos] * gain
                        pos++
                        if (pos >= len) pos = 0
                    }
                    playPositions[i] = pos
                    smoothedGains[i] = gain.coerceIn(0f, 1f)
                }

                synchronized(wakeLockMonitor) {
                    for (i in soundEntries.indices) {
                        currentGains[i] = smoothedGains[i]
                    }
                }

                for (frame in 0 until MIX_CHUNK_FRAMES) {
                    val sampleNorm = mixAccum[frame] / 32768f
                    // Gentle soft limiter prevents harsh clipping when many tracks are maxed
                    val limited = if (abs(sampleNorm) > 0.85f) {
                        tanh(sampleNorm.toDouble()).toFloat()
                    } else {
                        sampleNorm
                    }
                    outPcm[frame] = (limited * 32767f)
                        .toInt()
                        .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                        .toShort()
                }

                val written = track.write(outPcm, 0, MIX_CHUNK_FRAMES, AudioTrack.WRITE_BLOCKING)
                if (written < 0) {
                    runCatching {
                        track.pause()
                        track.flush()
                        track.release()
                    }
                    audioTrack = null
                }
            }
        } catch (_: InterruptedException) {
            // Shutdown requested
        } finally {
            audioTrack?.let { track ->
                runCatching {
                    if (track.playState == AudioTrack.PLAYSTATE_PLAYING) {
                        track.pause()
                        track.flush()
                    }
                    track.release()
                }
            }
        }
    }

    private fun hasActiveAudioWorkLocked(): Boolean {
        val fadingOut = shouldFadeOutAndPause || !desiredPlay || !hasFocus
        if (!fadingOut && targetGains.any { it > 0.001f }) return true
        return currentGains.any { it > 0.0008f }
    }

    private fun createAudioTrack(): AudioTrack? = runCatching {
        val minBuf = AudioTrack.getMinBufferSize(
            SAMPLE_RATE_HZ,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(MIX_CHUNK_FRAMES * 2)
        val bufferSizeBytes = max(minBuf * 2, MIX_CHUNK_FRAMES * 4)

        AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(SAMPLE_RATE_HZ)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setBufferSizeInBytes(bufferSizeBytes)
            .setTransferMode(AudioTrack.MODE_STREAM)
            .build()
    }.getOrNull()

    private fun loadWavPcm(id: AmbientSoundId): ShortArray? = runCatching {
        val rawBytes = appContext.resources.openRawResource(rawResFor(id)).use { input ->
            val out = ByteArrayOutputStream()
            val buf = ByteArray(16 * 1024)
            while (true) {
                val read = input.read(buf)
                if (read <= 0) break
                out.write(buf, 0, read)
            }
            out.toByteArray()
        }
        if (rawBytes.size < 44) return null
        val bb = ByteBuffer.wrap(rawBytes).order(ByteOrder.LITTLE_ENDIAN)

        // Locate standard RIFF "data" chunk reliably regardless of metadata chunks
        var offset = 12
        var dataStart = 44
        var dataSize = rawBytes.size - 44
        while (offset + 8 <= rawBytes.size) {
            val id0 = rawBytes[offset].toInt().toChar()
            val id1 = rawBytes[offset + 1].toInt().toChar()
            val id2 = rawBytes[offset + 2].toInt().toChar()
            val id3 = rawBytes[offset + 3].toInt().toChar()
            val chunkSize = bb.getInt(offset + 4).coerceAtLeast(0)
            if (id0 == 'd' && id1 == 'a' && id2 == 't' && id3 == 'a') {
                dataStart = offset + 8
                dataSize = chunkSize.coerceAtMost(rawBytes.size - dataStart)
                break
            }
            offset += 8 + chunkSize + (chunkSize and 1)
        }

        val sampleCount = (dataSize / 2).coerceAtLeast(0)
        if (sampleCount == 0) return null
        val samples = ShortArray(sampleCount)
        bb.position(dataStart)
        bb.asShortBuffer().get(samples, 0, sampleCount)
        samples
    }.getOrNull()

    private fun requestFocus(): Boolean {
        if (hasFocus) return true
        val res = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val req = focusRequest
            if (req != null) {
                audioManager.requestAudioFocus(req)
            } else {
                @Suppress("DEPRECATION")
                audioManager.requestAudioFocus(
                    focusChangeListener,
                    AudioManager.STREAM_MUSIC,
                    AudioManager.AUDIOFOCUS_GAIN
                )
            }
        } else {
            @Suppress("DEPRECATION")
            audioManager.requestAudioFocus(
                focusChangeListener,
                AudioManager.STREAM_MUSIC,
                AudioManager.AUDIOFOCUS_GAIN
            )
        }
        return when (res) {
            AudioManager.AUDIOFOCUS_REQUEST_GRANTED -> {
                hasFocus = true
                waitingDelayedFocus = false
                true
            }
            AudioManager.AUDIOFOCUS_REQUEST_DELAYED -> {
                hasFocus = false
                waitingDelayedFocus = true
                false
            }
            else -> {
                hasFocus = false
                waitingDelayedFocus = false
                false
            }
        }
    }

    private fun abandonFocus() {
        if (!hasFocus && !waitingDelayedFocus) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val req = focusRequest
            if (req != null) {
                runCatching { audioManager.abandonAudioFocusRequest(req) }
            } else {
                @Suppress("DEPRECATION")
                runCatching { audioManager.abandonAudioFocus(focusChangeListener) }
            }
        } else {
            @Suppress("DEPRECATION")
            runCatching { audioManager.abandonAudioFocus(focusChangeListener) }
        }
        hasFocus = false
        waitingDelayedFocus = false
    }

    private fun registerNoisyReceiverIfNeeded() {
        if (noisyReceiverRegistered || released.get()) return
        runCatching {
            ContextCompat.registerReceiver(
                appContext,
                noisyReceiver,
                IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY),
                ContextCompat.RECEIVER_NOT_EXPORTED
            )
            noisyReceiverRegistered = true
        }
    }

    fun releaseAll() {
        if (!released.compareAndSet(false, true)) return
        desiredPlay = false
        shouldFadeOutAndPause = true
        wakeMixer()
        mixerThread?.interrupt()
        mixerThread = null
        if (noisyReceiverRegistered) {
            runCatching { appContext.unregisterReceiver(noisyReceiver) }
            noisyReceiverRegistered = false
        }
        abandonFocus()
        pcmCache.clear()
    }

    private fun rawResFor(id: AmbientSoundId): Int = when (id) {
        AmbientSoundId.LIBRARY_QUIET -> R.raw.amb_library_quiet
        AmbientSoundId.RAIN -> R.raw.amb_rain
        AmbientSoundId.THUNDER -> R.raw.amb_thunder
        AmbientSoundId.FIREPLACE -> R.raw.amb_fireplace
        AmbientSoundId.WIND -> R.raw.amb_wind
        AmbientSoundId.PAGE_TURN -> R.raw.amb_page_turn
        AmbientSoundId.CLOCK_TICK -> R.raw.amb_clock_tick
        AmbientSoundId.INSTRUMENTAL -> R.raw.amb_instrumental
    }
}
