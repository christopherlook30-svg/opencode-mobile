package com.christopherlook.opencodemobile.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Credentials
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class Session(
    val id: String,
    val title: String,
    val updated: Long,
    val model: String?,
    val directory: String?,
)

data class Model(
    val providerID: String,
    val id: String,
    val name: String,
    val free: Boolean,
    val inputs: List<String>,
)

data class Skill(val id: String, val name: String, val description: String)

data class Permission(
    val id: String,
    val action: String,
    val resources: List<String>,
    val message: String?,
)

data class Msg(
    val id: String,
    val role: String,
    val text: String,
    val reasoning: String,
    val tools: List<String>,
    val completed: Boolean,
)

class ApiException(val code: Int, message: String) : Exception(message)

class Api(baseUrl: String, private val password: String) {

    private val base = baseUrl.trim().trimEnd('/')

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(180, TimeUnit.SECONDS)
        .writeTimeout(180, TimeUnit.SECONDS)
        .build()

    private suspend fun request(path: String, method: String = "GET", body: String? = null): String =
        withContext(Dispatchers.IO) {
            val builder = Request.Builder()
                .url(base + path)
                .header("Authorization", Credentials.basic("opencode", password))
            if (body == null) builder.method(method, null)
            else builder.method(method, body.toRequestBody(JSON))
            client.newCall(builder.build()).execute().use { response ->
                val text = response.body?.string().orEmpty()
                if (!response.isSuccessful) throw ApiException(response.code, describe(response.code, text))
                text
            }
        }

    private fun describe(code: Int, body: String): String = when (code) {
        401 -> "Mot de passe refusé (401)"
        404 -> "Introuvable (404)"
        else -> "Erreur $code : " + body.take(180)
    }

    suspend fun version(): String = JSONObject(request("/api/info")).optString("version")

    suspend fun sessions(): List<Session> {
        val arr = JSONObject(request("/api/session?limit=100&order=desc")).optJSONArray("data") ?: JSONArray()
        return (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            Session(
                id = o.optString("id"),
                title = o.optString("title").ifBlank { "Sans titre" },
                updated = o.optJSONObject("time")?.optLong("updated") ?: 0L,
                model = o.optJSONObject("model")?.optString("id")?.ifBlank { null },
                directory = o.optJSONObject("location")?.optString("directory")?.ifBlank { null },
            )
        }
    }

    suspend fun createSession(title: String): Session {
        val body = JSONObject().put("title", title).toString()
        val o = JSONObject(request("/api/session", "POST", body)).getJSONObject("data")
        return Session(
            id = o.getString("id"),
            title = o.optString("title").ifBlank { title },
            updated = System.currentTimeMillis(),
            model = o.optJSONObject("model")?.optString("id")?.ifBlank { null },
            directory = o.optJSONObject("location")?.optString("directory")?.ifBlank { null },
        )
    }

    suspend fun deleteSession(sessionID: String) {
        request("/api/session/$sessionID", "DELETE")
    }

    suspend fun messages(sessionID: String): List<Msg> {
        val arr = JSONObject(request("/api/session/$sessionID/message?limit=200"))
            .optJSONArray("data") ?: JSONArray()
        val out = ArrayList<Msg>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            when (o.optString("type")) {
                "user" -> out += Msg(
                    id = o.optString("id"),
                    role = "user",
                    text = o.optString("text"),
                    reasoning = "",
                    tools = emptyList(),
                    completed = true,
                )

                "assistant" -> {
                    val content = o.optJSONArray("content") ?: JSONArray()
                    val text = StringBuilder()
                    val reasoning = StringBuilder()
                    val tools = ArrayList<String>()
                    for (j in 0 until content.length()) {
                        val part = content.getJSONObject(j)
                        when (part.optString("type")) {
                            "text" -> text.append(part.optString("text"))
                            "reasoning" -> reasoning.append(part.optString("text"))
                            "tool" -> tools += part.optString("name")
                        }
                    }
                    out += Msg(
                        id = o.optString("id"),
                        role = "assistant",
                        text = text.toString(),
                        reasoning = reasoning.toString(),
                        tools = tools,
                        completed = o.optJSONObject("time")?.has("completed") == true,
                    )
                }
            }
        }
        out.reverse()
        return out
    }

    suspend fun prompt(sessionID: String, text: String, files: List<Attachment>) {
        val body = JSONObject().put("text", text)
        if (files.isNotEmpty()) {
            val arr = JSONArray()
            files.forEach { arr.put(JSONObject().put("uri", it.uri).put("name", it.name)) }
            body.put("files", arr)
        }
        request("/api/session/$sessionID/prompt", "POST", body.toString())
    }

    suspend fun models(): List<Model> {
        val arr = JSONObject(request("/api/model")).optJSONArray("data") ?: JSONArray()
        return (0 until arr.length()).mapNotNull { i ->
            val o = arr.getJSONObject(i)
            val inputs = o.optJSONObject("capabilities")?.optJSONArray("input")
                ?.let { a -> (0 until a.length()).map { a.optString(it) } } ?: emptyList()
            val cost = o.optJSONArray("cost")
            var free = cost != null && cost.length() > 0
            if (free && cost != null) {
                for (j in 0 until cost.length()) {
                    val c = cost.optJSONObject(j) ?: continue
                    if (c.optDouble("input", 1.0) != 0.0 || c.optDouble("output", 1.0) != 0.0) {
                        free = false
                        break
                    }
                }
            }
            val modelID = o.optString("modelID").ifBlank { o.optString("id") }
            if (modelID.isBlank()) null else Model(
                providerID = o.optString("providerID"),
                id = modelID,
                name = o.optString("name").ifBlank { modelID },
                free = free,
                inputs = inputs,
            )
        }
    }

    suspend fun skills(): List<Skill> {
        val arr = JSONObject(request("/api/skill")).optJSONArray("data") ?: JSONArray()
        return (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            Skill(
                id = o.optString("id"),
                name = o.optString("name"),
                description = o.optString("description"),
            )
        }
    }

    suspend fun setModel(sessionID: String, providerID: String, modelID: String) {
        val body = JSONObject()
            .put("model", JSONObject().put("providerID", providerID).put("id", modelID))
            .toString()
        request("/api/session/$sessionID/model", "POST", body)
    }

    suspend fun activateSkill(sessionID: String, skillID: String) {
        request(
            "/api/experimental/session/$sessionID/skill",
            "POST",
            JSONObject().put("id", skillID).toString(),
        )
    }

    suspend fun permissions(sessionID: String): List<Permission> {
        val arr = JSONObject(request("/api/session/$sessionID/permission")).optJSONArray("data") ?: JSONArray()
        return (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            val resources = o.optJSONArray("resources")
                ?.let { a -> (0 until a.length()).map { a.optString(it) } } ?: emptyList()
            Permission(
                id = o.optString("id"),
                action = o.optString("action"),
                resources = resources,
                message = o.optString("message").ifBlank { null },
            )
        }
    }

    suspend fun replyPermission(sessionID: String, requestID: String, decision: String) {
        request(
            "/api/session/$sessionID/permission/$requestID/reply",
            "POST",
            JSONObject().put("decision", decision).toString(),
        )
    }

    suspend fun interrupt(sessionID: String) {
        request("/api/session/$sessionID/interrupt", "POST", "{}")
    }

    private companion object {
        val JSON = "application/json; charset=utf-8".toMediaType()
    }
}
