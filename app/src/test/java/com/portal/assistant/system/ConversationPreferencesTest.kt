package com.portal.assistant.system

import android.content.SharedPreferences
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.lang.reflect.Proxy

class ConversationPreferencesTest {
    @Test fun customInstructionsPersistAndCanBeReset() {
        val values = mutableMapOf<String, Any?>()
        val instructions = "Use the home tools for music.\nAsk when a room is unclear."

        assertEquals("", AppPrefs.customSystemInstructions(preferences(values)))
        AppPrefs.setCustomSystemInstructions(preferences(values), instructions)
        assertEquals(instructions, AppPrefs.customSystemInstructions(preferences(values)))
        AppPrefs.setCustomSystemInstructions(preferences(values), "")
        assertEquals("", AppPrefs.customSystemInstructions(preferences(values)))
        assertTrue(values.isEmpty())
    }

    @Test fun builtInMusicToolsDefaultToOnAndPersistWhenDisabled() {
        val values = mutableMapOf<String, Any?>()
        assertTrue(AppPrefs.builtInMusicToolsEnabled(preferences(values)))
        AppPrefs.setBuiltInMusicToolsEnabled(preferences(values), false)
        assertFalse(AppPrefs.builtInMusicToolsEnabled(preferences(values)))
    }

    private fun preferences(values: MutableMap<String, Any?>): SharedPreferences {
        val editor = proxy(SharedPreferences.Editor::class.java) { instance, method, args ->
            when (method) {
                "putString", "putBoolean" -> instance.also { values[args[0] as String] = args[1] }
                "remove" -> instance.also { values.remove(args[0]) }
                "apply" -> null
                else -> error("Unexpected editor method $method")
            }
        }
        return proxy(SharedPreferences::class.java) { _, method, args ->
            when (method) {
                "getString", "getBoolean" -> values.getOrDefault(args[0] as String, args[1])
                "edit" -> editor
                else -> error("Unexpected preferences method $method")
            }
        }
    }

    private fun <T> proxy(type: Class<T>, invoke: (Any, String, Array<out Any?>) -> Any?): T = type.cast(
        Proxy.newProxyInstance(type.classLoader, arrayOf(type)) { instance, method, args ->
            invoke(instance, method.name, args.orEmpty())
        },
    ) ?: error("Proxy cast failed")
}
