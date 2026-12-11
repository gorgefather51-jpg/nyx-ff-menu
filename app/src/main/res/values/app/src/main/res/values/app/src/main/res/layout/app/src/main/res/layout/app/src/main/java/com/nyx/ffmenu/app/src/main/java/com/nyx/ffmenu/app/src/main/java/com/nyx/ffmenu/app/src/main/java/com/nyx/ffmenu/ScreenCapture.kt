package com.nyx.ffmenu

import android.content.Context
import android.graphics.Bitmap
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.os.Handler
import android.os.Looper
import android.util.DisplayMetrics
import android.view.WindowManager
import java.nio.ByteBuffer

class ScreenCapture(ctx: Context, projection: MediaProjection) {

    private val wm = ctx.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    @Suppress("DEPRECATION")
    private val metrics = DisplayMetrics().also { wm.defaultDisplay.getRealMetrics(it) }

    val width  = metrics.widthPixels
    val height = metrics.heightPixels
    private val density = metrics.densityDpi

    private val reader = ImageReader.newInstance(width, height, PixelFormat.RGBA_8888, 2)
    @Volatile private var latest: Bitmap? = null
    private val lock = Object()

    init {
        projection.registerCallback(
            object : MediaProjection.Callback() {},
            Handler(Looper.getMainLooper())
        )
        projection.createVirtualDisplay(
            "nyx-capture", width, height, density,
            DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
            reader.surface, null, Handler(Looper.getMainLooper())
        )
        reader.setOnImageAvailableListener({ r ->
            val img = r.acquireLatestImage() ?: return@setOnImageAvailableListener
            try {
                val plane  = img.planes[0]
                val buf: ByteBuffer = plane.buffer
                val stride = plane.rowStride
                val pixStr = plane.pixelStride
                val rowPad = stride - width * pixStr
                val padded = Bitmap.createBitmap(
                    width + rowPad / pixStr, height, Bitmap.Config.ARGB_8888
                )
                padded.copyPixelsFromBuffer(buf)
                val clean = Bitmap.createBitmap(padded, 0, 0, width, height)
                padded.recycle()
                synchronized(lock) {
                    latest?.recycle()
                    latest = clean
                }
            } finally { img.close() }
        }, Handler(Looper.getMainLooper()))
    }

    fun grab(): Bitmap? = synchronized(lock) { latest?.copy(Bitmap.Config.ARGB_8888, false) }
}
