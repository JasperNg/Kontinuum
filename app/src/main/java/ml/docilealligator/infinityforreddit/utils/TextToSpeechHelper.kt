package ml.docilealligator.infinityforreddit.utils

import android.content.Context
import android.speech.tts.TextToSpeech
import android.widget.Toast
import java.util.Locale
import ml.docilealligator.infinityforreddit.R

class TextToSpeechHelper {
    private val context: Context
    private var tts: TextToSpeech? = null
    private var initialized = false
    private var pendingText: String? = null
    // Bumped by shutdown(), so a late onInit from an engine that was already released is ignored.
    private var generation = 0

    constructor(context: Context) {
        this.context = context.applicationContext
    }

    private fun initIfNeeded() {
        if (tts != null) {
            return
        }
        val initGeneration = generation
        // When no engine is usable, TextToSpeech reports ERROR from inside its constructor, before
        // tts is assigned. onInit then shuts down this generation, and the engine is dropped here.
        val engine = TextToSpeech(context, { status -> onInit(initGeneration, status) })
        if (initGeneration == generation) {
            tts = engine
        } else {
            engine.shutdown()
        }
    }

    private fun onInit(initGeneration: Int, status: Int) {
        if (initGeneration != generation) {
            // shut down before init completed
            return
        }
        val engine = tts
        if (status != TextToSpeech.SUCCESS || engine == null || !setUsableLanguage(engine)) {
            // No usable engine or voice. Release it so the next tap tries again, e.g. after one is
            // installed or its voice data is downloaded.
            shutdown()
            Toast.makeText(context, R.string.tts_not_available, Toast.LENGTH_SHORT).show()
            return
        }
        initialized = true
        val text = pendingText
        pendingText = null
        if (text != null) {
            speak(text)
        }
    }

    fun speak(text: String?) {
        if (text == null || text.isEmpty()) {
            return
        }
        if (initialized && tts != null) {
            tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "readAloud")
            return
        }
        // Queued before initIfNeeded(), which clears it again if init fails synchronously.
        pendingText = text
        initIfNeeded()
    }

    fun stop() {
        pendingText = null
        if (tts != null) {
            tts?.stop()
        }
    }

    fun isSpeaking(): Boolean = pendingText != null || tts?.isSpeaking == true

    fun shutdown() {
        pendingText = null
        generation++
        initialized = false
        if (tts != null) {
            tts?.stop()
            tts?.shutdown()
            tts = null
        }
    }

    companion object {
        // False when the engine has no voice for the default locale or for US English, e.g. before
        // its voice data has been downloaded. Speaking then would be silent.
        @JvmStatic
        private fun setUsableLanguage(engine: TextToSpeech): Boolean {
            var result = engine.setLanguage(Locale.getDefault())
            if (isLanguageUsable(result)) {
                return true
            }
            result = engine.setLanguage(Locale.US)
            return isLanguageUsable(result)
        }

        @JvmStatic
        private fun isLanguageUsable(setLanguageResult: Int): Boolean {
            return setLanguageResult != TextToSpeech.LANG_MISSING_DATA &&
                setLanguageResult != TextToSpeech.LANG_NOT_SUPPORTED
        }
    }
}
