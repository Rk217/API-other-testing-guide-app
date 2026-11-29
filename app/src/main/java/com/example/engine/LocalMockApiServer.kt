package com.example.engine

import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger

/**
 * Controlled local HTTP/1.1 mock API server bound to 127.0.0.1 for API & Performance Testing labs.
 * Uses pure Kotlin HTTP/JSON handling so it runs identically on Android and JVM tests.
 */
class LocalMockApiServer {
    private var serverSocket: ServerSocket? = null
    private val running = AtomicBoolean(false)
    private val executor = Executors.newCachedThreadPool()
    private val nextUserId = AtomicInteger(4)
    private val nextOrderId = AtomicInteger(1005)

    data class MockUser(val id: Int, var name: String, var email: String, var role: String)
    data class MockProduct(val id: Int, val name: String, val price: Double, val stock: Int)
    data class MockOrder(val id: Int, val userId: Int, val productId: Int, val qty: Int, val total: Double, val status: String)

    private val users = CopyOnWriteArrayList(
        listOf(
            MockUser(1, "Ada Lovelace", "ada@qalab.dev", "QA Lead"),
            MockUser(2, "Alan Turing", "alan@qalab.dev", "Automation Engineer"),
            MockUser(3, "Grace Hopper", "grace@qalab.dev", "SDET")
        )
    )

    private val products = CopyOnWriteArrayList(
        listOf(
            MockProduct(101, "Mechanical QA Keyboard", 129.0, 24),
            MockProduct(102, "USB-C Logic Analyzer", 89.5, 12),
            MockProduct(103, "4K Test Monitor", 349.0, 5)
        )
    )

    private val orders = CopyOnWriteArrayList(
        listOf(
            MockOrder(1001, 1, 101, 1, 129.0, "COMPLETED"),
            MockOrder(1002, 2, 102, 2, 179.0, "PENDING")
        )
    )

    @Volatile
    var port: Int = 0
        private set

    val baseUrl: String
        get() = "http://127.0.0.1:$port"

    fun startIfNeeded(): Int {
        if (running.get() && port > 0) return port
        synchronized(this) {
            if (running.get() && port > 0) return port
            val socket = ServerSocket(0, 50, InetAddress.getByName("127.0.0.1"))
            serverSocket = socket
            port = socket.localPort
            running.set(true)
            executor.submit {
                while (running.get() && !socket.isClosed) {
                    try {
                        val client = socket.accept()
                        executor.submit { handleClient(client) }
                    } catch (_: Exception) {
                    }
                }
            }
            return port
        }
    }

    fun resetData() {
        users.clear()
        users.addAll(
            listOf(
                MockUser(1, "Ada Lovelace", "ada@qalab.dev", "QA Lead"),
                MockUser(2, "Alan Turing", "alan@qalab.dev", "Automation Engineer"),
                MockUser(3, "Grace Hopper", "grace@qalab.dev", "SDET")
            )
        )
        nextUserId.set(4)
        orders.clear()
        orders.addAll(
            listOf(
                MockOrder(1001, 1, 101, 1, 129.0, "COMPLETED"),
                MockOrder(1002, 2, 102, 2, 179.0, "PENDING")
            )
        )
        nextOrderId.set(1005)
    }

