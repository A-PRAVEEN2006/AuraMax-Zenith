package com.project1.auramax_zenith.network

import android.graphics.Bitmap
import android.util.Base64
import android.util.Log
import com.google.gson.Gson
import com.google.gson.JsonObject
import com.project1.auramax_zenith.analyzer.FaceAnalysisResult
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.ByteArrayOutputStream
import java.util.concurrent.TimeUnit

object NvidiaService {

    private const val BASE_URL = "https://integrate.api.nvidia.com/v1/chat/completions"
    private const val PRIMARY_MODEL = "nvidia/nemotron-3.5-super-vl-120b-a12b"
    private const val FALLBACK_MODEL = "google/gemma-3-12b-it"

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    private val gson = Gson()

    private fun bitmapToBase64(bitmap: Bitmap): String {
        val outputStream = ByteArrayOutputStream()
        val scaledBitmap = Bitmap.createScaledBitmap(bitmap, 448, 448, true)
        scaledBitmap.compress(Bitmap.CompressFormat.JPEG, 75, outputStream)
        return Base64.encodeToString(outputStream.toByteArray(), Base64.NO_WRAP)
    }

    suspend fun analyze(frontBitmap: Bitmap, sideBitmap: Bitmap?, apiKey: String, gender: com.project1.auramax_zenith.viewmodel.Gender): FaceAnalysisResult {
        val base64Front = bitmapToBase64(frontBitmap)
        val base64Side = sideBitmap?.let { bitmapToBase64(it) }

        val isFemale = gender == com.project1.auramax_zenith.viewmodel.Gender.FEMALE

        val systemContent = if (isFemale) {
            """
You are a world-class facial aesthetic critic specializing in South Asian phenotypes. Your task is to provide a precise evaluation of female facial geometry, structure, skin quality, and hair.
The user base is primarily Indian women. Your analysis must account for Indian aesthetic standards (facial symmetry, defined jawlines, cheekbone prominence, and high hair density).
You must also assess the user's geographical and cultural region from visual clues or assume a generic Indian context, and provide region-based Color Analysis.

SCORING RUBRIC (BE EXTREMELY CRITICAL - 10.0 IS NEARLY IMPOSSIBLE):
- 1.0 - 4.9: Developing / Natural aesthetics.
- 5.0 - 6.5: Balanced / Harmonious features.
- 6.6 - 7.9: Distinctive / Above Average attractiveness.
- 8.0 - 8.9: Exceptional / Elite beauty.
- 9.0 - 9.4: Legendary / Supermodel standard.
- 9.5 - 10.0: Perfect / "Goddess Tier" (Historically rare).

IMPORTANT:
1. "potentialScore" MUST always be higher than "overallScore".
2. Avoid giving "overallScore" exactly 9.4 unless the features are truly elite.

You must respond with ONLY a raw JSON object.
Schema:
{
  "overallScore": <float 1.0-10.0>,
  "potentialScore": <float 1.0-10.0>,
  "beautyScore": <float 1.0-10.0>,
  "jawlineScore": <float 1.0-10.0>,
  "cheekbonesScore": <float 1.0-10.0>,
  "skinQualityScore": <float 1.0-10.0>,
  "hairQualityScore": <float 1.0-10.0>,
  "adviceMap": {
    "Strengths": ["..."],
    "Improvements": ["..."],
    "Structure & Harmony": ["..."],
    "Hair Growth": ["..."],
    "Color Analysis & Fashion": ["..."]
  }
}
""".trimIndent()
        } else {
            """
You are a world-class facial aesthetic critic for men. Your task is to provide a precise evaluation of male facial geometry, structure, face shape, and hair quality.
The user base is primarily Indian men. Account for Indian aesthetic standards (strong jawlines, brow ridges, and symmetry).
You must also evaluate the Face Shape and provide region-based Color Analysis.

SCORING RUBRIC (BE EXTREMELY CRITICAL - 10.0 IS NEARLY IMPOSSIBLE):
- 1.0 - 4.9: Developing / Common structure.
- 5.0 - 6.5: Balanced / Average harmony.
- 6.6 - 7.9: Strong / Noteworthy aesthetics.
- 8.0 - 8.9: Elite / Model tier features.
- 9.0 - 9.4: World Class / "God Tier" aesthetics.
- 9.5 - 10.0: Absolute Peak human aesthetics (Historically rare).

IMPORTANT:
1. "potentialScore" MUST always be higher than "overallScore".
2. Avoid giving "overallScore" exactly 9.4 unless the features are truly elite.

You must respond with ONLY a raw JSON object.
Schema:
{
  "overallScore": <float 1.0-10.0>,
  "potentialScore": <float 1.0-10.0>,
  "jawlineScore": <float 1.0-10.0>,
  "cheekbonesScore": <float 1.0-10.0>,
  "masculinityScore": <float 1.0-10.0>,
  "skinQualityScore": <float 1.0-10.0>,
  "hairQualityScore": <float 1.0-10.0>,
  "adviceMap": {
    "Strengths": ["..."],
    "Improvements": ["..."],
    "Perfect Jawline": ["..."],
    "Face Shape & Hair": ["..."],
    "Region Color Analysis": ["..."]
  }
}
""".trimIndent()
        }


        val imagesPart = mutableListOf<JsonObject>()
        imagesPart.add(JsonObject().apply {
            addProperty("type", "image_url")
            add("image_url", JsonObject().apply {
                addProperty("url", "data:image/jpeg;base64,$base64Front")
                addProperty("detail", "high")
            })
        })
        base64Side?.let {
            imagesPart.add(JsonObject().apply {
                addProperty("type", "image_url")
                add("image_url", JsonObject().apply {
                    addProperty("url", "data:image/jpeg;base64,$it")
                    addProperty("detail", "high")
                })
            })
        }
        imagesPart.add(JsonObject().apply {
            addProperty("type", "text")
            addProperty("text", "Evaluate this face according to the provided rubric and JSON schema.")
        })

        val content = executeVisionChat(
            apiKey = apiKey,
            systemContent = systemContent,
            userParts = imagesPart,
            maxTokens = 1024,
            temperature = 0.3
        )
        return parseResponse(content, isFemale)
    }

