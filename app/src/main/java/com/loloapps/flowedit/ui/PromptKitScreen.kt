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
                "• Making your own copy of the prompt (Part 1): use Claude.\n" +
                    "• Using your own copy to make the picture prompts (Part 2): want key moments to animate at the end? Use Claude only, not any other chatbot. Claude remembers the whole story from scene 1 to the end.\n" +
                    "• Don't want key moments in Part 2? Google Gemini works well. If Gemini says you have reached your limit, ignore it and keep generating: it still gives you the scenes. Gemini does not remember long stories, so it is not good for key moments.",
                style = MaterialTheme.typography.bodyMedium
            )
        }

        GlassCard {
            Text("Copy the prompt", style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                GlossButton(onClick = { note = if (PromptKit.copy(ctx)) "Copied. Now paste it into a new chat." else "I could not copy the prompt." }) { Text("Copy prompt") }
                GlossButton(onClick = { note = PromptKit.save(ctx) }) { Text("Save as file") }
            }
            if (note.isNotEmpty()) Text(note, style = MaterialTheme.typography.bodySmall, color = Palette.Cyan)
        }

        GlassCard {
            Text("Part 1: make your own copy of the prompt", style = MaterialTheme.typography.titleMedium)
            Text(
                "This prompt is a builder. It asks about your videos and builds a prompt just for you. You do this once.\n\n" +
                    "1. Tap Copy prompt above. Open a new chat in Claude and paste it.\n\n" +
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
                    "2. Start a NEW chat in Claude (for key moments) or Gemini (without key moments). Open your own prompt file, copy all of its text and paste it.\n\n" +
                    "3. When it says \"Send me the scene file\", attach your SRT. Say ok each time it asks. It gives you the picture prompts in batches.\n\n" +
                    "4. Paste each batch into your image generator. For the closest style, attach a reference picture to every batch.\n\n" +
                    "5. Save each finished sheet. Back in FlowEdit, open Tools, then Image splitter, and cut each sheet into 9 pictures. Put the pictures in the Story tab and make your video.",
                style = MaterialTheme.typography.bodyMedium
            )
        }
        Text("Scene Master Prompt by FlowEdit", style = MaterialTheme.typography.labelMedium, color = Palette.Muted, modifier = Modifier.fillMaxWidth())
    }
}