    private fun handleClient(client: Socket) {
        client.use { sock ->
            sock.soTimeout = 5000
            val input = BufferedInputStream(sock.getInputStream())
            val headerBytes = ByteArrayOutputStream()
            var prev3 = 0
            var prev2 = 0
            var prev1 = 0
            while (true) {
                val b = input.read()
                if (b == -1) return
                headerBytes.write(b)
                if (prev3 == '\r'.code && prev2 == '\n'.code && prev1 == '\r'.code && b == '\n'.code) {
                    break
                }
                prev3 = prev2
                prev2 = prev1
                prev1 = b
            }
            val headerText = headerBytes.toString(Charsets.UTF_8.name())
            val lines = headerText.split("\r\n")
            val requestLine = lines.firstOrNull().orEmpty().split(" ")
            if (requestLine.size < 2) return
            val method = requestLine[0].uppercase()
            val fullTarget = requestLine[1]
            val path = fullTarget.substringBefore("?")
            val query = fullTarget.substringAfter("?", "")

            val headers = mutableMapOf<String, String>()
            var contentLength = 0
            for (line in lines.drop(1)) {
                val idx = line.indexOf(':')
                if (idx > 0) {
                    val key = line.substring(0, idx).trim().lowercase()
                    val value = line.substring(idx + 1).trim()
                    headers[key] = value
                    if (key == "content-length") {
                        contentLength = value.toIntOrNull() ?: 0
                    }
                }
            }

            val body = if (contentLength > 0) {
                val buf = ByteArray(contentLength.coerceAtMost(65536))
                var read = 0
                while (read < buf.size) {
                    val n = input.read(buf, read, buf.size - read)
                    if (n <= 0) break
                    read += n
                }
                String(buf, 0, read, Charsets.UTF_8)
            } else ""

            val (statusCode, statusText, responseBody) = routeRequest(method, path, query, headers, body)
            val responseBytes = responseBody.toByteArray(Charsets.UTF_8)
            val httpResponse = buildString {
                append("HTTP/1.1 $statusCode $statusText\r\n")
                append("Content-Type: application/json; charset=utf-8\r\n")
                append("X-QA-Lab-Environment: SIMULATED-LOCAL-SANDBOX\r\n")
                append("X-RateLimit-Remaining: 98\r\n")
                append("Content-Length: ${responseBytes.size}\r\n")
                append("Connection: close\r\n\r\n")
            }
            val out = sock.getOutputStream()
            out.write(httpResponse.toByteArray(Charsets.UTF_8))
            out.write(responseBytes)
            out.flush()
        }
    }

    private fun esc(value: String): String =
        value.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n")

    private fun jsonStringField(body: String, key: String): String? =
        Regex("\"$key\"\\s*:\\s*\"([^\"]*)\"").find(body)?.groupValues?.get(1)

    private fun jsonIntField(body: String, key: String): Int? =
        Regex("\"$key\"\\s*:\\s*(-?\\d+)").find(body)?.groupValues?.get(1)?.toIntOrNull()

    private fun userJson(u: MockUser): String =
        """{"id":${u.id},"name":"${esc(u.name)}","email":"${esc(u.email)}","role":"${esc(u.role)}"}"""

