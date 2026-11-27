package com.sdkecuador.litertaiedge.data

import android.database.sqlite.SQLiteDatabase

/** Adds the initial catalogue once, preserving existing books and their reading status. */
internal fun seedBooks(db: SQLiteDatabase) {
    val books = listOf(
        Triple("Cien años de soledad", "Gabriel García Márquez", "La historia de la familia Buendía y del pueblo imaginario de Macondo."),
        Triple("El amor en los tiempos del cólera", "Gabriel García Márquez", "Un amor persistente atraviesa décadas de cambios y separaciones."),
        Triple("Crónica de una muerte anunciada", "Gabriel García Márquez", "Un pueblo reconstruye los hechos que condujeron a un asesinato anunciado."),
        Triple("La casa de los espíritus", "Isabel Allende", "Una saga familiar entrelaza memoria, amor y cambios políticos en Chile."),
        Triple("Paula", "Isabel Allende", "Una madre recuerda su historia familiar mientras acompaña a su hija enferma."),
        Triple("Rayuela", "Julio Cortázar", "Una novela de búsquedas y encuentros que propone distintos órdenes de lectura."),
        Triple("Ficciones", "Jorge Luis Borges", "Relatos sobre laberintos, libros imaginarios, identidad y tiempo."),
        Triple("El Aleph", "Jorge Luis Borges", "Cuentos que exploran el infinito, la memoria y las paradojas."),
        Triple("La ciudad y los perros", "Mario Vargas Llosa", "Los estudiantes de un colegio militar afrontan violencia, disciplina y secretos."),
        Triple("La fiesta del Chivo", "Mario Vargas Llosa", "Una novela sobre la dictadura de Trujillo y sus consecuencias personales."),
        Triple("Pedro Páramo", "Juan Rulfo", "Un hombre llega a Comala en busca de su padre y escucha las voces del pasado."),
        Triple("El llano en llamas", "Juan Rulfo", "Relatos sobre la vida rural mexicana, la pobreza y la violencia."),
        Triple("Como agua para chocolate", "Laura Esquivel", "La cocina y las tradiciones familiares acompañan una historia de amor prohibido."),
        Triple("La tregua", "Mario Benedetti", "El diario de un oficinista recoge la rutina y la inesperada llegada del amor."),
        Triple("El túnel", "Ernesto Sabato", "Un pintor relata su obsesión y el crimen al que esta lo condujo."),
        Triple("Huasipungo", "Jorge Icaza", "Una novela indigenista denuncia la explotación de comunidades indígenas ecuatorianas."),
        Triple("Las cruces sobre el agua", "Joaquín Gallegos Lara", "La vida obrera de Guayaquil desemboca en la protesta y la represión de 1922."),
        Triple("Cumandá", "Juan León Mera", "Una historia de amor y conflicto se desarrolla en la Amazonía ecuatoriana."),
        Triple("A la costa", "Luis A. Martínez", "Una familia ecuatoriana afronta transformaciones políticas y sociales a comienzos del siglo XX."),
        Triple("Siete lunas y siete serpientes", "Demetrio Aguilera Malta", "Mitos y conflictos humanos se entrelazan en un pueblo de la costa ecuatoriana."),
        Triple("Don Quijote de la Mancha", "Miguel de Cervantes", "Un hidalgo y su escudero recorren España en busca de aventuras caballerescas."),
        Triple("La sombra del viento", "Carlos Ruiz Zafón", "Un joven descubre un libro misterioso en la Barcelona de posguerra."),
        Triple("Nada", "Carmen Laforet", "Una estudiante llega a Barcelona y conoce las tensiones de su familia."),
        Triple("La colmena", "Camilo José Cela", "Las vidas de numerosos personajes se cruzan en el Madrid de posguerra."),
        Triple("Orgullo y prejuicio", "Jane Austen", "Elizabeth Bennet examina sus prejuicios mientras enfrenta expectativas sociales y amorosas."),
        Triple("Jane Eyre", "Charlotte Brontë", "Una institutriz busca independencia y amor mientras descubre un secreto familiar."),
        Triple("Cumbres borrascosas", "Emily Brontë", "Una pasión tumultuosa marca a dos familias a lo largo de generaciones."),
        Triple("Mujercitas", "Louisa May Alcott", "Cuatro hermanas crecen y persiguen sus aspiraciones durante la guerra civil estadounidense."),
        Triple("Frankenstein", "Mary Shelley", "Un científico crea un ser vivo y debe afrontar las consecuencias de abandonarlo."),
        Triple("Drácula", "Bram Stoker", "Un grupo de personas intenta detener a un conde vampiro en Inglaterra."),
        Triple("1984", "George Orwell", "Un hombre intenta preservar su pensamiento bajo un régimen de vigilancia total."),
        Triple("Rebelión en la granja", "George Orwell", "Los animales de una granja se rebelan y construyen un nuevo orden de poder."),
        Triple("Un mundo feliz", "Aldous Huxley", "Una sociedad aparentemente estable controla a sus habitantes desde el nacimiento."),
        Triple("Fahrenheit 451", "Ray Bradbury", "Un bombero encargado de quemar libros comienza a cuestionar su sociedad."),
        Triple("El principito", "Antoine de Saint-Exupéry", "Un aviador conoce a un pequeño viajero que reflexiona sobre la amistad y la vida."),
        Triple("La metamorfosis", "Franz Kafka", "Gregor Samsa despierta transformado y su familia debe afrontar la nueva situación."),
        Triple("El extranjero", "Albert Camus", "Un hombre enfrenta un juicio que revela la distancia entre él y las normas sociales."),
        Triple("Crimen y castigo", "Fiódor Dostoyevski", "Un estudiante comete un asesinato y lucha con la culpa y sus ideas morales."),
        Triple("El nombre de la rosa", "Umberto Eco", "Un monje investiga una serie de muertes en una abadía medieval."),
        Triple("Sapiens: De animales a dioses", "Yuval Noah Harari", "Un recorrido por la historia de la humanidad y las ideas que moldearon las sociedades.")
    )
    db.compileStatement(
        "INSERT INTO books (title, author, synopsis, is_read) " +
            "SELECT ?, ?, ?, 0 WHERE NOT EXISTS " +
            "(SELECT 1 FROM books WHERE title = ? COLLATE NOCASE AND author = ? COLLATE NOCASE)"
    ).use { statement ->
        books.forEach { (title, author, synopsis) ->
            statement.bindString(1, title)
            statement.bindString(2, author)
            statement.bindString(3, synopsis)
            statement.bindString(4, title)
            statement.bindString(5, author)
            statement.executeInsert()
        }
    }
}
