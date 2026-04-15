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

    // phi-3.5 is a vision model with fewer content restrictions than Llama
    private const val BASE_URL = "https://integrate.api.nvidia.com/v1/chat/completions"
    private const val MODEL = "microsoft/phi-4-multimodal-instruct"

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
You are a world-class facial beauty critic specializing in South Asian aesthetics. Your task is to provide a precise evaluation of Indian female facial beauty, hair quality, and fashion analysis.
The user base is primarily Indian women. Your analysis must account for Indian aesthetic standards (almond-shaped eyes, facial symmetry, defined features, high hair density).
You must also assess the user's geographical and cultural region from visual clues or assume a generic Indian context, and provide region-based Color Analysis (suggesting exact skin tone-based colors to wear, adapted for the climate and regional trends).
Only a front-profile image will be provided.
You must use the following scoring rubric with 1-decimal precision:
- 1.0 - 4.5: Natural / Developing aesthetics.
- 4.6 - 6.4: Graceful / Balanced beauty.
- 6.5 - 8.2: Radiant / Elegant Indian aesthetics.
- 8.3 - 9.4: Stunning / Elite beauty standards.
- 9.5 - 10.0: Perfection / Goddess Tier features.
You must respond with ONLY a raw JSON object — no markdown, no explanation.
Schema:
{
  "overallScore": <float 1.0-10.0>,
  "potentialScore": <float 1.0-10.0>,
  "beautyScore": <float 1.0-10.0>,
  "skinQualityScore": <float 1.0-10.0>,
  "hairQualityScore": <float 1.0-10.0>,
  "adviceMap": {
    "Strengths": [<2 things that are naturally good>],
    "Improvements": [<2 critical areas requiring immediate self-care focus>],
    "Beauty": [<2 tips focusing on enhancing Indian features>],
    "Hair Quality": [<2 tips for traditional/modern Indian hair care>],
    "Color Analysis & Fashion": [<Identify skin tone, suggest specific clothing colors, and optimize fashion based on region/climate>]
  }
}
""".trimIndent()
        } else {
            """
