package com.sdkecuador.litertaiedge.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

data class Book(val id: Long, val title: String, val author: String, val synopsis: String, val read: Boolean)

class LibraryRepository(context: Context) : SQLiteOpenHelper(context, "library.db", null, 3) {
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE book_vectors (book_id INTEGER PRIMARY KEY, vector BLOB NOT NULL)")
        db.execSQL("CREATE TABLE books (id INTEGER PRIMARY KEY AUTOINCREMENT, title TEXT NOT NULL, author TEXT NOT NULL, synopsis TEXT NOT NULL, is_read INTEGER NOT NULL)")
        seedBooks(db)
    }
    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) db.execSQL("CREATE TABLE book_vectors (book_id INTEGER PRIMARY KEY, vector BLOB NOT NULL)")
        if (oldVersion < 3) seedBooks(db)
    }

    fun list(): List<Book> = readableDatabase.rawQuery("SELECT id, title, author, synopsis, is_read FROM books ORDER BY id DESC", null).use { cursor ->
        buildList { while (cursor.moveToNext()) add(Book(cursor.getLong(0), cursor.getString(1), cursor.getString(2), cursor.getString(3), cursor.getInt(4) == 1)) }
    }
    fun save(book: Book) {
        val values = android.content.ContentValues().apply {
            put("title", book.title.trim()); put("author", book.author.trim()); put("synopsis", book.synopsis.trim()); put("is_read", if (book.read) 1 else 0)
        }
        if (book.id == 0L) writableDatabase.insertOrThrow("books", null, values)
        else {
            writableDatabase.update("books", values, "id = ?", arrayOf(book.id.toString()))
            writableDatabase.delete("book_vectors", "book_id = ?", arrayOf(book.id.toString()))
        }
    }
    fun delete(id: Long) { writableDatabase.delete("book_vectors", "book_id = ?", arrayOf(id.toString())); writableDatabase.delete("books", "id = ?", arrayOf(id.toString())) }
    fun clearVectors() { writableDatabase.delete("book_vectors", null, null) }
    fun vector(id: Long): FloatArray? = readableDatabase.rawQuery("SELECT vector FROM book_vectors WHERE book_id = ?", arrayOf(id.toString())).use { c ->
        if (!c.moveToFirst()) null else {
            val bytes = c.getBlob(0)
            if (bytes.isEmpty() || bytes.size % 4 != 0) null else java.nio.ByteBuffer.wrap(bytes).asFloatBuffer().let { buffer -> FloatArray(buffer.remaining()).also { buffer.get(it) } }
        }
    }
    fun saveVector(id: Long, vector: FloatArray) {
        val buffer = java.nio.ByteBuffer.allocate(vector.size * 4); vector.forEach { buffer.putFloat(it) }
        val values = android.content.ContentValues().apply { put("book_id", id); put("vector", buffer.array()) }
        writableDatabase.insertWithOnConflict("book_vectors", null, values, SQLiteDatabase.CONFLICT_REPLACE)
    }
}
