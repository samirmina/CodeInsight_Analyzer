package com.codeinsight.analyzer.service.analysis;

import com.codeinsight.analyzer.domain.QualityFinding;
import com.codeinsight.analyzer.service.analysis.rules.ComplexityRules;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class RuleEngineTest {

    @Test
    void detectsLongMethod() {
        StringBuilder body = new StringBuilder();
        for (int i = 0; i < 60; i++) body.append("line\n");
        SourceFile file = new SourceFile(null, "A.java", "java", 10, body.toString());
        ParsedDeclaration method = new ParsedDeclaration("big", "METHOD", 1, 60, 1, 0);
        List<QualityFinding> findings = ComplexityRules.longMethod(50).evaluate(file, List.of(method));
        assertThat(findings).hasSize(1);
        assertThat(findings.get(0).getRuleId()).isEqualTo("COMPLEXITY-001");
    }
}
