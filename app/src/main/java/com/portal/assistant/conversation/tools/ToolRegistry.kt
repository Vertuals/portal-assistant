package com.portal.assistant.conversation.tools

import android.content.Context
import com.portal.assistant.audio.Hush
import com.portal.assistant.conversation.tools.lookup.OkHttpLookupHttp
import com.portal.assistant.conversation.tools.lookup.Weather
import com.portal.assistant.conversation.tools.lookup.WebSearch
import com.portal.assistant.conversation.tools.lookup.onDevice
import com.portal.assistant.conversation.tools.music.AndroidMediaSessions
import com.portal.assistant.conversation.tools.music.AndroidMusicApps
import com.portal.assistant.conversation.tools.music.Music
import com.portal.assistant.system.AppPrefs
import com.portal.assistant.system.LocationProvider
import com.portal.commons.DebugLog
import org.json.JSONObject
import java.time.ZoneId

/**
 * The production [ToolSet]: routes function calls to registered [Tool]s. The [ToolRunner] holds one
 * instance; built-in tools are registered in [session]. **External providers** (installed apps via the
 * [ToolContract] plugin API) contribute additional tools through [external] — discovered + allowlist-gated, declared
 * alongside the
 * built-ins, and invoked when a name isn't a built-in. Built-ins always win a name collision.
 *
 * [declarations] is called once at session start to populate the Gemini setup message.
 * [invoke] is called on the tool-executor thread, may block (HTTP / cross-process call), must not touch UI.
 */
class ToolRegistry(context: Context, afterSpeech: AfterSpeech, hush: Hush) : ToolSet {
    private val appContext = context.applicationContext
    private val timerScheduler = TimerScheduler(appContext)
    private val volume = VolumeController(appContext, afterSpeech)
    private val brightness = BrightnessController(appContext)
    private val dnd = DoNotDisturbController(appContext, afterSpeech)
    private val music =
        Music(AndroidMediaSessions(appContext), AndroidMusicApps(appContext), hush, appContext.packageName)
    private val appLauncher = AppLauncher(appContext)

    // Weather reads "here" and the locale when it runs: the override's coordinates found on save, else its text
    // looked up per call, else the IP-geo location.
    private val weather = Weather.onDevice { LocationProvider.here(appContext) }
    private val webSearch = WebSearch(OkHttpLookupHttp(), ZoneId::systemDefault) { AppPrefs.searchKey(appContext) }
    private val external = ExternalToolProvider(appContext)

    // Music builds the **music commands** play_music, media_control and set_repeat (final when they work; a pause
    // under the hush is kept past it) and now_playing (never final: it expects an answer, flags a hushed track).
    private val tools = listOf(
        GetTimeTool,
        SetTimerTool(timerScheduler),
        ListTimersTool(timerScheduler),
        CancelTimerTool(timerScheduler),
        GetVolumeTool(volume),
        SetVolumeTool(volume),
        AdjustVolumeTool(volume),
        SetMuteTool(volume),
        GetBrightnessTool(brightness),
        SetBrightnessTool(brightness),
        AdjustBrightnessTool(brightness),
        GetDoNotDisturbTool(dnd),
        SetDoNotDisturbTool(dnd),
        music.mediaControl,
        music.setRepeat,
        music.nowPlaying,
        music.playMusic,
        OpenAppTool(appLauncher),
        EndConversationTool,
        // Lookups: declared only when the opening decides on them (a model without Google Search; Web search also
        // needs a Search key).
        weather,
        webSearch,
    )

    private val session = SessionTools(
        builtIns = tools,
        musicNames = setOf(music.mediaControl.name, music.setRepeat.name, music.nowPlaying.name, music.playMusic.name),
        musicEnabled = AppPrefs.builtInMusicToolsEnabled(appContext),
        externalDeclarations = external::declarations,
        invokeExternal = external::invoke,
        log = DebugLog::log,
    )

    override fun declarations(): List<JSONObject> = session.declarations()

    override fun invoke(name: String, args: JSONObject): ToolOutput = session.invoke(name, args)

    /** Release any tool-held resources on conversation teardown (deferred mute/DND, external invoke executor). */
    override fun dispose() {
        volume.dispose()
        dnd.dispose()
        external.dispose()
    }
}
