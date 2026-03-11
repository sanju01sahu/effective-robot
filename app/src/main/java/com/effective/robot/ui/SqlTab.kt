package com.effective.robot.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.effective.robot.LoadingOverlay
import com.effective.robot.SectionHeader
import com.effective.robot.data.DbQueryResponse
import com.effective.robot.data.SqliteClient
import kotlinx.coroutines.launch

@Composable
fun SqlTab(modifier: Modifier = Modifier) {
    val scope = rememberCoroutineScope()
    val context = androidx.compose.ui.platform.LocalContext.current
    val sqliteClient = remember { SqliteClient(context) }

    var database by remember { mutableStateOf("app.db") }
    var sql by remember { mutableStateOf("SELECT 1;") }
    var instructions by remember { mutableStateOf("") }

    var isLoading by remember { mutableStateOf(false) }
    var lastError by remember { mutableStateOf<String?>(null) }
    var response by remember { mutableStateOf<DbQueryResponse?>(null) }

    val scrollState = rememberScrollState()

    Box(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            SectionHeader(title = "Database")
            OutlinedTextField(
                value = database,
                onValueChange = { database = it },
                label = { Text("Database Name (SQLite file)") },
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = sql,
                onValueChange = { sql = it },
                label = { Text("SQL") },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 120.dp)
            )
            OutlinedTextField(
                value = instructions,
                onValueChange = { instructions = it },
                label = { Text("Instructions (optional)") },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 90.dp)
            )

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(
                    onClick = {
                        lastError = null
                        response = null
                        if (database.isBlank()) {
                            lastError = "Database name is required."
                            return@Button
                        }
                        isLoading = true
                        scope.launch {
                            try {
                                response = sqliteClient.execute(database.trim(), sql)
                            } catch (e: Exception) {
                                lastError = e.message ?: "Unknown error"
                            } finally {
                                isLoading = false
                            }
                        }
                    }
                ) {
                    Text("Execute")
                }
                OutlinedButton(
                    onClick = {
                        response = null
                        lastError = null
                    }
                ) {
                    Text("Clear")
                }
            }

            if (!lastError.isNullOrBlank()) {
                Text(text = "Error: $lastError", color = MaterialTheme.colorScheme.error)
            }

            response?.let { result ->
                SectionHeader(title = "Result", subtitle = "Rows: ${result.rowCount}")
                if (!result.error.isNullOrBlank()) {
                    Text(text = "Server error: ${result.error}", color = MaterialTheme.colorScheme.error)
                }
                if (result.columns.isNotEmpty() && result.rows.isNotEmpty()) {
                    ResultTable(result)
                } else {
                    Text(text = "No rows returned.")
                }
            }
        }

        LoadingOverlay(isLoading)
    }
}

@Composable
private fun ResultTable(result: DbQueryResponse) {
    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFFF5F5F5))
            .horizontalScroll(scrollState)
            .padding(8.dp)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            result.columns.forEach { column ->
                Text(text = column, style = MaterialTheme.typography.labelLarge)
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        result.rows.forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                result.columns.forEach { column ->
                    Text(
                        text = row[column].orEmpty(),
                        fontFamily = FontFamily.Monospace
                    )
                }
            }
        }
    }
}
