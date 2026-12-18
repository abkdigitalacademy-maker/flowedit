package com.loloapps.flowedit.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.loloapps.flowedit.FlowViewModel
import com.loloapps.flowedit.EnlargerViewModel
import com.loloapps.flowedit.SplitterViewModel
import com.loloapps.flowedit.Unlock
import androidx.compose.ui.platform.LocalContext
import com.loloapps.flowedit.StudioViewModel

/** The Tools tab: helpers that prepare your material before you edit. */
@Composable
fun ToolsScreen(flow: FlowViewModel, page: Int, onPage: (Int) -> Unit, modifier: Modifier = Modifier) {
    androidx.activity.compose.BackHandler(enabled = page != 0) { onPage(0) }
    val ctx = LocalContext.current
    val unlocked = Unlock.isUnlocked(ctx)
    when (page) {
        1 -> {
            val split: SplitterViewModel = viewModel()
            SplitterScreen(split, flow, onBack = { onPage(0) }, modifier = modifier)
        }
        2 -> if (!unlocked) LockedScreen(Unlock.Feature.STUDIO.label, onBack = { onPage(0) }, modifier = modifier) else {
            val studio: StudioViewModel = viewModel()
            StudioScreen(studio, flow, onBack = { onPage(0) }, modifier = modifier)
        }
        3 -> if (!unlocked) LockedScreen(Unlock.Feature.ENLARGER.label, onBack = { onPage(0) }, modifier = modifier) else {
            val enl: EnlargerViewModel = viewModel()
            EnlargerScreen(enl, flow, onBack = { onPage(0) }, modifier = modifier)
        }
        4 -> PromptKitScreen(onBack = { onPage(0) }, modifier = modifier)
        else -> Column(
            modifier.verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text("Tools", style = MaterialTheme.typography.headlineSmall)
            Text("Helpers that get your material ready.", color = Palette.Muted)
            ToolCard("📜", "Scene Master Prompt", "The prompt that makes picture prompts from your subtitles. Copy it, save it, and see the steps.") { onPage(4) }
            ToolCard("✂", "Image splitter", "Cut big sheets of scenes (for example 3 × 3) into single pictures, named in order.") { onPage(1) }
            ToolCard("🎙", "Scene Studio" + lockTag(unlocked), "Fix your subtitles on a sound-wave timeline, close gaps, or make them from your script.") { onPage(2) }
            ToolCard("🔍", "Picture enlarger" + lockTag(unlocked), "Make pictures bigger and crisper (a basic helper, not AI).") { onPage(3) }
        }
    }
}

@Composable
private fun ToolCard(icon: String, title: String, text: String, onClick: () -> Unit) {
    GlassCard(Modifier.clickable(onClick = onClick)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Text(icon, style = MaterialTheme.typography.headlineMedium)
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(text, style = MaterialTheme.typography.bodySmall, color = Palette.Muted)
            }
            Text("›", style = MaterialTheme.typography.headlineMedium, color = Palette.Cyan)
        }
    }
}

private fun lockTag(unlocked: Boolean) = if (unlocked) "" else "  🔒"
