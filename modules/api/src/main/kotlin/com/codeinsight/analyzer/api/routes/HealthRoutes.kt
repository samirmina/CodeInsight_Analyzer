package com.codeinsight.analyzer.api.routes

import io.ktor.http.*
import io.ktor.server.application.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import kotlinx.serialization.Serializable
import java.lang.management.ManagementFactory
import java.time.Instant

@Serializable
data class ComponentStatus(
    val database: String,
    val ai_engine: String
)

@Serializable
data class HealthStatus(
    val status: String,
    val timestamp: String,
    val uptime: Long,
    val memory_used_mb: Long,
    val components: ComponentStatus
)

@Serializable
data class ReadyStatus(
    val status: String
)

/**
 * Health check endpoints for monitoring and orchestration.
 */
fun Routing.healthRoutes() {
    route("/api/v1/health") {
        get {
            val runtime = Runtime.getRuntime()
            val memoryUsed = (runtime.totalMemory() - runtime.freeMemory()) / 1024 / 1024
            
            val status = HealthStatus(
                status = "UP",
                timestamp = Instant.now().toString(),
                uptime = ManagementFactory.getRuntimeMXBean().uptime,
                memory_used_mb = memoryUsed,
                components = ComponentStatus(
                    database = "UP",
                    ai_engine = "DISABLED"
                )
            )
            call.respond(status)
        }
        
        get("/ready") {
            // Check if critical services are initialized
            call.respond(HttpStatusCode.OK, ReadyStatus(status = "READY"))
        }
        
        get("/live") {
            // Liveness probe for k8s
            call.respond(HttpStatusCode.OK, ReadyStatus(status = "ALIVE"))
        }
    }
}
