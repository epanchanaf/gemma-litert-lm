package com.sdkecuador.litertaiedge.ui

import android.content.Intent
import android.speech.RecognitionSupport
import android.speech.RecognitionSupportCallback
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Test
import org.junit.runner.RunWith
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

@RunWith(AndroidJUnit4::class)
class VoiceAvailabilityTest {
    @Test fun reportOnDeviceRecognizer() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        val available = SpeechRecognizer.isOnDeviceRecognitionAvailable(context)
        Log.i("LibraryVoiceEval", "onDeviceRecognizerAvailable=$available")
        if (!available) return
        val done = CountDownLatch(1)
        lateinit var recognizer: SpeechRecognizer
        instrumentation.runOnMainSync {
            recognizer = SpeechRecognizer.createOnDeviceSpeechRecognizer(context)
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "es-ES")
            }
            recognizer.checkRecognitionSupport(intent, context.mainExecutor, object : RecognitionSupportCallback {
                override fun onSupportResult(support: RecognitionSupport) {
                    Log.i("LibraryVoiceEval", "installed=${support.installedOnDeviceLanguages} pending=${support.pendingOnDeviceLanguages} supported=${support.supportedOnDeviceLanguages}")
                    done.countDown()
                }
                override fun onError(error: Int) { Log.i("LibraryVoiceEval", "supportError=$error"); done.countDown() }
            })
        }
        done.await(10, TimeUnit.SECONDS)
        instrumentation.runOnMainSync { recognizer.destroy() }
    }
}
