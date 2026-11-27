package com.sdkecuador.litertaiedge.ui

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.assertIsDisplayed
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ActionSurfaceTest {
    @get:Rule val compose = createComposeRule()
    // Fixture simulating JSON returned by Gemma; production never builds this tree.
    private val proposal = """{"components":[
        {"id":"root","component":"Column","children":["card","confirm","cancel"]},
        {"id":"card","component":"Card","child":"summary"},
        {"id":"summary","component":"Text","text":"¿Marcar este libro como leído?"},
        {"id":"confirmLabel","component":"Text","text":"Confirmar"},
        {"id":"confirm","component":"Button","child":"confirmLabel","action":{"event":{"name":"confirm"}}},
        {"id":"cancelLabel","component":"Text","text":"Cancelar"},
        {"id":"cancel","component":"Button","child":"cancelLabel","action":{"event":{"name":"cancel"}}}
    ]}"""
    private val contract = SurfaceContract(setOf("¿Marcar este libro como leído?", "Confirmar", "Cancelar"), setOf("confirm", "cancel"))

    @Test fun confirmationDispatchesOnlyAfterClick() {
        var confirmed = false
        val messages = generatedSurface(proposal, contract)
        compose.setContent { GeneratedSurface(messages) { if (it == "confirm") confirmed = true } }
        assertFalse(confirmed)
        compose.onNodeWithText("¿Marcar este libro como leído?").assertIsDisplayed()
        compose.onNodeWithText("Confirmar").performClick()
        assertTrue(confirmed)
    }

    @Test fun cancelDispatchesCancel() {
        var event = ""
        val messages = generatedSurface(proposal, contract)
        compose.setContent { GeneratedSurface(messages) { event = it } }
        compose.onNodeWithText("Cancelar").performClick()
        assertEquals("cancel", event)
    }

    @Test fun rejectsUnknownComponentsAndProperties() {
        assertThrows(Exception::class.java) { generatedSurface(proposal.replace("Column", "WebView"), contract) }
        assertThrows(Exception::class.java) { generatedSurface(proposal.replace("\"text\":\"Confirmar\"", "\"text\":\"Confirmar\",\"visible\":false"), contract) }
    }

    @Test fun rejectsCyclesDanglingAndUnreachableNodes() {
        assertThrows(Exception::class.java) { generatedSurface(proposal.replace("\"child\":\"summary\"", "\"child\":\"root\""), contract) }
        assertThrows(Exception::class.java) { generatedSurface(proposal.replace("\"child\":\"summary\"", "\"child\":\"missing\""), contract) }
        assertThrows(Exception::class.java) { generatedSurface(proposal.replace("\"card\",\"confirm\",\"cancel\"", "\"confirm\",\"cancel\""), contract) }
    }

    @Test fun rejectsAlteredFactsAndUnauthorizedEvents() {
        assertThrows(Exception::class.java) { generatedSurface(proposal.replace("como leído", "como pendiente"), contract) }
        assertThrows(Exception::class.java) { generatedSurface(proposal, SurfaceContract(contract.texts)) }
        assertThrows(Exception::class.java) { generatedSurface(proposal.replace("\"name\":\"confirm\"", "\"name\":\"delete\""), contract) }
        assertThrows(Exception::class.java) { generatedSurface(proposal.replace("\"Confirmar\"", "\"Cancelar\""), contract) }
    }
}
