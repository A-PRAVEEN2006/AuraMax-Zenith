package com.project1.auramax_zenith.analyzer

import com.google.mediapipe.tasks.components.containers.NormalizedLandmark
import com.project1.auramax_zenith.viewmodel.Gender
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.atan2
import kotlin.math.pow
import kotlin.math.sqrt

data class Point3D(val x: Float, val y: Float, val z: Float)

data class FaceAnalysisResult(
    val overallScore: Float, 
    val potentialScore: Float,
    val jawlineScore: Float,
    val cheekbonesScore: Float,
    val masculinityScore: Float, // For Male
    val beautyScore: Float,      // For Female
    val skinQualityScore: Float,
    val hairQualityScore: Float,
    val adviceMap: Map<String, List<String>>
)

object FaceMath {

    private fun mapToPoint(landmark: Any?): Point3D? {
        if (landmark is NormalizedLandmark) {
            return Point3D(landmark.x(), landmark.y(), landmark.z())
        }
        return try {
            val hasX = landmark?.javaClass?.getMethod("x")
            val hasY = landmark?.javaClass?.getMethod("y")
            val hasZ = landmark?.javaClass?.getMethod("z")

            if (hasX != null && hasY != null && hasZ != null) {
                val x = hasX.invoke(landmark) as Float
                val y = hasY.invoke(landmark) as Float
                val z = hasZ.invoke(landmark) as Float
                Point3D(x, y, z)
            } else null
        } catch (_: Exception) {
            null
        }
    }

    private const val FOREHEAD_TOP = 10
    private const val LEFT_EYE_OUTER = 33
    private const val LEFT_EYE_INNER = 133
    private const val RIGHT_EYE_INNER = 362
    private const val RIGHT_EYE_OUTER = 263

    private const val CHIN_BOTTOM = 152
    private const val NOSE_TIP = 1
    
    private const val LEFT_JAW_CORNER = 132
    private const val LEFT_EAR_TRAGUS = 234
    
    private const val RIGHT_JAW_CORNER = 361
    private const val RIGHT_EAR_TRAGUS = 454

    private const val LEFT_CHEEKBONE = 227
    private const val RIGHT_CHEEKBONE = 447

    fun analyze(landmarks: List<Any>, gender: Gender): FaceAnalysisResult {
        if (landmarks.isEmpty()) return fallbackResult()

        val points = landmarks.mapNotNull { mapToPoint(it) }
        val isFemale = gender == Gender.FEMALE

        if (points.size < 468) {
            return fallbackResult()
        }

        // 1. Eyes Domain (Canthal Tilt)
        val leftCanthalTilt = calculateSlopeAngle(points[LEFT_EYE_INNER], points[LEFT_EYE_OUTER])
        val rightCanthalTilt = calculateSlopeAngle(points[RIGHT_EYE_INNER], points[RIGHT_EYE_OUTER])
        val avgTilt = (leftCanthalTilt + rightCanthalTilt) / 2f

        val eyesScore = when {
            avgTilt > 4f -> 8.8f
            avgTilt > 2f -> 7.8f
            avgTilt in 0f..2f -> 6.6f
            avgTilt > -2f -> 5.4f
            else -> 4.2f
        }.coerceIn(3.5f, 9.5f)

        // 2. Jawline Domain (Gonial Angle proxy)
        val gonialLeft = calculateAngle(points[LEFT_EAR_TRAGUS], points[LEFT_JAW_CORNER], points[CHIN_BOTTOM])
        val gonialRight = calculateAngle(points[RIGHT_EAR_TRAGUS], points[RIGHT_JAW_CORNER], points[CHIN_BOTTOM])
        val avgGonial = (gonialLeft + gonialRight) / 2f

        val jawlineScore = when {
            avgGonial in 118f..126f -> 8.8f
            avgGonial in 112f..118f || avgGonial in 126f..132f -> 7.4f
            avgGonial > 138f || avgGonial < 105f -> 4.8f
            else -> 6.0f
        }.coerceIn(3.5f, 9.5f)

        // 3. Cheekbones Domain (Bizygomatic width vs Bigonial width ratio)
        val bizygomaticWidth = calculateDistance(points[LEFT_CHEEKBONE], points[RIGHT_CHEEKBONE])
        val bigonialWidth = calculateDistance(points[LEFT_JAW_CORNER], points[RIGHT_JAW_CORNER])
        val cheekToJawRatio = bizygomaticWidth / (bigonialWidth + 1e-4f)

        val cheekbonesScore = when {
            cheekToJawRatio > 1.32f -> 8.6f
            cheekToJawRatio > 1.18f -> 7.5f
            cheekToJawRatio > 1.08f -> 6.4f
            else -> 5.0f
        }.coerceIn(3.5f, 9.5f)

        // 4. Facial Symmetry (Scale-invariant left/right balance)
        val leftJawDist = calculateDistance(points[NOSE_TIP], points[LEFT_JAW_CORNER])
        val rightJawDist = calculateDistance(points[NOSE_TIP], points[RIGHT_JAW_CORNER])
        val leftEyeDist = calculateDistance(points[NOSE_TIP], points[LEFT_EYE_OUTER])
        val rightEyeDist = calculateDistance(points[NOSE_TIP], points[RIGHT_EYE_OUTER])

        val jawAsym = abs(leftJawDist - rightJawDist) / (bizygomaticWidth + 1e-4f)
        val eyeAsym = abs(leftEyeDist - rightEyeDist) / (bizygomaticWidth + 1e-4f)
        val totalAsym = (jawAsym + eyeAsym) / 2f
        val symmetryScore = (9.5f - (totalAsym * 28f)).coerceIn(3.5f, 9.5f)

        // 5. Facial Width-to-Height & Gender-specific Harmony
        val faceHeight = calculateDistance(points[FOREHEAD_TOP], points[CHIN_BOTTOM])
        val jawToHeight = (bigonialWidth / (faceHeight + 1e-4f))
        val fwhrBonus = if (jawToHeight in 0.55f..0.72f) 8.2f else 6.4f

        val masculinityScore = if (!isFemale) {
            ((jawlineScore * 0.45f) + (cheekbonesScore * 0.25f) + (eyesScore * 0.20f) + (fwhrBonus * 0.10f))
                .coerceIn(3.5f, 9.6f)
        } else 0f

        val beautyScore = if (isFemale) {
            ((symmetryScore * 0.35f) + (cheekbonesScore * 0.30f) + (eyesScore * 0.25f) + (jawlineScore * 0.10f))
                .coerceIn(3.5f, 9.6f)
        } else 0f

        // Geometry-only fallback cannot inspect skin texture/hair density directly; use neutral baseline
        val skinQuality = 7.0f
        val hairQuality = 7.0f

        val primaryDim = if (isFemale) beautyScore else masculinityScore
        val finalOverall = ((primaryDim * 0.40f) + (symmetryScore * 0.25f) + (jawlineScore * 0.20f) + (cheekbonesScore * 0.15f))
            .coerceIn(1.0f, 9.5f)
        val finalPotential = (finalOverall + 0.8f).coerceIn(finalOverall + 0.2f, 9.8f)

        return FaceAnalysisResult(
            overallScore = finalOverall,
            potentialScore = finalPotential,
            jawlineScore = jawlineScore,
            cheekbonesScore = cheekbonesScore,
            masculinityScore = masculinityScore,
            beautyScore = beautyScore,
            skinQualityScore = skinQuality,
            hairQualityScore = hairQuality,
            adviceMap = generateAdvice(finalOverall, jawlineScore, cheekbonesScore, symmetryScore, eyesScore, isFemale)
        )
    }

