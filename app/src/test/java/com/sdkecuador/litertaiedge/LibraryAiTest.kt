package com.sdkecuador.litertaiedge

import com.sdkecuador.litertaiedge.data.NewBookProposal
import com.sdkecuador.litertaiedge.data.BookActionProposal
import com.sdkecuador.litertaiedge.data.Book
import com.sdkecuador.litertaiedge.data.cosine
import com.google.ai.edge.litertlm.ToolManager
import com.google.ai.edge.litertlm.tool
import com.google.gson.JsonObject
import com.sdkecuador.litertaiedge.ui.searchContract
import org.junit.Assert.*
import org.junit.Test

class LibraryAiTest {
    @Test fun newBookToolPreservesCompleteSpanishBookDetails() {
        val proposal = NewBookProposal()
        val manager = ToolManager(listOf(tool(proposal)))
        manager.execute("propose_new_book", JsonObject().apply {
            addProperty("title", "Cien años de soledad")
            addProperty("author", "Gabriel García Márquez")
            addProperty("synopsis", "la historia de la familia Buendía en el pueblo de Macondo.")
            addProperty("status", "pending")
        })
        val book = requireNotNull(proposal.proposal)
        assertEquals(0L, book.id)
        assertEquals("Cien años de soledad", book.title)
        assertEquals("Gabriel García Márquez", book.author)
        assertEquals("la historia de la familia Buendía en el pueblo de Macondo.", book.synopsis)
        assertFalse(book.read)
    }
    @Test fun cosineRanksSameDirectionAheadOfUnrelated() {
        val query = floatArrayOf(1f, 0f)
        assertTrue(cosine(query, floatArrayOf(2f, 0f)) > cosine(query, floatArrayOf(0f, 1f)))
    }
    @Test fun zeroVectorIsRejected() {
        assertThrows(IllegalArgumentException::class.java) { cosine(floatArrayOf(0f), floatArrayOf(1f)) }
    }
    @Test fun registeredToolRecordsProposalWithoutExecutingDatabaseChanges() {
        val proposal = BookActionProposal()
        val manager = ToolManager(listOf(tool(proposal)))
        val args = JsonObject().apply { addProperty("status", "pending") }
        manager.execute("set_reading_status", args)
        assertEquals(false, proposal.proposal)
    }
    @Test fun actionToolOnlyRecordsAllowedProposals() {
        val read = BookActionProposal()
        assertNull(read.proposal)
        read.set_reading_status("read")
        assertEquals(true, read.proposal)
        val pending = BookActionProposal()
        pending.set_reading_status("pending")
        assertEquals(false, pending.proposal)
        val invalid = BookActionProposal()
        invalid.set_reading_status("delete")
        assertNull(invalid.proposal)
        val multiple = BookActionProposal()
        multiple.set_reading_status("read")
        multiple.set_reading_status("pending")
        assertNull(multiple.proposal)
    }
    @Test fun newBookToolRequiresValidSingleProposal() {
        val proposal = NewBookProposal()
        val manager = ToolManager(listOf(tool(proposal)))
        val args = JsonObject().apply {
            addProperty("title", "Ficciones"); addProperty("author", "Borges")
            addProperty("synopsis", ""); addProperty("status", "pending")
        }
        manager.execute("propose_new_book", args)
        assertEquals("Ficciones", proposal.proposal?.title)
        assertEquals(false, proposal.proposal?.read)
        manager.execute("propose_new_book", args)
        assertNull(proposal.proposal)
        val invalid = NewBookProposal()
        invalid.propose_new_book(" ", "", "", "pending")
        assertNull(invalid.proposal)
        val badStatus = NewBookProposal()
        badStatus.propose_new_book("Título", "", "", "delete")
        assertNull(badStatus.proposal)
    }
    @Test fun searchSurfaceIncludesAtMostFiveBooks() {
        val books = listOf(
            Book(1, "Primero", "Autor 1", "Sinopsis 1", false),
            Book(2, "Segundo", "Autor 2", "Sinopsis 2", false),
            Book(3, "Tercero", "Autor 3", "Sinopsis 3", false),
            Book(4, "Cuarto", "Autor 4", "Sinopsis 4", false),
            Book(5, "Quinto", "Autor 5", "Sinopsis 5", false),
            Book(6, "Sexto", "Autor 6", "Sinopsis 6", false),
        )

        val contract = searchContract(books)

        assertTrue(contract.texts.contains("Título: Primero"))
        assertTrue(contract.texts.contains("Título: Quinto"))
        assertFalse(contract.texts.contains("Título: Sexto"))
    }
}
