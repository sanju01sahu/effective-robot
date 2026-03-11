package com.effective.robot

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.effective.robot.ui.SqlTab
import com.effective.robot.ui.ScriptsTab

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = lightColorScheme()) {
                AppRoot()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AppRoot() {
    val tabs = listOf("SQL", "Remote Scripts")
    var selected by remember { mutableStateOf(0) }

    Surface(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            CenterAlignedTopAppBar(title = { Text("Effective Robot") })
            TabRow(selectedTabIndex = selected) {
                tabs.forEachIndexed { index, label ->
                    Tab(
                        selected = selected == index,
                        onClick = { selected = index },
                        text = { Text(label) }
                    )
                }
            }
            Box(modifier = Modifier.fillMaxSize()) {
                when (selected) {
                    0 -> SqlTab(modifier = Modifier.fillMaxSize())
                    1 -> ScriptsTab(modifier = Modifier.fillMaxSize())
                }
            }
        }
    }
}

@Composable
fun SectionHeader(title: String, subtitle: String? = null) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(text = title, style = MaterialTheme.typography.titleMedium)
        if (!subtitle.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(2.dp))
            Text(text = subtitle, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
fun LoadingOverlay(isLoading: Boolean) {
    if (!isLoading) return
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        CircularProgressIndicator()
    }
}
