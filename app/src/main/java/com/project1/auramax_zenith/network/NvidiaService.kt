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
    private const val MODEL = "microsoft/phi-3.5-vision-instruct"

    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(90, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    private val gson = Gson()

    private fun bitmapToBase64(bitmap: Bitmap): String {
        val outputStream = ByteArrayOutputStream()
        val scaledBitmap = Bitmap.createScaledBitmap(bitmap, 512, 512, true)
        scaledBitmap.compress(Bitmap.CompressFormat.JPEG, 80, outputStream)
        return Base64.encodeToString(outputStream.toByteArray(), Base64.NO_WRAP)
    }

    suspend fun analyze(frontBitmap: Bitmap, sideBitmap: Bitmap, apiKey: String): FaceAnalysisResult {
        val base64Front = bitmapToBase64(frontBitmap)
        val base64Side = bitmapToBase64(sideBitmap)

        // Refined 'No Mercy' judge — encourages variance and 0.1 granularity
        val systemContent = """
You are a world-class facial aesthetic critic. Your task is to provide a highly precise, objective evaluation of facial geometry and skin health from two images (front and side profiles).
You must use the following strict scoring rubric with 1-decimal precision (e.g., 5.3, 4.7, 8.2):
- 1.0 - 3.9: Significant developmental or structural shortcomings.
- 4.0 - 5.5: Average / common facial structure. Most people fall here.
- 5.6 - 6.9: Above average / high-potential facial structure.
- 7.0 - 8.4: Elite / model-tier features (exceptional harmony).
- 8.5 - 9.9: Mythical perfection (reserved for top-tier beauty).
Do NOT default to 5.0. Be extremely specific.
You must respond with ONLY a raw JSON object — no markdown, no explanation, no extra text. Just the JSON.
Schema:
{
  "overallScore": <float 1.0-9.9>,
  "potentialScore": <float 1.0-9.9, genetic potential for growth>,
  "jawlineScore": <float 1.0-9.9>,
  "cheekbonesScore": <float 1.0-9.9>,
  "masculinityScore": <float 1.0-9.9>,
  "skinQualityScore": <float 1.0-9.9, clarity, texture, and health>,
  "adviceMap": {
    "Potential": [<2 tips for realizing genetic potential>],
    "Jawline": [<2 wellness/improvement tips based on jaw structure>],
    "Cheekbones": [<2 wellness/improvement tips based on midface structure>],
    "Masculinity": [<2 tips for improving overall facial structure>],
    "Skin Quality": [<2 tips for improving skin health and clarity>]
  }
}
Output ONLY the JSON. No other content.
""".trimIndent()

        val requestBodyJson = """
{
  "model": "$MODEL",
  "messages": [
    {
      "role": "system",
      "content": ${gson.toJson(systemContent)}
    },
    {
      "role": "user",
      "content": [
        {
          "type": "image_url",
          "image_url": {
            "url": "data:image/jpeg;base64,$base64Front",
            "detail": "high"
          }
        },
        {
          "type": "image_url",
          "image_url": {
            "url": "data:image/jpeg;base64,$base64Side",
            "detail": "high"
          }
        },
        {
          "type": "text",
          "text": "Perform the anthropometric facial geometry analysis on these front and side profile images and return the JSON object."
        }
      ]
    }
  ],
  "max_tokens": 1024,
  "temperature": 0.2,
  "stream": false
}
""".trimIndent()

        val request = Request.Builder()
            .url(BASE_URL)
            .addHeader("Authorization", "Bearer $apiKey")
            .addHeader("Content-Type", "application/json")
            .addHeader("Accept", "application/json")
            .post(requestBodyJson.toRequestBody("application/json".toMediaType()))
            .build()

        val response = client.newCall(request).execute()
        val responseBody = response.body?.string()
        Log.d("NvidiaService", "HTTP ${response.code}: $responseBody")

        if (!response.isSuccessful || responseBody == null) {
            throw Exception("API Error ${response.code}: $responseBody")
        }

        return parseResponse(responseBody)
    }

    private fun parseResponse(rawResponse: String): FaceAnalysisResult {
        val root = gson.fromJson(rawResponse, JsonObject::class.java)
        val content = root
            .getAsJsonArray("choices")
            .get(0).asJsonObject
            .getAsJsonObject("message")
            .get("content").asString

        Log.d("NvidiaService", "AI Content: $content")

        // Use regex to extract the JSON object block — handles the model
        // adding preamble text like "Here is your analysis:" before the JSON
        val jsonRegex = Regex("\\{[\\s\\S]*\\}", RegexOption.DOT_MATCHES_ALL)
        val jsonMatch = jsonRegex.find(content)
            ?: throw Exception("AI did not return a JSON object. Response was:\n$content")

        val cleanJson = jsonMatch.value.trim()
        Log.d("NvidiaService", "Extracted JSON: $cleanJson")

        val parsed = gson.fromJson(cleanJson, JsonObject::class.java)

        val adviceMap = mutableMapOf<String, List<String>>()
        parsed.getAsJsonObject("adviceMap")?.keySet()?.forEach { key ->
            adviceMap[key] = parsed.getAsJsonObject("adviceMap")
                .getAsJsonArray(key)?.map { it.asString } ?: emptyList()
        }

        return FaceAnalysisResult(
            overallScore   = parsed.get("overallScore")?.asFloat   ?: 0f,
            potentialScore = parsed.get("potentialScore")?.asFloat ?: 0f,
            jawlineScore   = parsed.get("jawlineScore")?.asFloat   ?: 0f,
            cheekbonesScore= parsed.get("cheekbonesScore")?.asFloat?: 0f,
            masculinityScore=parsed.get("masculinityScore")?.asFloat?:0f,
            skinQualityScore=parsed.get("skinQualityScore")?.asFloat?:0f,
            adviceMap      = adviceMap
        )
    }

    // ── Hairstyle Analysis ────────────────────────────────────────────────────

    suspend fun analyzeHairstyle(
        bitmap: Bitmap,
        apiKey: String,
        hairstyleName: String
    ): com.project1.auramax_zenith.viewmodel.HairstyleResult {
        val base64Image = bitmapToBase64(bitmap)

        val prompt = """
You are a professional hair consultant and facial anthropometry expert.
Analyze the face in the provided image and evaluate how well the "$hairstyleName" hairstyle would suit this person.
Return ONLY a raw JSON object with no extra text, no markdown:
{
  "suitabilityScore": <float 1.0-10.0, how well the style suits the face shape>,
  "faceShape": <string: one of "Oval", "Round", "Square", "Heart", "Diamond", "Oblong">,
  "verdict": <string: 1 sentence verdict on why or why not this style fits>,
  "stylingTips": [<string: 2-3 specific styling tips for applying this hairstyle>]
}
Only output the JSON.
""".trimIndent()

        val requestBodyJson = """
{
  "model": "$MODEL",
  "messages": [
    {
      "role": "system",
      "content": ${gson.toJson(prompt)}
    },
    {
      "role": "user",
      "content": [
        {
          "type": "image_url",
          "image_url": { "url": "data:image/jpeg;base64,$base64Image", "detail": "high" }
        },
        {
          "type": "text",
          "text": "Evaluate the $hairstyleName hairstyle suitability for this face and return only the JSON."
        }
      ]
    }
  ],
  "max_tokens": 512,
  "temperature": 0.2,
  "stream": false
}
""".trimIndent()

        val request = Request.Builder()
            .url(BASE_URL)
            .addHeader("Authorization", "Bearer $apiKey")
            .addHeader("Content-Type", "application/json")
            .post(requestBodyJson.toRequestBody("application/json".toMediaType()))
            .build()

        val response = client.newCall(request).execute()
        val responseBody = response.body?.string()
        Log.d("NvidiaService", "Hairstyle HTTP ${response.code}: $responseBody")

        if (!response.isSuccessful || responseBody == null)
            throw Exception("API Error ${response.code}: $responseBody")

        val root = gson.fromJson(responseBody, JsonObject::class.java)
        val content = root.getAsJsonArray("choices").get(0).asJsonObject
            .getAsJsonObject("message").get("content").asString

        val jsonRegex = Regex("\\{[\\s\\S]*\\}", RegexOption.DOT_MATCHES_ALL)
        val jsonMatch = jsonRegex.find(content)
            ?: throw Exception("No JSON in hairstyle response: $content")

        val parsed = gson.fromJson(jsonMatch.value.trim(), JsonObject::class.java)

        var generatedImageBase64: String? = null
        try {
            // Updated payload to be more compatible with both NIM and Stability SDK
            val imgReqJson = """
            {
              "prompt": "A highly detailed, photorealistic portrait of a person with a $hairstyleName hairstyle, matching exactly the face shape and features of the provided image, cinematic lighting, 8k",
              "image": "$base64Image",
              "init_image": "$base64Image",
              "strength": 0.6,
              "guidance_scale": 7.5,
              "steps": 25
            }
            """.trimIndent()
            
            val imgReq = Request.Builder()
                .url("https://ai.api.nvidia.com/v1/genai/stabilityai/stable-diffusion-xl")
                .addHeader("Authorization", "Bearer ${apiKey.trim()}")
                .addHeader("Accept", "application/json")
                .addHeader("Content-Type", "application/json")
                .post(imgReqJson.toRequestBody("application/json".toMediaType()))
                .build()

            val imgRes = client.newCall(imgReq).execute()
            val bodyStr = imgRes.body?.string()
            if (imgRes.isSuccessful && bodyStr != null) {
                val rootObj = gson.fromJson(bodyStr, JsonObject::class.java)
                
                // 1. Check for standard NIM "data" array (OpenAI compatible)
                if (rootObj.has("data")) {
                    val dataArr = rootObj.getAsJsonArray("data")
                    if (dataArr.size() > 0) {
                        val first = dataArr.get(0).asJsonObject
                        if (first.has("b64_json")) {
                            generatedImageBase64 = first.get("b64_json").asString
                        } else if (first.has("url")) {
                            // If it returns a URL instead of B64 (rare for NIM but possible)
                            Log.w("NvidiaService", "Image returned as URL, not supported yet")
                        }
                    }
                } 
                // 2. Check for Stability AI "artifacts" 
                else if (rootObj.has("artifacts")) {
                    val artifacts = rootObj.getAsJsonArray("artifacts")
                    if (artifacts.size() > 0) {
                        generatedImageBase64 = artifacts.get(0).asJsonObject.get("base64").asString
                    }
                }
                // 3. Check for root "image" or "base64" key
                else if (rootObj.has("image")) {
                    generatedImageBase64 = rootObj.get("image").asString
                } else if (rootObj.has("base64")) {
                    generatedImageBase64 = rootObj.get("base64").asString
                }
            } else {
                Log.e("NvidiaService", "Image Gen HTTP ${imgRes.code}: $bodyStr")
            }
        } catch (e: Exception) {
            Log.e("NvidiaService", "Image generation failed.", e)
        }

        return com.project1.auramax_zenith.viewmodel.HairstyleResult(
            suitabilityScore = parsed.get("suitabilityScore")?.asFloat ?: 5f,
            faceShape        = parsed.get("faceShape")?.asString       ?: "Unknown",
            verdict          = parsed.get("verdict")?.asString         ?: "",
            stylingTips      = parsed.getAsJsonArray("stylingTips")
                ?.map { it.asString } ?: emptyList(),
            generatedImageBase64 = generatedImageBase64
        )
    }
}
