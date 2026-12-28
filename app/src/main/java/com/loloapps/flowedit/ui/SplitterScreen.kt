package com.loloapps.flowedit.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapRegionDecoder
import android.graphics.Rect
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.loloapps.flowedit.FlowViewModel
import com.loloapps.flowedit.SplitterViewModel
import com.loloapps.flowedit.numberName

@Composable
fun SplitterScreen(split: SplitterViewModel, flow: FlowViewModel, onBack: () -> Unit, modifier: Modifier = Modifier) {
    val sheets by split.sheets.collectAsState()
    val rows by split.rows.collectAsState()
    val cols by split.cols.collectAsState()
    val trim by split.trim.collectAsState()
    val png by split.png.collectAsState()
    val folder by split.folder.collectAsState()
    val progress by split.progress.collectAsState()
    val result by split.result.collectAsState()
    val made by split.made.collectAsState()
    val byNumber by split.byNumber.collectAsState()
    val skipBlank by split.skipBlank.collectAsState()
    var zoomUri by remember { mutableStateOf<String?>(null) }
    val reading by split.reading.collectAsState()

    val pick = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { split.setSheets(it) }
    val running = progress != null || reading != null
    val example = sheets.firstOrNull()?.let { split.sheetBase(it) } ?: "a0"

    Column(modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().padding(start = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) { Text("‹ Tools") }
            Text("Image splitter", style = MaterialTheme.typography.titleMedium)
        }
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 14.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            GlassCard {
                Text("1. Your sheets", style = MaterialTheme.typography.titleMedium)
                Text(
                    if (sheets.isEmpty()) "Choose the big pictures, each holding several scenes."
                    else "${sheets.size} sheets: " + sheets.take(4).joinToString(", ") { it.name } + if (sheets.size > 4) "…" else "",
                    color = if (sheets.isEmpty()) Palette.Muted else Palette.Cyan, style = MaterialTheme.typography.bodySmall
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GlossButton(onClick = { pick.launch(arrayOf("image/*")) }, enabled = !running) { Text(if (sheets.isEmpty()) "Choose sheets" else "Change") }
                    if (sheets.isNotEmpty()) TextButton(onClick = { split.clearSheets() }, enabled = !running) { Text("Remove") }
                }
            }
            GlassCard {
                Text("Sheet numbers", style = MaterialTheme.typography.titleMedium)
                Text("Your prompt puts a small number in the bottom-right corner of every sheet. FlowEdit can read it, put the sheets in order and name them a0, a1 ... a9, b0 and so on.", style = MaterialTheme.typography.bodySmall, color = Palette.Muted)
                ChoiceRow(listOf(true, false), byNumber, { if (it) "Read the numbers" else "Use file names" }) { if (!running) split.setByNumber(it) }
                reading?.let {
                    Text(it, color = Palette.Cyan, style = MaterialTheme.typography.bodySmall)
                    LinearProgressIndicator(Modifier.fillMaxWidth())
                }
                if (byNumber && sheets.isNotEmpty() && reading == null) {
                    val unread = sheets.count { it.number == null }
                    val dup = sheets.mapNotNull { it.number }.groupingBy { it }.eachCount().filter { it.value > 1 }.keys
                    Text(
                        if (unread == 0 && dup.isEmpty()) "✓ Every sheet number was read. Check the list, then split."
                        else (if (unread > 0) "$unread sheet(s) have no number yet: type it below (a suggestion is shown). Until then they keep their own file name. " else "") +
                            (if (dup.isNotEmpty()) "Two sheets have the same number (${dup.joinToString(", ")}): check them." else ""),
                        style = MaterialTheme.typography.bodySmall, color = if (unread == 0 && dup.isEmpty()) Palette.Cyan else Palette.Muted
                    )
                    sheets.sortedBy { if (it.number == null) 0 else 1 }.forEach { sh ->
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            SheetThumb(sh.uri, Modifier.width(88.dp).height(50.dp).clip(RoundedCornerShape(6.dp)).clickable { zoomUri = sh.uri })
                            Column(Modifier.weight(1f)) {
                                Text(sh.name, maxLines = 1, style = MaterialTheme.typography.bodySmall)
                                Text(
                                    if (sh.number != null) "becomes ${numberName(sh.number)}"
                                    else if (sh.suggested != null) "no number read · suggested ${sh.suggested} (${numberName(sh.suggested)})"
                                    else "no number read",
                                    style = MaterialTheme.typography.labelSmall, color = if (sh.number != null) Palette.Cyan else Palette.Muted
                                )
                            }
                            if (sh.number == null && sh.suggested != null) TextButton(onClick = { split.setNumber(sh.uri, sh.suggested) }, enabled = !running) { Text("Use ${sh.suggested}") }
                            OutlinedTextField(
                                sh.number?.toString() ?: "", { v -> split.setNumber(sh.uri, v.filter { c -> c.isDigit() }.take(3).toIntOrNull()) },
                                Modifier.width(76.dp), singleLine = true, label = { Text("No.") }, enabled = !running
                            )
                        }
                    }
                }
            }
            GlassCard {
                Text("2. How it is cut", style = MaterialTheme.typography.titleMedium)
                Text("Pictures across", style = MaterialTheme.typography.labelLarge)
                ChoiceRow((1..6).toList(), cols, { it.toString() }) { split.setCols(it) }
                Text("Pictures down", style = MaterialTheme.typography.labelLarge)
                ChoiceRow((1..6).toList(), rows, { it.toString() }) { split.setRows(it) }
                LabeledSlider("Cut off the inside edges", "$trim px", trim.toFloat(), 0f..60f) { split.setTrim(Math.round(it)) }
                Text("Raise this if thin lines or borders between the scenes show on the pieces.", style = MaterialTheme.typography.bodySmall, color = Palette.Muted)
                ChoiceRow(listOf(true, false), png, { if (it) "PNG (best quality)" else "JPG (smaller)" }) { split.setPng(it) }
                ChoiceRow(listOf(true, false), skipBlank, { if (it) "Skip blank panels" else "Keep blank panels" }) { split.setSkipBlank(it) }
                Text("Blank panels are empty cells on a short last sheet. Skipping them keeps them out of your pictures.", style = MaterialTheme.typography.bodySmall, color = Palette.Muted)
            }
            GlassCard {
                Text("3. Where they go", style = MaterialTheme.typography.titleMedium)
                OutlinedTextField(folder, { split.setFolder(it) }, Modifier.fillMaxWidth(), label = { Text("Folder name inside Pictures") }, singleLine = true)
                Text(
                    "Each piece is named after its sheet: $example becomes $example-01 up to $example-" + (rows * cols).toString().padStart(2, '0') + ", left to right, top to bottom.",
                    style = MaterialTheme.typography.bodySmall, color = Palette.Muted
                )
            }
            GlossButton(onClick = { split.run() }, enabled = sheets.isNotEmpty() && !running, modifier = Modifier.fillMaxWidth()) {
                Text("Split into ${rows * cols} pictures per sheet")
            }
            progress?.let {
                Text(it, color = Palette.Cyan, style = MaterialTheme.typography.bodySmall)
                LinearProgressIndicator(Modifier.fillMaxWidth())
                TextButton(onClick = { split.cancelRun() }) { Text("Stop") }
            }
            if (made.isNotEmpty() && !running) {
                GlassCard {
                    Text("${made.size} pictures are ready", style = MaterialTheme.typography.titleMedium)
                    GlossButton(onClick = { flow.addPictures(made) }) { Text("Use them as my story pictures") }
                    Text("They are put in name order, so sheet a comes before sheet b.", style = MaterialTheme.typography.bodySmall, color = Palette.Muted)
                }
            }
        }
    }
    zoomUri?.let { z ->
        val sh = sheets.firstOrNull { it.uri == z }
        if (sh == null) zoomUri = null
        else {
            val ctx = LocalContext.current
            var typed by remember(z) { mutableStateOf(sh.number?.toString() ?: "") }
            val full by produceState<Bitmap?>(null, z) { value = withContext(Dispatchers.IO) { com.loloapps.flowedit.ui.loadThumb(ctx, z, 1400) } }
            val corner by produceState<Bitmap?>(null, z) { value = withContext(Dispatchers.IO) { loadCorner(ctx, z) } }
            Dialog(onDismissRequest = { zoomUri = null }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
                Surface(Modifier.fillMaxWidth().padding(10.dp), shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface) {
                    Column(Modifier.verticalScroll(rememberScrollState()).padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(sh.name, style = MaterialTheme.typography.titleSmall, maxLines = 1)
                        full?.let { Image(it.asImageBitmap(), null, Modifier.fillMaxWidth(), contentScale = ContentScale.FillWidth) }
                        Text("Bottom-right corner (zoomed): read the number here", style = MaterialTheme.typography.labelLarge, color = Palette.Cyan)
                        corner?.let { Image(it.asImageBitmap(), null, Modifier.fillMaxWidth().height(170.dp), contentScale = ContentScale.Fit) }
                        OutlinedTextField(typed, { typed = it.filter { c -> c.isDigit() }.take(3) }, Modifier.fillMaxWidth(), singleLine = true, label = { Text("Sheet number") })
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            GlossButton(onClick = { split.setNumber(z, typed.toIntOrNull()); zoomUri = null }) { Text("Save number") }
                            TextButton(onClick = { zoomUri = null }) { Text("Close") }
                        }
                    }
                }
            }
        }
    }
    result?.let {
        AlertDialog(
            onDismissRequest = { split.dismissResult() },
            text = { Text(it) },
            confirmButton = { TextButton(onClick = { split.dismissResult() }) { Text("OK") } }
        )
    }
}

