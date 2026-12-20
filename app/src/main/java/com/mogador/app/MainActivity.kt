package com.mogador.app

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.provider.AlarmClock
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import android.widget.TextView
import java.util.Locale

/** モガドール端末アプリ土台。表示・音声・アラームの入口。 */
class MainActivity : Activity(), TextToSpeech.OnInitListener {
    private lateinit var tts: TextToSpeech
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val tv = TextView(this).apply { text = "モガドールだよぉ、指揮官。"; textSize = 24f }
        setContentView(tv)
        tts = TextToSpeech(this, this)
    }
    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) tts.language = Locale.JAPANESE
    }
    fun speak(text: String) { tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "mogador") }
    fun setAlarm(hour: Int, minute: Int, label: String) {
        val i = Intent(AlarmClock.ACTION_SET_ALARM).apply {
            putExtra(AlarmClock.EXTRA_HOUR, hour)
            putExtra(AlarmClock.EXTRA_MINUTES, minute)
            putExtra(AlarmClock.EXTRA_MESSAGE, label)
            putExtra(AlarmClock.EXTRA_SKIP_UI, true)
        }
        startActivity(i)
    }
}
