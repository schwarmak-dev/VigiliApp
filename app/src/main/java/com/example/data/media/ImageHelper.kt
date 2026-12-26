package com.example.data.media

import android.content.ClipData
import android.content.ClipboardManager
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.example.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.util.UUID
import kotlin.math.roundToInt

object ImageHelper {
    private const val MAX_DIMENSION_PX = 1280
    private const val JPEG_QUALITY = 78

    const val PRESET_AVATAR_GATO_BRUJO = "drawable://img_avatar_gato_brujo"
    const val PRESET_AVATAR_GATA_BRUJA = "drawable://img_avatar_gata_bruja"

    fun isPresetAvatar(source: String?): Boolean =
        source == PRESET_AVATAR_GATO_BRUJO || source == PRESET_AVATAR_GATA_BRUJA

    fun resolveDrawableResId(source: String): Int? = when (source) {
        "drawable://img_seed_herbs" -> R.drawable.img_seed_herbs_1797475244220
        "drawable://img_seed_altar" -> R.drawable.img_seed_altar_1797475244477
        PRESET_AVATAR_GATO_BRUJO -> R.drawable.img_avatar_gato_brujo_1797515828452
        PRESET_AVATAR_GATA_BRUJA -> R.drawable.img_avatar_gata_bruja_1797515827528
        else -> null
    }

    fun createCameraOutputUri(context: Context): Pair<Uri, File> {
        val dir = File(context.cacheDir, "camera").apply { mkdirs() }
        val file = File(dir, "cam_${UUID.randomUUID()}.jpg")
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        return uri to file
    }

