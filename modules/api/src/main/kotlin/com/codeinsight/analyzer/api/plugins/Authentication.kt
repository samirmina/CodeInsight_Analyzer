package com.codeinsight.analyzer.api.plugins

import io.ktor.server.application.*

/**
 * Authentication plugin - DISABLED for development
 *
 * To enable authentication:
 * 1. Add ktor-server-auth dependency
 * 2. Set SECURITY_ENABLED=true environment variable
 * 3. Set CODEINSIGHT_API_KEY environment variable
 */
fun Application.configureAuthentication() {
    // Authentication is currently disabled
}

fun Application.configureIPWhitelist() {
    // IP whitelist is currently disabled
}
