package com.portal.assistant.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import com.portal.assistant.system.AppPrefs

@Composable
internal fun CustomSystemInstructionsSection(subtle: Color) {
    val context = LocalContext.current
    var saved by remember { mutableStateOf(AppPrefs.customSystemInstructions(context)) }
    var draft by remember { mutableStateOf(saved) }
    Column {
        SectionHeading("Custom system instructions", "Preferences for the next voice conversation.", subtle)
        OutlinedTextField(
            value = draft,
            onValueChange = { draft = it },
            label = { Text("Instructions") },
            modifier = Modifier.fillMaxWidth(),
            minLines = 4,
            maxLines = 8,
        )
        Row {
            Button(
                enabled = draft != saved,
                onClick = {
                    AppPrefs.setCustomSystemInstructions(context, draft)
                    saved = AppPrefs.customSystemInstructions(context)
                    draft = saved
                },
            ) { Text("Save") }
            TextButton(
                enabled = draft.isNotEmpty() || saved.isNotEmpty(),
                onClick = {
                    AppPrefs.setCustomSystemInstructions(context, "")
                    saved = ""
                    draft = ""
                },
            ) { Text("Reset") }
        }
    }
}
