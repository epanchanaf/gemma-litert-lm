package com.sdkecuador.litertaiedge.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.ModelDownloadListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import java.util.Locale

@Composable
internal fun VoiceInput(
    onTranscript: (String) -> Unit,
    autoSubmit: Boolean = false,
    onStart: () -> Unit = {},
    onPartialTranscript: (String) -> Unit = {},
    onFinished: () -> Unit = {},
    control: @Composable ((listening: Boolean, stopping: Boolean, onClick: () -> Unit) -> Unit)? = null,
) {
    val context = LocalContext.current
    val latestTranscript by rememberUpdatedState(onTranscript)
    val latestStart by rememberUpdatedState(onStart)
    val latestPartial by rememberUpdatedState(onPartialTranscript)
    val latestFinished by rememberUpdatedState(onFinished)
    var listening by remember { mutableStateOf(false) }
    var activeSegment by remember { mutableStateOf(false) }
    var stopping by remember { mutableStateOf(false) }
    var committed by remember { mutableStateOf("") }
    var partial by remember { mutableStateOf("") }
    val handler = remember { Handler(Looper.getMainLooper()) }
    var status by remember { mutableStateOf<String?>(null) }
    var needsLanguage by remember { mutableStateOf(false) }
    var downloading by remember { mutableStateOf(false) }
    val recognizer = remember {
        if (SpeechRecognizer.isOnDeviceRecognitionAvailable(context)) SpeechRecognizer.createOnDeviceSpeechRecognizer(context) else null
    }
    fun recognitionIntent() = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
        putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.forLanguageTag("es-ES").toLanguageTag())
        putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
        putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
    }
    fun joinText(first: String, second: String) = listOf(first.trim(), second.trim())
        .filter { it.isNotEmpty() }.joinToString(" ")
    fun finish(send: Boolean) {
        handler.removeCallbacksAndMessages(null)
        val result = joinText(committed, partial)
        listening = false
        activeSegment = false
        stopping = false
        latestFinished()
        if (send && result.isNotBlank()) {
            latestTranscript(result)
            status = if (autoSubmit) "Instrucción enviada." else "Revisa el texto reconocido antes de enviarlo."
        } else if (send) status = "No se detectaron palabras; inténtalo otra vez."
    }
    fun startSegment() {
        if (!listening || stopping || recognizer == null) return
        try {
            activeSegment = true
            recognizer.startListening(recognitionIntent())
        } catch (e: Exception) {
            finish(false)
            status = "No se pudo continuar el dictado: ${e.localizedMessage}. El texto reconocido permanece en la caja."
        }
    }
    fun scheduleSegment() {
        status = "Puedes continuar hablando. Pulsa Terminar dictado al finalizar."
        handler.postDelayed({ startSegment() }, 250L)
    }
    DisposableEffect(recognizer) {
        recognizer?.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) { status = if (autoSubmit) "Te escucho. Pulsa Terminar dictado al finalizar." else "Te escucho…" }
            override fun onBeginningOfSpeech() { }
            override fun onRmsChanged(rmsdB: Float) { }
            override fun onBufferReceived(buffer: ByteArray?) { }
            override fun onEndOfSpeech() { status = "Procesando voz…" }
            override fun onError(error: Int) {
                activeSegment = false
                if (stopping && (error == SpeechRecognizer.ERROR_NO_MATCH || error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT)) { finish(true); return }
                if (autoSubmit && listening && (error == SpeechRecognizer.ERROR_NO_MATCH || error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT)) {
                    committed = joinText(committed, partial)
                    partial = ""
                    latestPartial(committed)
                    scheduleSegment()
                    return
                }
                finish(false)
                needsLanguage = error == SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE
                status = when (error) {
                    SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE -> "Falta el paquete de español para el dictado sin conexión. Descárgalo para continuar."
                    SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED -> "El servicio de voz no admite español sin conexión en este dispositivo."
                    SpeechRecognizer.ERROR_NO_MATCH, SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "No se detectaron palabras. Inténtalo de nuevo."
                    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Permite el acceso al micrófono para dictar."
                    else -> "No se pudo reconocer la voz localmente (código $error). El texto reconocido permanece en la caja."
                }
            }
            override fun onResults(results: Bundle?) {
                activeSegment = false
                val transcript = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                committed = joinText(committed, transcript?.takeIf { it.isNotBlank() } ?: partial)
                partial = ""
                latestPartial(committed)
                if (!autoSubmit || stopping) finish(true) else scheduleSegment()
            }
            override fun onPartialResults(partialResults: Bundle?) {
                partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()?.takeIf { it.isNotBlank() }?.let {
                        partial = it
                        latestPartial(joinText(committed, partial))
                    }
            }
            override fun onEvent(eventType: Int, params: Bundle?) { }
        })
        onDispose { handler.removeCallbacksAndMessages(null); recognizer?.cancel(); recognizer?.destroy() }
    }
    fun start() {
        if (recognizer == null) { status = "Este dispositivo no dispone de reconocimiento de voz local. Puedes escribir la petición."; return }
        committed = ""; partial = ""; stopping = false
        listening = true; needsLanguage = false; status = "Preparando micrófono…"
        latestStart()
        startSegment()
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) start() else status = "Se necesita permiso de micrófono para dictar. También puedes escribir."
    }
    val toggleListening: () -> Unit = {
        if (listening) {
            if (!stopping) {
                stopping = true
                handler.removeCallbacksAndMessages(null)
                if (activeSegment) {
                    status = "Finalizando dictado…"
                    recognizer?.stopListening()
                } else finish(true)
            }
        } else if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) start()
        else permission.launch(Manifest.permission.RECORD_AUDIO)
    }
    Column {
        if (control != null) control(listening, stopping, toggleListening)
        else OutlinedButton(onClick = toggleListening, enabled = !stopping) {
            Text(if (listening) "Terminar dictado" else "Dictar sin conexión")
        }
        status?.let { Text(it) }
        if (needsLanguage && recognizer != null) {
            OutlinedButton(enabled = !downloading, onClick = {
                try {
                    downloading = true
                    status = "Solicitando la descarga de español…"
                    recognizer.triggerModelDownload(recognitionIntent(), context.mainExecutor, object : ModelDownloadListener {
                        override fun onProgress(completedPercent: Int) { status = "Descargando español: $completedPercent %" }
                        override fun onSuccess() { downloading = false; needsLanguage = false; status = "Español disponible. Ya puedes dictar sin conexión." }
                        override fun onScheduled() { downloading = false; status = "La descarga quedó programada. Vuelve a intentar cuando termine." }
                        override fun onError(error: Int) { downloading = false; status = "No se pudo descargar español (código $error). Revisa la configuración de voz del dispositivo y tu conexión." }
                    })
                } catch (e: Exception) {
                    downloading = false
                    status = "No se pudo iniciar la descarga. Revisa la configuración de voz del dispositivo."
                }
            }) { Text(if (downloading) "Descargando…" else "Descargar español") }
        }
    }
}
