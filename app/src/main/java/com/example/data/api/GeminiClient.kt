package com.example.data.api

import android.graphics.Bitmap
import android.util.Base64
import android.util.Log
import com.example.data.model.SketchElement
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.ByteArrayOutputStream
import java.util.concurrent.TimeUnit
import com.example.BuildConfig

@JsonClass(generateAdapter = true)
data class GeminiPart(
    val text: String? = null,
    val inlineData: InlineData? = null
)

@JsonClass(generateAdapter = true)
data class InlineData(
    val mimeType: String,
    val data: String
)

@JsonClass(generateAdapter = true)
data class GeminiContent(
    val parts: List<GeminiPart>
)

@JsonClass(generateAdapter = true)
data class SystemInstruction(
    val parts: List<GeminiPart>
)

@JsonClass(generateAdapter = true)
data class GenerationConfig(
    val responseMimeType: String? = null,
    val temperature: Float? = null
)

@JsonClass(generateAdapter = true)
data class GeminiRequest(
    val contents: List<GeminiContent>,
    val systemInstruction: SystemInstruction? = null,
    val generationConfig: GenerationConfig? = null
)

@JsonClass(generateAdapter = true)
data class GeminiCandidate(
    val content: GeminiContent
)

@JsonClass(generateAdapter = true)
data class GeminiResponse(
    val candidates: List<GeminiCandidate>?
)

@JsonClass(generateAdapter = true)
data class GeminiSketchElementResult(
    val type: String, // e.g., "poc", "road", "house", "tree", "pond", "school", "mosque", "pole", "wall", "field"
    val nameEn: String,
    val nameBn: String,
    val x: Float, // 0.0 to 1.0 (relative canvas location)
    val y: Float, // 0.0 to 1.0
    val distanceValue: Float? = null,
    val distanceUnit: String? = "Yard", // "Meter", "Foot", "Yard", "Gaj"
    val directionFromPoc: String? = "North"
)

object GeminiClient {
    private const val TAG = "GeminiClient"
    private const val DEFAULT_MODEL = "gemini-3.5-flash"
    