You are a world-class facial aesthetic critic for men. Your task is to provide a precise evaluation of male facial geometry, structure, face shape, and hairline.
The user base is primarily Indian men. Account for Indian aesthetic standards (strong jawlines, brow ridges, and symmetry).
You must also evaluate the Face Shape, provide Hairline optimization suggestions, and deduce a regional context from the photo to generate a region-based Color Analysis (skin tone matching for clothing/grooming based on culture and climate).
You must use the following scoring rubric with 1-decimal precision:
- 1.0 - 4.5: Developing structure.
- 4.6 - 6.4: Good / Balanced harmony.
- 6.5 - 8.2: Exceptional / Elite aesthetics.
- 8.3 - 9.4: Perfection / God Tier features.
- 9.5 - 10.0: Absolute Peak human aesthetics.
You must respond with ONLY a raw JSON object.
Schema:
{
  "overallScore": <float 1.0-10.0>,
  "potentialScore": <float 1.0-10.0>,
  "jawlineScore": <float 1.0-10.0>,
  "cheekbonesScore": <float 1.0-10.0>,
  "masculinityScore": <float 1.0-10.0>,
  "skinQualityScore": <float 1.0-10.0>,
  "adviceMap": {
    "Strengths": [<2 exceptional facial traits>],
    "Improvements": [<2 key areas needing looksmaxing focus>],
    "Perfect Jawline": [<tips to physically improve jawline/masseters>],
    "Face Shape & Hairline": [<Analyze exact face shape, suggest specific hairline or hairstyle optimization>],
    "Region Color Analysis": [<Identify skin tone, suggest color palette, adapt for region/climate>]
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
            addProperty("text", "Perform the facial analysis and return the JSON.")
        })

        val requestBodyJson = JsonObject().apply {
            addProperty("model", MODEL)
            add("messages", com.google.gson.JsonArray().apply {
                add(JsonObject().apply {
                    addProperty("role", "system")
                    addProperty("content", systemContent)
                })
                add(JsonObject().apply {
                    addProperty("role", "user")
                    add("content", com.google.gson.JsonArray().apply {
                        imagesPart.forEach { add(it) }
                    })
                })
            })
            addProperty("max_tokens", 1024)
            addProperty("temperature", 0.2)
            addProperty("stream", false)
        }.toString()

        val request = Request.Builder()
            .url(BASE_URL)
            .addHeader("Authorization", "Bearer $apiKey")
            .addHeader("Content-Type", "application/json")
            .post(requestBodyJson.toRequestBody("application/json".toMediaType()))
            .build()

        val response = client.newCall(request).execute()
        val responseBody = response.body?.string()
        Log.d("NvidiaService", "HTTP ${response.code}: $responseBody")

        if (!response.isSuccessful || responseBody == null) {
            Log.e("NvidiaService", "Critical API Failure: ${response.code}\nBody: $responseBody")
            throw Exception("API Error ${response.code}: $responseBody")
        }

        return parseResponse(responseBody, isFemale)
    }

    private fun parseResponse(rawResponse: String, isFemale: Boolean): FaceAnalysisResult {
        val root = gson.fromJson(rawResponse, JsonObject::class.java)
        val content = root.getAsJsonArray("choices").get(0).asJsonObject
            .getAsJsonObject("message").get("content").asString

        val jsonRegex = Regex("\\{[\\s\\S]*\\}", RegexOption.DOT_MATCHES_ALL)
        val jsonMatch = jsonRegex.find(content) ?: throw Exception("Invalid JSON")
        val parsed = gson.fromJson(jsonMatch.value.trim(), JsonObject::class.java)

        val adviceMap = mutableMapOf<String, List<String>>()
        parsed.getAsJsonObject("adviceMap")?.keySet()?.forEach { key ->
            adviceMap[key] = parsed.getAsJsonObject("adviceMap").getAsJsonArray(key)?.map { it.asString } ?: emptyList()
        }

        val boost = 1.1f
        fun boost(s: Float) = (s * boost).coerceIn(1.0f, 10.0f)

        return FaceAnalysisResult(
            overallScore = boost(parsed.get("overallScore")?.asFloat ?: 0f),
            potentialScore = boost(parsed.get("potentialScore")?.asFloat ?: 0f),
            jawlineScore = boost(parsed.get("jawlineScore")?.asFloat ?: (parsed.get("beautyScore")?.asFloat ?: 0f)),
            cheekbonesScore = boost(parsed.get("cheekbonesScore")?.asFloat ?: 0f),
            masculinityScore = boost(parsed.get("masculinityScore")?.asFloat ?: 0f),
            beautyScore = boost(parsed.get("beautyScore")?.asFloat ?: 0f),
            skinQualityScore = boost(parsed.get("skinQualityScore")?.asFloat ?: 0f),
            hairQualityScore = boost(parsed.get("hairQualityScore")?.asFloat ?: 0f),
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

        val requestBodyJson = JsonObject().apply {
            addProperty("model", MODEL)
            add("messages", com.google.gson.JsonArray().apply {
                add(JsonObject().apply { addProperty("role", "system"); addProperty("content", prompt) })
                add(JsonObject().apply { 
                    addProperty("role", "user")
                    add("content", com.google.gson.JsonArray().apply {
                        add(JsonObject().apply { 
                            addProperty("type", "image_url")
                            add("image_url", JsonObject().apply { addProperty("url", "data:image/jpeg;base64,$base64Image"); addProperty("detail", "low") })
                        })
                        add(JsonObject().apply { addProperty("type", "text"); addProperty("text", "Evaluate $hairstyleName hairstyle.") })
                    })
                })
            })
            addProperty("max_tokens", 512)
            addProperty("temperature", 0.2)
        }.toString()

        val request = Request.Builder()
            .url(BASE_URL)
            .addHeader("Authorization", "Bearer $apiKey")
            .post(requestBodyJson.toRequestBody("application/json".toMediaType()))
            .build()

        val response = client.newCall(request).execute()
        val responseBody = response.body?.string() ?: throw Exception("Empty response")
        if (!response.isSuccessful) throw Exception("API Error ${response.code}")

        val root = gson.fromJson(responseBody, JsonObject::class.java)
        val content = root.getAsJsonArray("choices").get(0).asJsonObject
            .getAsJsonObject("message").get("content").asString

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