    private fun generateAdvice(
        overall: Float,
        jawline: Float,
        cheekbones: Float,
        symmetry: Float,
        eyes: Float,
        isFemale: Boolean
    ): Map<String, List<String>> {
        val strengths = mutableListOf<String>()
        val improvements = mutableListOf<String>()

        if (overall >= 7.5f) strengths.add("Strong overall facial harmony and balanced proportions.")
        if (jawline >= 7.5f) strengths.add("Well-defined gonial angle and mandibular contour.")
        else improvements.add("Jawline definition can benefit from lower body fat and posture alignment.")

        if (cheekbones >= 7.5f) strengths.add("Prominent bizygomatic width creating strong upper-midface structure.")
        else improvements.add("Midface contrast can be enhanced with grooming and lighting angles.")

        if (symmetry >= 7.5f) strengths.add("High bilateral facial symmetry.")
        else improvements.add("Subtle left-right asymmetry detected; balanced sleep posture and camera alignment help.")

        if (eyes >= 7.5f) strengths.add("Positive canthal tilt and balanced orbital framing.")

        if (strengths.isEmpty()) strengths.add("Balanced foundational facial structure (offline geometric scan).")
        if (improvements.isEmpty()) improvements.add("Maintain hydration, skincare consistency, and neck posture.")

        val map = linkedMapOf<String, List<String>>(
            "Strengths" to strengths,
            "Improvements" to improvements
        )

        if (isFemale) {
            map["Structure & Harmony"] = listOf("Offline geometric scan complete. Connect online for skin & hair texture diagnostics.")
            map["Color Analysis & Fashion"] = listOf("Jewel tones (ruby, emerald) and warm neutrals complement South Asian phenotypes.")
        } else {
            map["Perfect Jawline"] = listOf("Maintain low body fat and proper tongue/neck posture for maximal mandibular definition.")
            map["Region Color Analysis"] = listOf("Earth tones, charcoal, and deep navies complement Indian skin tones.")
        }

        return map
    }

    private fun fallbackResult() = FaceAnalysisResult(0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, emptyMap())

    private fun calculateDistance(p1: Point3D, p2: Point3D): Float {
        return sqrt((p2.x - p1.x).pow(2) + (p2.y - p1.y).pow(2))
    }

    private fun calculateSlopeAngle(p1: Point3D, p2: Point3D): Float {
        val dx = p2.x - p1.x
        val dy = p2.y - p1.y
        val angleRad = atan2(-dy, abs(dx))
        return Math.toDegrees(angleRad.toDouble()).toFloat()
    }

    private fun calculateAngle(p1: Point3D, p2: Point3D, p3: Point3D): Float {
        val v1x = p1.x - p2.x
        val v1y = p1.y - p2.y
        val v2x = p3.x - p2.x
        val v2y = p3.y - p2.y

        val dotProduct = (v1x * v2x) + (v1y * v2y)
        val mag1 = sqrt(v1x * v1x + v1y * v1y)
        val mag2 = sqrt(v2x * v2x + v2y * v2y)
        val denom = mag1 * mag2
        if (denom <= 1e-6f) return 120f

        val cosTheta = (dotProduct / denom).coerceIn(-1f, 1f)
        val angleRad = acos(cosTheta)
        return Math.toDegrees(angleRad.toDouble()).toFloat()
    }
}
