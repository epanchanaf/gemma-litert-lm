package com.sdkecuador.litertaiedge.data

import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.google.ai.edge.litertlm.Backend
import com.google.ai.edge.litertlm.EmbeddingEngine
import com.google.ai.edge.litertlm.EmbeddingEngineConfig
import com.google.ai.edge.litertlm.InputData
import org.junit.Test
import org.junit.Assume.assumeTrue
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class EmbeddingEvaluationTest {
    @Test fun evaluateCuratedLibrary() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val model = File(context.filesDir, "embeddinggemma2.litertlm")
        assumeTrue("Importa EmbeddingGemma 2 en la app antes de la evaluación", model.exists())
        val docs = listOf(
            "El reloj detenido. Una científica descubre cómo volver al pasado y cambiar los acontecimientos de su infancia.",
            "Mundos distantes. Una nave transporta a una tripulación humana hacia un planeta fuera del sistema solar.",
            "El misterio del faro. Una detective investiga un asesinato en una isla durante una tormenta.",
            "Cocina de los Andes. Recetas caseras con maíz, papas y hierbas tradicionales.",
            "Jardín urbano. Consejos para cultivar tomates, plantas aromáticas y hortalizas en balcones.",
            "Finanzas sencillas. Una guía para ahorrar dinero, crear un presupuesto y evitar deudas.",
            "La vida secreta de los árboles. Cómo se comunican las plantas de un bosque y sobreviven juntas.",
            "Código claro. Técnicas para diseñar programas mantenibles y mejorar la calidad del software.",
            "El último reino. Un caballero y una hechicera se enfrentan a un dragón en un mundo medieval mágico.",
            "La ruta del cóndor. Una caminata por montañas, senderos y paisajes de los Andes ecuatorianos.",
            "La memoria del mar. Dos hermanas se reencuentran después de años y reconstruyen su relación familiar.",
            "El cuerpo en movimiento. Ejercicios para mejorar la fuerza muscular, la flexibilidad y el descanso.",
            "Mentes artificiales. Introducción a redes neuronales, aprendizaje automático y modelos de lenguaje.",
            "Cartas desde el frente. Diario de una enfermera durante una guerra del siglo veinte.",
            "Bajo las olas. Una bióloga estudia arrecifes de coral y especies que habitan el océano.",
            "Sonidos del mundo. Historia de los instrumentos musicales y de la evolución del jazz.",
            "Sueño y bienestar. Hábitos para dormir mejor y entender los ciclos de descanso nocturno.",
            "Arte de la fotografía. Técnicas de iluminación, composición y retrato con cámaras digitales.",
            "El secreto del jardín. Una niña descubre un portal hacia un bosque encantado con criaturas mágicas.",
            "Pan de cada día. Cómo preparar masa madre, fermentar harina y hornear panes artesanales."
        )
        val queries = listOf(
            "Una historia sobre regresar a otra época" to 0,
            "Exploradores humanos que viajan a otros planetas" to 1,
            "Una investigación criminal en una isla" to 2,
            "Comida tradicional con ingredientes andinos" to 3,
            "Cultivar verduras en espacios pequeños" to 4,
            "Consejos para organizar mis gastos y ahorrar" to 5,
            "Cómo construir aplicaciones y escribir código de calidad" to 7,
            "Fantasía medieval con criaturas y magia" to 8,
            "Una novela sobre vínculos entre hermanas" to 10,
            "Aprender cómo funcionan los sistemas de inteligencia artificial" to 12,
            "Animales y ecosistemas bajo el océano" to 14,
            "Cómo descansar bien por la noche" to 16,
            "Preparar pan casero fermentado" to 19
        )
        EmbeddingEngine(EmbeddingEngineConfig(modelPath = model.absolutePath, backend = Backend.CPU())).use { engine ->
            val start = System.nanoTime(); engine.initialize()
            fun embed(s: String) = engine.computeEmbedding(listOf(InputData.Text(s))).embedding
            val vectors = docs.map { embed("task: search result | text: $it") }
            var top1 = 0; var top3 = 0; var reciprocal = 0.0
            for ((query, expected) in queries) {
                val q = embed("task: search query | text: $query")
                val ranking = vectors.indices.sortedByDescending { cosine(q, vectors[it]) }
                val rank = ranking.indexOf(expected) + 1
                if (rank == 1) top1++; if (rank <= 3) top3++; reciprocal += 1.0 / rank
                Log.i("LibraryEmbeddingEval", "query=$query expected=${expected + 1} rank=$rank top3=${ranking.take(3).map { it + 1 }}")
            }
            Log.i("LibraryEmbeddingEval", "SUMMARY docs=${docs.size} queries=${queries.size} top1=$top1 top3=$top3 mrr=${reciprocal / queries.size} elapsedMs=${(System.nanoTime()-start)/1_000_000}")
        }
    }
}
