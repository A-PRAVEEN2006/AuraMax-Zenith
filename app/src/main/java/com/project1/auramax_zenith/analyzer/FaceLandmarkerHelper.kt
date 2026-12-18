package com.project1.auramax_zenith.analyzer

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Matrix
import android.os.SystemClock
import android.util.Log
import androidx.camera.core.ImageProxy
import com.google.mediapipe.framework.image.BitmapImageBuilder
import com.google.mediapipe.framework.image.MPImage
import com.google.mediapipe.tasks.components.containers.NormalizedLandmark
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
        if (faceLandmarker == null) {
            imageProxy.close()
            return
        }

        val frameTime = SystemClock.uptimeMillis()
        val rotationDegrees = imageProxy.imageInfo.rotationDegrees
        val bitmapBuffer = imageProxy.toBitmap()
        imageProxy.close()

        val rotatedBitmap = if (rotationDegrees != 0) {
            val matrix = Matrix().apply { postRotate(rotationDegrees.toFloat()) }
            Bitmap.createBitmap(bitmapBuffer, 0, 0, bitmapBuffer.width, bitmapBuffer.height, matrix, true)
        } else {
            bitmapBuffer
        }

        val mpImage = BitmapImageBuilder(rotatedBitmap).build()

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

        fun detectSingleImage(context: Context, bitmap: Bitmap): List<NormalizedLandmark> {
            return try {
                val baseOptions = BaseOptions.builder().setModelAssetPath("face_landmarker.task").build()
                val options = FaceLandmarker.FaceLandmarkerOptions.builder()
                    .setBaseOptions(baseOptions)
                    .setMinFaceDetectionConfidence(MinFaceDetectionConfidence)
                    .setMinFacePresenceConfidence(MinFacePresenceConfidence)
                    .setNumFaces(1)
                    .setRunningMode(RunningMode.IMAGE)
                    .build()

                FaceLandmarker.createFromOptions(context, options).use { landmarker ->
                    val mpImage = BitmapImageBuilder(bitmap).build()
                    landmarker.detect(mpImage).faceLandmarks().firstOrNull() ?: emptyList()
                }
            } catch (e: Exception) {
                Log.e("FaceLandmarkerHelper", "Single image detection failed", e)
                emptyList()
            }
        }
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
