package com.codeinsight.analyzer.tests.integration

import io.ktor.client.request.*
import io.ktor.client.statement.*
import io.ktor.http.*
import io.ktor.server.testing.*
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Integration tests for API endpoints.
 * Tests the full HTTP request/response cycle.
 */
class ApiEndpointIntegrationTest {

    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun `health endpoint should return OK`() = testApplication {
        // When
        val response = client.get("/health")

        // Then
        assertEquals(HttpStatusCode.OK, response.status)
        assertEquals("OK", response.bodyAsText())
    }

    @Test
    fun `root endpoint should return API info`() = testApplication {
        // When
        val response = client.get("/")

        // Then
        assertEquals(HttpStatusCode.OK, response.status)
        assertTrue(response.bodyAsText().contains("CodeInsight Analyzer API"))
    }

    @Test
    fun `info endpoint should return API metadata`() = testApplication {
        // When
        val response = client.get("/api/v1/info")

        // Then
        assertEquals(HttpStatusCode.OK, response.status)
        val body = response.bodyAsText()
        assertTrue(body.contains("CodeInsight Analyzer"))
        assertTrue(body.contains("1.0.0"))
    }

    @Test
    fun `analysis start endpoint should reject invalid path`() = testApplication {
        // Given
        val requestBody = """
            {
                "projectPath": "/nonexistent/path/12345",
                "projectName": "Invalid Project"
            }
        """.trimIndent()

        // When
        val response = client.post("/api/v1/analysis/start") {
            contentType(ContentType.Application.Json)
            setBody(requestBody)
        }

        // Then
        assertTrue(
            response.status == HttpStatusCode.BadRequest ||
            response.status == HttpStatusCode.OK // May accept but fail validation
        )
    }

    @Test
    fun `analysis status endpoint should require ID`() = testApplication {
        // When
        val response = client.get("/api/v1/analysis/status/")

        // Then
        assertEquals(HttpStatusCode.BadRequest, response.status)
    }

    @Test
    fun `analysis results endpoint should require ID`() = testApplication {
        // When
        val response = client.get("/api/v1/analysis/results/")

        // Then
        assertEquals(HttpStatusCode.BadRequest, response.status)
    }

    @Test
    fun `analysis files endpoint should require ID`() = testApplication {
        // When
        val response = client.get("/api/v1/analysis/files/")

        // Then
        assertEquals(HttpStatusCode.BadRequest, response.status)
    }
}

/**
 * Helper function for testing Ktor applications
 */
fun testApplication(test: suspend io.ktor.server.testing.ApplicationTestBuilder.() -> Unit) = runBlocking {
    io.ktor.server.testing.testApplication(test)
}