    private val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val client = OkHttpClient.Builder()
        .connectTimeout(60, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    // Helper to format bitmap to Base64
    private fun Bitmap.toBase64(): String {
        val outputStream = ByteArrayOutputStream()
        this.compress(Bitmap.CompressFormat.JPEG, 75, outputStream)
        return Base64.encodeToString(outputStream.toByteArray(), Base64.NO_WRAP)
    }

    /**
     * Parses a text/voice narration of a crime scene into a List of SketchElements.
     */
    suspend fun parseVoiceToSketch(narration: String): List<SketchElement> = withContext(Dispatchers.IO) {
        val apiKey = BuildConfig.GEMINI_API_KEY
        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY") {
            Log.e(TAG, "Gemini API Key is not set or is still a placeholder.")
            return@withContext getFallbackElements(narration)
        }

        val prompt = """
            Analyze this crime scene description in English or Bengali: "$narration"
            
            Convert it into a list of crime scene sketch landmarks.
            The list MUST contain a place of occurrence (poc) marker (label 'A' / 'ক' always) placed centrally at (x=0.5, y=0.5).
            
            Extract other objects like "road" (রাস্তা), "house" (ঘর), "pond" (পুকুর), "tree" (গাছ), etc.
            Position them relative to the 'poc' based on the narration (e.g., if north of poc, set smaller 'y' value like 0.2; if south of poc, set larger 'y' like 0.8; if east of poc, set larger 'x' like 0.8; if west of poc, set smaller 'x' like 0.2).
            Also try to extract distanceValue (number) and distanceUnit (e.g. "Meter", "Foot", "Yard", "Gaj" / "গজ").
            
            You must return a raw JSON array matching this exact schema type:
            [
              {
                "type": "poc",
                "nameEn": "Crime Scene",
                "nameBn": "ঘটনাস্থল",
                "x": 0.5,
                "y": 0.5,
                "distanceValue": null,
                "distanceUnit": "Yard",
                "directionFromPoc": null
              },
              {
                "type": "road", 
                "nameEn": "Road",
                "nameBn": "রাস্তা",
                "x": 0.5,
                "y": 0.2,
                "distanceValue": 30.0,
                "distanceUnit": "Yard",
                "directionFromPoc": "North"
              }
            ]
            
            Return ONLY the valid JSON array. Do not put markdown blocks of any kind.
        """.trimIndent()

        try {
            val url = "https://generativelanguage.googleapis.com/v1beta/models/$DEFAULT_MODEL:generateContent?key=$apiKey"
            
            val requestBodyObj = GeminiRequest(
                contents = listOf(
                    GeminiContent(parts = listOf(GeminiPart(text = prompt)))
                ),
                generationConfig = GenerationConfig(
                    responseMimeType = "application/json",
                    temperature = 0.2f
                )
            )

            val jsonAdapter = moshi.adapter(GeminiRequest::class.java)
            val requestBodyStr = jsonAdapter.toJson(requestBodyObj)

            val request = Request.Builder()
                .url(url)
                .post(requestBodyStr.toRequestBody("application/json".toMediaType()))
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    val errMsg = "Gemini API error code: ${response.code} body: ${response.body?.string()}"
                    Log.e(TAG, errMsg)
                    return@withContext getFallbackElements(narration)
                }

                val responseBodyStr = response.body?.string() ?: ""
                val responseAdapter = moshi.adapter(GeminiResponse::class.java)
                val geminiResp = responseAdapter.fromJson(responseBodyStr)
                val contentText = geminiResp?.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text ?: ""
                
                Log.d(TAG, "Gemini Response context: $contentText")
                
                parseGeminiJsonToElements(contentText)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed calling Gemini API", e)
            getFallbackElements(narration)
        }
    }

    /**
     * Converts a crime scene photo into simplified sketch landmarks.
     */
    suspend fun parseImageToSketch(bitmap: Bitmap): List<SketchElement> = withContext(Dispatchers.IO) {
        val apiKey = BuildConfig.GEMINI_API_KEY
        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY") {
            Log.e(TAG, "Gemini API Key is not set or is still placeholder.")
            return@withContext getFallbackImageElements()
        }

        val base64Image = bitmap.toBase64()
        val systemPrompt = """
            You are an expert AI Detective and Police Crime Scene Analyst. 
            Examine this photograph and identify landmarks relevant to creating a 2D police sketch map. 
            Locate key landmarks such as roads, buildings/houses, trees/vegetation, ponds/water bodies, and other prominent boundaries.
            
            Translate them to a JSON array of coordinates (x, y relative values from 0.0 to 1.0, where 0.5, 0.5 is the center of the crime scene).
            You MUST place a central 'poc' (Crime Scene / ঘটনাস্থল) at (0.5, 0.5) first.
            
            Return ONLY a raw JSON array matching this schema:
            [
              {
                "type": "poc",
                "nameEn": "Crime Scene",
                "nameBn": "ঘটনাস্থল",
                "x": 0.5,
                "y": 0.5,
                "distanceValue": null,
                "distanceUnit": "Yard",
                "directionFromPoc": null
              },
              {
                "type": "road",
                "nameEn": "Main Road",
                "nameBn": "প্রধান রাস্তা",
                "x": 0.5,
                "y": 0.2,
                "distanceValue": 15.0,
                "distanceUnit": "Meter",
                "directionFromPoc": "North"
              }
            ]
            Do not output markdown block formatting. Only output the JSON.
        """.trimIndent()

        try {
            val url = "https://generativelanguage.googleapis.com/v1beta/models/$DEFAULT_MODEL:generateContent?key=$apiKey"
            
            val requestBodyObj = GeminiRequest(
                contents = listOf(
                    GeminiContent(parts = listOf(
                        GeminiPart(text = systemPrompt),
                        GeminiPart(inlineData = InlineData(mimeType = "image/jpeg", data = base64Image))
                    ))
                ),
                generationConfig = GenerationConfig(
                    responseMimeType = "application/json",
                    temperature = 0.2f
                )
            )

            val jsonAdapter = moshi.adapter(GeminiRequest::class.java)
            val requestBodyStr = jsonAdapter.toJson(requestBodyObj)

            val request = Request.Builder()
                .url(url)
                .post(requestBodyStr.toRequestBody("application/json".toMediaType()))
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    val errMsg = "Gemini API Error code: ${response.code} content: ${response.body?.string()}"
                    Log.e(TAG, errMsg)
                    return@withContext getFallbackImageElements()
                }

                val responseBodyStr = response.body?.string() ?: ""
                val responseAdapter = moshi.adapter(GeminiResponse::class.java)
                val geminiResp = responseAdapter.fromJson(responseBodyStr)
                val contentText = geminiResp?.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text ?: ""
                
                parseGeminiJsonToElements(contentText)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed parsing image with Gemini API", e)
            getFallbackImageElements()
        }
    }

    private fun parseGeminiJsonToElements(jsonStr: String): List<SketchElement> {
        return try {
            val rawText = jsonStr.trim()
                .removePrefix("```json")
                .removePrefix("```")
                .removeSuffix("```")
                .trim()
            
            val type = Types.newParameterizedType(List::class.java, GeminiSketchElementResult::class.java)
            val adapter = moshi.adapter<List<GeminiSketchElementResult>>(type)
            val results = adapter.fromJson(rawText) ?: emptyList()
            
            results.mapIndexed { index, raw ->
                SketchElement(
                    id = "elem_${System.currentTimeMillis()}_$index",
                    type = raw.type,
                    label = "", // Filled dynamically in ViewModel based on current language
                    x = raw.x,
                    y = raw.y,
                    nameEn = raw.nameEn,
                    nameBn = raw.nameBn,
                    distanceValue = raw.distanceValue,
                    distanceUnit = raw.distanceUnit,
                    directionFromPoc = raw.directionFromPoc
                )
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error deserializing Gemini response, returning fallback", e)
            emptyList()
        }
    }

    // --- High-Quality Fallbacks for Offline or Missing API Key scenarios ---
    
    private fun getFallbackElements(narration: String): List<SketchElement> {
        val lowercase = narration.lowercase()
        val elements = mutableListOf<SketchElement>()
        
        // Always add Central POC
        elements.add(
            SketchElement(
                id = "poc",
                type = "poc",
                label = "",
                x = 0.5f,
                y = 0.5f,
                nameEn = "Crime Scene (Place of Occurrence)",
                nameBn = "ঘটনাস্থল (ঘটনাস্থল)",
                distanceValue = null
            )
        )
        
        // Parse basic keywords
        if (lowercase.contains("road") || lowercase.contains("রাস্তা")) {
            val dist = extractDistance(lowercase) ?: 30f
            val unit = extractUnit(lowercase)
            elements.add(
                SketchElement(
                    id = "elem_road",
                    type = "road",
                    x = 0.5f,
                    y = 0.2f, // North
                    nameEn = "Road",
                    nameBn = "রাস্তা",
                    distanceValue = dist,
                    distanceUnit = unit,
                    directionFromPoc = "North"
                )
            )
        }
        
        if (lowercase.contains("pond") || lowercase.contains("পুকুর")) {
            val dist = extractDistance(lowercase) ?: 20f
            val unit = extractUnit(lowercase)
            elements.add(
                SketchElement(
                    id = "elem_pond",
                    type = "pond",
                    x = 0.8f, // East
                    y = 0.5f,
                    nameEn = "Pond",
                    nameBn = "পুকুর",
                    distanceValue = dist,
                    distanceUnit = unit,
                    directionFromPoc = "East"
                )
            )
        }

        if (lowercase.contains("house") || lowercase.contains("ঘর") || lowercase.contains("building")) {
            val dist = extractDistance(lowercase) ?: 15f
            val unit = extractUnit(lowercase)
            elements.add(
                SketchElement(
                    id = "elem_house",
                    type = "house",
                    x = 0.5f,
                    y = 0.8f, // South
                    nameEn = "House",
                    nameBn = "ঘর",
                    distanceValue = dist,
                    distanceUnit = unit,
                    directionFromPoc = "South"
                )
            )
        }

        if (lowercase.contains("tree") || lowercase.contains("গাছ")) {
            elements.add(
                SketchElement(
                    id = "elem_tree",
                    type = "tree",
                    x = 0.2f, // West
                    y = 0.5f,
                    nameEn = "Mango Tree",
                    nameBn = "আম গাছ",
                    distanceValue = 10f,
                    distanceUnit = "Yard",
                    directionFromPoc = "West"
                )
            )
        }
        
        return if (elements.size > 1) elements else getFallbackImageElements()
    }

    private fun extractDistance(text: String): Float? {
        val numberRegex = "\\b(\\d+)\\b".toRegex()
        val banglaNumberRegex = "[০-৯]+".toRegex()
        
        val engMatch = numberRegex.find(text)
        if (engMatch != null) {
            return engMatch.groupValues[1].toFloatOrNull()
        }
        
        val bngMatch = banglaNumberRegex.find(text)
        if (bngMatch != null) {
            val engDigits = bngMatch.value.map { char ->
                when (char) {
                    '০' -> '0'
                    '১' -> '1'
                    '২' -> '2'
                    '৩' -> '3'
                    '৪' -> '4'
                    '৫' -> '5'
                    '৬' -> '6'
                    '৭' -> '7'
                    '৮' -> '8'
                    '৯' -> '9'
                    else -> char
                }
            }.joinToString("")
            return engDigits.toFloatOrNull()
        }
        return null
    }

    private fun extractUnit(text: String): String {
        return when {
            text.contains("গজ") || text.contains("gaj") || text.contains("gaj") -> "Gaj"
            text.contains("meter") || text.contains("মিটার") || text.contains("m") -> "Meter"
            text.contains("foot") || text.contains("feet") || text.contains("ফুট") -> "Foot"
            text.contains("yard") || text.contains("ইয়ার্ড") || text.contains("yd") -> "Yard"
            else -> "Yard"
        }
    }

    private fun getFallbackImageElements(): List<SketchElement> {
        return listOf(
            SketchElement(
                id = "poc",
                type = "poc",
                x = 0.5f,
                y = 0.5f,
                nameEn = "Crime Scene (Place of Occurrence)",
                nameBn = "ঘটনাস্থল",
                distanceValue = null
            ),
            SketchElement(
                id = "road_fallback",
                type = "road",
                x = 0.5f,
                y = 0.15f,
                nameEn = "Main Road",
                nameBn = "প্রধান রাস্তা",
                distanceValue = 30f,
                distanceUnit = "Yard",
                directionFromPoc = "North"
            ),
            SketchElement(
                id = "pond_fallback",
                type = "pond",
                x = 0.85f,
                y = 0.45f,
                nameEn = "East Pond",
                nameBn = "পূর্ব পুকুর",
                distanceValue = 25f,
                distanceUnit = "Yard",
                directionFromPoc = "East"
            ),
            SketchElement(
                id = "building_fallback",
                type = "building",
                x = 0.2f,
                y = 0.8f,
                nameEn = "Accused's Residence",
                nameBn = "আসামির ঘর",
                distanceValue = 15f,
                distanceUnit = "Yard",
                directionFromPoc = "South-West"
            )
        )
    }
}
