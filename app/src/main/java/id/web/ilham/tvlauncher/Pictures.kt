package id.web.ilham.tvlauncher

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import java.io.File

/**
 * The owner's own picture as wallpaper. It is copied into the app, so it stays even if the original is
 * deleted.
 */
object Pictures {
    val permission = if (Build.VERSION.SDK_INT >= 33) Manifest.permission.READ_MEDIA_IMAGES else Manifest.permission.READ_EXTERNAL_STORAGE

    private fun file(context: Context) = File(context.filesDir, "wallpaper.jpg")

    /** Pictures on the box, newest first. */
    fun list(context: Context): List<Uri> = runCatching {
        val images = MediaStore.Images.Media.EXTERNAL_CONTENT_URI
        context.contentResolver.query(
            images, arrayOf(MediaStore.Images.Media._ID), null, null, "${MediaStore.Images.Media.DATE_ADDED} DESC",
        )?.use { found ->
            generateSequence { if (found.moveToNext()) ContentUris.withAppendedId(images, found.getLong(0)) else null }.take(60).toList()
        }.orEmpty()
    }.getOrDefault(emptyList())

    /** A picture scaled down to about [width] pixels; large originals would not fit in a TV box's memory. */
    fun read(context: Context, uri: Uri, width: Int): Bitmap? = runCatching {
        if (Build.VERSION.SDK_INT >= 28) {
            // Also turns photos the right way up.
            ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, uri)) { decoder, info, _ ->
                var sample = 1
                while (info.size.width / (sample * 2) >= width) sample *= 2
                decoder.setTargetSampleSize(sample)
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            }
        } else {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            var sample = 1
            while (bounds.outWidth / (sample * 2) >= width) sample *= 2
            val options = BitmapFactory.Options().apply { inSampleSize = sample }
            context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
        }
    }.getOrNull()

    fun choose(context: Context, uri: Uri): Boolean = runCatching {
        val picture = read(context, uri, 1920) ?: return false
        file(context).outputStream().use { picture.compress(Bitmap.CompressFormat.JPEG, 90, it) }
    }.getOrDefault(false)

    fun chosen(context: Context): ImageBitmap? = runCatching { BitmapFactory.decodeFile(file(context).path)?.asImageBitmap() }.getOrNull()
}