    private fun executeVisionChat(
        apiKey: String,
        systemContent: String,
        userParts: List<JsonObject>,
        maxTokens: Int,
        temperature: Double
    ): String {
        val models = listOf(PRIMARY_MODEL, FALLBACK_MODEL)
        var lastError: Exception? = null

        for (model in models) {
            val requestBodyJson = JsonObject().apply {
                addProperty("model", model)
                add("messages", com.google.gson.JsonArray().apply {
                    add(JsonObject().apply {
                        addProperty("role", "system")
                        addProperty("content", systemContent)
                    })
                    add(JsonObject().apply {
                        addProperty("role", "user")
                        add("content", com.google.gson.JsonArray().apply {
                            userParts.forEach { add(it) }
                        })
                    })
                })
                addProperty("max_tokens", maxTokens)
                addProperty("temperature", temperature)
                addProperty("stream", false)
            }.toString()

            val request = Request.Builder()
                .url(BASE_URL)
                .addHeader("Authorization", "Bearer $apiKey")
                .addHeader("Content-Type", "application/json")
                .post(requestBodyJson.toRequestBody("application/json".toMediaType()))
                .build()

            client.newCall(request).execute().use { response ->
                val responseBody = response.body?.string()
                if (response.isSuccessful && responseBody != null) {
                    val root = gson.fromJson(responseBody, JsonObject::class.java)
                    val choices = root.getAsJsonArray("choices") ?: throw Exception("Invalid API Response Structure")
                    if (choices.size() == 0) throw Exception("AI Refused to answer or Error")
                    return choices.get(0).asJsonObject
                        .getAsJsonObject("message")?.get("content")?.asString
                        ?: throw Exception("Empty AI content")
                }

                Log.e("NvidiaService", "API Failure ($model): HTTP ${response.code}")
                val err = Exception("API Error ${response.code}: ${responseBody ?: "Unknown error"}")
                lastError = err
                // Retry with fallback model only if the model endpoint itself is gone/not found
                if (response.code != 404 && response.code != 410) {
                    throw err
                }
            }
        }
        throw lastError ?: Exception("All NVIDIA vision models failed")
    }

