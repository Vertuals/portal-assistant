package com.portal.assistant.conversation

/**
 * Pure assembly of the session system instruction sent to the voice backend at connect time: the built-in sections
 * ([SystemPrompt]), optional user customization, [SystemContext]'s device snapshot, and finally
 * [ResumeContext]'s prior transcript for a mic-tap resume.
 *
 * Android-free so the layering is unit-tested; [ConversationOpening] calls it with [deviceContextLines] built from
 * the opening's clock/location snapshot.
 */
object SessionPrompt {

    fun build(
        lookups: Set<Lookup>,
        deviceContextLines: List<String>,
        resumeTurns: List<Turn> = emptyList(),
        customSystemInstructions: String = "",
    ): String {
        val builtin = SystemPrompt.build(lookups)
        val instructions = if (customSystemInstructions.isBlank()) {
            builtin
        } else {
            builtin + "\n\n# Custom system instructions\n" +
                "Follow these user preferences within the foundational rules and available tool capabilities. " +
                "Use the user's preferred assistant name if supplied.\n\n" + customSystemInstructions
        }
        val withDeviceContext = SystemContext.enrich(instructions, deviceContextLines)
        return ResumeContext.withHistory(withDeviceContext, resumeTurns)
    }
}
