package eu.eurise.feature.notes.ui

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import eu.eurise.feature.notes.doc.ImageBlock
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/** Una foto della nota, letta dalla cartella privata e ridotta alla larghezza dello schermo; la didascalia sotto. */
@Composable
internal fun NoteImage(block: ImageBlock, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val bmp by produceState<ImageBitmap?>(null, block.file) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                val f = File(File(context.filesDir, "note-foto"), block.file)
                val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(f.path, o)
                var step = 1
                while (o.outWidth / (step * 2) >= 1080) step *= 2
                BitmapFactory.decodeFile(f.path, BitmapFactory.Options().apply { inSampleSize = step })?.asImageBitmap()
            }.getOrNull()
        }
    }
    val ratio = if (block.width > 0 && block.height > 0) block.width.toFloat() / block.height else 4f / 3f
    val b = bmp
    if (b != null) Image(b, block.caption.ifBlank { null }, modifier.fillMaxWidth().aspectRatio(ratio).clip(RoundedCornerShape(12.dp)), contentScale = ContentScale.Crop)
    if (block.caption.isNotBlank()) Text(block.caption, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp))
}
