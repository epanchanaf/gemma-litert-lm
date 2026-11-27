package com.sdkecuador.litertaiedge.data

import android.content.Context
import android.net.Uri
import android.os.StatFs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withContext
import kotlinx.coroutines.sync.Mutex
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import kotlin.coroutines.coroutineContext

/** Stores each model separately and exposes the persisted selection. */
class LocalModelRepository(private val context: Context) : ModelRepository {
    private val folder = File(context.filesDir, "models")
    private val preferences = context.getSharedPreferences("model", Context.MODE_PRIVATE)
    private var selected = GemmaModel.entries.firstOrNull {
        it.name == preferences.getString("selectedModel", null)
    } ?: GemmaModel.E2B
    private val modelFile get() = File(folder, selected.fileName)
    private val temporaryFile get() = File(folder, "${selected.fileName}.partial")
    private val importFile get() = File(folder, "${selected.fileName}.import")
    private val operationMutex = Mutex()
    private val mutableState = MutableStateFlow(readState())
    override val state: StateFlow<ModelState> = mutableState

    override suspend fun select(model: GemmaModel) {
        if (!operationMutex.tryLock()) return
        try {
            selected = model
            preferences.edit().putString("selectedModel", model.name).apply()
            mutableState.value = readState()
        } finally { operationMutex.unlock() }
    }

    override suspend fun import(uri: Uri) = install { output ->
        val input = context.contentResolver.openInputStream(uri)
            ?: error("No se pudo abrir el archivo seleccionado")
        input.use { source ->
            var copied = 0L
            val buffer = ByteArray(256 * 1024)
            while (true) {
                coroutineContext.ensureActive()
                val count = source.read(buffer)
                if (count < 0) break
                output.write(buffer, 0, count)
                copied += count
                if (copied > selected.bytes) error("El archivo excede el tamaño esperado para ${selected.label}")
            }
        }
    }

    override suspend fun download() {
        if (!operationMutex.tryLock()) return
        try { withContext(Dispatchers.IO) {
            folder.mkdirs()
            val previous = temporaryFile.length().takeIf { it in 1..selected.bytes } ?: 0L
            if (previous == 0L) temporaryFile.delete()
            mutableState.value = readState().copy(busy = true,
                progress = previous.toFloat() / selected.bytes, partialBytes = previous)
            try {
                val preflight = DevicePreflight.check(context, previous, selected)
                if (!preflight.supportedAbi) error("La arquitectura del dispositivo no está incluida en esta app")
                val needed = selected.bytes - previous + FREE_MARGIN_BYTES
                if (StatFs(folder.path).availableBytes < needed) {
                    error("Espacio insuficiente para completar la descarga")
                }
                if (previous < selected.bytes) receiveModel(previous)
                verifyAndPromote(temporaryFile)
            } catch (cancelled: CancellationException) {
                mutableState.value = readState()
                throw cancelled
            } catch (exception: Exception) {
                mutableState.value = readState().copy(error = exception.message ?: "Error de descarga")
            }
        } } finally { operationMutex.unlock() }
    }

