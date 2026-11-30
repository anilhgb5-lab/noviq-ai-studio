package com.noviq.aistudio

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.net.Uri
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.media3.common.Effect
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.BitmapOverlay
import androidx.media3.effect.OverlayEffect
import androidx.media3.effect.Presentation
import androidx.media3.transformer.Composition
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.EditedMediaItemSequence
import androidx.media3.transformer.Effects
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.Transformer
import java.io.File

@OptIn(UnstableApi::class)
fun renderNoviqSlideshow(
    context: Context,
    imageUris: List<Uri>,
    audioUri: Uri?,
    captions: List<String>,
    totalDurationMs: Long,
    outputFile: File,
    onCompleted: (File) -> Unit,
    onError: (String) -> Unit
): Transformer {
    require(imageUris.isNotEmpty()) { "Choose at least one image." }
    require(totalDurationMs >= 1_000L) { "Video duration must be at least one second." }

    val perImageMs = (totalDurationMs / imageUris.size).coerceAtLeast(1_000L)
    val editedImages = imageUris.mapIndexed { index, uri ->
        val remainingImages = imageUris.size - index
        val remainingMs = totalDurationMs - perImageMs * index
        val imageDurationMs =
            if (remainingImages == 1) remainingMs.coerceAtLeast(1_000L) else perImageMs

        val mediaItem = MediaItem.Builder()
            .setUri(uri)
            .setImageDurationMs(imageDurationMs)
            .build()

        val videoEffects = mutableListOf<Effect>()
        videoEffects.add(
            Presentation.createForWidthAndHeight(
                720,
                1280,
                Presentation.LAYOUT_SCALE_TO_FIT_WITH_CROP
            )
        )

        val caption = captions.getOrNull(index).orEmpty()
        if (caption.isNotBlank()) {
            val captionBitmap = createCaptionBitmap(caption)
            videoEffects.add(OverlayEffect(listOf(BitmapOverlay.createStaticBitmapOverlay(captionBitmap))))
        }

        EditedMediaItem.Builder(mediaItem)
            .setFrameRate(30)
            .setEffects(Effects(emptyList(), videoEffects))
            .build()
    }

    val videoSequence = EditedMediaItemSequence.Builder(editedImages).build()
    val sequences = mutableListOf(videoSequence)

    if (audioUri != null) {
        val audioMediaItem = MediaItem.Builder()
            .setUri(audioUri)
            .setClippingConfiguration(
                MediaItem.ClippingConfiguration.Builder()
                    .setEndPositionMs(totalDurationMs)
                    .build()
            )
            .build()
        val audioItem = EditedMediaItem.Builder(audioMediaItem).build()
        sequences.add(EditedMediaItemSequence.Builder(listOf(audioItem)).build())
    }

    val composition = Composition.Builder(sequences).build()
    val listener = object : Transformer.Listener {
        override fun onCompleted(composition: Composition, exportResult: ExportResult) {
            onCompleted(outputFile)
        }

        override fun onError(
            composition: Composition,
            exportResult: ExportResult,
            exportException: ExportException
        ) {
            onError(exportException.message ?: "The Android media encoder could not complete this video.")
        }
    }

    val transformer = Transformer.Builder(context)
        .setVideoMimeType(MimeTypes.VIDEO_H264)
        .setAudioMimeType(MimeTypes.AUDIO_AAC)
        .addListener(listener)
        .build()
    transformer.start(composition, outputFile.absolutePath)
    return transformer
}

private fun createCaptionBitmap(caption: String): Bitmap {
    val bitmap = Bitmap.createBitmap(720, 1280, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
        textSize = 42f
        typeface = android.graphics.Typeface.create(
            "sans-serif-medium",
            android.graphics.Typeface.BOLD
        )
    }
    val backgroundPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xB8000000.toInt()
    }

    val horizontalPadding = 42
    val maxTextWidth = 720 - horizontalPadding * 2
    val layout = StaticLayout.Builder.obtain(
        caption,
        0,
        caption.length,
        textPaint,
        maxTextWidth
    )
        .setAlignment(Layout.Alignment.ALIGN_CENTER)
        .setIncludePad(false)
        .build()

    val boxPadding = 28f
    val boxHeight = layout.height + boxPadding * 2
    val boxTop = (1280f - boxHeight - 110f).coerceAtLeast(30f)
    val box = RectF(
        horizontalPadding.toFloat(),
        boxTop,
        (720 - horizontalPadding).toFloat(),
        boxTop + boxHeight
    )
    canvas.drawRoundRect(box, 24f, 24f, backgroundPaint)
    canvas.save()
    canvas.translate(horizontalPadding.toFloat(), boxTop + boxPadding)
    layout.draw(canvas)
    canvas.restore()
    return bitmap
}