    private fun routeRequest(
        method: String,
        path: String,
        query: String,
        headers: Map<String, String>,
        body: String
    ): Triple<Int, String, String> {
        return try {
            when {
                path == "/api/health" && method == "GET" -> {
                    Triple(200, "OK", """{"status":"healthy","environment":"qa-lab-local-sandbox","usersCount":${users.size}}""")
                }

                path == "/api/delay" && method == "GET" -> {
                    val ms = query.split("&")
                        .firstOrNull { it.startsWith("ms=") }
                        ?.substringAfter("ms=")
                        ?.toLongOrNull()
                        ?.coerceIn(0L, 1500L) ?: 60L
                    Thread.sleep(ms)
                    Triple(200, "OK", """{"delayedMs":$ms,"status":"ok"}""")
                }

                path == "/api/auth/login" && method == "POST" -> {
                    val email = jsonStringField(body, "email").orEmpty()
                    val password = jsonStringField(body, "password").orEmpty()
                    if (email == "qa@qalab.dev" && password == "Tester#2026") {
                        Triple(200, "OK", """{"token":"qalab_bearer_token_94f1a","user":{"email":"${esc(email)}","role":"QA_ENGINEER"}}""")
                    } else {
                        Triple(401, "Unauthorized", """{"error":"Invalid credentials","code":"AUTH_INVALID"}""")
                    }
                }

                path == "/api/users" && method == "GET" -> {
                    val roleFilter = query.split("&")
                        .firstOrNull { it.startsWith("role=") }
                        ?.substringAfter("role=")
                    val filtered = if (roleFilter.isNullOrBlank()) users
                    else users.filter { it.role.equals(roleFilter, ignoreCase = true) }
                    val items = filtered.joinToString(",") { userJson(it) }
                    Triple(200, "OK", """{"users":[$items],"total":${filtered.size}}""")
                }

                path == "/api/users" && method == "POST" -> {
                    val name = jsonStringField(body, "name").orEmpty().trim()
                    val email = jsonStringField(body, "email").orEmpty().trim()
                    val role = jsonStringField(body, "role")?.trim().takeUnless { it.isNullOrEmpty() } ?: "QA Tester"
                    if (name.isEmpty() || !email.contains("@")) {
                        Triple(400, "Bad Request", """{"error":"Valid name and email are required"}""")
                    } else {
                        val newUser = MockUser(nextUserId.getAndIncrement(), name, email, role)
                        users.add(newUser)
                        Triple(201, "Created", userJson(newUser))
                    }
                }

                path.startsWith("/api/users/") -> {
                    val id = path.removePrefix("/api/users/").toIntOrNull()
                    val user = users.firstOrNull { it.id == id }
                    if (id == null || user == null) {
                        Triple(404, "Not Found", """{"error":"User not found"}""")
                    } else when (method) {
                        "GET" -> Triple(200, "OK", userJson(user))
                        "PUT", "PATCH" -> {
                            jsonStringField(body, "name")?.let { user.name = it }
                            jsonStringField(body, "email")?.let { user.email = it }
                            jsonStringField(body, "role")?.let { user.role = it }
                            Triple(200, "OK", userJson(user))
                        }
                        "DELETE" -> {
                            users.removeIf { it.id == id }
                            Triple(200, "OK", """{"deleted":true,"id":$id}""")
                        }
                        else -> Triple(405, "Method Not Allowed", """{"error":"Unsupported method"}""")
                    }
                }

                path == "/api/products" && method == "GET" -> {
                    val arr = products.joinToString(",") { p ->
                        """{"id":${p.id},"name":"${esc(p.name)}","price":${p.price},"stock":${p.stock}}"""
                    }
                    Triple(200, "OK", """{"products":[$arr]}""")
                }

                path == "/api/orders" && method == "GET" -> {
                    val authHeader = headers["authorization"].orEmpty()
                    val apiKey = headers["x-api-key"].orEmpty()
                    if (authHeader.isBlank() && apiKey.isBlank()) {
                        Triple(401, "Unauthorized", """{"error":"Bearer token or x-api-key required"}""")
                    } else {
                        val arr = orders.joinToString(",") { o ->
                            """{"id":${o.id},"userId":${o.userId},"productId":${o.productId},"qty":${o.qty},"total":${o.total},"status":"${esc(o.status)}"}"""
                        }
                        Triple(200, "OK", """{"orders":[$arr]}""")
                    }
                }

                path == "/api/orders" && method == "POST" -> {
                    val authHeader = headers["authorization"].orEmpty()
                    if (!authHeader.startsWith("Bearer ")) {
                        Triple(401, "Unauthorized", """{"error":"Bearer token required"}""")
                    } else {
                        val productId = jsonIntField(body, "productId") ?: 101
                        val qty = jsonIntField(body, "qty") ?: 1
                        val product = products.firstOrNull { it.id == productId }
                        if (product == null) {
                            Triple(404, "Not Found", """{"error":"Product not found"}""")
                        } else {
                            // Intentional QA training defect: negative qty creates negative order total!
                            val order = MockOrder(nextOrderId.getAndIncrement(), 1, productId, qty, product.price * qty, "CREATED")
                            orders.add(order)
                            Triple(201, "Created", """{"id":${order.id},"productId":${order.productId},"qty":${order.qty},"total":${order.total},"status":"${order.status}"}""")
                        }
                    }
                }

                else -> Triple(404, "Not Found", """{"error":"Endpoint $method $path not found in QA Lab local API"}""")
            }
        } catch (e: Exception) {
            Triple(400, "Bad Request", """{"error":"${esc(e.message ?: "Malformed JSON payload")}"}""")
        }
    }
}
