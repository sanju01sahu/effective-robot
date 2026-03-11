package com.effective.robot.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import com.effective.robot.LoadingOverlay
import com.effective.robot.SectionHeader
import com.effective.robot.data.ScriptTemplate
import com.effective.robot.data.ScriptsRepository
import com.effective.robot.data.SshClient
import com.effective.robot.data.SshConfig
import com.effective.robot.data.SshResult
import kotlinx.coroutines.launch
import java.util.UUID

@Composable
fun ScriptsTab(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sshClient = remember { SshClient() }
    val repo = remember { ScriptsRepository(context) }
    val knownHostsFile = remember { java.io.File(context.filesDir, "known_hosts") }
    val knownHostsRepo = remember { com.effective.robot.data.KnownHostsRepository(knownHostsFile) }

    var host by remember { mutableStateOf("") }
    var port by remember { mutableStateOf("22") }
    var username by remember { mutableStateOf("") }
    var authType by remember { mutableStateOf("password") }
    var password by remember { mutableStateOf("") }
    var privateKey by remember { mutableStateOf("") }
    var passphrase by remember { mutableStateOf("") }

    var targetId by remember { mutableStateOf("") }
    var scriptType by remember { mutableStateOf("bash") }
    var scriptBody by remember { mutableStateOf("echo hello") }
    var args by remember { mutableStateOf("") }
    var instructions by remember { mutableStateOf("") }
    var templateName by remember { mutableStateOf("") }
    var selectedTemplateId by remember { mutableStateOf<String?>(null) }
    var templates by remember { mutableStateOf<List<ScriptTemplate>>(emptyList()) }
    var templateSearch by remember { mutableStateOf("") }
    var knownHosts by remember { mutableStateOf(knownHostsRepo.loadAll()) }

    var isLoading by remember { mutableStateOf(false) }
    var lastError by remember { mutableStateOf<String?>(null) }
    var response by remember { mutableStateOf<SshResult?>(null) }

    val scrollState = rememberScrollState()
    val filteredTemplates = remember(templates, templateSearch) {
        val query = templateSearch.trim().lowercase()
        if (query.isBlank()) {
            templates
        } else {
            templates.filter { template ->
                template.name.lowercase().contains(query) ||
                    template.targetId.lowercase().contains(query) ||
                    template.host.lowercase().contains(query) ||
                    template.username.lowercase().contains(query) ||
                    template.scriptType.lowercase().contains(query) ||
                    template.args.lowercase().contains(query)
            }
        }.sortedBy { it.name.lowercase() }
    }

    LaunchedEffect(Unit) {
        templates = repo.loadAll()
    }

    Box(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            SectionHeader(
                title = "SSH Connection",
                subtitle = "Ensure the server allows SSH access and the user has permission to run the command."
            )
            OutlinedTextField(
                value = host,
                onValueChange = { host = it },
                label = { Text("Host") },
                modifier = Modifier.fillMaxWidth()
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = port,
                    onValueChange = { port = it.filter(Char::isDigit) },
                    label = { Text("Port") },
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = username,
                    onValueChange = { username = it },
                    label = { Text("Username") },
                    modifier = Modifier.weight(2f)
                )
            }
            AuthTypePicker(selected = authType, onSelected = { authType = it })
            if (authType == "password") {
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("Password") },
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                OutlinedTextField(
                    value = privateKey,
                    onValueChange = { privateKey = it },
                    label = { Text("Private Key (PEM)") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 120.dp)
                )
                OutlinedTextField(
                    value = passphrase,
                    onValueChange = { passphrase = it },
                    label = { Text("Key Passphrase (optional)") },
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            SectionHeader(title = "Known Hosts", subtitle = "Host key verification is enforced.")
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(
                    onClick = {
                        lastError = null
                        val portValue = port.toIntOrNull() ?: 0
                        if (host.isBlank() || portValue <= 0 || username.isBlank()) {
                            lastError = "Host, port, and username are required to scan."
                            return@OutlinedButton
                        }
                        scope.launch {
                            try {
                                val sshConfig = SshConfig(
                                    host = host.trim(),
                                    port = portValue,
                                    username = username.trim(),
                                    authType = authType,
                                    password = password,
                                    privateKey = privateKey,
                                    passphrase = passphrase,
                                    knownHostsPath = knownHostsFile.absolutePath
                                )
                                val hostKey = sshClient.scanHostKey(sshConfig)
                                val hostPattern = if (portValue == 22) host.trim() else "[${host.trim()}]:$portValue"
                                val entry = com.effective.robot.data.KnownHostsRepository.Entry(
                                    hostPattern = hostPattern,
                                    keyType = hostKey.type,
                                    key = hostKey.key
                                )
                                knownHosts = knownHostsRepo.upsert(entry)
                            } catch (e: Exception) {
                                lastError = e.message ?: "Failed to scan host key."
                            }
                        }
                    }
                ) {
                    Text("Scan & Add Host Key")
                }
                OutlinedButton(
                    onClick = {
                        knownHosts = knownHostsRepo.loadAll()
                    }
                ) {
                    Text("Refresh")
                }
            }
            if (knownHosts.isEmpty()) {
                Text(text = "No known hosts yet.")
            } else {
                knownHosts.forEach { entry ->
                    OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(text = entry.hostPattern, style = MaterialTheme.typography.titleSmall)
                            Text(text = "Type: ${entry.keyType}")
                            TextButton(
                                onClick = {
                                    knownHosts = knownHostsRepo.delete(entry.hostPattern)
                                }
                            ) {
                                Text("Forget")
                            }
                        }
                    }
                }
            }

            SectionHeader(title = "Template Label")
            OutlinedTextField(
                value = targetId,
                onValueChange = { targetId = it },
                label = { Text("Target Label (optional)") },
                modifier = Modifier.fillMaxWidth()
            )
            ScriptTypePicker(selected = scriptType, onSelected = { scriptType = it })

            SectionHeader(title = "Script Template")
            OutlinedTextField(
                value = templateName,
                onValueChange = { templateName = it },
                label = { Text("Template Name") },
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = scriptBody,
                onValueChange = { scriptBody = it },
                label = { Text("Script Body") },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 140.dp)
            )
            OutlinedTextField(
                value = instructions,
                onValueChange = { instructions = it },
                label = { Text("Instructions (optional)") },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 90.dp)
            )
            OutlinedTextField(
                value = args,
                onValueChange = { args = it },
                label = { Text("Args (space-separated)") },
                modifier = Modifier.fillMaxWidth()
            )

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(
                    onClick = {
                        if (templateName.isBlank()) {
                            lastError = "Template name is required to save."
                            return@Button
                        }
                        val id = selectedTemplateId ?: UUID.randomUUID().toString()
                        val template = ScriptTemplate(
                            id = id,
                            name = templateName.trim(),
                            targetId = targetId.trim(),
                            host = host.trim(),
                            port = port.toIntOrNull() ?: 22,
                            username = username.trim(),
                            authType = authType,
                            password = password,
                            privateKey = privateKey,
                            passphrase = passphrase,
                            scriptType = scriptType,
                            scriptBody = scriptBody,
                            args = args.trim(),
                            instructions = instructions.trim()
                        )
                        templates = repo.upsert(template)
                        selectedTemplateId = id
                        lastError = null
                    }
                ) {
                    Text("Save")
                }
                OutlinedButton(
                    onClick = {
                        if (templateName.isBlank()) {
                            lastError = "Template name is required to save."
                            return@OutlinedButton
                        }
                        val template = ScriptTemplate(
                            id = UUID.randomUUID().toString(),
                            name = templateName.trim(),
                            targetId = targetId.trim(),
                            host = host.trim(),
                            port = port.toIntOrNull() ?: 22,
                            username = username.trim(),
                            authType = authType,
                            password = password,
                            privateKey = privateKey,
                            passphrase = passphrase,
                            scriptType = scriptType,
                            scriptBody = scriptBody,
                            args = args.trim(),
                            instructions = instructions.trim()
                        )
                        templates = repo.upsert(template)
                        selectedTemplateId = template.id
                        lastError = null
                    }
                ) {
                    Text("Save As New")
                }
                Button(
                    onClick = {
                        lastError = null
                        response = null
                        val portValue = port.toIntOrNull() ?: 0
                        if (host.isBlank()) {
                            lastError = "Host is required."
                            return@Button
                        }
                        if (username.isBlank()) {
                            lastError = "Username is required."
                            return@Button
                        }
                        if (portValue <= 0) {
                            lastError = "Port must be a number."
                            return@Button
                        }
                        if (authType == "password" && password.isBlank()) {
                            lastError = "Password is required for password auth."
                            return@Button
                        }
                        if (authType == "key" && privateKey.isBlank()) {
                            lastError = "Private key is required for key auth."
                            return@Button
                        }
                        isLoading = true
                        scope.launch {
                            try {
                                val sshConfig = SshConfig(
                                    host = host.trim(),
                                    port = portValue,
                                    username = username.trim(),
                                    authType = authType,
                                    password = password,
                                    privateKey = privateKey,
                                    passphrase = passphrase,
                                    knownHostsPath = knownHostsFile.absolutePath
                                )
                                val command = buildCommand(scriptType, args, scriptBody)
                                val stdin = buildStdin(scriptType, scriptBody)
                                response = sshClient.runCommand(sshConfig, command, stdin)
                            } catch (e: Exception) {
                                lastError = e.message ?: "Unknown error"
                            } finally {
                                isLoading = false
                            }
                        }
                    }
                ) {
                    Text("Run")
                }
            }
            OutlinedButton(
                onClick = {
                    response = null
                    lastError = null
                    selectedTemplateId = null
                    templateName = ""
                    host = ""
                    port = "22"
                    username = ""
                    authType = "password"
                    password = ""
                    privateKey = ""
                    passphrase = ""
                    targetId = ""
                    scriptType = "bash"
                    scriptBody = ""
                    instructions = ""
                    args = ""
                }
            ) {
                Text("Clear")
            }

            if (!lastError.isNullOrBlank()) {
                Text(text = "Error: $lastError", color = MaterialTheme.colorScheme.error)
            }

            response?.let { result ->
                SectionHeader(title = "Output")
                if (result.stdout.isNotBlank()) {
                    Text(text = "STDOUT", style = MaterialTheme.typography.labelLarge)
                    Text(text = result.stdout)
                }
                if (result.stderr.isNotBlank()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(text = "STDERR", style = MaterialTheme.typography.labelLarge)
                    Text(text = result.stderr)
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(text = "Exit Code: ${result.exitCode}")
            }

            if (templates.isNotEmpty()) {
                SectionHeader(title = "Saved Templates", subtitle = "Tap to load")
                OutlinedTextField(
                    value = templateSearch,
                    onValueChange = { templateSearch = it },
                    label = { Text("Search templates") },
                    modifier = Modifier.fillMaxWidth()
                )
                val list = filteredTemplates
                if (list.isEmpty()) {
                    Text(text = "No templates match your search.")
                }
                list.forEach { template ->
                    OutlinedCard(
                        onClick = {
                            selectedTemplateId = template.id
                            templateName = template.name
                            targetId = template.targetId
                            host = template.host
                            port = template.port.toString()
                            username = template.username
                            authType = template.authType
                            password = template.password
                            privateKey = template.privateKey
                            passphrase = template.passphrase
                            scriptType = template.scriptType
                            scriptBody = template.scriptBody
                            instructions = template.instructions
                            args = template.args
                            lastError = null
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            val targetDisplay = template.targetId.ifBlank { "(none)" }
                            Text(text = template.name, style = MaterialTheme.typography.titleSmall)
                            if (targetDisplay.isNotBlank()) {
                                Text(text = "Target: $targetDisplay")
                            }
                            if (template.host.isNotBlank()) {
                                Text(text = "Host: ${template.host}:${template.port} (${template.username})")
                            }
                            Text(text = "Type: ${template.scriptType}")
                            if (template.instructions.isNotBlank()) {
                                Text(text = "Instructions: ${template.instructions}")
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                TextButton(
                                    onClick = {
                                        templates = repo.deleteById(template.id)
                                        if (selectedTemplateId == template.id) {
                                            selectedTemplateId = null
                                        }
                                    }
                                ) {
                                    Text("Delete")
                                }
                            }
                        }
                    }
                }
            }
        }

        LoadingOverlay(isLoading)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ScriptTypePicker(selected: String, onSelected: (String) -> Unit) {
    val options = listOf("bash", "sh", "powershell", "python", "node", "sql")
    var expanded by remember { mutableStateOf(false) }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = !expanded }
    ) {
        OutlinedTextField(
            value = selected,
            onValueChange = {},
            label = { Text("Script Type") },
            readOnly = true,
            modifier = Modifier
                .menuAnchor()
                .fillMaxWidth()
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(option) },
                    onClick = {
                        onSelected(option)
                        expanded = false
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AuthTypePicker(selected: String, onSelected: (String) -> Unit) {
    val options = listOf("password", "key")
    var expanded by remember { mutableStateOf(false) }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = !expanded }
    ) {
        OutlinedTextField(
            value = selected,
            onValueChange = {},
            label = { Text("Auth Type") },
            readOnly = true,
            modifier = Modifier
                .menuAnchor()
                .fillMaxWidth()
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(option) },
                    onClick = {
                        onSelected(option)
                        expanded = false
                    }
                )
            }
        }
    }
}

private fun buildCommand(scriptType: String, args: String, scriptBody: String): String {
    val trimmedArgs = args.trim()
    val argsPart = if (trimmedArgs.isBlank()) "" else " $trimmedArgs"
    return when (scriptType.lowercase()) {
        "bash" -> "bash -s --$argsPart"
        "sh" -> "sh -s --$argsPart"
        "python" -> "python -$argsPart"
        "node" -> "node -$argsPart"
        "powershell" -> "powershell -NoProfile -Command -"
        "sql" -> scriptBody
        else -> scriptBody
    }.trim()
}

private fun buildStdin(scriptType: String, scriptBody: String): String? {
    return when (scriptType.lowercase()) {
        "bash", "sh", "python", "node", "powershell" -> scriptBody
        else -> null
    }
}
