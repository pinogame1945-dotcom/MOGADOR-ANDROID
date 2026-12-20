package com.mogador.app

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.AlarmClock
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.webkit.WebView
import android.webkit.WebViewClient
import android.webkit.WebResourceRequest
import android.net.Uri
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature
import androidx.webkit.JavaScriptReplyProxy
import org.json.JSONObject
import java.util.Locale

class MainActivity : Activity(), TextToSpeech.OnInitListener {
    private lateinit var web: WebView
    private lateinit var tts: TextToSpeech
    private val handler = Handler(Looper.getMainLooper())
    private var recognizer: SpeechRecognizer? = null
    private var reply: JavaScriptReplyProxy? = null
    private var conversationMode = true
    private var alwaysListening = false
    private var active = false
    private var foreground = false
    private var speaking = false
    private var ttsReady = false
    private var pending = false
    private var permissionPending = false
    private var utterance = 0L
    private val retry = Runnable { startListening() }

    private fun trusted(uri: Uri): Boolean =
        uri.scheme == "http" && uri.host == "127.0.0.1" && uri.port == 8765

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        web = WebView(this).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.allowFileAccess = false
            settings.allowContentAccess = false
            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean =
                    request.isForMainFrame && !trusted(request.url)
                override fun onPageStarted(view: WebView, url: String?, favicon: android.graphics.Bitmap?) {
                    reply = null
                    alwaysListening = false
                    pending = false
                    stopListening()
                }
            }
        }
        setContentView(web)
        tts = TextToSpeech(this, this)
        if (WebViewFeature.isFeatureSupported(WebViewFeature.WEB_MESSAGE_LISTENER)) {
            WebViewCompat.addWebMessageListener(web, "MogadorNative",
                setOf("http://127.0.0.1:8765")) { _, message, origin, mainFrame, proxy ->
                if (mainFrame && trusted(origin)) {
                    reply = proxy
                    try { command(JSONObject(message.data ?: "")) }
                    catch (_: Exception) { emit("error", "invalid_command") }
                }
            }
        }
        web.loadUrl("http://127.0.0.1:8765/display.html")
    }

    private fun emit(type: String, value: String = "") {
        val data = JSONObject().put("type", type).put("value", value)
            .put("conversationMode", conversationMode).put("alwaysListening", alwaysListening)
        try { reply?.postMessage(data.toString()) } catch (_: Exception) { reply = null }
    }

    private fun command(data: JSONObject) {
        when (data.optString("type")) {
            "hello" -> emit("state")
            "conversationMode" -> { conversationMode = data.getBoolean("enabled"); emit("state") }
            "alwaysListening" -> {
                alwaysListening = data.getBoolean("enabled")
                if (alwaysListening) startListening() else { pending = false; stopListening() }
                emit("state")
            }
            "start" -> startListening()
            "stop" -> { alwaysListening = false; pending = false; stopListening(); emit("state") }
            "speak" -> speak(data.getString("text").take(4000))
            else -> emit("error", "unknown_command")
        }
    }

    override fun onResume() {
        super.onResume()
        foreground = true
        if (alwaysListening) scheduleRetry(300)
    }

    override fun onPause() {
        foreground = false
        pending = false
        stopListening()
        super.onPause()
    }

    private fun stopListening() {
        handler.removeCallbacks(retry)
        active = false
        recognizer?.destroy()
        recognizer = null
    }

    private fun scheduleRetry(delay: Long) {
        handler.removeCallbacks(retry)
        if (alwaysListening && foreground && !speaking) handler.postDelayed(retry, delay)
    }

    private fun startListening() {
        if (!foreground || speaking || active) return
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            pending = true
            if (!permissionPending) {
                permissionPending = true
                requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), 100)
            }
            return
        }
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            alwaysListening = false
            emit("error", "recognizer_unavailable")
            return
        }
        if (recognizer == null) {
            val engine = SpeechRecognizer.createSpeechRecognizer(this)
            recognizer = engine
            engine.setRecognitionListener(object : RecognitionListener {
                override fun onResults(results: Bundle) {
                    if (recognizer !== engine || !active) return
                    active = false
                    val text = results.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull()?.trim().orEmpty()
                    if (text.isNotEmpty() && !speaking) emit("result", text)
                    emit("idle")
                    scheduleRetry(400)
                }
                override fun onError(error: Int) {
                    if (recognizer !== engine || !active) return
                    active = false
                    emit("error", error.toString())
                    if (error == SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS) {
                        alwaysListening = false
                        emit("state")
                    } else scheduleRetry(if (error == SpeechRecognizer.ERROR_NO_MATCH ||
                        error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT) 600 else 2500)
                }
                override fun onReadyForSpeech(params: Bundle?) { if (recognizer === engine) emit("listening") }
                override fun onBeginningOfSpeech() {}
                override fun onRmsChanged(rmsdB: Float) {}
                override fun onBufferReceived(buffer: ByteArray?) {}
                override fun onEndOfSpeech() {}
                override fun onPartialResults(partialResults: Bundle?) {}
                override fun onEvent(eventType: Int, params: Bundle?) {}
            })
        }
        active = true
        try {
            recognizer?.startListening(Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ja-JP")
            })
        } catch (_: Exception) {
            stopListening()
            emit("error", "start_failed")
            scheduleRetry(2500)
        }
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode != 100) return
        permissionPending = false
        val requested = pending
        pending = false
        if (grantResults.firstOrNull() == PackageManager.PERMISSION_GRANTED) {
            if (requested || alwaysListening) handler.post { startListening() }
        } else {
            alwaysListening = false
            emit("error", "microphone_denied")
        }
    }

    override fun onInit(status: Int) {
        if (status != TextToSpeech.SUCCESS) return
        ttsReady = tts.setLanguage(Locale.JAPANESE) >= 0
        tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(id: String?) {}
            override fun onDone(id: String?) { finishSpeech(id) }
            override fun onError(id: String?) { finishSpeech(id) }
        })
    }

    private fun finishSpeech(id: String?) {
        handler.post {
            if (id != utterance.toString()) return@post
            speaking = false
            emit("idle")
            scheduleRetry(700)
        }
    }

    fun speak(text: String) {
        if (!ttsReady || text.isBlank()) { emit("error", "tts_unavailable"); return }
        stopListening()
        speaking = true
        utterance++
        emit("speaking")
        val id = utterance.toString()
        if (tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, id) == TextToSpeech.ERROR) finishSpeech(id)
    }

    fun setAlarm(hour: Int, minute: Int, label: String) {
        startActivity(Intent(AlarmClock.ACTION_SET_ALARM).apply {
            putExtra(AlarmClock.EXTRA_HOUR, hour)
            putExtra(AlarmClock.EXTRA_MINUTES, minute)
            putExtra(AlarmClock.EXTRA_MESSAGE, label)
            putExtra(AlarmClock.EXTRA_SKIP_UI, true)
        })
    }

    override fun onDestroy() {
        foreground = false
        stopListening()
        handler.removeCallbacksAndMessages(null)
        tts.stop()
        tts.shutdown()
        reply = null
        web.destroy()
        super.onDestroy()
    }
}
