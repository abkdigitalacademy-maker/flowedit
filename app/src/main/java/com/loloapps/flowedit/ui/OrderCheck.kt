package com.loloapps.flowedit.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.loloapps.flowedit.FlowViewModel
import com.loloapps.flowedit.ProjectMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** A small decoded picture for the list (null for video clips or pictures that cannot be opened). */
internal fun loadThumb(ctx: Context, uri: String, max: Int = 480): Bitmap? = try {
    val u = Uri.parse(uri)
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    ctx.contentResolver.openInputStream(u)?.use { BitmapFactory.decodeStream(it, null, bounds) }
    var sample = 1
    while (bounds.outWidth / sample > max || bounds.outHeight / sample > max) sample *= 2
    val opts = BitmapFactory.Options().apply { inSampleSize = sample }
    ctx.contentResolver.openInputStream(u)?.use { BitmapFactory.decodeStream(it, null, opts) }
} catch (e: Throwable) { null }

/** Shows every scene with its picture and its subtitle, so a wrong order is easy to see and to fix. */
@Composable
fun OrderCheckDialog(vm: FlowViewModel, onClose: () -> Unit) {
    val p by vm.project.collectAsState()
    val ctx = LocalContext.current
    var moving by remember { mutableStateOf(-1) }
    var target by remember { mutableStateOf("") }
    var deleting by remember { mutableStateOf(-1) }
    val normal = p.mode == ProjectMode.NORMAL
    val scenes = p.scenes

    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column(Modifier.fillMaxSize()) {
                Row(Modifier.fillMaxWidth().padding(start = 4.dp, end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = onClose) { Text("‹ Back") }
                    Text("Check the order", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                }
                Text(
                    if (normal) "Each picture is shown in this order. Use ▲ ▼ to move a picture, or ⇅ to send it to a number."
                    else "Each subtitle is shown with the picture it gets. If a picture is on the wrong subtitle, use ▲ ▼ or ⇅ to move it. Effects, pops and sounds stay with their subtitle.",
                    style = MaterialTheme.typography.bodySmall, color = Palette.Muted, modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)
                )
                LazyColumn(Modifier.weight(1f).fillMaxWidth(), contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    itemsIndexed(scenes) { i, sc ->
                        val pic = sc.picture
                        GlassCard {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("${i + 1}", style = MaterialTheme.typography.titleMedium, color = Palette.Cyan, modifier = Modifier.width(34.dp))
                                Box(Modifier.width(96.dp).height(54.dp).clip(RoundedCornerShape(8.dp))) {
                                    if (pic == null) Text("waiting", color = Palette.Muted, style = MaterialTheme.typography.bodySmall, modifier = Modifier.align(Alignment.Center))
                                    else if (pic.video) Text("🎞", modifier = Modifier.align(Alignment.Center))
                                    else {
                                        val bmp by produceState<Bitmap?>(null, pic.uri) { value = withContext(Dispatchers.IO) { loadThumb(ctx, pic.uri) } }
                                        val b = bmp
                                        if (b != null) Image(b.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                                    }
                                }
                                Column(Modifier.weight(1f)) {
                                    Text(if (!normal && sc.text.isNotBlank()) sc.text else (pic?.name ?: "no picture yet"), maxLines = 2, style = MaterialTheme.typography.bodySmall)
                                    if (!normal && pic != null) Text(pic.name, maxLines = 1, style = MaterialTheme.typography.labelSmall, color = Palette.Muted)
                                }
                                if (pic != null) {
                                    TextButton(onClick = { vm.movePicture(i, i - 1) }, enabled = i > 0) { Text("▲") }
                                    TextButton(onClick = { vm.movePicture(i, i + 1) }, enabled = i < p.pictures.size - 1) { Text("▼") }
                                    TextButton(onClick = { moving = i; target = "" }) { Text("⇅") }
                                    TextButton(onClick = { deleting = i }) { Text("🗑") }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    if (deleting >= 0) {
        AlertDialog(
            onDismissRequest = { deleting = -1 },
            title = { Text("Delete picture ${deleting + 1}?") },
            text = { Text("The picture is removed from this project (your file is not touched)." + if (!normal) " The pictures after it move up one subtitle." else "") },
            confirmButton = { TextButton(onClick = { vm.deletePicture(deleting); deleting = -1 }) { Text("Delete") } },
            dismissButton = { TextButton(onClick = { deleting = -1 }) { Text("Cancel") } }
        )
    }
    if (moving >= 0) {
        AlertDialog(
            onDismissRequest = { moving = -1 },
            title = { Text("Move picture ${moving + 1} to which number?") },
            text = { OutlinedTextField(target, { target = it.filter { c -> c.isDigit() }.take(4) }, singleLine = true, label = { Text("1 to ${p.pictures.size}") }) },
            confirmButton = {
                TextButton(onClick = {
                    val n = target.toIntOrNull()
                    if (n != null && n in 1..p.pictures.size) vm.movePicture(moving, n - 1)
                    moving = -1
                }) { Text("Move") }
            },
            dismissButton = { TextButton(onClick = { moving = -1 }) { Text("Cancel") } }
        )
    }
}
