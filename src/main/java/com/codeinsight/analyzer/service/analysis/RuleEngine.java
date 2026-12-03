package com.codeinsight.analyzer.service.analysis;

import com.codeinsight.analyzer.domain.QualityFinding;
import com.codeinsight.analyzer.service.analysis.rules.AnalysisRule;
import com.codeinsight.analyzer.service.analysis.rules.CodeSmellRules;
import com.codeinsight.analyzer.service.analysis.rules.ComplexityRules;
import com.codeinsight.analyzer.service.analysis.rules.SolidRules;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
public class RuleEngine {
    private final List<AnalysisRule> rules = List.of(
            ComplexityRules.longMethod(50),
            ComplexityRules.highCyclomaticComplexity(10),
            ComplexityRules.largeClass(300),
            SolidRules.singleResponsibility(15),
            SolidRules.interfaceSegregation(10),
            CodeSmellRules.godClass(20, 300),
            CodeSmellRules.longParameterList(5),
            CodeSmellRules.emptyCatchBlock(),
            CodeSmellRules.excessiveMethodCount(20)
    );

    public List<QualityFinding> evaluate(SourceFile file, List<ParsedDeclaration> declarations) {
        List<QualityFinding> findings = new ArrayList<>();
        for (AnalysisRule rule : rules) {
            findings.addAll(rule.evaluate(file, declarations));
        }
        return findings;
    }

    public int ruleCount() {
        return rules.size();
    }
}
