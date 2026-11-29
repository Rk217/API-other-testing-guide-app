package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.ApiAuthType
import com.example.data.model.HttpMethodType
import com.example.data.model.SavedApiRequest
import com.example.engine.AdvancedQaToolsEngine
import com.example.engine.ApiExecutionResult
import com.example.ui.components.EnvironmentNoticeBanner
import com.example.ui.components.MonoCodeBlock
import com.example.ui.components.QaSectionCard
import com.example.ui.components.QaStatusBadge
import com.example.ui.theme.MonoCodeStyle
import com.example.ui.theme.QaError
import com.example.ui.theme.QaPrimary
import com.example.ui.theme.QaSecondary
import com.example.ui.theme.QaSuccess
import com.example.ui.viewmodel.ApiHistoryItem

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ApiTestingScreen(
    savedRequests: List<SavedApiRequest>,
    apiResponse: ApiExecutionResult?,
    isLoading: Boolean,
    history: List<ApiHistoryItem>,
    envVars: Map<String, String>,
    onExecute: (HttpMethodType, String, String, String, ApiAuthType, String, String, String) -> Unit,
    onSaveRequest: (SavedApiRequest) -> Unit,
    onDeleteRequest: (String) -> Unit,
    onSetEnvVar: (String, String) -> Unit,
    onFormatJson: (String) -> String,
    onResetServer: () -> Unit
) {
    var method by remember { mutableStateOf(HttpMethodType.GET) }
    var url by remember { mutableStateOf("{{baseUrl}}/api/users") }
    var queryParams by remember { mutableStateOf("") }
    var headers by remember { mutableStateOf("Accept: application/json\nContent-Type: application/json") }
    var authType by remember { mutableStateOf(ApiAuthType.NONE) }
    var authValue by remember { mutableStateOf("{{token}}") }
    var body by remember { mutableStateOf("{\n  \"name\": \"Margaret Hamilton\",\n  \"email\": \"margaret@qalab.dev\",\n  \"role\": \"QA Architect\"\n}") }
    var testScript by remember {
        mutableStateOf(
            "expect(status).toBe(200)\nisValidJson\nresponseTime < 500\nbody.contains(\"users\")"
        )
    }
    var reqName by remember { mutableStateOf("Get All Users") }
    var folderName by remember { mutableStateOf("Users API") }
    var editorTab by remember { mutableIntStateOf(0) }
    var workspaceTab by remember { mutableIntStateOf(0) }
    var showCurl by remember { mutableStateOf(false) }

    val presets = listOf(
        Triple("GET Users", HttpMethodType.GET, "{{baseUrl}}/api/users"),
        Triple("GET User #1", HttpMethodType.GET, "{{baseUrl}}/api/users/1"),
        Triple("POST User", HttpMethodType.POST, "{{baseUrl}}/api/users"),
        Triple("PUT User #1", HttpMethodType.PUT, "{{baseUrl}}/api/users/1"),
        Triple("DELETE User #3", HttpMethodType.DELETE, "{{baseUrl}}/api/users/3"),
        Triple("POST Auth Login", HttpMethodType.POST, "{{baseUrl}}/api/auth/login"),
        Triple("GET Orders (Auth)", HttpMethodType.GET, "{{baseUrl}}/api/orders")
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { Spacer(modifier = Modifier.height(4.dp)) }

        item {
            TabRow(selectedTabIndex = workspaceTab) {
                Tab(selected = workspaceTab == 0, onClick = { workspaceTab = 0 }, text = { Text("Request Builder") })
                Tab(selected = workspaceTab == 1, onClick = { workspaceTab = 1 }, text = { Text("Collections (${savedRequests.size})") })
                Tab(selected = workspaceTab == 2, onClick = { workspaceTab = 2 }, text = { Text("Env & History") })
            }
        }

        if (workspaceTab == 0) {
            // Exercise Presets & Guided Training Path
            item {
                QaSectionCard(
                    title = "API Sandbox Exercises",
                    subtitle = "Local loopback HTTP server running at ${envVars["baseUrl"]}",
                    trailing = { OutlinedButton(onClick = onResetServer) { Text("Reset API") } }
                ) {
                    Text(
                        text = "Guided Path: 1) Run GET Users (200 OK)  2) POST Auth Login for token  3) GET Orders with Bearer Auth  4) POST User (201 Created) & verify assertions.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        presets.forEach { (label, m, presetUrl) ->
                            FilterChip(
                                selected = method == m && url == presetUrl,
                                onClick = {
                                    method = m
                                    url = presetUrl
                                    reqName = label
                                    when {
                                        presetUrl.endsWith("/login") -> {
                                            authType = ApiAuthType.NONE
                                            body = "{\n  \"email\": \"qa@qalab.dev\",\n  \"password\": \"Tester#2026\"\n}"
                                            testScript = "expect(status).toBe(200)\nisValidJson\nbody.contains(\"token\")"
                                        }
                                        presetUrl.endsWith("/orders") -> {
                                            authType = ApiAuthType.BEARER
                                            authValue = "{{token}}"
                                            testScript = "expect(status).toBe(200)\nbody.contains(\"orders\")"
                                        }
                                        m == HttpMethodType.POST -> {
                                            authType = ApiAuthType.NONE
                                            testScript = "expect(status).toBe(201)\nisValidJson\nresponseTime < 500"
                                        }
                                        else -> {
                                            authType = ApiAuthType.NONE
                                            testScript = "expect(status).toBe(200)\nisValidJson\nresponseTime < 500"
                                        }
                                    }
                                },
                                label = { Text(label) }
                            )
                        }
                    }
                }
            }

            // Method + URL + Send
            item {
                QaSectionCard(title = "HTTP Request") {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        HttpMethodType.entries.forEach { m ->
                            FilterChip(selected = method == m, onClick = { method = m }, label = { Text(m.name) })
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = url,
                        onValueChange = { url = it },
                        label = { Text("Request URL (supports {{baseUrl}} or https://...)") },
                        textStyle = MonoCodeStyle,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("api_url_input"),
                        singleLine = true
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { onExecute(method, url, queryParams, headers, authType, authValue, body, testScript) },
                            enabled = !isLoading,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("send_api_request_button")
                        ) {
                            if (isLoading) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                            } else {
                                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Send Request")
                            }
                        }
                        OutlinedButton(
                            onClick = {
                                onSaveRequest(
                                    SavedApiRequest(
                                        name = reqName.ifBlank { "${method.name} Request" },
                                        folderName = folderName.ifBlank { "Default Collection" },
                                        method = method.name,
                                        url = url,
                                        headersText = headers,
                                        queryParamsText = queryParams,
                                        authType = authType.name,
                                        authValue = authValue,
                                        bodyText = body,
                                        testScript = testScript
                                    )
                                )
                            }
                        ) {
                            Icon(Icons.Filled.BookmarkAdd, contentDescription = "Save request", modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Save")
                        }
                        OutlinedButton(
                            onClick = { showCurl = !showCurl },
                            modifier = Modifier.testTag("toggle_curl_button")
                        ) {
                            Text(if (showCurl) "Hide cURL" else "cURL")
                        }
                    }
                    if (showCurl) {
                        Spacer(modifier = Modifier.height(10.dp))
                        MonoCodeBlock(
                            code = AdvancedQaToolsEngine.buildCurlCommand(
                                method = method,
                                url = url,
                                headersText = headers,
                                authType = authType,
                                authValue = authValue,
                                bodyText = body,
                                envVars = envVars
                            )
                        )
                    }
                }
            }

            // Params / Headers / Auth / Body / Tests Tabs
            item {
                QaSectionCard {
                    TabRow(selectedTabIndex = editorTab) {
                        Tab(selected = editorTab == 0, onClick = { editorTab = 0 }, text = { Text("Params") })
                        Tab(selected = editorTab == 1, onClick = { editorTab = 1 }, text = { Text("Headers") })
                        Tab(selected = editorTab == 2, onClick = { editorTab = 2 }, text = { Text("Auth") })
                        Tab(selected = editorTab == 3, onClick = { editorTab = 3 }, text = { Text("Body") })
                        Tab(selected = editorTab == 4, onClick = { editorTab = 4 }, text = { Text("Tests") })
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    when (editorTab) {
                        0 -> OutlinedTextField(
                            value = queryParams,
                            onValueChange = { queryParams = it },
                            label = { Text("Query Params (key=value per line)") },
                            textStyle = MonoCodeStyle,
                            modifier = Modifier.fillMaxWidth(),
                            minLines = 3
                        )
                        1 -> OutlinedTextField(
                            value = headers,
                            onValueChange = { headers = it },
                            label = { Text("Headers (Key: Value per line)") },
                            textStyle = MonoCodeStyle,
                            modifier = Modifier.fillMaxWidth(),
                            minLines = 3
                        )
                        2 -> {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                ApiAuthType.entries.forEach { t ->
                                    FilterChip(selected = authType == t, onClick = { authType = t }, label = { Text(t.label) })
                                }
                            }
                            if (authType != ApiAuthType.NONE) {
                                Spacer(modifier = Modifier.height(8.dp))
                                OutlinedTextField(
                                    value = authValue,
                                    onValueChange = { authValue = it },
                                    label = { Text(if (authType == ApiAuthType.BASIC) "user:password" else "Token / Key ({{token}})") },
                                    textStyle = MonoCodeStyle,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                        3 -> {
                            OutlinedTextField(
                                value = body,
                                onValueChange = { body = it },
                                label = { Text("JSON Body") },
                                textStyle = MonoCodeStyle,
                                modifier = Modifier.fillMaxWidth(),
                                minLines = 5
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            OutlinedButton(onClick = { body = onFormatJson(body) }) {
                                Text("Format JSON")
                            }
                        }
                        else -> OutlinedTextField(
                            value = testScript,
                            onValueChange = { testScript = it },
                            label = { Text("Assertion Script (expect(status).toBe(200), isValidJson, responseTime < 500, body.contains(\"key\"))") },
                            textStyle = MonoCodeStyle,
                            modifier = Modifier.fillMaxWidth(),
                            minLines = 4
                        )
                    }
                }
            }

            // Response Viewer
            if (apiResponse != null) {
                item {
                    val res = apiResponse
                    val statusColor = when (res.statusCode) {
                        in 200..299 -> QaSuccess
                        in 400..599 -> QaError
                        else -> QaPrimary
                    }
                    QaSectionCard(
                        title = "Response",
                        subtitle = res.resolvedUrl,
                        trailing = {
                            EnvironmentNoticeBanner(
                                isSimulated = res.isSimulatedLocalBackend,
                                label = if (res.isSimulatedLocalBackend) "SIMULATED LOCAL API" else "LIVE EXTERNAL HTTP"
                            )
                        }
                    ) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            QaStatusBadge("${res.statusCode} ${res.statusMessage}", statusColor)
                            QaStatusBadge("${res.responseTimeMs} ms", QaSecondary)
                            QaStatusBadge("${res.responseSizeBytes} B", QaPrimary)
                        }

                        if (res.assertions.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(12.dp))
                            Text("Automated Assertions", style = MaterialTheme.typography.labelLarge)
                            Spacer(modifier = Modifier.height(6.dp))
                            res.assertions.forEach { a ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(vertical = 3.dp)
                                ) {
                                    Icon(
                                        imageVector = if (a.passed) Icons.Filled.CheckCircle else Icons.Filled.Close,
                                        contentDescription = null,
                                        tint = if (a.passed) QaSuccess else QaError,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("${a.name} (${a.detail})", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        Text("Formatted JSON Body", style = MaterialTheme.typography.labelLarge)
                        Spacer(modifier = Modifier.height(6.dp))
                        MonoCodeBlock(code = res.formattedBody.ifBlank { res.errorMessage ?: "" })

                        if (res.responseHeaders.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(12.dp))
                            Text("Response Headers", style = MaterialTheme.typography.labelLarge)
                            Spacer(modifier = Modifier.height(6.dp))
                            MonoCodeBlock(code = res.responseHeaders.entries.joinToString("\n") { "${it.key}: ${it.value}" })
                        }
                    }
                }
            }
        } else if (workspaceTab == 1) {
            item {
                QaSectionCard(title = "Save Current Request to Collection") {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = reqName, onValueChange = { reqName = it }, label = { Text("Request Name") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = folderName, onValueChange = { folderName = it }, label = { Text("Folder") }, modifier = Modifier.weight(1f))
                    }
                }
            }
            if (savedRequests.isEmpty()) {
                item {
                    QaSectionCard(title = "Empty Collection") {
                        Text("Save requests from the Request Builder tab to build reusable test collections.", style = MaterialTheme.typography.bodyMedium)
                    }
                }
            } else {
                items(savedRequests.size, key = { savedRequests[it].id }) { idx ->
                    val item = savedRequests[idx]
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                method = HttpMethodType.safeParse(item.method)
                                url = item.url
                                headers = item.headersText
                                queryParams = item.queryParamsText
                                authType = ApiAuthType.safeParse(item.authType)
                                authValue = item.authValue
                                body = item.bodyText
                                testScript = item.testScript
                                reqName = item.name
                                folderName = item.folderName
                                workspaceTab = 0
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    QaStatusBadge(item.method, QaPrimary)
                                    Text(item.name, style = MaterialTheme.typography.titleMedium)
                                }
                                Text("${item.folderName} · ${item.url}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            IconButton(onClick = { onDeleteRequest(item.id) }) {
                                Icon(Icons.Filled.Delete, contentDescription = "Delete saved request")
                            }
                        }
                    }
                }
            }
        } else {
            item {
                var newKey by remember { mutableStateOf("") }
                var newVal by remember { mutableStateOf("") }
                QaSectionCard(title = "Environment Variables", subtitle = "Use {{key}} inside URLs, headers, auth, or bodies") {
                    envVars.forEach { (k, v) ->
                        Text("{{$k}} = $v", style = MonoCodeStyle, modifier = Modifier.padding(vertical = 2.dp))
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = newKey, onValueChange = { newKey = it }, label = { Text("Variable") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = newVal, onValueChange = { newVal = it }, label = { Text("Value") }, modifier = Modifier.weight(1f))
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(onClick = {
                        onSetEnvVar(newKey, newVal)
                        newKey = ""
                        newVal = ""
                    }) { Text("Save Variable") }
                }
            }
            item {
                QaSectionCard(title = "Request History (${history.size})") {
                    if (history.isEmpty()) {
                        Text("No requests executed yet.", style = MaterialTheme.typography.bodyMedium)
                    } else {
                        history.forEach { h ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("${h.method.name} ${h.url}", style = MonoCodeStyle, modifier = Modifier.weight(1f))
                                QaStatusBadge("${h.statusCode} · ${h.timeMs}ms", if (h.statusCode in 200..299) QaSuccess else QaError)
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(24.dp)) }
    }
}
