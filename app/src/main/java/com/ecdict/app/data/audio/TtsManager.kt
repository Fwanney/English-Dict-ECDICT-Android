package com.ecdict.app.data.audio

import android.content.Context
import android.content.Intent
import android.media.MediaPlayer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale
import kotlin.concurrent.thread

enum class Accent(val locale: Locale, val displayName: String) {
    US(Locale.US, "美式发音"),
    UK(Locale.UK, "英式发音")
}

enum class TtsError(val message: String) {
    ENGINE_NOT_AVAILABLE("本地语音引擎不可用，将使用在线发音"),
    DATA_MISSING("缺少英文语音数据"),
    INIT_FAILED("语音引擎初始化失败"),
    SYNTHESIS_FAILED("语音合成失败"),
    NETWORK_ERROR("网络连接失败，无法获取在线发音")
}

class TtsManager(private val context: Context) {

    private var tts: TextToSpeech? = null
    private var mediaPlayer: MediaPlayer? = null
    private val audioDir = File(context.filesDir, "audio")
    private var initDone = false
    private var useLocalEngine = false

    var lastError: TtsError? = null
        private set

    val isInitialized: Boolean get() = initDone
    val isUsingLocal: Boolean get() = useLocalEngine

    // Known TTS engine packages to try
    private val engineCandidates = listOf(
        null,                              // default engine first
        "com.google.android.tts",          // Google TTS
        "com.svox.pico",                   // Pico TTS
        "com.svox.pico.voice.eng.usa",     // Pico US English
        "com.iflytek.speechcloud"          // iFlytek (Xiaomi/etc)
    )

    fun init(accent: Accent, onReady: (Boolean, TtsError?) -> Unit) {
        if (initDone && tts != null) {
            tts?.language = accent.locale
            onReady(true, null)
            return
        }

        audioDir.mkdirs()
        tryLocalEngine(accent, 0, onReady)
    }

    private fun tryLocalEngine(accent: Accent, index: Int, onReady: (Boolean, TtsError?) -> Unit) {
        if (index >= engineCandidates.size) {
            // All local engines failed, switch to network-only mode
            Log.w(TAG, "All local TTS engines failed, using network fallback")
            lastError = TtsError.ENGINE_NOT_AVAILABLE
            initDone = true
            useLocalEngine = false
            onReady(true, null) // true = ready (via network), null error = just a notice
            return
        }

        val enginePackage = engineCandidates[index]
        tts?.shutdown()

        tts = if (enginePackage != null) {
            TextToSpeech(context, { status -> onEngineInit(status, accent, index, onReady) }, enginePackage)
        } else {
            TextToSpeech(context) { status -> onEngineInit(status, accent, index, onReady) }
        }
    }

