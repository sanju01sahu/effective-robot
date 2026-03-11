package com.effective.robot.data

import kotlinx.serialization.Serializable

@Serializable
data class DbQueryRequest(
    val dbType: String,
    val host: String,
    val port: Int,
    val database: String,
    val username: String,
    val password: String,
    val sql: String,
    val instructions: String? = null
)

@Serializable
data class DbQueryResponse(
    val columns: List<String> = emptyList(),
    val rows: List<Map<String, String>> = emptyList(),
    val rowCount: Int = 0,
    val error: String? = null
)

@Serializable
data class ScriptRunRequest(
    val targetId: String,
    val scriptType: String,
    val scriptBody: String,
    val args: List<String> = emptyList()
)

@Serializable
data class ScriptRunResponse(
    val stdout: String? = null,
    val stderr: String? = null,
    val exitCode: Int? = null,
    val error: String? = null
)
