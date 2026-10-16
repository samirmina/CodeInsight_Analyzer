package com.codeinsight.analyzer.api

import com.codeinsight.analyzer.api.routes.analysisRoutes
import com.codeinsight.analyzer.api.routes.healthRoutes
import com.codeinsight.analyzer.api.routes.reportRoutes
import com.codeinsight.analyzer.service.CodeAnalyzer
import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.*
import io.ktor.server.application.*
import io.ktor.server.auth.*
import io.ktor.server.engine.*
import io.ktor.server.netty.*
import io.ktor.server.plugins.contentnegotiation.*
import io.ktor.server.plugins.cors.routing.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.slf4j.LoggerFactory

/**
 * Global analyzer instance for processing code analysis requests.
 * This is chosen to be a single instance to manage state across API requests.
 */
val analyzer = CodeAnalyzer()
private val logger = LoggerFactory.getLogger("Application")

/**
 * Security configuration loaded from environment variables.
 * This name is chosen to group all security-related settings.
 */
object SecurityConfig {
    // SECURITY: Authentication is ENABLED by default for safety.
    // For development, you can set SECURITY_ENABLED=false to disable auth.
    val IS_SECURITY_ENABLED = System.getenv("SECURITY_ENABLED")?.toBoolean() ?: true
    val API_KEYS = System.getenv("API_KEYS")?.split(",")?.map { it.trim() }?.filter { it.isNotBlank() }?.toSet() ?: emptySet()

    // SECURITY: No default API key is provided. It must be explicitly configured.
    // For development: export API_KEYS="your-dev-key-12345"
    // For production: export API_KEYS="key1,key2,key3" with strong, random keys.
}

@Serializable
data class ApiInfo(
    val name: String,
    val version: String,
    val description: String,
    val documentation: String,
    val endpoints: List<String>
)

fun main() {
    logger.info("[API] Starting CodeInsight Analyzer API server...")

    embeddedServer(Netty, port = 8082, host = "0.0.0.0") {
        configure_security()
        configure_routing()
        configure_content_negotiation()
        configure_cors()
    }.start(wait = true)
}

/**
 * Configures security features like API key authentication.
 * This name is chosen to clearly state its purpose of setting up security.
 */
fun Application.configure_security() {
    if (SecurityConfig.IS_SECURITY_ENABLED) {
        logger.info("[Security] Authentication is ENABLED (Secure by Default)")

        if (SecurityConfig.API_KEYS.isEmpty()) {
            logger.error("[Security] ⛔ CRITICAL: Security is enabled, but no API_KEYS are configured!")
            logger.error("[Security] The server cannot start without API keys in secure mode.")
            logger.error("[Security] To fix, set the environment variable: API_KEYS=your-secret-key")
            logger.error("[Security] For development ONLY, you can disable this with: SECURITY_ENABLED=false")
            throw IllegalStateException("API keys are required when security is enabled. Please set the API_KEYS environment variable.")
        }

        val validApiKeys = SecurityConfig.API_KEYS

        install(Authentication) {
            bearer("api-key-auth") {
                authenticate { tokenCredential ->
                    if (validApiKeys.contains(tokenCredential.token)) {
                        UserIdPrincipal(tokenCredential.token.take(8)) // Use a shortened key for logging
                    } else {
                        null // Invalid token
                    }
                }
            }
        }

        logger.info("[Security] ✅ Authentication configured with ${validApiKeys.size} API key(s).")
    } else {
        logger.warn("[Security] ⚠️ SECURITY DISABLED! This is for development purposes only.")
        logger.warn("[Security] ⚠️ All API endpoints are publicly accessible without authentication.")
        logger.warn("[Security] ⚠️ For production, set SECURITY_ENABLED=true and configure API_KEYS.")
    }
}

/**
 * Configures the API routes and endpoints.
 * This name is chosen to describe its function of defining URL paths.
 */
fun Application.configure_routing() {
    routing {
        get("/") {
            logger.debug("GET / - Root endpoint request")
            call.respond(HttpStatusCode.OK, mapOf("message" to "Welcome to the CodeInsight Analyzer API"))
        }

        get("/health") {
            logger.trace("GET /health - Health check request")
            call.respond(HttpStatusCode.OK, mapOf("status" to "OK"))
        }

        get("/api/v1/info") {
            logger.debug("GET /api/v1/info - API info request")
            val info = ApiInfo(
                name = "CodeInsight Analyzer",
                version = "1.1.0",
                description = "An intelligent platform for understanding and analyzing codebases.",
                documentation = "/docs",
                endpoints = listOf(
                    "GET /",
                    "GET /health",
                    "GET /api/v1/info",
                    "POST /api/v1/analysis/start",
                    "GET /api/v1/analysis/status/{id}",
                    "GET /api/v1/analysis/results/{id}"
                )
            )
            call.respond(info)
        }

        // Modularized routes for analysis, reports, and health
        analysisRoutes(analyzer)
        reportRoutes()
        healthRoutes()
    }
}

/**
 * Configures content negotiation for handling JSON.
 * This name is chosen to specify its role in data format handling.
 */
fun Application.configure_content_negotiation() {
    install(ContentNegotiation) {
        json(Json {
            prettyPrint = true
            isLenient = true
            ignoreUnknownKeys = true
            encodeDefaults = true
            classDiscriminator = "_type" // Use a more standard discriminator
        })
    }
    logger.info("[Content] JSON content negotiation configured.")
}

/**
 * Configures Cross-Origin Resource Sharing (CORS) settings.
 * This name is chosen to clearly indicate it manages cross-domain request policies.
 */
fun Application.configure_cors() {
    install(CORS) {
        // WARNING: This is a permissive policy for development.
        // For production, restrict this to your frontend's domain.
        anyHost()

        allowMethod(HttpMethod.Get)
        allowMethod(HttpMethod.Post)
        allowMethod(HttpMethod.Put)
        allowMethod(HttpMethod.Delete)
        allowMethod(HttpMethod.Options)
        allowHeader(HttpHeaders.ContentType)
        allowHeader(HttpHeaders.Authorization)
        allowHeader("X-Requested-With")
        allowCredentials = true
        allowNonSimpleContentTypes = true
    }
    logger.info("[CORS] CORS configured with a permissive policy (any host allowed).")
}
