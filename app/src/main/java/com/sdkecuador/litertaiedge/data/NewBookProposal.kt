package com.sdkecuador.litertaiedge.data

import com.google.ai.edge.litertlm.Tool
import com.google.ai.edge.litertlm.ToolParam
import com.google.ai.edge.litertlm.ToolSet

/** Collects a proposal only; it cannot write to the library. */
class NewBookProposal : ToolSet {
    private var calls = 0
    private var book: Book? = null
    val proposal: Book? get() = if (calls == 1) book else null

    @Tool(description = "Propose adding a book only when the user explicitly requests it and supplies its title. Never invent details. This does not save the book.")
    fun propose_new_book(
        @ToolParam(description = "Title supplied by the user") title: String,
        @ToolParam(description = "Author supplied by the user, or empty if not given") author: String,
        @ToolParam(description = "Synopsis supplied by the user, or empty if not given") synopsis: String,
        @ToolParam(description = "Exactly read or pending; use pending when not specified") status: String,
    ): String {
        calls++
        val cleanTitle = title.trim()
        val cleanStatus = status.trim().lowercase()
        book = if (cleanTitle.isNotEmpty() && cleanTitle.length <= 200 && author.length <= 200 && synopsis.length <= 1000 && cleanStatus in setOf("read", "pending")) {
            Book(0, cleanTitle, author.trim(), synopsis.trim(), cleanStatus == "read")
        } else null
        return if (proposal == null) "Invalid or multiple proposals; nothing was saved." else "Proposal recorded; the user must confirm before saving."
    }
}
