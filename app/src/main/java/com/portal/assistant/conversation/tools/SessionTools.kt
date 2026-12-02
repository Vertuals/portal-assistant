package com.portal.assistant.conversation.tools

import org.json.JSONObject

/** Uses the same session snapshot for advertising and dispatching built-in music tools. */
internal class SessionTools(
    builtIns: List<Tool>,
    musicNames: Set<String>,
    musicEnabled: Boolean,
    private val externalDeclarations: () -> List<JSONObject>,
    private val invokeExternal: (String, JSONObject) -> JSONObject,
    private val log: (String) -> Unit,
) {
    private val disabledNames = if (musicEnabled) emptySet() else musicNames
    private val enabledBuiltIns = builtIns.filterNot { it.name in disabledNames }.associateBy { it.name }
    private val external by lazy {
        val reserved = enabledBuiltIns.keys + disabledNames
        ExternalToolSpec.withoutBuiltinCollisions(externalDeclarations(), reserved)
            .associateBy { it.optString("name") }
    }

    init {
        log("session builtInMusicToolsEnabled=$musicEnabled")
    }

    fun declarations(): List<JSONObject> = enabledBuiltIns.values.map { it.declaration } + external.values

    fun invoke(name: String, args: JSONObject): ToolOutput {
        val builtIn = enabledBuiltIns[name]
        val source = when {
            builtIn != null || name in disabledNames -> "built-in"
            name in external -> "external"
            else -> "unknown"
        }
        val tag = "tool name=${name.takeUnless { source == "unknown" } ?: "<unknown>"} source=$source"
        log("$tag selected args=${ToolDiagnostics.arguments(args)}")
        val start = System.nanoTime()
        val result = runCatching {
            // An external provider's tool never makes a final turn.
            when {
                builtIn != null -> builtIn.invoke(args)
                name in disabledNames -> ToolOutput.error("built-in music tools are disabled")
                source == "external" -> ToolOutput(invokeExternal(name, args))
                else -> ToolOutput.error("unknown tool: $name")
            }
        }
        val elapsedMs = (System.nanoTime() - start) / NANOS_PER_MS
        val outcome = ToolDiagnostics.outcome(result)
        log("$tag durationMs=$elapsedMs $outcome")
        return result.getOrThrow()
    }

    private companion object {
        const val NANOS_PER_MS = 1_000_000
    }
}
