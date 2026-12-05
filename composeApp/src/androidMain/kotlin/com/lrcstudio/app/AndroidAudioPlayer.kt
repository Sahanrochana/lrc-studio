package com.lrcstudio.app

import android.content.Context
import android.media.AudioFormat
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import android.util.Log
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.lrcstudio.app.ui.player.AudioPlayer
import com.lrcstudio.app.ui.player.PlaybackState
import com.lrcstudio.app.ui.player.PlayerState
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.nio.ByteOrder
import kotlin.math.abs

class AndroidAudioPlayer(context: Context) : AudioPlayer {
    private val appContext = context.applicationContext
    private val exoPlayer: ExoPlayer = ExoPlayer.Builder(context).build()
    private val _state = MutableStateFlow(PlayerState())
    private val scope = CoroutineScope(Dispatchers.Main + SupervisorJob())
    private var positionJob: Job? = null
    private var waveformJob: Job? = null
    private val waveformCache = object : LinkedHashMap<String, List<Float>>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, List<Float>>?): Boolean = size > 8
    }
    private var released = false
    override val state: StateFlow<PlayerState> = _state

    init {
        exoPlayer.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                _state.value = _state.value.copy(state = when {
                    isPlaying -> PlaybackState.PLAYING
                    exoPlayer.playbackState == Player.STATE_ENDED -> PlaybackState.FINISHED
                    else -> PlaybackState.PAUSED
                })
                updatePositionTracking()
            }
            override fun onPlaybackStateChanged(playbackState: Int) {
                _state.value = _state.value.copy(
                    state = when (playbackState) {
                        Player.STATE_READY -> if (exoPlayer.isPlaying) PlaybackState.PLAYING else PlaybackState.PAUSED
                        Player.STATE_ENDED -> PlaybackState.FINISHED
                        else -> _state.value.state
                    },
                    duration = exoPlayer.duration.coerceAtLeast(0),
                    currentPosition = exoPlayer.currentPosition.coerceAtLeast(0)
                )
                updatePositionTracking()
            }
            override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                Log.e("AndroidAudioPlayer", "Player error: ${error.message}", error)
            }
        })
    }

    private fun updatePositionTracking() {
        positionJob?.cancel()
        if (!released && exoPlayer.isPlaying) {
            positionJob = scope.launch {
                while (isActive) {
                    _state.value = _state.value.copy(currentPosition = exoPlayer.currentPosition.coerceAtLeast(0))
                    delay(33)
                }
            }
        }
    }

    override fun load(path: String) {
        if (released) return
        waveformJob?.cancel()
        val cached = waveformCache[path]
        _state.value = PlayerState(audioPath = path, waveform = cached ?: emptyList(), waveformLoading = cached == null)
        exoPlayer.setMediaItem(MediaItem.fromUri(path))
        exoPlayer.prepare()
        if (cached != null) return
        waveformJob = scope.launch {
            val peaks = try {
                withContext(Dispatchers.IO) { withTimeout(90_000L) { decodeWaveform(path) } }
            } catch (e: TimeoutCancellationException) {
                emptyList()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w("AndroidAudioPlayer", "Waveform unavailable", e)
                emptyList()
            }
            if (peaks.isNotEmpty()) waveformCache[path] = peaks
            if (_state.value.audioPath == path) {
                _state.value = _state.value.copy(waveform = peaks, waveformLoading = false)
            }
        }
    }

    private suspend fun decodeWaveform(path: String): List<Float> {
        val extractor = MediaExtractor()
        var decoder: MediaCodec? = null
        try {
            val uri = Uri.parse(path)
            if (uri.scheme.isNullOrEmpty()) extractor.setDataSource(path)
            else extractor.setDataSource(appContext, uri, null)
            val track = (0 until extractor.trackCount).firstOrNull {
                extractor.getTrackFormat(it).getString(MediaFormat.KEY_MIME)?.startsWith("audio/") == true
            } ?: return emptyList()
            val format = extractor.getTrackFormat(track)
            if (!format.containsKey(MediaFormat.KEY_DURATION)) return emptyList()
            val durationUs = format.getLong(MediaFormat.KEY_DURATION)
            if (durationUs <= 0L) return emptyList()
            val mime = format.getString(MediaFormat.KEY_MIME) ?: return emptyList()
            extractor.selectTrack(track)
            val codec = MediaCodec.createDecoderByType(mime)
            decoder = codec
            codec.configure(format, null, null, 0)
            codec.start()
            val peaks = FloatArray(120)
            val info = MediaCodec.BufferInfo()
            var inputEnded = false
            var outputEnded = false
            var sampleRate = format.getInteger(MediaFormat.KEY_SAMPLE_RATE).coerceAtLeast(1)
            var channels = format.getInteger(MediaFormat.KEY_CHANNEL_COUNT).coerceAtLeast(1)
            var encoding = AudioFormat.ENCODING_PCM_16BIT
            var sawSamples = false
            while (!outputEnded) {
                currentCoroutineContext().ensureActive()
                if (!inputEnded) {
                    val index = codec.dequeueInputBuffer(10_000)
                    if (index >= 0) {
                        val buffer = codec.getInputBuffer(index) ?: error("No input buffer")
                        buffer.clear()
                        val count = extractor.readSampleData(buffer, 0)
                        if (count < 0) {
                            codec.queueInputBuffer(index, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                            inputEnded = true
                        } else {
                            codec.queueInputBuffer(index, 0, count, extractor.sampleTime.coerceAtLeast(0L), 0)
                            extractor.advance()
                        }
                    }
                }
                val index = codec.dequeueOutputBuffer(info, 10_000)
                if (index == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                    val output = codec.outputFormat
                    sampleRate = output.getInteger(MediaFormat.KEY_SAMPLE_RATE).coerceAtLeast(1)
                    channels = output.getInteger(MediaFormat.KEY_CHANNEL_COUNT).coerceAtLeast(1)
                    encoding = if (output.containsKey(MediaFormat.KEY_PCM_ENCODING)) output.getInteger(MediaFormat.KEY_PCM_ENCODING) else AudioFormat.ENCODING_PCM_16BIT
                } else if (index >= 0) {
                    try {
                        val buffer = codec.getOutputBuffer(index)
                        val bytes = when (encoding) {
                            AudioFormat.ENCODING_PCM_16BIT -> 2
                            AudioFormat.ENCODING_PCM_FLOAT -> 4
                            else -> return emptyList()
                        }
                        if (buffer != null && info.size > 0 && info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG == 0) {
                            buffer.order(ByteOrder.nativeOrder())
                            buffer.position(info.offset)
                            buffer.limit(info.offset + info.size)
                            var frame = 0L
                            while (buffer.remaining() >= bytes * channels) {
                                val timeUs = info.presentationTimeUs + frame * 1_000_000L / sampleRate
                                val bin = (timeUs.toDouble() / durationUs * peaks.size).toInt().coerceIn(0, peaks.lastIndex)
                                var peak = 0f
                                repeat(channels) {
                                    val amplitude = if (bytes == 2) abs(buffer.short.toInt()) / 32768f else abs(buffer.float)
                                    if (amplitude.isFinite()) peak = maxOf(peak, amplitude.coerceIn(0f, 1f))
                                }
                                peaks[bin] = maxOf(peaks[bin], peak)
                                frame++
                                sawSamples = true
                            }
                        }
                        outputEnded = info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0
                    } finally {
                        codec.releaseOutputBuffer(index, false)
                    }
                }
            }
            if (!sawSamples) return emptyList()
            return peaks.toList()
        } finally {
            decoder?.let { runCatching { it.stop() }; runCatching { it.release() } }
            extractor.release()
        }
    }

    override fun play() { if (!released) exoPlayer.play() }
    override fun pause() { if (!released) exoPlayer.pause() }
    override fun seekTo(positionMs: Long) {
        if (released) return
        val position = positionMs.coerceIn(0L, _state.value.duration.coerceAtLeast(0L))
        exoPlayer.seekTo(position)
        _state.value = _state.value.copy(currentPosition = position)
    }
    override fun setSpeed(speed: Float) { if (!released) exoPlayer.setPlaybackSpeed(speed) }
    override fun release() {
        if (released) return
        released = true
        positionJob?.cancel()
        waveformJob?.cancel()
        scope.cancel()
        waveformCache.clear()
        exoPlayer.release()
    }
}
