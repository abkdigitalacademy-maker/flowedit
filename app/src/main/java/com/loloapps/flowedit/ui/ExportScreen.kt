package com.loloapps.flowedit.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Switch
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.sp
import com.loloapps.flowedit.VideoShape
import com.loloapps.flowedit.FitBackground
import com.loloapps.flowedit.partRanges
import com.loloapps.flowedit.effectiveShape
import com.loloapps.flowedit.canvasAspect
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.loloapps.flowedit.ExportState
import com.loloapps.flowedit.ProjectMode
import com.loloapps.flowedit.FlowViewModel
import com.loloapps.flowedit.Quality
import kotlin.math.roundToInt

@Composable
fun ExportScreen(vm: FlowViewModel, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val p by vm.project.collectAsState()
    val state by vm.exportState.collectAsState()
    var from by remember { mutableStateOf("1") }
    var to by remember { mutableStateOf("5") }
    var pending by remember { mutableStateOf<Triple<Int, Int, Boolean>?>(null) }
    BackHandler { onBack() }

    val askNotifications = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        pending?.let { vm.startExport(it.first, it.second, it.third) }
        pending = null
    }
    fun start(first: Int, last: Int, split: Boolean = false) {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            pending = Triple(first, last, split)
            askNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else vm.startExport(first, last, split)
    }

    val busy = state is ExportState.Running
    val ready = p.scenes.isNotEmpty() && p.pictures.isNotEmpty()

    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) { Text("◀ Back") }
            Text("Export", style = MaterialTheme.typography.titleLarge)
        }
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            val waiting = p.scenes.count { it.picture == null }
            if (p.mode == ProjectMode.SRT && waiting > 0) {
                GlassCard {
                    Text("⏳ $waiting scenes are still waiting for a picture. They will be empty in the video. Add the rest of your pictures in the editor first.", color = Palette.Muted)
                }
            }
            GlassCard {
                Text("Video", style = MaterialTheme.typography.titleMedium)
                Text("Size", style = MaterialTheme.typography.bodySmall, color = Palette.Muted)
                ChoiceRow(Quality.values().toList(), p.settings.quality, { it.label }) { q -> vm.setSettings { it.copy(quality = q) } }
                Text("Frame rate (24 renders faster)", style = MaterialTheme.typography.bodySmall, color = Palette.Muted)
                ChoiceRow(listOf(24, 30), p.settings.fps, { "$it fps" }) { f -> vm.setSettings { it.copy(fps = f) } }
                Text("Picture clarity", style = MaterialTheme.typography.bodySmall, color = Palette.Muted)
                ChoiceRow(listOf(true, false), p.settings.sharpExport, { if (it) "Sharp (bigger file)" else "Normal (smaller file)" }) { s -> vm.setSettings { it.copy(sharpExport = s) } }
            }

            GlassCard {
                Text("Video shape", style = MaterialTheme.typography.titleMedium)
                ChoiceRow(VideoShape.values().toList(), p.settings.shape, { it.label }) { v -> vm.setSettings { it.copy(shape = v) } }
                if (p.settings.shape == VideoShape.AUTO) {
                    Text("Right now your video is: " + p.effectiveShape().label, style = MaterialTheme.typography.bodySmall, color = Palette.Cyan)
                }
                val canvasA = p.canvasAspect()
                val mismatch = p.scenes.any { sc -> val a = sc.picture?.aspect ?: 0f; a > 0f && kotlin.math.abs(kotlin.math.ln((a / canvasA).toDouble())) > 0.2 }
                if (p.settings.shape != VideoShape.AUTO || mismatch || p.settings.fitBackground == FitBackground.FILL) {
                    Text(if (p.settings.fitBackground == FitBackground.FILL) "Every picture fills the whole screen (what sticks out is cut off):" else "A picture that is not the shape of the video is shown whole, in the middle. Around it:", style = MaterialTheme.typography.bodySmall, color = Palette.Muted)
                    ChoiceRow(FitBackground.values().toList(), p.settings.fitBackground, { it.label }) { v -> vm.setSettings { it.copy(fitBackground = v) } }
                    if (p.settings.fitBackground == FitBackground.BLUR) {
                        LabeledSlider("Blur", if (p.settings.blurAmount < 35) "light" else if (p.settings.blurAmount < 70) "medium" else "strong",
                            p.settings.blurAmount.toFloat(), 0f..100f) { v -> vm.setSettings { it.copy(blurAmount = v.roundToInt()) } }
                    }
                    if (p.settings.fitBackground == FitBackground.FILL) {
                        LabeledSlider("Which part of the picture", if (p.settings.focus < -15) "left" else if (p.settings.focus > 15) "right" else "middle",
                            p.settings.focus.toFloat(), -100f..100f) { v -> vm.setSettings { it.copy(focus = v.roundToInt()) } }
                    }
                    BgExtras(vm, p)
                }
                if (p.effectiveShape() != VideoShape.LANDSCAPE) {
                    OutlinedTextField(
                        value = p.settings.title, onValueChange = { v -> vm.setSettings { it.copy(title = v.take(60)) } },
                        label = { Text("Title above the picture (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth()
                    )
                    Text("Title stays", style = MaterialTheme.typography.bodySmall, color = Palette.Muted)
                    ChoiceRow(listOf(5, 10, 20, 0), p.settings.titleSec, { if (it == 0) "Whole video" else "$it s" }) { v -> vm.setSettings { it.copy(titleSec = v) } }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Switch(p.settings.showPartLabel, { on -> vm.setSettings { it.copy(showPartLabel = on) } })
                        Text("Show \"Part 1 of 3\" (when split)")
                    }
                    Text("Text colour", style = MaterialTheme.typography.bodySmall, color = Palette.Muted)
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(0xFFFFFFFF, 0xFFFFEB3B, 0xFFFF9800, 0xFFFF5252, 0xFF4DD0E1, 0xFF69F0AE, 0xFFE040FB, 0xFF90CAF9).forEach { c ->
                            val col = c.toInt()
                            val on = p.settings.badgeColour == col
                            Box(
                                Modifier.size(34.dp).clip(CircleShape).background(Color(col))
                                    .border(if (on) 3.dp else 1.dp, if (on) Palette.Cyan else Color.Gray, CircleShape)
                                    .clickable { vm.setSettings { it.copy(badgeColour = col) } }
                            )
                        }
                    }
                    ShapePreview(p)
                }
                Text("Split into parts", style = MaterialTheme.typography.bodySmall, color = Palette.Muted)
                ChoiceRow(listOf(0, 30, 60, 90, 120, 180), p.settings.partSec, { when (it) { 0 -> "Off"; 30 -> "30 s"; 60 -> "1 min"; 90 -> "90 s"; 120 -> "2 min"; else -> "3 min" } }) { v -> vm.setSettings { it.copy(partSec = v) } }
                if (p.settings.partSec > 0 && p.scenes.isNotEmpty()) {
                    val n = p.partRanges(p.settings.partSec).size
                    Text(if (n > 1) "This makes $n videos." else "Your video is short, so it makes 1 video.", style = MaterialTheme.typography.bodySmall, color = Palette.Cyan)
                }
            }

            if (p.pictures.any { it.video }) {
                GlassCard {
                    Text("Sound of video clips", style = MaterialTheme.typography.titleMedium)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Switch(p.settings.clipSound, { on -> vm.setSettings { it.copy(clipSound = on) } })
                        Text(if (p.settings.clipSound) "Keep the clips' own sound" else "Silence all video clips", Modifier.weight(1f))
                    }
                    Text("Clips get softer while your voice-over speaks. You can also silence single clips in the Clip tab.", style = MaterialTheme.typography.bodySmall, color = Palette.Muted)
                }
            }

            LogoPanel(vm, p)

            if (ready) {
                GlassCard {
                    Text("Quick test render", style = MaterialTheme.typography.titleMedium)
                    Text("Make only a few scenes, to check how they look in a minute.", style = MaterialTheme.typography.bodySmall, color = Palette.Muted)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = from, onValueChange = { from = it.filter(Char::isDigit).take(5) }, label = { Text("From scene") },
                            singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = to, onValueChange = { to = it.filter(Char::isDigit).take(5) }, label = { Text("To scene") },
                            singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f)
                        )
                    }
                    OutlinedButton(onClick = {
                        val a = ((from.toIntOrNull() ?: 1).coerceIn(1, p.scenes.size)) - 1
                        val b = ((to.toIntOrNull() ?: (a + 1)).coerceIn(1, p.scenes.size)) - 1
                        start(minOf(a, b), maxOf(a, b))
                    }, enabled = !busy) { Text("Render this test") }
                }
            }

            GlassCard {
                Text("Make the video", style = MaterialTheme.typography.titleMedium)
                if (!ready) Text("Add your pictures and subtitles first (Story tab).", color = Palette.Muted)
                when (val s = state) {
                    is ExportState.Running -> {
                        LinearProgressIndicator(progress = { s.progress }, modifier = Modifier.fillMaxWidth())
                        Text("${(s.progress * 100).roundToInt()}%  ${s.text}")
                        if (s.waiting > 0) Text("${s.waiting} more waiting after this one.", style = MaterialTheme.typography.bodySmall, color = Palette.Cyan)
                        OutlinedButton(onClick = { start(0, p.scenes.lastIndex, true) }, enabled = ready, modifier = Modifier.fillMaxWidth()) { Text("Make another copy after this one (uses the settings above)") }
                        OutlinedButton(onClick = { vm.cancelExport() }, modifier = Modifier.fillMaxWidth()) { Text("Cancel everything") }
                        Text("You can leave the app. The progress shows in the notification.", style = MaterialTheme.typography.bodySmall, color = Palette.Muted)
                    }
                    is ExportState.Done -> {
                        Text(if (s.count > 1) "✓ Done. ${s.count} videos saved in Movies/FlowEdit." else "✓ Done. Saved in Movies/FlowEdit.", color = Palette.Cyan)
                        GlossButton(onClick = {
                            ctx.startActivity(
                                Intent(Intent.ACTION_VIEW).setDataAndType(s.uri, "video/mp4").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            )
                        }, modifier = Modifier.fillMaxWidth()) { Text(if (s.count > 1) "Play the last part" else "Play the video") }
                        OutlinedButton(onClick = { vm.clearExportResult() }, modifier = Modifier.fillMaxWidth()) { Text("Make another") }
                    }
                    is ExportState.Failed -> {
                        Text("It did not work:", color = MaterialTheme.colorScheme.error)
                        Text(s.message, style = MaterialTheme.typography.bodySmall)
                        OutlinedButton(onClick = { vm.clearExportResult() }, modifier = Modifier.fillMaxWidth()) { Text("OK") }
                    }
                    ExportState.Idle -> {
                        GlossButton(onClick = { start(0, p.scenes.lastIndex, true) }, enabled = ready, modifier = Modifier.fillMaxWidth()) {
                            Text("Make the whole video")
                        }
                    }
                }
            }
        }
    }
}

