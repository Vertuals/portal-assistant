package com.portal.assistant.conversation.tools

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SessionToolsTest {
    private val time = testTool("portal.get_time")
    private val music = listOf("play_music", "media_control", "set_repeat", "now_playing")
        .map { testTool("portal.$it") }
    private val bridge = "com.aeonos.portalha.home_assistant_service"
    private val logs = mutableListOf<String>()

    @Test fun configurationTakesEffectOnTheNextSession() {
        val enabled = session(musicEnabled = true)
        val disabled = session(musicEnabled = false)
        assertEquals(listOf(time.name) + music.map { it.name } + bridge, enabled.names())
        assertEquals(listOf(time.name, bridge), disabled.names())

        music.forEach { tool ->
            assertEquals(tool.name, enabled.invoke(tool.name, JSONObject()).response.getString("ran"))
            assertEquals(
                "built-in music tools are disabled",
                disabled.invoke(tool.name, JSONObject()).response.getString("error"),
            )
        }
        assertEquals(time.name, disabled.invoke(time.name, JSONObject()).response.getString("ran"))
        assertEquals(bridge, disabled.invoke(bridge, JSONObject()).response.getString("ran"))
    }

    @Test fun diagnosticsRedactArgumentsAndProviderErrors() {
        val tools = session(musicEnabled = false) {
            JSONObject().put("error", "Authorization: Bearer synthetic-access-token")
        }
        val args = JSONObject()
            .put("query", "private song")
            .put("service_data", JSONObject().put("password", "synthetic-password"))
            .put("synthetic-key", "synthetic-value")
        tools.invoke(bridge, args)
        val log = logs.joinToString("\n")
        assertTrue(log.contains("builtInMusicToolsEnabled=false"))
        assertTrue(log.contains("name=$bridge source=external"))
        assertTrue(log.contains("query"))
        assertTrue(log.contains("durationMs="))
        assertTrue(log.contains("failure error="))
        listOf("private song", "synthetic-", "Authorization", "password").forEach {
            assertFalse(log.contains(it))
        }
    }

    private fun SessionTools.names() = declarations().map { it.getString("name") }

    private fun session(musicEnabled: Boolean, invoke: (String) -> JSONObject = { JSONObject().put("ran", it) }) =
        SessionTools(
            builtIns = listOf(time) + music,
            musicNames = music.mapTo(HashSet()) { it.name },
            musicEnabled = musicEnabled,
            externalDeclarations = { listOf(JSONObject().put("name", bridge), music.first().declaration) },
            invokeExternal = { name, _ -> invoke(name) },
            log = { logs.add(it) },
        )

    private fun testTool(toolName: String): Tool = object : Tool {
        override val name = toolName
        override val declaration = JSONObject().put("name", name)
        override fun invoke(args: JSONObject) = ToolOutput(JSONObject().put("ran", name))
    }
}
