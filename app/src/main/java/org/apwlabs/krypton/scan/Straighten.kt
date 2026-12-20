package org.apwlabs.krypton.scan

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import androidx.core.graphics.createBitmap
import org.opencv.android.Utils
import org.opencv.core.Core
import org.opencv.core.Mat
import org.opencv.core.MatOfPoint2f
import org.opencv.core.Point
import org.opencv.core.Size
import org.opencv.geometry.Geometry
import org.opencv.imgproc.Imgproc
import kotlin.math.max
import kotlin.math.roundToInt

enum class Filter(val label: String) { Original("Original"), Enhanced("Enhanced"), BlackWhite("Black and white") }

object Straighten {
    private const val MAX_SIDE = 2400

    fun run(jpeg: ByteArray, turn: Int, normalized: Quad): Bitmap? {
        var bmp = BitmapFactory.decodeByteArray(jpeg, 0, jpeg.size) ?: return null
        if (turn != 0) {
            val turned = Bitmap.createBitmap(
                bmp,
                0,
                0,
                bmp.width,
                bmp.height,
                Matrix().apply { postRotate(turn.toFloat()) },
                true
            )
            bmp.recycle(); bmp = turned
        }
        try {
            return warp(bmp, normalized.scaled(bmp.width.toDouble(), bmp.height.toDouble()))
        } finally {
            bmp.recycle()
        }
    }

    private fun warp(src: Bitmap, q: Quad): Bitmap {
        var (w, h) = q.outputSize()
        val longest = max(w, h)
        if (longest > MAX_SIDE) {
            val k = MAX_SIDE.toDouble() / longest; w = (w * k).roundToInt(); h =
                (h * k).roundToInt()
        }
        require(w >= 32 && h >= 32) { "Too small" }

        val mats = ArrayList<Mat>()
        fun <T : Mat> T.keep(): T {
            mats += this; return this
        }
        try {
            val from = MatOfPoint2f(*q.points.map { Point(it.x, it.y) }.toTypedArray()).keep()
            val to = MatOfPoint2f(
                Point(0.0, 0.0), Point(w - 1.0, 0.0), Point(w - 1.0, h - 1.0), Point(0.0, h - 1.0)
            ).keep()
            val transform = Geometry.getPerspectiveTransform(from, to).keep()
            val input = Mat().keep(); Utils.bitmapToMat(src, input)
            val output = Mat().keep()
            Imgproc.warpPerspective(
                input, output, transform, Size(w.toDouble(), h.toDouble()), Imgproc.INTER_CUBIC
            )
            return createBitmap(w, h).also { Utils.matToBitmap(output, it) }
        } finally {
            mats.forEach { it.release() }
        }
    }

    fun preview(jpeg: ByteArray, turn: Int, maxSide: Int = 1600): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(jpeg, 0, jpeg.size, bounds)
        var sample = 1
        while (max(bounds.outWidth, bounds.outHeight) / sample > maxSide) sample *= 2
        val bmp = BitmapFactory.decodeByteArray(
            jpeg, 0, jpeg.size, BitmapFactory.Options().apply { inSampleSize = sample })
            ?: return null
        if (turn == 0) return bmp
        return Bitmap.createBitmap(
            bmp, 0, 0, bmp.width, bmp.height, Matrix().apply { postRotate(turn.toFloat()) }, true
        ).also { bmp.recycle() }
    }
}

object Filters {
    fun apply(src: Bitmap, filter: Filter): Bitmap {
        if (filter == Filter.Original) return src
        val mats = ArrayList<Mat>()
        fun <T : Mat> T.keep(): T {
            mats += this; return this
        }
        try {
            val rgba = Mat().keep(); Utils.bitmapToMat(src, rgba)
            when (filter) {
                Filter.Enhanced -> {
                    val rgb = Mat().keep(); Imgproc.cvtColor(rgba, rgb, Imgproc.COLOR_RGBA2RGB)
                    val lab = Mat().keep(); Imgproc.cvtColor(rgb, lab, Imgproc.COLOR_RGB2Lab)
                    val channels = ArrayList<Mat>(); Core.split(
                        lab, channels
                    ); channels.forEach { it.keep() }
                    Imgproc.createCLAHE(2.0, Size(8.0, 8.0))
                        .apply(channels[0], channels[0])   // evens out the light
                    Core.merge(channels, lab)
                    Imgproc.cvtColor(lab, rgb, Imgproc.COLOR_Lab2RGB)
                    val soft = Mat().keep(); Imgproc.GaussianBlur(rgb, soft, Size(0.0, 0.0), 3.0)
                    Core.addWeighted(
                        rgb, 1.4, soft, -0.4, 0.0, rgb
                    )                           // sharpens
                    Imgproc.cvtColor(rgb, rgba, Imgproc.COLOR_RGB2RGBA)
                }

                Filter.BlackWhite -> {
                    val gray = Mat().keep(); Imgproc.cvtColor(rgba, gray, Imgproc.COLOR_RGBA2GRAY)
                    val bw = Mat().keep()
                    Imgproc.adaptiveThreshold(
                        gray,
                        bw,
                        255.0,
                        Imgproc.ADAPTIVE_THRESH_GAUSSIAN_C,
                        Imgproc.THRESH_BINARY,
                        31,
                        12.0
                    )
                    Imgproc.cvtColor(bw, rgba, Imgproc.COLOR_GRAY2RGBA)
                }

                else -> {}
            }
            return createBitmap(src.width, src.height).also { Utils.matToBitmap(rgba, it) }
        } finally {
            mats.forEach { it.release() }
        }
    }
}