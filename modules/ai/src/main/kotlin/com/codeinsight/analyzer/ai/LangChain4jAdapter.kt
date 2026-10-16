package com.codeinsight.analyzer.ai

/**
 * Adapter for LangChain4j integration.
 *
 * ⚠️  **NOT IMPLEMENTED** - This is a stub placeholder.
 *
 * AI/LLM integration requires additional setup:
 * 1. Add LangChain4j dependencies to build.gradle.kts
 * 2. Configure LLM provider API keys (OpenAI, Anthropic, etc.)
 * 3. Implement actual chat completion logic
 *
 * Currently, AI explanations are NOT available.
 * The [ExplanationGenerator] provides rule-based explanations instead.
 *
 * @throws UnsupportedOperationException when chat() is called
 */
@Suppress("UNUSED_PARAMETER")
class LangChain4jAdapter(private val config: LLMConfig) {

    /**
     * Check if LangChain4j is properly configured
     */
    fun is_configured(): Boolean {
        // Even if API key exists, the adapter is not implemented
        return false
    }

    /**
     * Send a chat prompt to the LLM
     *
     * ⚠️  NOT IMPLEMENTED - throws exception
     *
     * @throws UnsupportedOperationException AI features are not implemented
     */
    suspend fun chat_with_model(prompt: String): String {
        throw UnsupportedOperationException(
            "LangChain4jAdapter.chat() is NOT IMPLEMENTED. " +
            "AI features are currently unavailable. " +
            "Use ExplanationGenerator for rule-based explanations instead. " +
            "To implement: 1) Add LangChain4j dependencies, " +
            "2) Configure LLM API keys, " +
            "3) Implement chat completion logic."
        )
    }

    /**
     * Sends a chat prompt with streaming response support.
     *
     * ⚠️  NOT IMPLEMENTED - throws exception
     */
    suspend fun chat_stream(prompt: String, callback: (String) -> Unit) {
        throw UnsupportedOperationException("Streaming chat is not implemented yet.")
    }
}
