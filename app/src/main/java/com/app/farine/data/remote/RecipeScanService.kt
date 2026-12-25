package com.app.farine.data.remote

import android.graphics.Bitmap
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

data class ScannedIngredient(val name: String, val quantity: String, val unit: String, val notes: String = "")
data class ScannedRecipeDraft(val title: String, val servings: String = "", val ingredients: List<ScannedIngredient> = emptyList(), val steps: List<String> = emptyList())

class RecipeScanService {
    suspend fun extractRecipe(apiKey: String, bitmap: Bitmap): Result<ScannedRecipeDraft> = withContext(Dispatchers.IO) {
        runCatching {
            require(apiKey.isNotBlank()) { "Configura tu API Key de Gemini en Configuracion." }
            val stream = ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.JPEG, 85, stream)
            val base64Image = Base64.encodeToString(stream.toByteArray(), Base64.NO_WRAP)
            val prompt = "Analiza esta imagen de receta y devuelve SOLO JSON valido con claves: title, servings, ingredients (name, quantity, unit, notes), steps."
            val parts = JSONArray().put(JSONObject().put("text", prompt)).put(JSONObject().put("inline_data", JSONObject().put("mime_type", "image/jpeg").put("data", base64Image)))
            val payload = JSONObject().put("contents", JSONArray().put(JSONObject().put("parts", parts))).put("generationConfig", JSONObject().put("responseMimeType", "application/json"))
            val url = URL("https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent?key=" + apiKey)
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                doOutput = true
                connectTimeout = 20000
                readTimeout = 45000
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            }
            OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { it.write(payload.toString()) }
            val code = conn.responseCode
            val body = (if (code in 200..299) conn.inputStream else conn.errorStream)?.bufferedReader()?.use { it.readText() }.orEmpty()
            check(code in 200..299) { "Gemini HTTP $code:$body" }
            val rawText = JSONObject(body).optJSONArray("candidates")?.optJSONObject(0)?.optJSONObject("content")?.optJSONArray("parts")?.optJSONObject(0)?.optString("text").orEmpty()
            val cleanJson = rawText.removePrefix("```json").removePrefix("```").removeSuffix("```").trim()
            val recipeJson = JSONObject(cleanJson)
            val ingredients = mutableListOf<ScannedIngredient>()
            recipeJson.optJSONArray("ingredients")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val item = arr.optJSONObject(i) ?: continue
                    ingredients += ScannedIngredient(item.optString("name"), item.optString("quantity"), item.optString("unit"), item.optString("notes"))
                }
            }
            val steps = mutableListOf<String>()
            recipeJson.optJSONArray("steps")?.let { arr -> for (i in 0 until arr.length()) steps += arr.optString(i) }
            ScannedRecipeDraft(recipeJson.optString("title", "Receta escaneada"), recipeJson.optString("servings"), ingredients, steps)
        }
    }
}
