package com.codeinsight.analyzer.service.analysis;

import org.junit.jupiter.api.Test;

import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

class JavaSourceAnalyzerComplexityTest {

    @Test
    void countsBooleanOperatorsAndSwitchExpressionBranches() {
        String code = """
                class C {
                    int m(int a, int b) {
                        if (a > 0 && b > 0 || a == b) { return 1; }
                        return switch (a) { case 1 -> 1; case 2 -> 2; default -> 0; };
                    }
                }
                """;
        JavaSourceAnalyzer analyzer = new JavaSourceAnalyzer();
        JavaParseResult result = analyzer.parse(new SourceFile(Path.of("C.java"), "C.java", "java", code.length(), code));
        assertThat(result.parseErrors()).isEmpty();
        ParsedDeclaration method = result.declarations().stream().filter(d -> "METHOD".equals(d.kind())).findFirst().orElseThrow();
        // 1 base + if + 2 boolean ops (&&,||) + 2 switch expr labeled entries = 6
        assertThat(method.complexity()).isGreaterThanOrEqualTo(6);
    }
}
