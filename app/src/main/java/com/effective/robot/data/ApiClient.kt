package com.effective.robot.data

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json

class ApiClient {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        encodeDefaults = true
    }

    private val client = HttpClient(OkHttp) {
        install(ContentNegotiation) {
            json(json)
        }
    }

    suspend fun executeQuery(
        baseUrl: String,
        apiKey: String?,
        request: DbQueryRequest
    ): DbQueryResponse {
        val url = baseUrl.trimEnd('/') + "/api/db/query"
        return client.post(url) {
            contentType(ContentType.Application.Json)
            if (!apiKey.isNullOrBlank()) {
                header("Authorization", "Bearer $apiKey")
            }
            setBody(request)
        }.body()
    }

    suspend fun runScript(
        baseUrl: String,
        apiKey: String?,
        request: ScriptRunRequest
    ): ScriptRunResponse {
        val url = baseUrl.trimEnd('/') + "/api/scripts/run"
        return client.post(url) {
            contentType(ContentType.Application.Json)
            if (!apiKey.isNullOrBlank()) {
                header("Authorization", "Bearer $apiKey")
            }
            setBody(request)
        }.body()
    }
}
