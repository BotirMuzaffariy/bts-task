package uz.muzaffariy.btstask.presentation.map

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import com.yandex.runtime.image.ImageProvider

private const val DROPOFF_COLOR = 0xFF4CAF50.toInt()
private const val HALO_COLOR = 0x334CAF50
private const val SHADOW_COLOR = 0x33000000
private const val WHITE = 0xFFFFFFFF.toInt()
private const val USER_COLOR = 0xFF2979FF.toInt()
private const val USER_HALO_COLOR = 0x332979FF

// Location marker from the mockup: light green halo, white disc, green dot.
private const val HALO_SIZE_DP = 44f
private const val DISC_RADIUS_DP = 10f
private const val DOT_RADIUS_DP = 4f
private const val SHADOW_OFFSET_DP = 1f

// User marker: light blue halo, white ring, blue dot.
private const val USER_RING_RADIUS_DP = 9f
private const val USER_DOT_RADIUS_DP = 6f
private const val PIN_WIDTH_DP = 28f
private const val PIN_HEIGHT_DP = 38f
private const val PIN_HOLE_RATIO = 0.4f

/** Marker bitmaps drawn once and reused, since MapKit placemarks need an [ImageProvider]. */
internal class MapMarkerIcons(
    context: Context,
) {
    private val density = context.resources.displayMetrics.density

    val pickupWithHalo: ImageProvider = ImageProvider.fromBitmap(locationMarker(hasHalo = true))
    val pickupWithoutHalo: ImageProvider = ImageProvider.fromBitmap(locationMarker(hasHalo = false))
    val dropoff: ImageProvider = ImageProvider.fromBitmap(pin())
    val user: ImageProvider = ImageProvider.fromBitmap(userMarker())

    private fun locationMarker(hasHalo: Boolean): Bitmap {
        val size = (HALO_SIZE_DP * density).toInt()
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val center = size / 2f
        val discRadius = DISC_RADIUS_DP * density
        if (hasHalo) canvas.drawCircle(center, center, center, paint(HALO_COLOR))
        canvas.drawCircle(center, center + SHADOW_OFFSET_DP * density, discRadius, paint(SHADOW_COLOR))
        canvas.drawCircle(center, center, discRadius, paint(WHITE))
        canvas.drawCircle(center, center, DOT_RADIUS_DP * density, paint(DROPOFF_COLOR))
        return bitmap
    }

    private fun userMarker(): Bitmap {
        val size = (HALO_SIZE_DP * density).toInt()
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val center = size / 2f
        val ringRadius = USER_RING_RADIUS_DP * density
        canvas.drawCircle(center, center, center, paint(USER_HALO_COLOR))
        canvas.drawCircle(center, center + SHADOW_OFFSET_DP * density, ringRadius, paint(SHADOW_COLOR))
        canvas.drawCircle(center, center, ringRadius, paint(WHITE))
        canvas.drawCircle(center, center, USER_DOT_RADIUS_DP * density, paint(USER_COLOR))
        return bitmap
    }

    private fun pin(): Bitmap {
        val width = (PIN_WIDTH_DP * density).toInt()
        val height = (PIN_HEIGHT_DP * density).toInt()
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val radius = width / 2f
        val tail =
            Path().apply {
                moveTo(0f, radius)
                lineTo(radius, height.toFloat())
                lineTo(width.toFloat(), radius)
                close()
            }
        canvas.drawPath(tail, paint(DROPOFF_COLOR))
        canvas.drawCircle(radius, radius, radius, paint(DROPOFF_COLOR))
        canvas.drawCircle(radius, radius, radius * PIN_HOLE_RATIO, paint(WHITE))
        return bitmap
    }

    private fun paint(paintColor: Int) =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = paintColor
            style = Paint.Style.FILL
        }
}
