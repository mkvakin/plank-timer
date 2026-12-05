package com.mkvakin.planktimer

import android.app.Activity
import android.app.AlertDialog
import android.content.Context
import android.content.SharedPreferences
import android.media.AudioManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.view.WindowManager
import android.widget.Button
import android.widget.NumberPicker
import android.widget.TextView
import android.widget.Toast
import java.util.Locale

/**
 * The whole app. When the app opens, the screen counts 5, 4, 3, 2, 1 while the
 * person gets into position, and then the plank countdown starts. A voice
 * announces the time left every 30 seconds and says "Done" at the end. The app
 * then closes itself. The screen stays on for the whole plank.
 */
class MainActivity : Activity(), TextToSpeech.OnInitListener {

    private val handler = Handler(Looper.getMainLooper())
    private lateinit var tts: TextToSpeech
    private var ttsReady = false
    private var wakeLock: PowerManager.WakeLock? = null

    private lateinit var statusView: TextView
    private lateinit var timeView: TextView
    private lateinit var actionButton: Button

    // Opening the settings cancels the automatic start that waits for the voice.
    private var autoStart = true
    private var running = false
    // SystemClock.elapsedRealtime() at which the lead-in ends and the plank starts.
    private var leadInEndAt = 0L
    // SystemClock.elapsedRealtime() at which the plank ends.
    private var endAt = 0L
    // Seconds left at which the next announcement is due; 0 means none is left.
    private var nextMark = 0

    private val leadInTick = object : Runnable {
        override fun run() {
            val leftMs = leadInEndAt - SystemClock.elapsedRealtime()
            if (leftMs <= 0) {
                startCountdown()
                return
            }
            timeView.text = ((leftMs + 999) / 1000).toString()
            handler.postDelayed(this, TICK_MS)
        }
    }