    private suspend fun receiveModel(offset: Long) {
        val connection = (URL(selected.url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 20_000
            readTimeout = 60_000
            instanceFollowRedirects = true
            if (offset > 0) setRequestProperty("Range", "bytes=$offset-")
        }
        try {
            connection.connect()
            val code = connection.responseCode
            if (code != HttpURLConnection.HTTP_OK && code != HttpURLConnection.HTTP_PARTIAL) {
                error("Descarga fallida: HTTP $code")
            }
            val append = offset > 0 && code == HttpURLConnection.HTTP_PARTIAL
            if (append && !connection.getHeaderField("Content-Range").orEmpty().startsWith("bytes $offset-")) {
                error("El servidor devolvió un segmento inesperado")
            }
            var copied = if (append) offset else 0L
            var reportedPercent = (copied * 100 / selected.bytes).toInt()
            java.io.FileOutputStream(temporaryFile, append).buffered().use { output ->
                connection.inputStream.use { source ->
                    val buffer = ByteArray(256 * 1024)
                    while (true) {
                        coroutineContext.ensureActive()
                        val count = source.read(buffer)
                        if (count < 0) break
                        output.write(buffer, 0, count)
                        copied += count
                        if (copied > selected.bytes) error("El archivo excede el tamaño esperado")
                        val percent = (copied * 100 / selected.bytes).toInt()
                        if (percent != reportedPercent) {
                            reportedPercent = percent
                            mutableState.value = mutableState.value.copy(
                                progress = percent / 100f, partialBytes = copied)
                        }
                    }
                }
            }
        } finally {
            connection.disconnect()
        }
    }

    private suspend fun install(copy: suspend (java.io.OutputStream) -> Unit) {
        if (!operationMutex.tryLock()) return
        try { withContext(Dispatchers.IO) {
            mutableState.value = mutableState.value.copy(busy = true, progress = null, error = null)
            try {
                folder.mkdirs()
                val available = StatFs(folder.path).availableBytes
                if (available < selected.bytes + FREE_MARGIN_BYTES) error("Espacio insuficiente para importar ${selected.label}")
                importFile.delete()
                importFile.outputStream().buffered().use { copy(it) }
                verifyAndPromote(importFile)
            } catch (cancelled: CancellationException) {
                importFile.delete()
                mutableState.value = readState()
                throw cancelled
            } catch (exception: Exception) {
                importFile.delete()
                mutableState.value = readState().copy(error = exception.message ?: "Error al instalar el modelo")
            }
        } } finally { operationMutex.unlock() }
    }

    private fun verifyAndPromote(candidate: File) {
        if (candidate.length() != selected.bytes) {
            error("El archivo está incompleto o no corresponde a ${selected.label}")
        }
        val checksum = sha256(candidate)
        if (!checksum.equals(selected.sha256, ignoreCase = true)) {
            candidate.delete()
            error("El archivo no coincide con el modelo oficial esperado (SHA-256)")
        }
        Files.move(candidate.toPath(), modelFile.toPath(),
            StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING)
        preferences.edit().putLong(selected.preferenceKey("length"), modelFile.length())
            .putString(selected.preferenceKey("sha256"), checksum).apply()
        mutableState.value = ModelState(selectedModel = selected, file = modelFile, sha256 = checksum)
    }

    override suspend fun remove() = withContext(Dispatchers.IO) {
        if (!operationMutex.tryLock()) return@withContext
        try {
        if (modelFile.exists() && !modelFile.delete()) {
            mutableState.value = mutableState.value.copy(error = "No se pudo borrar el modelo")
            return@withContext
        }
        preferences.edit().remove(selected.preferenceKey("length"))
            .remove(selected.preferenceKey("sha256")).apply()
        temporaryFile.delete()
        importFile.delete()
        mutableState.value = ModelState(selectedModel = selected)
        } finally { operationMutex.unlock() }
    }

    private fun readState(): ModelState {
        val length = preferences.getLong(selected.preferenceKey("length"), -1)
        val checksum = preferences.getString(selected.preferenceKey("sha256"), null)
        return if (modelFile.isFile && length == selected.bytes && modelFile.length() == length && checksum == selected.sha256) {
            ModelState(selectedModel = selected, file = modelFile, sha256 = checksum)
        } else {
            val partial = temporaryFile.length().takeIf { it in 1..selected.bytes } ?: 0L
            ModelState(selectedModel = selected, partialBytes = partial,
                progress = if (partial > 0) partial.toFloat() / selected.bytes else null)
        }
    }

    private fun sha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().buffered().use { input ->
            val buffer = ByteArray(256 * 1024)
            while (true) {
                val count = input.read(buffer)
                if (count < 0) break
                digest.update(buffer, 0, count)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    companion object {
        private const val FREE_MARGIN_BYTES = 500_000_000L
    }
}
