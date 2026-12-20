package com.mogador.app

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.provider.AlarmClock
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.webkit.WebView
import java.util.Locale

/**
 * モガドール端末アプリ。
 * ブラウザ版(display v59)の機能を全部入り:
 * 表示(WebView) / 会話モード / 常時待受 / 音声認識・読み上げ /
 * 家電操作(SwitchBot) / アラーム / 履歴・ステータス
 */
class MainActivity : Activity(), TextToSpeech.OnInitListener {
    private lateinit var tts: TextToSpeech
    private var recognizer: SpeechRecognizer? = null
    var conversationMode = true   // ON: 呼びかけなしで会話 / OFF: 家電と呼びかけのみ
    var alwaysListening = false
    private var speakingUntil = 0L
    private var lastSpoken = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val web = WebView(this).apply {
            settings.javaScriptEnabled = true
            loadUrl("http://127.0.0.1:8765/display.html")
        }
        setContentView(web)
        tts = TextToSpeech(this, this)
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) tts.language = Locale.JAPANESE
    }

    fun speak(text: String) {
        lastSpoken = text
        speakingUntil = System.currentTimeMillis() + text.length * 320L
        tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "mogador")
    }

    fun setAlarm(hour: Int, minute: Int, label: String) {
        startActivity(Intent(AlarmClock.ACTION_SET_ALARM).apply {
            putExtra(AlarmClock.EXTRA_HOUR, hour)
            putExtra(AlarmClock.EXTRA_MINUTES, minute)
            putExtra(AlarmClock.EXTRA_MESSAGE, label)
            putExtra(AlarmClock.EXTRA_SKIP_UI, true)
        })
    }

    fun startListening() {
        if (recognizer == null) {
            recognizer = SpeechRecognizer.createSpeechRecognizer(this).apply {
                setRecognitionListener(object : RecognitionListener {
                    override fun onResults(results: Bundle) {
                        val texts = results.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        val t = texts?.firstOrNull()?.trim().orEmpty()
                        if (t.isNotEmpty()) onHeard(t)
                        if (alwaysListening) startListening()
                    }
                    override fun onError(error: Int) { if (alwaysListening) startListening() }
                    override fun onReadyForSpeech(params: Bundle?) {}
                    override fun onBeginningOfSpeech() {}
                    override fun onRmsChanged(rmsdB: Float) {}
                    override fun onBufferReceived(buffer: ByteArray?) {}
                    override fun onEndOfSpeech() {}
                    override fun onPartialResults(partialResults: Bundle?) {}
                    override fun onEvent(eventType: Int, params: Bundle?) {}
                })
            }
        }
        recognizer?.startListening(Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ja-JP")
        })
    }

    private fun onHeard(t: String) {
        // 自分の声の誤拾い対策
        if (System.currentTimeMillis() < speakingUntil) return
        if (lastSpoken.isNotEmpty() && t.length >= 12 && lastSpoken.contains(t.take(12))) return
        val appliance = Regex("(ライト2|ライト|電気|エアコン|扇風機).*(つけて|消して|暖房|冷房|除湿)").containsMatchIn(t)
        val wake = Regex("^(モガドール|モガちゃん|おばちゃん|赤ちゃん|岡ちゃん|わかちゃん|もこちゃん)").containsMatchIn(t)
        if (!conversationMode && !appliance && !wake) return
        // TODO: 家電はSwitchBot APIへ即時、それ以外はモガドール本体へ送って文脈で答える
    }
}
