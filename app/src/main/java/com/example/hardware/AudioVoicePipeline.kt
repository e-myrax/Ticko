package com.example.hardware

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.media.MediaPlayer
import android.media.audiofx.AcousticEchoCanceler
import android.media.audiofx.NoiseSuppressor
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.support.v4.media.session.MediaSessionCompat
import android.util.Log
import android.view.KeyEvent
import androidx.core.content.ContextCompat
import com.example.domain.nlp.WakeWordMatcher
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.InlineDataPart
import com.google.firebase.ai.type.PublicPreviewAPI
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.SpeechConfig
import com.google.firebase.ai.type.Voice
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.Locale
import java.util.UUID
import kotlin.math.abs

private const val TAG = "AudioVoicePipeline"
private const val GEMINI_TTS_MODEL = "gemini-3.1-flash-tts-preview"
private const val GEMINI_TTS_TIMEOUT_MS = 18_000L

class AudioVoicePipeline(
    private val context: Context,
    private val haptics: HapticFeedbackEngine
) : TextToSpeech.OnInitListener {

    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val mainHandler = Handler(Looper.getMainLooper())
    private val speechScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var speechJob: Job? = null
    private var activeAudioTrack: AudioTrack? = null
    private var activeMediaPlayer: MediaPlayer? = null

    private var speechRecognizer: SpeechRecognizer? = null
    private var fallbackTts: TextToSpeech? = TextToSpeech(context.applicationContext, this)
    private var fallbackTtsReady = false
    private var activeFocusRequest: AudioFocusRequest? = null
    private var echoCanceler: AcousticEchoCanceler? = null
    private var noiseSuppressor: NoiseSuppressor? = null
    private var mediaSession: MediaSessionCompat? = null

    private var isPassiveWakeSession: Boolean = false
    private var wakeRestartRunnable: Runnable? = null

    @OptIn(PublicPreviewAPI::class)
    private val geminiVoiceModel by lazy {
        Firebase.ai.generativeModel(
            modelName = GEMINI_TTS_MODEL,
            generationConfig = generationConfig {
                responseModalities = listOf(ResponseModality.AUDIO)
                speechConfig = SpeechConfig(voice = Voice("Aoede"))
            }
        )
    }

    private val _isListening = MutableStateFlow(false)
    val isListening: StateFlow<Boolean> = _isListening.asStateFlow()

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val _isWakeWordEnabled = MutableStateFlow(false)
    val isWakeWordEnabled: StateFlow<Boolean> = _isWakeWordEnabled.asStateFlow()

    private val _isWakeWordArmed = MutableStateFlow(false)
    val isWakeWordArmed: StateFlow<Boolean> = _isWakeWordArmed.asStateFlow()

    private val _usingOnDeviceRecognizer = MutableStateFlow(false)
    val usingOnDeviceRecognizer: StateFlow<Boolean> = _usingOnDeviceRecognizer.asStateFlow()

    private val _audioAmplitude = MutableStateFlow(0f)
    val audioAmplitude: StateFlow<Float> = _audioAmplitude.asStateFlow()

    private val _partialTranscript = MutableStateFlow("")
    val partialTranscript: StateFlow<String> = _partialTranscript.asStateFlow()

    private val _transcriptFlow = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val transcriptFlow: SharedFlow<String> = _transcriptFlow.asSharedFlow()

    private val _wakeWordDetectedFlow = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val wakeWordDetectedFlow: SharedFlow<String> = _wakeWordDetectedFlow.asSharedFlow()

    private val _speechErrors = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val speechErrors: SharedFlow<String> = _speechErrors.asSharedFlow()

    var isMutedByPrivacyShield: Boolean = false
        set(value) {
            field = value
            if (value) {
                cancelPendingWakeRestart()
                if (isPassiveWakeSession) {
                    stopListening()
                }
            } else if (_isWakeWordEnabled.value) {
                scheduleWakeWordRestart(450L)
            }
        }

    fun setupMediaSessionPtt(onPttTriggered: () -> Unit) {
        if (mediaSession != null) return
        mediaSession = MediaSessionCompat(context, "VoiceTraderPttSession").apply {
            setCallback(object : MediaSessionCompat.Callback() {
                override fun onMediaButtonEvent(mediaButtonEvent: Intent?): Boolean {
                    val event = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        mediaButtonEvent?.getParcelableExtra(Intent.EXTRA_KEY_EVENT, KeyEvent::class.java)
                    } else {
                        @Suppress("DEPRECATION")
                        mediaButtonEvent?.getParcelableExtra(Intent.EXTRA_KEY_EVENT)
                    }
                    if (event?.action == KeyEvent.ACTION_DOWN &&
                        (event.keyCode == KeyEvent.KEYCODE_HEADSETHOOK ||
                            event.keyCode == KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
                    ) {
                        onPttTriggered()
                        return true
                    }
                    return super.onMediaButtonEvent(mediaButtonEvent)
                }
            })
            isActive = true
        }
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            fallbackTts?.language = Locale.US
            fallbackTts?.setSpeechRate(1.04f)
            fallbackTts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {
                    _isSpeaking.value = true
                }

                override fun onDone(utteranceId: String?) {
                    _isSpeaking.value = false
                    abandonAudioFocus()
                    if (_isWakeWordEnabled.value && !isMutedByPrivacyShield) {
                        scheduleWakeWordRestart(450L)
                    }
                }

                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                    _isSpeaking.value = false
                    abandonAudioFocus()
                    if (_isWakeWordEnabled.value && !isMutedByPrivacyShield) {
                        scheduleWakeWordRestart(650L)
                    }
                }
            })
            fallbackTtsReady = true
        }
    }

    fun attachAcousticPreprocessing(audioSessionId: Int) {
        if (audioSessionId <= 0) return
        runCatching {
            if (AcousticEchoCanceler.isAvailable()) {
                echoCanceler?.release()
                echoCanceler = AcousticEchoCanceler.create(audioSessionId)?.apply { enabled = true }
            }
            if (NoiseSuppressor.isAvailable()) {
                noiseSuppressor?.release()
                noiseSuppressor = NoiseSuppressor.create(audioSessionId)?.apply { enabled = true }
            }
        }
    }

    fun hasMicrophonePermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun setContinuousWakeWordEnabled(enabled: Boolean) {
        _isWakeWordEnabled.value = enabled
        if (!enabled) {
            cancelPendingWakeRestart()
            _isWakeWordArmed.value = false
            if (isPassiveWakeSession) {
                isPassiveWakeSession = false
                mainHandler.post {
                    runCatching { speechRecognizer?.stopListening() }
                    runCatching { speechRecognizer?.cancel() }
                }
            }
            return
        }

        if (!hasMicrophonePermission() || isMutedByPrivacyShield || _isSpeaking.value || _isListening.value) {
            return
        }
        scheduleWakeWordRestart(250L)
    }

    private fun cancelPendingWakeRestart() {
        wakeRestartRunnable?.let { mainHandler.removeCallbacks(it) }
        wakeRestartRunnable = null
    }

    private fun scheduleWakeWordRestart(delayMs: Long) {
        cancelPendingWakeRestart()
        if (!_isWakeWordEnabled.value || !hasMicrophonePermission() || isMutedByPrivacyShield) return
        val runnable = Runnable {
            wakeRestartRunnable = null
            if (_isWakeWordEnabled.value &&
                hasMicrophonePermission() &&
                !isMutedByPrivacyShield &&
                !_isSpeaking.value &&
                !_isListening.value &&
                !_isWakeWordArmed.value
            ) {
                startRecognitionSession(passiveWakeWord = true)
            }
        }
        wakeRestartRunnable = runnable
        mainHandler.postDelayed(runnable, delayMs)
    }

    fun startListening() {
        cancelPendingWakeRestart()
        if (_isListening.value && !isPassiveWakeSession) return
        stopSpeaking()
        if (!hasMicrophonePermission()) {
            _speechErrors.tryEmit("Microphone permission required for voice trading.")
            return
        }
        startRecognitionSession(passiveWakeWord = false)
    }

    private fun startRecognitionSession(passiveWakeWord: Boolean) {
        mainHandler.post {
            if (passiveWakeWord && (!_isWakeWordEnabled.value || isMutedByPrivacyShield || _isSpeaking.value || _isListening.value)) {
                return@post
            }
            isPassiveWakeSession = passiveWakeWord
            if (passiveWakeWord) {
                _isWakeWordArmed.value = true
            } else {
                _isWakeWordArmed.value = false
            }

            val useOnDevice = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                SpeechRecognizer.isOnDeviceRecognitionAvailable(context)

            _usingOnDeviceRecognizer.value = useOnDevice

            runCatching { speechRecognizer?.destroy() }
            speechRecognizer = if (useOnDevice && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                SpeechRecognizer.createOnDeviceSpeechRecognizer(context)
            } else if (SpeechRecognizer.isRecognitionAvailable(context)) {
                SpeechRecognizer.createSpeechRecognizer(context)
            } else {
                _isWakeWordArmed.value = false
                if (!passiveWakeWord) {
                    _speechErrors.tryEmit("Speech recognizer unavailable on this device. Use the command bar.")
                } else {
                    _isWakeWordEnabled.value = false
                }
                return@post
            }

            speechRecognizer?.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    if (passiveWakeWord) {
                        _isWakeWordArmed.value = true
                    } else {
                        _isListening.value = true
                        _partialTranscript.value = ""
                        haptics.playListeningTick()
                    }
                }

                override fun onBeginningOfSpeech() {}

                override fun onRmsChanged(rmsdB: Float) {
                    val normalized = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
                    if (!passiveWakeWord || _isListening.value) {
                        _audioAmplitude.value = normalized
                    }
                }

                override fun onBufferReceived(buffer: ByteArray?) {}

                override fun onEndOfSpeech() {
                    _audioAmplitude.value = 0f
                }

                override fun onError(error: Int) {
                    _audioAmplitude.value = 0f
                    if (passiveWakeWord) {
                        _isWakeWordArmed.value = false
                        isPassiveWakeSession = false
                        when (error) {
                            SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> {
                                _isWakeWordEnabled.value = false
                            }
                            SpeechRecognizer.ERROR_RECOGNIZER_BUSY,
                            SpeechRecognizer.ERROR_NO_MATCH,
                            SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> {
                                scheduleWakeWordRestart(650L)
                            }
                            else -> {
                                scheduleWakeWordRestart(1_400L)
                            }
                        }
                        return
                    }

                    _isListening.value = false
                    val message = when (error) {
                        SpeechRecognizer.ERROR_NO_MATCH -> "Didn't catch that — tap the orb, say \"Ticko\", or type."
                        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission required for voice trading."
                        SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
                            "Speech network unreachable. Try the command bar."
                        else -> "Voice capture stopped (code $error)."
                    }
                    _speechErrors.tryEmit(message)
                    if (_isWakeWordEnabled.value && !isMutedByPrivacyShield && error != SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS) {
                        scheduleWakeWordRestart(900L)
                    }
                }

                override fun onResults(results: Bundle?) {
                    _audioAmplitude.value = 0f
                    val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    val best = matches?.firstOrNull()?.trim().orEmpty()

                    if (passiveWakeWord) {
                        _isWakeWordArmed.value = false
                        isPassiveWakeSession = false
                        val wake = WakeWordMatcher.match(best)
                        if (wake.matched) {
                            haptics.playListeningTick()
                            _wakeWordDetectedFlow.tryEmit(wake.wakeWord ?: "Ticko")
                            if (wake.trailingCommand.isNotBlank()) {
                                _partialTranscript.value = wake.trailingCommand
                                _transcriptFlow.tryEmit(wake.trailingCommand)
                            } else {
                                // Standalone "Hello" or "Ticko" heard -> open active command listening immediately
                                startRecognitionSession(passiveWakeWord = false)
                            }
                        } else {
                            scheduleWakeWordRestart(450L)
                        }
                        return
                    }

                    _isListening.value = false
                    if (best.isNotEmpty()) {
                        val stripped = WakeWordMatcher.match(best)
                        val finalCommand = if (stripped.matched && stripped.trailingCommand.isNotBlank()) {
                            stripped.trailingCommand
                        } else {
                            best
                        }
                        _partialTranscript.value = finalCommand
                        _transcriptFlow.tryEmit(finalCommand)
                    } else if (_isWakeWordEnabled.value && !isMutedByPrivacyShield) {
                        scheduleWakeWordRestart(500L)
                    }
                }

                override fun onPartialResults(partialResults: Bundle?) {
                    val partial = partialResults
                        ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull()
                        ?.trim()
                    if (!partial.isNullOrEmpty() && !passiveWakeWord) {
                        _partialTranscript.value = partial
                    }
                }

                override fun onEvent(eventType: Int, params: Bundle?) {}
            })

            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.US.toLanguageTag())
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, useOnDevice)
            }
            runCatching {
                speechRecognizer?.startListening(intent)
            }.onFailure { err ->
                Log.e(TAG, "startListening failed", err)
                _isListening.value = false
                _isWakeWordArmed.value = false
                isPassiveWakeSession = false
                if (!passiveWakeWord) {
                    _speechErrors.tryEmit("Unable to start microphone: ${err.localizedMessage}")
                }
            }
        }
    }

    fun stopListening() {
        cancelPendingWakeRestart()
        isPassiveWakeSession = false
        _isWakeWordArmed.value = false
        mainHandler.post {
            runCatching { speechRecognizer?.stopListening() }
        }
        _isListening.value = false
        _audioAmplitude.value = 0f
    }

    /**
     * Synthesizes natural human speech via Gemini Flash TTS (`gemini-3.1-flash-tts-preview`)
     * using Firebase AI Logic, ducking background audio while speaking.
     * Falls back to device TTS only if network/model synthesis is unavailable.
     */
    fun speak(message: String) {
        if (isMutedByPrivacyShield || message.isBlank()) return
        stopSpeaking()

        speechJob = speechScope.launch {
            var handedOffToFallback = false
            try {
                _isSpeaking.value = true
                val pcmBuffer = ByteArrayOutputStream()
                var detectedMimeType: String? = null

                withTimeout(GEMINI_TTS_TIMEOUT_MS) {
                    val response = geminiVoiceModel.generateContent(
                        "Read aloud only this exact text naturally, warmly, and conversationally:\n$message"
                    )
                    response.candidates.forEach { candidate ->
                        candidate.content.parts.filterIsInstance<InlineDataPart>().forEach { part ->
                            if (part.mimeType.startsWith("audio/", ignoreCase = true)) {
                                detectedMimeType = part.mimeType
                                pcmBuffer.write(part.inlineData)
                            }
                        }
                    }
                }

                val audioBytes = pcmBuffer.toByteArray()
                val mime = detectedMimeType.orEmpty().lowercase()
                if (audioBytes.isEmpty()) {
                    Log.w(TAG, "Gemini TTS returned no audio bytes; falling back to device TTS.")
                    handedOffToFallback = true
                    speakViaFallbackTts(message)
                    return@launch
                }

                requestDuckingAudioFocus()
                if (mime.contains("l16") || mime.contains("pcm") || mime.isBlank()) {
                    val sampleRate = Regex("""rate=(\d+)""").find(mime)
                        ?.groupValues?.get(1)?.toIntOrNull() ?: 24_000
                    playPcmAudio(audioBytes, sampleRate)
                } else {
                    playEncodedAudio(audioBytes, mime)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val causeDetail = e.cause?.let { "${it.javaClass.simpleName}: ${it.message}" } ?: e.message
                Log.w(TAG, "Gemini Voice TTS failed ($causeDetail); falling back to device TTS", e)
                handedOffToFallback = true
                speakViaFallbackTts(message)
            } finally {
                if (!handedOffToFallback) {
                    _isSpeaking.value = false
                    _audioAmplitude.value = 0f
                    abandonAudioFocus()
                    if (_isWakeWordEnabled.value && !isMutedByPrivacyShield) {
                        scheduleWakeWordRestart(450L)
                    }
                }
            }
        }
    }

    private fun playPcmAudio(pcmBytes: ByteArray, sampleRateHz: Int) {
        val minBuf = AudioTrack.getMinBufferSize(
            sampleRateHz,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(4096)

        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ASSISTANCE_NAVIGATION_GUIDANCE)
            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
            .build()

        val format = AudioFormat.Builder()
            .setSampleRate(sampleRateHz)
            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
            .build()

        val track = AudioTrack.Builder()
            .setAudioAttributes(attrs)
            .setAudioFormat(format)
            .setTransferMode(AudioTrack.MODE_STREAM)
            .setBufferSizeInBytes(minBuf)
            .build()

        activeAudioTrack = track
        try {
            track.play()
            var offset = 0
            val chunkSize = 2048
            while (offset < pcmBytes.size && _isSpeaking.value) {
                val toWrite = minOf(chunkSize, pcmBytes.size - offset)
                val written = track.write(pcmBytes, offset, toWrite)
                if (written <= 0) break

                // Compute subtle visual amplitude for orb shimmer while Gemini speaks
                if (toWrite >= 2) {
                    val sample = ((pcmBytes[offset + 1].toInt() shl 8) or (pcmBytes[offset].toInt() and 0xFF)).toShort()
                    _audioAmplitude.value = (abs(sample.toInt()) / 18000f).coerceIn(0.12f, 0.85f)
                }
                offset += written
            }
            track.stop()
        } finally {
            runCatching { track.release() }
            if (activeAudioTrack === track) activeAudioTrack = null
        }
    }

    private fun playEncodedAudio(bytes: ByteArray, mimeType: String) {
        val ext = when {
            mimeType.contains("wav") -> "wav"
            mimeType.contains("ogg") -> "ogg"
            else -> "mp3"
        }
        val tempFile = File.createTempFile("gemini_voice_", ".$ext", context.cacheDir)
        try {
            tempFile.writeBytes(bytes)
            val lock = Object()
            val player = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ASSISTANCE_NAVIGATION_GUIDANCE)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                setDataSource(tempFile.absolutePath)
                setOnCompletionListener {
                    synchronized(lock) { lock.notifyAll() }
                }
                setOnErrorListener { _, _, _ ->
                    synchronized(lock) { lock.notifyAll() }
                    true
                }
                prepare()
                start()
            }
            activeMediaPlayer = player
            synchronized(lock) {
                lock.wait(30_000L)
            }
            runCatching {
                if (player.isPlaying) player.stop()
                player.release()
            }
            if (activeMediaPlayer === player) activeMediaPlayer = null
        } finally {
            runCatching { tempFile.delete() }
        }
    }

    private fun speakViaFallbackTts(message: String) {
        if (!fallbackTtsReady || isMutedByPrivacyShield || message.isBlank()) return
        requestDuckingAudioFocus()
        val params = Bundle().apply {
            putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, 1.0f)
        }
        fallbackTts?.speak(message, TextToSpeech.QUEUE_FLUSH, params, UUID.randomUUID().toString())
    }

    fun stopSpeaking() {
        speechJob?.cancel()
        speechJob = null
        _isSpeaking.value = false
        _audioAmplitude.value = 0f
        runCatching {
            activeAudioTrack?.pause()
            activeAudioTrack?.flush()
            activeAudioTrack?.release()
        }
        activeAudioTrack = null
        runCatching {
            if (activeMediaPlayer?.isPlaying == true) activeMediaPlayer?.stop()
            activeMediaPlayer?.release()
        }
        activeMediaPlayer = null
        runCatching { fallbackTts?.stop() }
        abandonAudioFocus()
    }

    private fun requestDuckingAudioFocus() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val attrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ASSISTANCE_NAVIGATION_GUIDANCE)
                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                .build()
            val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                .setAudioAttributes(attrs)
                .setAcceptsDelayedFocusGain(false)
                .build()
            activeFocusRequest = req
            audioManager.requestAudioFocus(req)
        } else {
            @Suppress("DEPRECATION")
            audioManager.requestAudioFocus(
                null,
                AudioManager.STREAM_MUSIC,
                AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK
            )
        }
    }

    private fun abandonAudioFocus() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            activeFocusRequest?.let { audioManager.abandonAudioFocusRequest(it) }
        } else {
            @Suppress("DEPRECATION")
            audioManager.abandonAudioFocus(null)
        }
    }

    fun release() {
        cancelPendingWakeRestart()
        stopSpeaking()
        speechScope.cancel()
        mainHandler.post {
            runCatching { speechRecognizer?.destroy() }
        }
        speechRecognizer = null
        echoCanceler?.release()
        noiseSuppressor?.release()
        mediaSession?.release()
        mediaSession = null
        fallbackTts?.shutdown()
        fallbackTts = null
    }
}
