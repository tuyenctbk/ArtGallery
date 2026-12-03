package com.example.ui.util

import android.graphics.Bitmap
import androidx.compose.ui.graphics.Color
import androidx.core.graphics.get
import androidx.core.graphics.scale
import com.example.data.model.Artwork
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.max
import kotlin.math.min

data class AmbientPalette(
    val dominantColor: Color = Color(0xFF242834),
    val secondaryColor: Color = Color(0xFF141720),
    val glowColor: Color = Color(0xFFCBB064)
)

object AmbientLightExtractor {

    suspend fun extractFromBitmap(bitmap: Bitmap): AmbientPalette = withContext(Dispatchers.Default) {
        if (bitmap.isRecycled || bitmap.width <= 0 || bitmap.height <= 0) {
            return@withContext AmbientPalette()
        }
        try {
            // Downsample to 24x24 for instant computation
            val smallBitmap = bitmap.scale(24, 24)
            var redSum = 0L
            var greenSum = 0L
            var blueSum = 0L
            val pixelCount = 24 * 24

            var maxSat = -1f
            var mostVibrantPixel = 0

            var topRed = 0L
            var topGreen = 0L
            var topBlue = 0L

            for (y in 0 until 24) {
                for (x in 0 until 24) {
                    val pixel = smallBitmap[x, y]
                    val r = (pixel shr 16) and 0xFF
                    val g = (pixel shr 8) and 0xFF
                    val b = pixel and 0xFF

                    redSum += r
                    greenSum += g
                    blueSum += b

                    if (y < 6) {
                        topRed += r
                        topGreen += g
                        topBlue += b
                    }

                    // Find vibrant color with high saturation
                    val maxVal = max(r, max(g, b)).toFloat()
                    val minVal = min(r, min(g, b)).toFloat()
                    val sat = if (maxVal == 0f) 0f else (maxVal - minVal) / maxVal
                    val brightness = maxVal / 255f

                    // Favor colors with good saturation and luminous brightness
                    if (sat > maxSat && brightness in 0.42f..0.96f) {
                        maxSat = sat
                        mostVibrantPixel = pixel
                    }
                }
            }

            if (smallBitmap != bitmap) {
                smallBitmap.recycle()
            }

            val avgR = (redSum / pixelCount).toInt().coerceIn(0, 255)
            val avgG = (greenSum / pixelCount).toInt().coerceIn(0, 255)
            val avgB = (blueSum / pixelCount).toInt().coerceIn(0, 255)

            val vibR = (mostVibrantPixel shr 16) and 0xFF
            val vibG = (mostVibrantPixel shr 8) and 0xFF
            val vibB = mostVibrantPixel and 0xFF

            val topR = (topRed / (24 * 6)).toInt().coerceIn(0, 255)
            val topG = (topGreen / (24 * 6)).toInt().coerceIn(0, 255)
            val topB = (topBlue / (24 * 6)).toInt().coerceIn(0, 255)

            // Ensure luminous, rich tones for the ambient wall halo
            val rawMax = max(vibR, max(vibG, vibB)).coerceAtLeast(1)
            val boost = if (rawMax < 190) 190f / rawMax.toFloat() else 1f
            val glowColor = if (maxSat > 0.18f) {
                Color(
                    (vibR * boost).toInt().coerceIn(0, 255),
                    (vibG * boost).toInt().coerceIn(0, 255),
                    (vibB * boost).toInt().coerceIn(0, 255)
                )
            } else {
                Color(
                    (topR * 1.3f).toInt().coerceIn(0, 255),
                    (topG * 1.3f).toInt().coerceIn(0, 255),
                    (topB * 1.3f).toInt().coerceIn(0, 255)
                )
            }

            val dominantColor = Color(
                (avgR * 1.15f).toInt().coerceIn(0, 255),
                (avgG * 1.15f).toInt().coerceIn(0, 255),
                (avgB * 1.15f).toInt().coerceIn(0, 255)
            )
            val secondaryColor = Color(
                (avgR * 0.6f + vibR * 0.4f).toInt().coerceIn(0, 255),
                (avgG * 0.6f + vibG * 0.4f).toInt().coerceIn(0, 255),
                (avgB * 0.6f + vibB * 0.4f).toInt().coerceIn(0, 255)
            )

            AmbientPalette(
                dominantColor = dominantColor,
                secondaryColor = secondaryColor,
                glowColor = glowColor
            )
        } catch (_: Exception) {
            AmbientPalette()
        }
    }

    fun getFallbackPalette(artwork: Artwork?): AmbientPalette {
        return AmbientPalette()
    }
}
