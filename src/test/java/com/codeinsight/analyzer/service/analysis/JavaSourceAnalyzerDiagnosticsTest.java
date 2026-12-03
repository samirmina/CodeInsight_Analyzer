package com.codeinsight.analyzer.service.analysis;

import org.junit.jupiter.api.Test;

import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

class JavaSourceAnalyzerDiagnosticsTest {

    @Test
    void parseReportsDiagnosticsForInvalidJava() {
        JavaSourceAnalyzer analyzer = new JavaSourceAnalyzer();
        SourceFile file = new SourceFile(Path.of("Bad.java"), "Bad.java", "java", 20, "class Bad { void m( { }");
        JavaParseResult result = analyzer.parse(file);

        assertThat(result.declarations()).isEmpty();
        assertThat(result.parseErrors()).isNotEmpty();
        assertThat(result.parseErrors().get(0)).contains("Bad.java");
    }
}