/** A small picture of how the tall / square video will look, so the text colour can be checked against the background. */
@Composable
private fun ShapePreview(p: com.loloapps.flowedit.Project) {
    val st = p.settings
    val uri = p.scenes.firstOrNull()?.picture?.uri
    val shapeNow = p.effectiveShape()
    val ratio = p.canvasAspect()
    val density = LocalDensity.current
    var wPx by remember { mutableStateOf(0) }
    val colour = Color(st.badgeColour)
    val parts = if (st.partSec > 0) p.partRanges(st.partSec).size.coerceAtLeast(1) else 1
    val showLabel = st.showPartLabel && parts > 1
    val fillMode = st.fitBackground == FitBackground.FILL
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Box(
            Modifier.fillMaxWidth(if (ratio < 0.7f) 0.55f else if (ratio < 0.9f) 0.65f else 0.8f).aspectRatio(ratio)
                .clip(androidx.compose.foundation.shape.RoundedCornerShape(8.dp))
                .background(if (st.fitBackground == FitBackground.MIDNIGHT) Color(0xFF17112F) else if (st.fitBackground == FitBackground.COLOUR) Color(st.bgColour) else Color.Black)
                .onSizeChanged { wPx = it.width }
        ) {
            val a0 = (p.scenes.firstOrNull()?.picture?.aspect ?: 0f).let { if (it > 0f) it else 16f / 9f }
            val matches = kotlin.math.abs(kotlin.math.ln((a0 / ratio).toDouble())) <= 0.2
            val full = fillMode || matches
            val boxHPx = if (wPx > 0) wPx / ratio else 0f
            val barPx = if (full || a0 <= ratio) boxHPx * 0.16f else (boxHPx - wPx / a0) / 2f
            val barH = if (wPx > 0) with(density) { barPx.toDp() } else 0.dp
            val titleSp = if (wPx > 0) with(density) { minOf(wPx * 0.066f, barPx * 0.2f).toSp() } else 10.sp
            if (!full && st.fitBackground == FitBackground.BLUR) {
                PictureView(uri, Modifier.matchParentSize(), maxPx = 120 - (st.blurAmount.coerceIn(0, 100) * 104 / 100), scale = ContentScale.Crop)
                Box(Modifier.matchParentSize().background(Color.Black.copy(alpha = 0.45f)))
            }
            if (!full && st.fitBackground == FitBackground.IMAGE && st.bgImage != null) {
                PictureView(st.bgImage, Modifier.matchParentSize(), maxPx = 400, scale = ContentScale.Crop)
            }
            if (full) {
                if (a0 > ratio) {
                    val wideW = with(density) { (boxHPx * a0).toDp() }
                    val shift = with(density) { (-(if (fillMode) st.focus else 0) / 100f * (boxHPx * a0 - wPx) / 2f).toDp() }
                    PictureView(uri, Modifier.align(Alignment.Center).requiredSize(wideW, with(density) { boxHPx.toDp() }).offset(x = shift), maxPx = 600, scale = ContentScale.Crop)
                } else PictureView(uri, Modifier.matchParentSize(), maxPx = 600, scale = ContentScale.Crop)
            } else {
                Box(Modifier.align(Alignment.Center).then(if (a0 > ratio) Modifier.fillMaxWidth().aspectRatio(a0) else Modifier.fillMaxHeight().aspectRatio(a0))) {
                    PictureView(uri, Modifier.matchParentSize(), maxPx = 400, scale = ContentScale.Crop)
                }
            }
            Column(
                Modifier.align(Alignment.TopCenter).fillMaxWidth().height(barH),
                verticalArrangement = Arrangement.SpaceEvenly, horizontalAlignment = Alignment.CenterHorizontally
            ) {
                val shadow = TextStyle(shadow = Shadow(Color.Black, Offset(0f, 0f), 6f), fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                if (st.title.isNotBlank()) Text(st.title, color = colour, fontSize = titleSp, style = shadow, maxLines = 2)
                if (showLabel) Text("Part 1 of $parts", color = colour, fontSize = titleSp * 0.88f, style = shadow)
            }
        }
    }
}
