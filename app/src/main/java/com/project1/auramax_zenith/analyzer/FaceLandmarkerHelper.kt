package com.project1.auramax_zenith.analyzer

import android.content.Context
import android.graphics.Bitmap
import android.os.SystemClock
import android.util.Log
import androidx.camera.core.ImageProxy
import com.google.mediapipe.framework.image.BitmapImageBuilder
import com.google.mediapipe.framework.image.MPImage
import com.google.mediapipe.tasks.core.BaseOptions
import com.google.mediapipe.tasks.vision.core.RunningMode
import com.google.mediapipe.tasks.vision.facelandmarker.FaceLandmarker
import com.google.mediapipe.tasks.vision.facelandmarker.FaceLandmarkerResult

class FaceLandmarkerHelper(
    val context: Context,
    val faceLandmarkerListener: LandmarkerListener?
) {
    private var faceLandmarker: FaceLandmarker? = null

    init {
        setupFaceLandmarker()
    }

    private fun setupFaceLandmarker() {
        try {
            val baseOptionsBuilder = BaseOptions.builder().setModelAssetPath("face_landmarker.task")
            val baseOptions = baseOptionsBuilder.build()

            val optionsBuilder = FaceLandmarker.FaceLandmarkerOptions.builder()
                .setBaseOptions(baseOptions)
                .setMinFaceDetectionConfidence(MinFaceDetectionConfidence)
                .setMinTrackingConfidence(MinFaceTrackingConfidence)
                .setMinFacePresenceConfidence(MinFacePresenceConfidence)
                .setNumFaces(MaxNumFaces)
                .setRunningMode(RunningMode.LIVE_STREAM)
                .setResultListener(this::returnLivestreamResult)
                .setErrorListener(this::returnLivestreamError)

            val options = optionsBuilder.build()
            faceLandmarker = FaceLandmarker.createFromOptions(context, options)
        } catch (e: IllegalStateException) {
            faceLandmarkerListener?.onError("Face Landmarker failed to initialize. See error logs for details")
            Log.e("FaceLandmarkerHelper", "Face Landmarker failed to load model with error: " + e.message)
        } catch (e: RuntimeException) {
            faceLandmarkerListener?.onError("Face Landmarker failed to initialize. See error logs for details")
            Log.e("FaceLandmarkerHelper", "Face Landmarker failed to load model with error: " + e.message)
        }
    }

    fun detectLiveStream(imageProxy: ImageProxy, isFrontCamera: Boolean) {
        if (faceLandmarker == null) return

        val frameTime = SystemClock.uptimeMillis()
        val bitmapBuffer = imageProxy.toBitmap() // Get bitmap
        
        // Let's manually rotate the bitmap buffer or pass the rotation to MediaPipe if supported.
        // Actually, MediaPipe can handle rotation via ImageProcessingOptions, but currently we just set the image correctly or deal with it.
        // To keep this incredibly simple, we will just pass the basic image and handle basic rotation if needed.
        // We close the imageProxy here.
        imageProxy.close()
        
        val mpImage = BitmapImageBuilder(bitmapBuffer).build()
        // Wait, what if we just use ImageProxy directly?
        
        try {
            faceLandmarker?.detectAsync(mpImage, frameTime)
        } catch (e: Exception) {
            Log.e("FaceLandmarkerHelper", "Failed to detect face landmarker", e)
        }
    }

    // Return the results
    private fun returnLivestreamResult(result: FaceLandmarkerResult, mpImage: MPImage) {
        faceLandmarkerListener?.onResults(
            ResultBundle(
                result,
                mpImage.width,
                mpImage.height
            )
        )
    }

    private fun returnLivestreamError(error: RuntimeException) {
        faceLandmarkerListener?.onError(error.message ?: "An unknown error has occurred")
    }

    companion object {
        const val MinFaceDetectionConfidence = 0.5f
        const val MinFaceTrackingConfidence = 0.5f
        const val MinFacePresenceConfidence = 0.5f
        const val MaxNumFaces = 1
    }

    data class ResultBundle(
        val results: FaceLandmarkerResult,
        val inputImageHeight: Int,
        val inputImageWidth: Int,
    )

    interface LandmarkerListener {
        fun onError(error: String)
        fun onResults(resultBundle: ResultBundle)
    }
}