    private fun onEngineInit(status: Int, accent: Accent, index: Int, onReady: (Boolean, TtsError?) -> Unit) {
        if (status == TextToSpeech.SUCCESS) {
            val result = tts?.setLanguage(accent.locale)
            if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                Log.w(TAG, "Engine ${engineCandidates[index]} lacks English data")
                tryLocalEngine(accent, index + 1, onReady)
            } else {
                initDone = true
                useLocalEngine = true
                lastError = null
                Log.d(TAG, "Local TTS ready via ${engineCandidates[index] ?: "default"}")
                onReady(true, null)
            }
        } else {
            Log.w(TAG, "Engine ${engineCandidates[index] ?: "default"} failed with status=$status")
            tryLocalEngine(accent, index + 1, onReady)
        }
    }

    fun getInstallIntent(): Intent? {
        return try {
            val installIntent = Intent(TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA)
            context.packageManager.resolveActivity(installIntent, 0)?.let { installIntent }
        } catch (e: Exception) {
            null
        }
    }

    fun play(
        word: String,
        accent: Accent,
        onStart: () -> Unit,
        onDone: () -> Unit,
        onError: (String) -> Unit
    ) {
        if (!initDone) {
            onError("语音引擎未就绪")
            return
        }

        val safeWord = word.lowercase().trim()
        val cacheFile = File(audioDir, "${safeWord}_${accent.name}.wav")

        if (cacheFile.exists() && cacheFile.length() > 0) {
            Log.d(TAG, "Playing from cache: $safeWord")
            playFromFile(cacheFile, onStart, onDone, onError)
            return
        }

        if (useLocalEngine && tts != null) {
            tts?.language = accent.locale
            Log.d(TAG, "Local synthesis: $safeWord")
            synthesizeLocal(safeWord, cacheFile, onStart, onDone, onError)
        } else {
            Log.d(TAG, "Network fetch: $safeWord")
            fetchFromNetwork(safeWord, accent, cacheFile, onStart, onDone, onError)
        }
    }

    private fun synthesizeLocal(
        word: String,
        cacheFile: File,
        onStart: () -> Unit,
        onDone: () -> Unit,
        onError: (String) -> Unit
    ) {
        val ttsEngine = tts ?: run { onError("本地引擎不可用"); return }

        ttsEngine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {}
            override fun onDone(utteranceId: String?) {
                ttsEngine.setOnUtteranceProgressListener(null)
                if (cacheFile.exists() && cacheFile.length() > 0) {
                    playFromFile(cacheFile, onStart, onDone, onError)
                } else {
                    onError("语音合成失败")
                }
            }
            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
                ttsEngine.setOnUtteranceProgressListener(null)
                cacheFile.delete()
                onError("语音合成失败")
            }
            override fun onError(utteranceId: String?, errorCode: Int) {
                ttsEngine.setOnUtteranceProgressListener(null)
                cacheFile.delete()
                onError("语音合成失败")
            }
            override fun onStop(utteranceId: String?, interrupted: Boolean) {}
        })

        val result = ttsEngine.synthesizeToFile(word, null, cacheFile, UTTERANCE_ID)
        if (result != TextToSpeech.SUCCESS) {
            ttsEngine.setOnUtteranceProgressListener(null)
            cacheFile.delete()
            onError("语音合成失败")
        }
    }

    // Network TTS endpoints — ordered by priority
    private fun buildTtsUrls(word: String, accent: Accent): List<String> {
        val encoded = URLEncoder.encode(word, "UTF-8")
        val youdaoType = if (accent == Accent.UK) "0" else "1" // 0=UK, 1=US
        val googleLang = if (accent == Accent.UK) "en-GB" else "en"

        return listOf(
            // Youdao — works in China, no API key needed
            "https://dict.youdao.com/dictvoice?audio=$encoded&type=$youdaoType",
            // Google Translate — fallback for non-China users
            "https://translate.google.com/translate_tts?ie=UTF-8&client=tw-ob&tl=$googleLang&q=$encoded"
        )
    }

    private fun fetchFromNetwork(
        word: String,
        accent: Accent,
        cacheFile: File,
        onStart: () -> Unit,
        onDone: () -> Unit,
        onError: (String) -> Unit
    ) {
        thread {
            val urls = buildTtsUrls(word, accent)
            var lastError: String? = null

            for ((index, urlStr) in urls.withIndex()) {
                try {
                    Log.d(TAG, "Trying endpoint ${index + 1}/${urls.size}: ${urlStr.take(50)}...")
                    val conn = URL(urlStr).openConnection() as HttpURLConnection
                    conn.requestMethod = "GET"
                    conn.connectTimeout = 5000
                    conn.readTimeout = 10000
                    conn.setRequestProperty("User-Agent", "Mozilla/5.0")

                    val responseCode = conn.responseCode
                    if (responseCode != 200) {
                        Log.w(TAG, "Endpoint ${index + 1} returned HTTP $responseCode")
                        conn.disconnect()
                        lastError = "HTTP $responseCode"
                        continue
                    }

                    val tempFile = File(cacheFile.absolutePath + ".tmp")
                    conn.inputStream.use { input ->
                        FileOutputStream(tempFile).use { output ->
                            input.copyTo(output)
                        }
                    }
                    conn.disconnect()

                    if (tempFile.length() in 256..2_000_000) {
                        tempFile.renameTo(cacheFile)
                        Log.d(TAG, "Audio saved via endpoint ${index + 1}: ${cacheFile.length()} bytes")
                        playFromFile(cacheFile, onStart, onDone, onError)
                        return@thread
                    } else {
                        Log.w(TAG, "Endpoint ${index + 1} returned ${tempFile.length()} bytes (bad)")
                        tempFile.delete()
                        lastError = "empty response"
                    }
                } catch (e: Exception) {
                    Log.w(TAG, "Endpoint ${index + 1} error: ${e.message}")
                    lastError = e.message
                }
            }

            Log.e(TAG, "All endpoints failed, last error: $lastError")
            cacheFile.delete()
            onError("在线发音服务不可用，请检查网络后重试")
        }
    }

    private fun playFromFile(
        file: File,
        onStart: () -> Unit,
        onDone: () -> Unit,
        onError: (String) -> Unit
    ) {
        try {
            mediaPlayer?.release()
            mediaPlayer = MediaPlayer().apply {
                setDataSource(file.absolutePath)
                setOnPreparedListener { start(); onStart() }
                setOnCompletionListener { onDone() }
                setOnErrorListener { _, _, _ -> onError("播放失败"); true }
                prepareAsync()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Playback error: ${file.name}", e)
            file.delete()
            onError("播放失败")
        }
    }

    fun stop() {
        mediaPlayer?.apply { if (isPlaying) stop(); release() }
        mediaPlayer = null
        tts?.stop()
    }

    fun shutdown() {
        stop()
        tts?.shutdown()
        tts = null
        initDone = false
        useLocalEngine = false
    }

    companion object {
        private const val TAG = "TtsManager"
        private const val UTTERANCE_ID = "ecdict_tts"
    }
}