    suspend fun compressAndSave(context: Context, sourceUri: Uri): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                val boundsOptions = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                val openedBounds = context.contentResolver.openInputStream(sourceUri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, boundsOptions)
                    true
                } ?: false
                if (!openedBounds) {
                    throw IllegalStateException("No se pudo abrir la imagen seleccionada.")
                }

                val srcW = boundsOptions.outWidth
                val srcH = boundsOptions.outHeight

                val oriented: Bitmap = if (srcW > 0 && srcH > 0) {
                    var sampleSize = 1
                    while (srcW / sampleSize > MAX_DIMENSION_PX * 2 || srcH / sampleSize > MAX_DIMENSION_PX * 2) {
                        sampleSize *= 2
                    }

                    val decodeOptions = BitmapFactory.Options().apply { inSampleSize = sampleSize }
                    val decoded = context.contentResolver.openInputStream(sourceUri)?.use { stream ->
                        BitmapFactory.decodeStream(stream, null, decodeOptions)
                    } ?: decodeWithImageDecoderFallback(context, sourceUri)
                        ?: throw IllegalStateException("No se pudo procesar la fotografía.")

                    val rotation = readExifRotation(context, sourceUri)
                    if (rotation != 0f) {
                        val matrix = Matrix().apply { postRotate(rotation) }
                        Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true).also {
                            if (it != decoded) decoded.recycle()
                        }
                    } else {
                        decoded
                    }
                } else {
                    decodeWithImageDecoderFallback(context, sourceUri)
                        ?: throw IllegalStateException("El archivo no es una imagen válida.")
                }

                val scaled = scaleDownIfNeeded(oriented, MAX_DIMENSION_PX)
                if (scaled != oriented) oriented.recycle()

                val mediaDir = File(context.filesDir, "media").apply { mkdirs() }
                val outFile = File(mediaDir, "vigilia_${UUID.randomUUID()}.jpg")
                FileOutputStream(outFile).use { fos ->
                    if (!scaled.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, fos)) {
                        throw IllegalStateException("No hay espacio suficiente para guardar la imagen.")
                    }
                }
                scaled.recycle()
                outFile.absolutePath
            }
        }

    private fun decodeWithImageDecoderFallback(context: Context, sourceUri: Uri): Bitmap? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return null
        return runCatching {
            val source = android.graphics.ImageDecoder.createSource(context.contentResolver, sourceUri)
            android.graphics.ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                decoder.allocator = android.graphics.ImageDecoder.ALLOCATOR_SOFTWARE
                val w = info.size.width
                val h = info.size.height
                val maxSide = maxOf(w, h)
                if (maxSide > MAX_DIMENSION_PX) {
                    val ratio = MAX_DIMENSION_PX.toFloat() / maxSide.toFloat()
                    decoder.setTargetSize(
                        (w * ratio).toInt().coerceAtLeast(1),
                        (h * ratio).toInt().coerceAtLeast(1)
                    )
                }
            }
        }.getOrNull()
    }

    private fun readExifRotation(context: Context, uri: Uri): Float {
        return try {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                val exif = ExifInterface(stream)
                when (exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                    ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                    ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                    ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                    else -> 0f
                }
            } ?: 0f
        } catch (_: Exception) {
            0f
        }
    }

    private fun scaleDownIfNeeded(bitmap: Bitmap, maxDim: Int): Bitmap {
        val maxCurrent = maxOf(bitmap.width, bitmap.height)
        if (maxCurrent <= maxDim) return bitmap
        val ratio = maxDim.toFloat() / maxCurrent.toFloat()
        val targetW = (bitmap.width * ratio).toInt().coerceAtLeast(1)
        val targetH = (bitmap.height * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
    }

    private fun readExifRotationFromSource(context: Context, source: String): Float {
        return try {
            openSourceStream(context, source)?.use { stream ->
                val exif = ExifInterface(stream)
                when (exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                    ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                    ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                    ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                    else -> 0f
                }
            } ?: 0f
        } catch (_: Exception) {
            0f
        }
    }

    private fun applyRotationIfNeeded(bitmap: Bitmap, rotationDegrees: Float): Bitmap {
        if (rotationDegrees == 0f) return bitmap
        val matrix = Matrix().apply { postRotate(rotationDegrees) }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true).also {
            if (it != bitmap) bitmap.recycle()
        }
    }

    suspend fun loadCropPreviewBitmap(context: Context, source: String): Bitmap? =
        withContext(Dispatchers.IO) {
            runCatching {
                val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                openSourceStream(context, source)?.use { BitmapFactory.decodeStream(it, null, boundsOpts) }
                val w = boundsOpts.outWidth
                val h = boundsOpts.outHeight
                var sampleSize = 1
                if (w > 0 && h > 0) {
                    while (w / sampleSize > MAX_DIMENSION_PX || h / sampleSize > MAX_DIMENSION_PX) {
                        sampleSize *= 2
                    }
                }
                val opts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
                val decoded = openSourceStream(context, source)?.use {
                    BitmapFactory.decodeStream(it, null, opts)
                } ?: return@runCatching null
                applyRotationIfNeeded(decoded, readExifRotationFromSource(context, source))
            }.getOrNull()
        }

    suspend fun cropCoverImage(
        context: Context,
        source: String,
        viewportWidth: Float,
        viewportHeight: Float,
        zoom: Float,
        panX: Float,
        panY: Float
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            val openedBounds = openSourceStream(context, source)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, boundsOpts)
                true
            } ?: false
            if (!openedBounds) {
                throw IllegalStateException("No se pudo abrir la portada para recortar.")
            }

            val srcW = boundsOpts.outWidth
            val srcH = boundsOpts.outHeight
            var sampleSize = 1
            if (srcW > 0 && srcH > 0) {
                while (srcW / sampleSize > MAX_DIMENSION_PX * 2 || srcH / sampleSize > MAX_DIMENSION_PX * 2) {
                    sampleSize *= 2
                }
            }

            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val rawDecoded = openSourceStream(context, source)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            } ?: throw IllegalStateException("No se pudo decodificar la portada para recortar.")

            val decoded = applyRotationIfNeeded(rawDecoded, readExifRotationFromSource(context, source))

            val imgW = decoded.width.toFloat().coerceAtLeast(1f)
            val imgH = decoded.height.toFloat().coerceAtLeast(1f)
            val vw = viewportWidth.coerceAtLeast(1f)
            val vh = viewportHeight.coerceAtLeast(1f)
            val safeZoom = zoom.coerceIn(1f, 4f)

            val baseScale = maxOf(vw / imgW, vh / imgH)
            val totalScale = baseScale * safeZoom
            val dispW = imgW * totalScale
            val dispH = imgH * totalScale
            val maxPanX = ((dispW - vw) / 2f).coerceAtLeast(0f)
            val maxPanY = ((dispH - vh) / 2f).coerceAtLeast(0f)
            val clampedPanX = panX.coerceIn(-maxPanX, maxPanX)
            val clampedPanY = panY.coerceIn(-maxPanY, maxPanY)

            val centerX = imgW / 2f - clampedPanX / totalScale
            val centerY = imgH / 2f - clampedPanY / totalScale
            val cropW = (vw / totalScale).coerceAtLeast(1f)
            val cropH = (vh / totalScale).coerceAtLeast(1f)

            val left = (centerX - cropW / 2f).roundToInt().coerceIn(0, (decoded.width - 1).coerceAtLeast(0))
            val top = (centerY - cropH / 2f).roundToInt().coerceIn(0, (decoded.height - 1).coerceAtLeast(0))
            val targetW = cropW.roundToInt().coerceIn(1, (decoded.width - left).coerceAtLeast(1))
            val targetH = cropH.roundToInt().coerceIn(1, (decoded.height - top).coerceAtLeast(1))

            val cropped = Bitmap.createBitmap(decoded, left, top, targetW, targetH)
            if (cropped != decoded) decoded.recycle()

            val scaled = scaleDownIfNeeded(cropped, MAX_DIMENSION_PX)
            if (scaled != cropped) cropped.recycle()

            val mediaDir = File(context.filesDir, "media").apply { mkdirs() }
            val outFile = File(mediaDir, "vigilia_cover_${UUID.randomUUID()}.jpg")
            FileOutputStream(outFile).use { fos ->
                if (!scaled.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, fos)) {
                    throw IllegalStateException("No se pudo guardar la portada recortada.")
                }
            }
            scaled.recycle()
            outFile.absolutePath
        }
    }

    suspend fun saveToDeviceGallery(context: Context, source: String): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                val fileName = "Vigilia_${System.currentTimeMillis()}.jpg"
                val resolver = context.contentResolver
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                    put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        put(
                            MediaStore.Images.Media.RELATIVE_PATH,
                            "${Environment.DIRECTORY_PICTURES}/Vigilia"
                        )
                        put(MediaStore.Images.Media.IS_PENDING, 1)
                    }
                }
                val targetUri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                    ?: throw IllegalStateException("No se pudo crear el archivo en la galería.")

                resolver.openOutputStream(targetUri)?.use { out ->
                    openSourceStream(context, source)?.use { input ->
                        input.copyTo(out)
                    } ?: throw IllegalStateException("No se encontró la imagen original.")
                }

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    values.clear()
                    values.put(MediaStore.Images.Media.IS_PENDING, 0)
                    resolver.update(targetUri, values, null, null)
                }
                "Imagen guardada en Pictures/Vigilia"
            }
        }

    suspend fun shareImage(context: Context, source: String, text: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val cacheDir = File(context.cacheDir, "camera").apply { mkdirs() }
                val shareFile = File(cacheDir, "share_${System.currentTimeMillis()}.jpg")
                openSourceStream(context, source)?.use { input ->
                    FileOutputStream(shareFile).use { output -> input.copyTo(output) }
                } ?: throw IllegalStateException("No se pudo preparar la imagen para compartir.")

                val uri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    shareFile
                )
                withContext(Dispatchers.Main) {
                    val intent = Intent(Intent.ACTION_SEND).apply {
                        type = "image/jpeg"
                        putExtra(Intent.EXTRA_STREAM, uri)
                        if (text.isNotBlank()) putExtra(Intent.EXTRA_TEXT, text)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    context.startActivity(Intent.createChooser(intent, "Compartir imagen"))
                }
            }
        }

    fun shareTextOrCopy(context: Context, shareText: String): String {
        return try {
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, shareText)
            }
            context.startActivity(Intent.createChooser(intent, "Compartir apunte"))
            "Abriendo opciones para compartir"
        } catch (_: Exception) {
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            clipboard.setPrimaryClip(ClipData.newPlainText("Apunte Vigilia", shareText))
            "Apunte copiado al portapapeles"
        }
    }

    private fun openSourceStream(context: Context, source: String): InputStream? {
        val drawableRes = resolveDrawableResId(source)
        if (drawableRes != null) {
            return context.resources.openRawResource(drawableRes)
        }
        val file = File(source)
        return if (file.exists()) file.inputStream() else null
    }
}