/** The sheet's picture, small, for the list. */
@Composable
private fun SheetThumb(uri: String, modifier: Modifier) {
    val ctx = LocalContext.current
    val bmp by produceState<Bitmap?>(null, uri) { value = withContext(Dispatchers.IO) { com.loloapps.flowedit.ui.loadThumb(ctx, uri, 360) } }
    Box(modifier) {
        val b = bmp
        if (b != null) Image(b.asImageBitmap(), null, Modifier.fillMaxWidth().height(50.dp), contentScale = ContentScale.Crop)
    }
}

/** The bottom-right corner of the sheet, enlarged, so the number can be read by eye. */
private fun loadCorner(ctx: android.content.Context, uri: String): Bitmap? = try {
    val dec = ctx.contentResolver.openInputStream(Uri.parse(uri))?.use { BitmapRegionDecoder.newInstance(it, false) }
    if (dec == null) null else {
        try {
            val w = dec.width
            val h = dec.height
            val rect = Rect((w * 0.72f).toInt(), (h * 0.72f).toInt(), w, h)
            var sample = 1
            while (rect.width() / sample > 900) sample *= 2
            dec.decodeRegion(rect, BitmapFactory.Options().apply { inSampleSize = sample })
        } finally { dec.recycle() }
    }
} catch (e: Throwable) { null }
