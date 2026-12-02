package com.portal.assistant.conversation.tools

import org.json.JSONObject

/** Tool inputs and errors can contain arbitrary private data, even in keys or nested objects. */
internal object ToolDiagnostics {
    private val knownFields = setOf(
        "action", "app", "data", "domain", "duration_seconds", "entity_id", "label", "media_id",
        "media_type", "mode", "name", "percent", "query", "service", "service_data", "target", "type",
    )

    /** Record recognized argument names and the count of other fields. No argument values reach the log. */
    fun arguments(args: JSONObject): String {
        val fields = knownFields.filter(args::has).associateWith { "[redacted]" }
        return JSONObject(fields).put("_otherFields", args.length() - fields.size).toString()
    }

    fun outcome(result: Result<ToolOutput>): String {
        val response = result.getOrNull()?.response ?: return "failure error=tool execution threw"
        return when {
            response.has("error") -> "failure error=${safeError(response.optString("error"))}"
            response.opt("success") == false || response.opt("ok") == false -> "failure error=tool reported failure"
            else -> "success"
        }
    }

    private fun safeError(message: String): String = when (message) {
        "provider timed out", "built-in music tools are disabled", "cancelled" -> message
        else -> "tool returned an error [details redacted]"
    }
}