    private fun parseResponse(content: String, isFemale: Boolean): FaceAnalysisResult {
        Log.d("NvidiaService", "Raw AI Content Trace: $content")

        val jsonRegex = Regex("\\{[\\s\\S]*\\}", RegexOption.DOT_MATCHES_ALL)
        val jsonMatch = jsonRegex.find(content) ?: throw Exception("Could not find JSON in AI response")
        val parsed = gson.fromJson(jsonMatch.value.trim(), JsonObject::class.java)

        val adviceMap = mutableMapOf<String, List<String>>()
        parsed.getAsJsonObject("adviceMap")?.keySet()?.forEach { key ->
            adviceMap[key] = parsed.getAsJsonObject("adviceMap").getAsJsonArray(key)?.map { it.asString } ?: emptyList()
        }

        // --- ENFORCEMENT LOGIC ---
        var overall = parsed.get("overallScore")?.asFloat ?: 5.0f
        var potential = parsed.get("potentialScore")?.asFloat ?: (overall + 0.5f)
        
        // Ensure potential is always higher than overall
        if (potential <= overall) {
            potential = (overall + 0.5f).coerceAtMost(10.0f)
        }

        // Clamp values to valid range
        fun clamp(s: Float) = s.coerceIn(1.0f, 10.0f)

        return FaceAnalysisResult(
            overallScore = clamp(overall),
            potentialScore = clamp(potential),
            jawlineScore = clamp(parsed.get("jawlineScore")?.asFloat ?: 5.0f),
            cheekbonesScore = clamp(parsed.get("cheekbonesScore")?.asFloat ?: 5.0f),
            masculinityScore = clamp(parsed.get("masculinityScore")?.asFloat ?: 0.0f),
            beautyScore = clamp(parsed.get("beautyScore")?.asFloat ?: 0.0f),
            skinQualityScore = clamp(parsed.get("skinQualityScore")?.asFloat ?: 5.0f),
            hairQualityScore = clamp(parsed.get("hairQualityScore")?.asFloat ?: 5.0f),
            adviceMap = adviceMap
        )
    }

    // ── Hairstyle Analysis ────────────────────────────────────────────────────

    // ── Hairstyle Analysis (Refactored for Parallel Execution) ────────────────

    suspend fun analyzeHairstyleText(
        bitmap: Bitmap,
        apiKey: String,
        hairstyleName: String
    ): com.project1.auramax_zenith.viewmodel.HairstyleResult {
        val base64Image = bitmapToBase64(bitmap)
        val prompt = """
            You are a professional hair consultant and facial anthropometry expert. Analyze the face and evaluate the "$hairstyleName" hairstyle.
            Return ONLY raw JSON: { "suitabilityScore": <float>, "faceShape": <string>, "verdict": <string>, "stylingTips": [<string>] }
        """.trimIndent()

        val userParts = listOf(
            JsonObject().apply {
                addProperty("type", "image_url")
                add("image_url", JsonObject().apply {
                    addProperty("url", "data:image/jpeg;base64,$base64Image")
                    addProperty("detail", "low")
                })
            },
            JsonObject().apply {
                addProperty("type", "text")
                addProperty("text", "Evaluate $hairstyleName hairstyle.")
            }
        )

        val content = executeVisionChat(
            apiKey = apiKey,
            systemContent = prompt,
            userParts = userParts,
            maxTokens = 512,
            temperature = 0.2
        )

        val jsonMatch = Regex("\\{[\\s\\S]*\\}").find(content) ?: throw Exception("No JSON")
        val parsed = gson.fromJson(jsonMatch.value.trim(), JsonObject::class.java)

        return com.project1.auramax_zenith.viewmodel.HairstyleResult(
            suitabilityScore = parsed.get("suitabilityScore")?.asFloat ?: 5f,
            faceShape = parsed.get("faceShape")?.asString ?: "Unknown",
            verdict = parsed.get("verdict")?.asString ?: "",
            stylingTips = parsed.getAsJsonArray("stylingTips")?.map { it.asString } ?: emptyList()
        )
    }

    suspend fun generateHairstyleImage(bitmap: Bitmap, apiKey: String, hairstyleName: String): String? {
        val base64Image = bitmapToBase64(bitmap)
        return try {
            val imgReqJson = JsonObject().apply {
                addProperty("prompt", "Portrait of person with $hairstyleName hairstyle, matching face exactly, cinematic, 8k")
                addProperty("image", base64Image)
                addProperty("strength", 0.6)
                addProperty("steps", 20)
            }.toString()
            
            val imgReq = Request.Builder()
                .url("https://ai.api.nvidia.com/v1/genai/stabilityai/sdxl")
                .addHeader("Authorization", "Bearer $apiKey")
                .addHeader("Accept", "application/json")
                .post(imgReqJson.toRequestBody("application/json".toMediaType()))
                .build()

            val imgRes = client.newCall(imgReq).execute()
            val bodyStr = imgRes.body?.string()
            if (imgRes.isSuccessful && bodyStr != null) {
                val rootObj = gson.fromJson(bodyStr, JsonObject::class.java)
                if (rootObj.has("data")) rootObj.getAsJsonArray("data").get(0).asJsonObject.get("b64_json").asString
                else if (rootObj.has("artifacts")) rootObj.getAsJsonArray("artifacts").get(0).asJsonObject.get("base64").asString
                else rootObj.get("image")?.asString ?: rootObj.get("base64")?.asString
            } else null
        } catch (e: Exception) { null }
    }
}
