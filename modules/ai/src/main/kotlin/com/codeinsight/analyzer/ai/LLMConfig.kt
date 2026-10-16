package com.codeinsight.analyzer.ai

/**
 * Configuration for LLM integration.
 */
data class LLMConfig(
    val provider: LLMProvider = LLMProvider.OPENAI,
    val apiKey: String? = null,
    val model: String = "gpt-4o",
    val temperature: Double = 0.5,
    val maxTokens: Int = 4000,
    val timeout_ms: Long = 60000,
    val retry_count: Int = 3,
    val base_url: String? = null
)

enum class LLMProvider {
    OPENAI,
    ANTHROPIC,
    LOCAL,
    AZURE,
    GOOGLE
}
