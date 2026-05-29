package com.ecdict.app.data.repository

import android.content.Context
import android.util.Log
import com.ecdict.app.data.model.ExampleSentence
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

class ExampleRepository(private val context: Context) {

    private val cacheFile = File(context.filesDir, "example_sentences.json")
    private val cacheLock = Any()

    /**
     * Get example sentences for a word. Returns cached sentences if available,
     * otherwise fetches from the API and caches the result.
     */
    suspend fun getSentences(word: String): List<ExampleSentence> {
        val key = word.lowercase().trim()

        // Check cache first
        val cached = readCache()[key]
        if (cached != null) {
            Log.d(TAG, "Using cached sentences for: $key")
            return cached
        }

        // Fetch from API
        val sentences = withContext(Dispatchers.IO) {
            fetchFromApi(key)
        }

        // Cache the result (even if empty, to avoid repeated API calls)
        updateCache(key, sentences)

        return sentences
    }

    private fun fetchFromApi(word: String): List<ExampleSentence> {
        try {
            val encoded = URLEncoder.encode(word, "UTF-8")
            val url = URL("$API_BASE?word=$encoded")
            val conn = url.openConnection() as HttpURLConnection
            conn.requestMethod = "GET"
            conn.connectTimeout = 5000
            conn.readTimeout = 10000
            conn.setRequestProperty("User-Agent", "Mozilla/5.0")

            val responseCode = conn.responseCode
            if (responseCode != 200) {
                Log.w(TAG, "API returned HTTP $responseCode for: $word")
                conn.disconnect()
                return emptyList()
            }

            val text = conn.inputStream.bufferedReader().use { it.readText() }
            conn.disconnect()

            val json = JSONObject(text)
            val code = json.optInt("code", -1)
            if (code != 200) {
                Log.w(TAG, "API returned code $code for: $word, msg=${json.optString("msg")}")
                return emptyList()
            }

            val data = json.optJSONObject("data") ?: return emptyList()
            val sentencesArray = data.optJSONArray("sentences") ?: return emptyList()

            val result = mutableListOf<ExampleSentence>()
            for (i in 0 until minOf(sentencesArray.length(), MAX_SENTENCES)) {
                val sentenceObj = sentencesArray.getJSONObject(i)
                val english = sentenceObj.optString("s_content", "").trim()
                val chinese = sentenceObj.optString("s_cn", "").trim()
                if (english.isNotEmpty()) {
                    result.add(ExampleSentence(english = english, chinese = chinese))
                }
            }
            Log.d(TAG, "Fetched ${result.size} sentences for: $word")
            return result
        } catch (e: Exception) {
            Log.e(TAG, "Failed to fetch sentences for: $word", e)
            return emptyList()
        }
    }

    private fun readCache(): Map<String, List<ExampleSentence>> {
        synchronized(cacheLock) {
            if (!cacheFile.exists()) return emptyMap()
            try {
                val text = cacheFile.readText()
                if (text.isBlank()) return emptyMap()
                val json = JSONObject(text)
                val map = mutableMapOf<String, List<ExampleSentence>>()
                for (key in json.keys()) {
                    val arr = json.getJSONArray(key)
                    val sentences = (0 until arr.length()).map { i ->
                        val obj = arr.getJSONObject(i)
                        ExampleSentence(
                            english = obj.getString("en"),
                            chinese = obj.optString("cn", "")
                        )
                    }
                    map[key] = sentences
                }
                return map
            } catch (e: Exception) {
                Log.w(TAG, "Failed to read sentence cache", e)
                return emptyMap()
            }
        }
    }

    private fun updateCache(word: String, sentences: List<ExampleSentence>) {
        synchronized(cacheLock) {
            try {
                val existingJson = if (cacheFile.exists()) {
                    try { JSONObject(cacheFile.readText()) } catch (e: Exception) { JSONObject() }
                } else {
                    JSONObject()
                }

                val arr = JSONArray()
                sentences.forEach { s ->
                    val obj = JSONObject()
                    obj.put("en", s.english)
                    obj.put("cn", s.chinese)
                    arr.put(obj)
                }
                existingJson.put(word.lowercase(), arr)

                cacheFile.writeText(existingJson.toString())
            } catch (e: Exception) {
                Log.e(TAG, "Failed to write sentence cache", e)
            }
        }
    }

    companion object {
        private const val TAG = "ExampleRepository"
        private const val API_BASE = "https://v2.xxapi.cn/api/englishwords"
        private const val MAX_SENTENCES = 3
    }
}
