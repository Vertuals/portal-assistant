package com.portal.assistant.conversation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Pure JVM tests for session system-prompt assembly. */
class SessionPromptTest {

    private val time = "Time at conversation start: now (Z)."

    private fun headings(prompt: String) = prompt.lines().filter { it.startsWith("#") }

    @Test fun theBuiltinSectionsThenDeviceContext() {
        val out = SessionPrompt.build(
            lookups = setOf(Lookup.GOOGLE_SEARCH),
            deviceContextLines = listOf(time),
        )
        assertEquals(
            SystemPrompt.build(setOf(Lookup.GOOGLE_SEARCH)) + "\n\n# Device Context\n- $time",
            out,
        )
        assertEquals(
            listOf("# Role and Objective", "# Personality and Tone", "# Speaking", "# Tools", "# Device Context"),
            headings(out),
        )
    }

    @Test fun blankInstructionsKeepTheOriginalPrompt() {
        val lookups = setOf(Lookup.GOOGLE_SEARCH)
        val original = SessionPrompt.build(lookups, listOf(time))
        assertEquals(original, SessionPrompt.build(lookups, listOf(time), customSystemInstructions = ""))
        assertEquals(original, SessionPrompt.build(lookups, listOf(time), customSystemInstructions = " \n "))
    }

    @Test fun customizationKeepsTheFoundationalRules() {
        val lookups = setOf(Lookup.GOOGLE_SEARCH)
        val custom = "Call yourself Cedar.\nUse the home tools for music."
        val prompt = SessionPrompt.build(lookups, listOf(time), customSystemInstructions = custom)
        assertTrue(prompt.startsWith(SystemPrompt.build(lookups)))
        assertTrue(prompt.contains(custom))
        assertTrue(prompt.endsWith("# Device Context\n- $time"))
    }

    @Test fun resumeHistoryIsTheLastSection() {
        val out = SessionPrompt.build(
            lookups = emptySet(),
            deviceContextLines = listOf(time),
            resumeTurns = listOf(Turn(Role.USER, "Hi"), Turn(Role.MODEL, "Hello")),
        )
        assertEquals("# Conversation So Far", headings(out).last())
        assertEquals(
            "\n\n# Conversation So Far\nContinue from these earlier turns.\nUser: Hi\nAssistant: Hello",
            out.substringAfter("- $time"),
        )
    }
}
