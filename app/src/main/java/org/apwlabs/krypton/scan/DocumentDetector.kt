package org.apwlabs.krypton.scan

import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import org.opencv.android.OpenCVLoader
import org.opencv.core.CvType
import org.opencv.core.Mat
import org.opencv.core.MatOfInt
import org.opencv.core.MatOfPoint
import org.opencv.core.MatOfPoint2f
import org.opencv.core.Size
import org.opencv.geometry.Geometry
import org.opencv.imgproc.Imgproc
import kotlin.math.hypot

object Cv {
    val ready: Boolean by lazy { OpenCVLoader.initLocal() }
}

class Overlay(val quad: Quad, val aspect: Float, val progress: Float, val ready: Boolean)

class DocumentDetector(private val onResult: (Overlay?) -> Unit) : ImageAnalysis.Analyzer {
    private val tracker = QuadTracker()
    private var bytes = ByteArray(0)

    @Volatile
    private var resetRequested = false
    fun reset() {
        resetRequested = true
    }

    override fun analyze(image: ImageProxy) {
        try {
            if (resetRequested) {
                resetRequested = false
                tracker.reset()
            }
            val w = image.width;
            val h = image.height
            val turn = image.imageInfo.rotationDegrees
            val (uw, uh) = if (turn == 90 || turn == 270) h to w else w to h
            val upright = findQuad(image)?.let { Frame.rotate(it, w, h, turn) }
                ?.takeIf { it.plausible(uw, uh) }
            val progress = tracker.update(upright, hypot(uw.toDouble(), uh.toDouble()))
            onResult(tracker.smoothed?.let {
                Overlay(
                    it.scaled(1.0 / uw, 1.0 / uh), uw.toFloat() / uh, progress, tracker.ready
                )
            })
        } catch (e: Throwable) {
            tracker.reset()
            onResult(null)
        } finally {
            image.close()
        }
    }

    private fun findQuad(image: ImageProxy): Quad? {
        val plane = image.planes[0]
        val buffer = plane.buffer
        val n = buffer.remaining()
        if (bytes.size < n) bytes = ByteArray(n)
        buffer.get(bytes, 0, n)
        val w = image.width;
        val h = image.height

        val mats = ArrayList<Mat>()
        fun <T : Mat> T.keep(): T {
            mats += this; return this
        }
        try {
            val full = Mat(h, plane.rowStride, CvType.CV_8UC1).keep()
            full.put(0, 0, bytes, 0, n)
            val gray = full.submat(0, h, 0, w).keep()
            val blur = Mat().keep()
            Imgproc.GaussianBlur(gray, blur, Size(5.0, 5.0), 0.0)

            val scratch = Mat().keep()
            val otsu = Imgproc.threshold(
                blur, scratch, 0.0, 255.0, Imgproc.THRESH_BINARY or Imgproc.THRESH_OTSU
            )
            val edges = Mat().keep()
            Imgproc.Canny(blur, edges, otsu * 0.5, otsu)
            val kernel = Imgproc.getStructuringElement(Imgproc.MORPH_RECT, Size(3.0, 3.0)).keep()
            Imgproc.dilate(edges, edges, kernel)

            val contours = ArrayList<MatOfPoint>()
            Imgproc.findContours(
                edges, contours, Mat().keep(), Imgproc.RETR_LIST, Imgproc.CHAIN_APPROX_SIMPLE
            )

            var best: Quad? = null
            var bestArea = w.toDouble() * h * 0.15
            for (c in contours) {
                val points = c.toArray()
                val index = MatOfInt()
                Geometry.convexHull(c, index)
                val hull = MatOfPoint2f(*index.toArray().map { points[it] }.toTypedArray())
                val approx = MatOfPoint2f()
                Geometry.approxPolyDP(hull, approx, 0.02 * Geometry.arcLength(hull, true), true)
                if (approx.total() == 4L) {
                    val area = Geometry.contourArea(approx)
                    if (area > bestArea) {
                        Quad.ordered(approx.toList().map { Pt(it.x, it.y) })
                            ?.let { best = it; bestArea = area }
                    }
                }
                c.release(); index.release(); hull.release(); approx.release()
            }
            return best
        } finally {
            mats.forEach { it.release() }
        }
    }
}