package com.codeinsight.analyzer.service.analysis;

import com.codeinsight.analyzer.domain.QualityFinding;
import com.codeinsight.analyzer.service.analysis.rules.CodeSmellRules;
import com.codeinsight.analyzer.service.analysis.rules.ComplexityRules;
import com.codeinsight.analyzer.service.analysis.rules.SolidRules;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class RuleEngineTest {

    @Test
    void detectsLongMethod() {
        SourceFile file = new SourceFile(null, "A.java", "java", 10, "x");
        ParsedDeclaration method = new ParsedDeclaration("big", "METHOD", 1, 60, 1, 0);
        List<QualityFinding> findings = ComplexityRules.longMethod(50).evaluate(file, List.of(method));
        assertThat(findings).hasSize(1);
        assertThat(findings.get(0).getRuleId()).isEqualTo("COMPLEXITY-001");
    }

    @Test
    void detectsHighComplexityAndLargeClass() {
        SourceFile file = new SourceFile(null, "A.java", "java", 10, "x");
        ParsedDeclaration complex = new ParsedDeclaration("c", "METHOD", 1, 10, 15, 0);
        ParsedDeclaration largeClass = new ParsedDeclaration("Big", "CLASS", 1, 400, 1, 0);
        assertThat(ComplexityRules.highCyclomaticComplexity(10).evaluate(file, List.of(complex))).hasSize(1);
        assertThat(ComplexityRules.largeClass(300).evaluate(file, List.of(largeClass))).hasSize(1);
    }

    @Test
    void detectsSolidAndSmellRules() {
        SourceFile file = new SourceFile(null, "A.java", "java", 10, "x");
        ParsedDeclaration cls = new ParsedDeclaration("God", "CLASS", 1, 500, 1, 0);
        ParsedDeclaration m1 = new ParsedDeclaration("m1", "METHOD", 2, 10, 1, 0);
        ParsedDeclaration m2 = new ParsedDeclaration("m2", "METHOD", 11, 20, 1, 0);
        ParsedDeclaration m3 = new ParsedDeclaration("m3", "METHOD", 21, 30, 1, 0);
        List<ParsedDeclaration> decls = List.of(cls, m1, m2, m3);
        assertThat(SolidRules.singleResponsibility(2).evaluate(file, decls)).hasSize(1);

        ParsedDeclaration iface = new ParsedDeclaration("I", "INTERFACE", 1, 100, 1, 0);
        List<ParsedDeclaration> ifaceDecls = List.of(iface, m1, m2, m3);
        assertThat(SolidRules.interfaceSegregation(2).evaluate(file, ifaceDecls)).hasSize(1);

        ParsedDeclaration god = new ParsedDeclaration("God", "CLASS", 1, 500, 1, 0);
        List<ParsedDeclaration> godDecls = List.of(god, m1, m2, m3);
        assertThat(CodeSmellRules.godClass(2, 200).evaluate(file, godDecls)).hasSize(1);

        ParsedDeclaration noisy = new ParsedDeclaration("noisy", "METHOD", 1, 20, 1, 7);
        assertThat(CodeSmellRules.longParameterList(5).evaluate(file, List.of(noisy))).hasSize(1);
    }

    @Test
    void detectsEmptyCatchAndExcessiveMethods() {
        String content = "class C { void a(){} void b(){} void c(){ try{} catch(Exception e){} } }";
        SourceFile file = new SourceFile(Path.of("C.java"), "C.java", "java", content.length(), content);
        List<ParsedDeclaration> decls = new ArrayList<>();
        decls.add(new ParsedDeclaration("C", "CLASS", 1, 30, 1, 0));
        for (int i = 0; i < 21; i++) decls.add(new ParsedDeclaration("m" + i, "METHOD", 2 + i, 2 + i, 1, 0));
        var findings = new RuleEngine().evaluate(file, decls);
        assertThat(findings).anyMatch(f -> "SMELL-003".equals(f.getRuleId()));
        assertThat(findings).anyMatch(f -> "SMELL-004".equals(f.getRuleId()));
    }

    @Test
    void ruleCountIncludesNewRules() {
        assertThat(new RuleEngine().ruleCount()).isEqualTo(9);
    }
}
