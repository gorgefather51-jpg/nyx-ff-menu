package com.nyx.ffmenu

import android.widget.TextView
import org.opencv.android.Utils
import org.opencv.core.*
import org.opencv.imgproc.Imgproc
import kotlin.concurrent.thread
import kotlin.math.hypot

object AimEngine {
    var enabled = false
    var smooth  = 0.35f
    private var worker: Thread? = null

    fun start(cap: ScreenCapture, status: TextView) {
        if (worker?.isAlive == true) return
        worker = thread(name = "aim", start = true) {
            val hsv = Mat(); val rgb = Mat(); val src = Mat()
            val m1 = Mat(); val m2 = Mat(); val m = Mat()
            val lower1 = Scalar(0.0,   140.0, 100.0)
            val upper1 = Scalar(12.0,  255.0, 255.0)
            val lower2 = Scalar(168.0, 140.0, 100.0)
            val upper2 = Scalar(180.0, 255.0, 255.0)
            val contours = ArrayList<MatOfPoint>()

            try {
                while (enabled) {
                    val bmp = cap.grab() ?: continue
                    Utils.bitmapToMat(bmp, src)
                    Imgproc.cvtColor(src, rgb, Imgproc.COLOR_RGBA2RGB)
                    Imgproc.cvtColor(rgb, hsv, Imgproc.COLOR_RGB2HSV)
                    Core.inRange(hsv, lower1, upper1, m1)
                    Core.inRange(hsv, lower2, upper2, m2)
                    Core.bitwise_or(m1, m2, m)
                    Imgproc.erode(m, m, Imgproc.getStructuringElement(Imgproc.MORPH_RECT, Size(2.0, 2.0)))
                    Imgproc.dilate(m, m, Imgproc.getStructuringElement(Imgproc.MORPH_RECT, Size(3.0, 3.0)))

                    contours.clear()
                    Imgproc.findContours(m, contours, Mat(), Imgproc.RETR_EXTERNAL, Imgproc.CHAIN_APPROX_SIMPLE)

                    val cx = bmp.width / 2
                    val cy = bmp.height / 2
                    var bestDx = 0; var bestDy = 0; var bestD = 260.0

                    for (c in contours) {
                        if (Imgproc.contourArea(c) < 15.0) continue
                        val mom = Imgproc.moments(c)
                        if (mom.m00 == 0.0) continue
                        val tx = (mom.m10 / mom.m00).toInt()
                        val ty = (mom.m01 / mom.m00).toInt() - 8
                        val dx = tx - cx; val dy = ty - cy
                        val d = hypot(dx.toDouble(), dy.toDouble())
                        if (d < bestD) { bestD = d; bestDx = dx; bestDy = dy }
                    }

                    if (bestD < 260.0) {
                        val mx = (bestDx * smooth).toInt()
                        val my = (bestDy * smooth).toInt()
                        ShizukuHelper.swipe(cx, cy, cx + mx, cy + my, 45)
                    }

                    bmp.recycle()
                    Thread.sleep(40)
                }
            } finally {
                src.release(); rgb.release(); hsv.release()
                m1.release(); m2.release(); m.release()
            }
        }
    }

    fun stop() { enabled = false }
}
