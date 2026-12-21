package com.loloapps.flowedit.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.ContentValues
import android.content.Context
import android.os.Environment
import android.provider.MediaStore
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

/** The Scene Master Prompt: the prompt text is kept inside the app (assets/scene_master_prompt.txt), word for word. */
object PromptKit {
    const val FILE = "scene_master_prompt.txt"

    fun text(ctx: Context): String = try {
        ctx.assets.open(FILE).bufferedReader(Charsets.UTF_8).use { it.readText() }
    } catch (e: Exception) { "" }

    fun copy(ctx: Context): Boolean {
        val t = text(ctx)
        if (t.isEmpty()) return false
        val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText("Scene Master Prompt", t))
        return true
    }

    /** Saves the prompt as a plain text file in Downloads / FlowEdit. Returns a message for the user. */
    fun save(ctx: Context): String = try {
        val t = text(ctx)
        if (t.isEmpty()) throw IllegalStateException("the prompt is missing")
        val values = ContentValues().apply {
            put(MediaStore.Downloads.DISPLAY_NAME, "Scene_Master_Prompt.txt")
            put(MediaStore.Downloads.MIME_TYPE, "text/plain")
            put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/FlowEdit")
        }
        val uri = ctx.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values) ?: throw IllegalStateException("no file")
        ctx.contentResolver.openOutputStream(uri)?.use { it.write(t.toByteArray(Charsets.UTF_8)) }
        "Saved in your Downloads folder, in FlowEdit, as Scene_Master_Prompt.txt."
    } catch (e: Exception) { "I could not save the file: ${e.message}" }
}

/** The Scene Master Prompt page: the rule about which chatbot to use, the steps, and the Copy / Save buttons. */
@Composable
fun PromptKitScreen(onBack: () -> Unit, modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    var note by remember { mutableStateOf("") }
    Column(modifier.verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) { Text("‹ Back") }
        }
        Text("Scene Master Prompt", style = MaterialTheme.typography.headlineSmall)
        Text("First it builds your own prompt from a few questions. Then your prompt turns your script into picture prompts, 9 scenes on every sheet.", color = Palette.Muted)

        GlassCard {
            Text("Which chatbot?", style = MaterialTheme.typography.titleMedium)
            Text(
                "• Making your own copy of the prompt (Part 1): Claude is recommended.\n" +
                    "• Using your own copy to make the picture prompts (Part 2): you can use either Gemini or Claude. Both can read your scene file and give you the picture prompts.\n" +
                    "• Do the whole video in ONE chat, from the first batch to the last, so your characters stay the same in every picture. Key moments to animate are asked at the end of that same chat.\n" +
                    "• If a limit is reached, wait for it to reset and carry on in the SAME chat from the next batch (for example batch 11). Do not start a new chat or change chatbot in the middle of a video, because the characters would change. Start a new chat only for a different story.",
                style = MaterialTheme.typography.bodyMedium
            )
        }

        GlassCard {
            Text("Save the prompt", style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                GlossButton(onClick = { note = PromptKit.save(ctx) }) { Text("Save as file") }
            }
            if (note.isNotEmpty()) Text(note, style = MaterialTheme.typography.bodySmall, color = Palette.Cyan)
        }

        GlassCard {
            Text("Part 1: make your own copy of the prompt", style = MaterialTheme.typography.titleMedium)
            Text(
                "This prompt is a builder. It asks about your videos and builds a prompt just for you. You do this once.\n\n" +
                    "1. Tap Save as file above. Open a new chat in Claude, attach the saved file (Scene_Master_Prompt.txt from Downloads / FlowEdit) and write: Follow the instructions in this file.\n\n" +
                    "2. Claude asks a few simple questions: your channel topic, Shorts or long videos, the type of character, your picture style, colours, and whether you want words or infographics in your pictures. You can send screenshots of pictures you like.\n\n" +
                    "3. Read its style summary. Say none when it is right, or tell it what to change.\n\n" +
                    "4. It gives you your own prompt as a .txt file. Save it. This is your own Scene Master Prompt.",
                style = MaterialTheme.typography.bodyMedium
            )
        }

        GlassCard {
            Text("Part 2: make the picture prompts for a video", style = MaterialTheme.typography.titleMedium)
            Text(
                "1. Write your script. In the Scene Studio choose your voice-over, make subtitles from your script, and tap Save SRT. The file goes to Downloads / FlowEdit.\n\n" +
                    "2. Start a NEW chat in Gemini or Claude (Claude is better for key moments). Attach your own prompt file and write: Follow the instructions in this file.\n\n" +
                    "3. When it says \"Send me the scene file\", attach your SRT. Say yes each time it asks. It gives you the picture prompts in batches.\n\n" +
                    "4. Paste each batch into your image generator. For the closest style, attach a reference picture to every batch.\n\n" +
                    "5. Save each finished sheet with a short name in order: the first sheet a0, the next a1, then a2 up to a9, then b0, b1 … b9, then c0 and so on. Always keep this order so 1 to 100+ never get mixed up.\n\n" +
                    "6. Back in FlowEdit, open Tools, then Image splitter, and cut each sheet into 9 pictures. The splitter names them after the sheet: a0 becomes a0-01 to a0-09, a1 becomes a1-01 to a1-09, and so on. Put the pictures in the Story tab and make your video.\n\n" +
                    "7. Key moments: when the chatbot says which picture to animate, it gives the picture name, for example a1-05. Just find that picture, with no counting.",
                style = MaterialTheme.typography.bodyMedium
            )
        }
        Text("Scene Master Prompt by FlowEdit", style = MaterialTheme.typography.labelMedium, color = Palette.Muted, modifier = Modifier.fillMaxWidth())
    }
}
