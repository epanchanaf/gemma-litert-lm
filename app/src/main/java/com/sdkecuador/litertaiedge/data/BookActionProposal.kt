package com.sdkecuador.litertaiedge.data

import com.google.ai.edge.litertlm.Tool
import com.google.ai.edge.litertlm.ToolParam
import com.google.ai.edge.litertlm.ToolSet

/** Records a single proposed action; it has no access to the library database. */
class BookActionProposal : ToolSet {
    private var calls = 0
    private var proposed: Boolean? = null
    val proposal: Boolean? get() = if (calls == 1) proposed else null

    @Tool(description = "Propose changing the reading status of the currently selected book. Only call if the user clearly requests a status change. This does not save anything; the user must confirm.")
    fun set_reading_status(@ToolParam(description = "The requested status, exactly read or pending") status: String): String {
        calls++
        proposed = when (status.trim().lowercase()) { "read" -> true; "pending" -> false; else -> null }
        return if (proposal == null) "Invalid or multiple proposals; no action was executed." else "Proposal recorded. The app will ask the user for confirmation."
    }
}
