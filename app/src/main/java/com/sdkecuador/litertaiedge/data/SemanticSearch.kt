package com.sdkecuador.litertaiedge.data

import android.content.Context
import android.net.Uri
import com.google.ai.edge.litertlm.Backend
import com.google.ai.edge.litertlm.EmbeddingEngine
import com.google.ai.edge.litertlm.EmbeddingEngineConfig
import com.google.ai.edge.litertlm.InputData
import java.io.File
import kotlin.math.sqrt
import kotlinx.coroutines.ensureActive
import kotlin.coroutines.coroutineContext
import java.net.HttpURLConnection
import java.net.URL

/** EmbeddingGemma 2 is imported by the user and runs only on device. */
class SemanticSearch(private val context: Context, private val repository: LibraryRepository) {
    private val model get() = File(context.filesDir, "embeddinggemma2.litertlm")
    val available get() = model.isFile

    suspend fun importModel(uri: Uri) = install { temporary, _ ->
        context.contentResolver.openInputStream(uri)?.use { input ->
            temporary.outputStream().buffered().use { output ->
                val buffer = ByteArray(256 * 1024)
                while (true) {
                    coroutineContext.ensureActive()
                    val count = input.read(buffer)
                    if (count < 0) break
                    output.write(buffer, 0, count)
                }
            }
        } ?: error("No se pudo abrir el archivo")
    }

    suspend fun downloadModel(onProgress: (Float?) -> Unit) = install(onProgress) { temporary, progress ->
        val connection = (URL("https://huggingface.co/litert-community/embeddinggemma-2-text-270m-litert-lm/resolve/main/embeddinggemma-2-text-270m.litertlm?download=true").openConnection() as HttpURLConnection).apply {
            connectTimeout = 20_000
            readTimeout = 60_000
            instanceFollowRedirects = true
        }
        try {
            connection.connect()
            check(connection.responseCode == HttpURLConnection.HTTP_OK) { "Descarga fallida: HTTP ${connection.responseCode}" }
            val total = connection.contentLengthLong
            var copied = 0L
            connection.inputStream.use { input ->
                temporary.outputStream().buffered().use { output ->
                    val buffer = ByteArray(256 * 1024)
                    while (true) {
                        coroutineContext.ensureActive()
                        val count = input.read(buffer)
                        if (count < 0) break
                        output.write(buffer, 0, count)
                        copied += count
                        if (total > 0) progress((copied.toFloat() / total).coerceIn(0f, 1f))
                    }
                }
            }
        } finally { connection.disconnect() }
    }

    private suspend fun install(
        onProgress: (Float?) -> Unit = {},
        copy: suspend (File, (Float?) -> Unit) -> Unit
    ) {
        val temporary = File(context.filesDir, "embeddinggemma2.import")
        try {
            temporary.delete()
            copy(temporary, onProgress)
            onProgress(null)
            val digest = java.security.MessageDigest.getInstance("SHA-256")
            temporary.inputStream().buffered().use { input ->
                val buffer = ByteArray(1024 * 1024)
                while (true) {
                    coroutineContext.ensureActive()
                    val count = input.read(buffer)
                    if (count < 0) break
                    digest.update(buffer, 0, count)
                }
            }
            val hash = digest.digest().joinToString("") { "%02x".format(it.toInt() and 0xff) }
            require(hash == "2d079ee2f6f066b1f368e8d7c819f55214eaef1d0513b312321901f30ab286fb") { "El archivo no corresponde a EmbeddingGemma 2 Text 270M admitido" }
            EmbeddingEngine(EmbeddingEngineConfig(modelPath = temporary.absolutePath, backend = Backend.CPU())).use { it.initialize() }
            coroutineContext.ensureActive()
            check(temporary.renameTo(model)) { "No se pudo guardar el modelo" }
            repository.clearVectors()
        } finally { temporary.delete() }
    }

    fun search(query: String, books: List<Book>): List<Long> {
        require(available) { "Importa primero EmbeddingGemma 2 desde Configuración" }
        return EmbeddingEngine(EmbeddingEngineConfig(modelPath = model.absolutePath, backend = Backend.CPU())).use { engine ->
            engine.initialize()
            fun embed(text: String) = engine.computeEmbedding(listOf(InputData.Text(text))).embedding
            val queryVector = embed("task: search query | text: ${query.trim()}")
            books.map { book ->
                val text = listOf(book.title, book.author, book.synopsis).filter { it.isNotBlank() }.joinToString(". ")
                val vector = repository.vector(book.id) ?: embed("task: search result | text: ${text.trim()}").also { repository.saveVector(book.id, it) }
                book.id to cosine(queryVector, vector)
            }.sortedByDescending { it.second }.take(10).map { it.first }
        }
    }
}

internal fun cosine(a: FloatArray, b: FloatArray): Double {
    require(a.isNotEmpty() && a.size == b.size) { "Vectores incompatibles" }
    var dot = 0.0; var aa = 0.0; var bb = 0.0
    for (i in a.indices) { dot += a[i] * b[i]; aa += a[i] * a[i]; bb += b[i] * b[i] }
    require(aa > 0 && bb > 0 && dot.isFinite() && aa.isFinite() && bb.isFinite()) { "Vector no válido" }
    return dot / sqrt(aa * bb)
}
