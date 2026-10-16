package com.codeinsight.analyzer.shared.config

import java.io.File
import java.util.Properties

/**
 * Application configuration.
 * Loads from application.conf, environment variables, or system properties.
 */
data class AppConfig(
    val projectName: String = "CodeInsight Analyzer",
    val version: String = "1.0.0",
    val apiHost: String = "0.0.0.0",
    val apiPort: Int = 8081,
    val maxFileSize: Long = 10 * 1024 * 1024, // 10 MB
    val supportedLanguages: List<String> = listOf("java", "kt", "py", "js", "ts", "cpp", "c", "cs"),
    val enableAI: Boolean = false,
    val enableCaching: Boolean = true,
    val parallelismFactor: Double = 1.0,
    val storageType: String = "filesystem",
    val storageBasePath: String = "./analysis-data",
    val neo4jEnabled: Boolean = false,
    val neo4jUri: String = "bolt://localhost:7687",
    val neo4jUsername: String = "neo4j",
    val neo4jPassword: String = "password",
    val securityEnabled: Boolean = false,
    val logLevel: String = "INFO",
    val logFile: String = "logs/codeinsight.log"
) {
    val parallelism: Int 
        get() = (Runtime.getRuntime().availableProcessors() * parallelismFactor).toInt().coerceAtLeast(1)

    companion object {
        private const val CONFIG_FILE = "application.conf"
        
        fun default(): AppConfig {
            val config = loadFromFile()
            return config ?: AppConfig()
        }

        fun production(): AppConfig = AppConfig(
            enableAI = true,
            enableCaching = true,
            securityEnabled = true
        )

        fun development(): AppConfig = AppConfig(
            apiPort = 8081,
            enableAI = false,
            enableCaching = false,
            logLevel = "DEBUG"
        )

        private fun loadFromFile(): AppConfig? {
            return try {
                val configFile = File(CONFIG_FILE)
                if (!configFile.exists()) {
                    // Try loading from classpath
                    val inputStream = AppConfig::class.java.classLoader.getResourceAsStream(CONFIG_FILE)
                    if (inputStream != null) {
                        loadFromProperties(inputStream)
                    } else {
                        null
                    }
                } else {
                    loadFromProperties(configFile.inputStream())
                }
            } catch (e: Exception) {
                println("[AppConfig] Failed to load config file: ${e.message}")
                null
            }
        }

        private fun loadFromProperties(inputStream: java.io.InputStream): AppConfig {
            val props = Properties()
            props.load(inputStream)
            
            return AppConfig(
                apiPort = props.getProperty("server.port", "8081").toInt(),
                apiHost = props.getProperty("server.host", "0.0.0.0"),
                maxFileSize = props.getProperty("analysis.maxFileSize", "10485760").toLong(),
                supportedLanguages = props.getProperty("analysis.supportedLanguages", "java,kt,py,js,ts")
                    .split(","),
                enableAI = props.getProperty("ai.enabled", "false").toBoolean(),
                parallelismFactor = props.getProperty("performance.parallelismFactor", "1.0").toDouble(),
                storageType = props.getProperty("storage.type", "filesystem"),
                storageBasePath = props.getProperty("storage.basePath", "./analysis-data"),
                neo4jEnabled = props.getProperty("neo4j.enabled", "false").toBoolean(),
                neo4jUri = props.getProperty("neo4j.uri", "bolt://localhost:7687"),
                neo4jUsername = props.getProperty("neo4j.username", "neo4j"),
                neo4jPassword = props.getProperty("neo4j.password", "password"),
                securityEnabled = props.getProperty("security.enabled", "false").toBoolean(),
                logLevel = props.getProperty("logging.level", "INFO"),
                logFile = props.getProperty("logging.file", "logs/codeinsight.log")
            )
        }

        /**
         * Load configuration with environment variable overrides
         */
        fun load(): AppConfig {
            val config = loadFromFile() ?: AppConfig()
            
            // Override with environment variables
            val port = System.getenv("API_PORT")?.toIntOrNull() ?: config.apiPort
            val host = System.getenv("API_HOST") ?: config.apiHost
            val enableAI = System.getenv("ENABLE_AI")?.toBoolean() ?: config.enableAI
            val securityEnabled = System.getenv("SECURITY_ENABLED")?.toBoolean() ?: config.securityEnabled
            
            return config.copy(
                apiPort = port,
                apiHost = host,
                enableAI = enableAI,
                securityEnabled = securityEnabled
            )
        }
    }
}
