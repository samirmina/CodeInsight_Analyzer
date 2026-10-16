package com.codeinsight.analyzer.api.plugins

import io.ktor.http.*
import io.ktor.server.application.*
import io.ktor.server.plugins.cors.routing.*
import org.slf4j.LoggerFactory

private val logger = LoggerFactory.getLogger("CORS")

/**
 * Centralized CORS configuration for the API.
 * 
 * Security: Only explicitly allowed hosts can access the API.
 * For production, add specific host entries and never use allowAnyHost().
 */
fun Application.configureCORS() {
    install(CORS) {
        // Frontend development servers
        allowHost("localhost:3000")
        allowHost("localhost:5173")
        allowHost("localhost:8080")
        allowHost("127.0.0.1:3000")
        allowHost("127.0.0.1:5173")
        
        // SECURITY: allowAnyHost() is intentionally NOT used
        
        // Allowed HTTP methods
        allowMethod(HttpMethod.Get)
        allowMethod(HttpMethod.Post)
        allowMethod(HttpMethod.Put)
        allowMethod(HttpMethod.Delete)
        allowMethod(HttpMethod.Options)
        
        // Allowed headers
        allowHeader(HttpHeaders.ContentType)
        allowHeader(HttpHeaders.Authorization)
        allowHeader("X-Requested-With")
        
        // Credentials and content types
        allowCredentials = true
        allowNonSimpleContentTypes = true
    }
    logger.info("[CORS] CORS configured for localhost development only")
    logger.info("[CORS] Allowed hosts: localhost:3000, localhost:5173, localhost:8080, 127.0.0.1:*")
}