    private val tick = object : Runnable {
        override fun run() {
            val leftMs = endAt - SystemClock.elapsedRealtime()
            if (leftMs <= 0) {
                finishPlank()
                return
            }
            showTime(((leftMs + 999) / 1000).toInt())
            if (nextMark > 0 && leftMs <= nextMark * 1000L) {
                speak(describe(nextMark) + " left", UTTERANCE_MARK)
                nextMark -= STEP_SECONDS
            }
            handler.postDelayed(this, TICK_MS)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        volumeControlStream = AudioManager.STREAM_MUSIC

        statusView = findViewById(R.id.status)
        timeView = findViewById(R.id.time)
        actionButton = findViewById(R.id.action)
        findViewById<Button>(R.id.settings).setOnClickListener { openSettings() }
        actionButton.setOnClickListener { if (running) finishAndRemoveTask() else startPlank() }

        statusView.setText(R.string.status_get_ready)
        timeView.text = LEAD_IN_SECONDS.toString()
        tts = TextToSpeech(this, this)
    }

    override fun onInit(status: Int) {
        ttsReady = status == TextToSpeech.SUCCESS
        if (ttsReady) {
            tts.setLanguage(Locale.US)
            tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {}

                override fun onDone(utteranceId: String?) {
                    if (utteranceId == UTTERANCE_DONE) runOnUiThread { finishAndRemoveTask() }
                }

                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                    onDone(utteranceId)
                }
            })
        } else {
            Toast.makeText(this, R.string.tts_unavailable, Toast.LENGTH_LONG).show()
        }
        if (autoStart) startPlank()
    }

    override fun onDestroy() {
        stopPlank()
        tts.shutdown()
        super.onDestroy()
    }

    // Gives the person a few seconds to get into position before the plank time starts.
    private fun startPlank() {
        running = true
        leadInEndAt = SystemClock.elapsedRealtime() + LEAD_IN_SECONDS * 1000L
        statusView.setText(R.string.status_get_ready)
        actionButton.setText(R.string.stop)
        acquireWakeLock(LEAD_IN_SECONDS + durationSeconds())
        handler.post(leadInTick)
    }

    private fun startCountdown() {
        val total = durationSeconds()
        endAt = SystemClock.elapsedRealtime() + total * 1000L
        nextMark = (total - 1) / STEP_SECONDS * STEP_SECONDS
        statusView.setText(R.string.status_running)
        speak(describe(total) + ". Go.", UTTERANCE_MARK)
        handler.post(tick)
    }

    private fun stopPlank() {
        running = false
        handler.removeCallbacks(leadInTick)
        handler.removeCallbacks(tick)
        if (ttsReady) tts.stop()
        releaseWakeLock()
    }

    private fun finishPlank() {
        stopPlank()
        showTime(0)
        statusView.setText(R.string.status_done)
        actionButton.isEnabled = false
        // The app closes when the voice finishes saying "Done" (see onInit).
        if (ttsReady) speak("Done.", UTTERANCE_DONE) else finishAndRemoveTask()
    }

    private fun openSettings() {
        autoStart = false
        stopPlank()
        statusView.setText(R.string.status_ready)
        actionButton.setText(R.string.start)
        actionButton.isEnabled = true
        showTime(durationSeconds())

        val picker = NumberPicker(this).apply {
            minValue = 1
            maxValue = MAX_STEPS
            displayedValues = Array(MAX_STEPS) { formatTime((it + 1) * STEP_SECONDS) }
            value = durationSeconds() / STEP_SECONDS
            wrapSelectorWheel = false
        }
        AlertDialog.Builder(this)
            .setTitle(R.string.duration_title)
            .setView(picker)
            .setPositiveButton(android.R.string.ok) { _, _ ->
                prefs().edit().putInt(KEY_DURATION, picker.value * STEP_SECONDS).apply()
                showTime(durationSeconds())
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun speak(text: String, utteranceId: String) {
        if (ttsReady) tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
    }

    // A partial wake lock keeps the countdown going if the screen is switched off by accident.
    private fun acquireWakeLock(seconds: Int) {
        releaseWakeLock()
        val powerManager = getSystemService(Context.POWER_SERVICE) as PowerManager
        wakeLock = powerManager.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "planktimer:countdown").apply {
            acquire(seconds * 1000L + WAKE_LOCK_GRACE_MS)
        }
    }

    private fun releaseWakeLock() {
        wakeLock?.let { if (it.isHeld) it.release() }
        wakeLock = null
    }

    private fun showTime(seconds: Int) {
        timeView.text = formatTime(seconds)
    }

    private fun prefs(): SharedPreferences = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private fun durationSeconds(): Int {
        val saved = prefs().getInt(KEY_DURATION, DEFAULT_SECONDS)
        return (saved / STEP_SECONDS).coerceIn(1, MAX_STEPS) * STEP_SECONDS
    }

    private fun formatTime(seconds: Int): String =
        String.format(Locale.US, "%d:%02d", seconds / 60, seconds % 60)

    /** Turns 90 into "1 and a half minutes", 60 into "1 minute" and 30 into "30 seconds". */
    private fun describe(seconds: Int): String {
        val minutes = seconds / 60
        val half = seconds % 60 == 30
        return when {
            minutes == 0 -> "$seconds seconds"
            half -> "$minutes and a half minutes"
            minutes == 1 -> "1 minute"
            else -> "$minutes minutes"
        }
    }

    companion object {
        private const val PREFS_NAME = "plank"
        private const val KEY_DURATION = "duration_seconds"
        private const val DEFAULT_SECONDS = 120
        private const val LEAD_IN_SECONDS = 5
        private const val STEP_SECONDS = 30
        // The settings offer 30 seconds to 10 minutes in 30-second steps.
        private const val MAX_STEPS = 20
        private const val TICK_MS = 200L
        private const val WAKE_LOCK_GRACE_MS = 60_000L
        private const val UTTERANCE_MARK = "mark"
        private const val UTTERANCE_DONE = "done"
    }
}
