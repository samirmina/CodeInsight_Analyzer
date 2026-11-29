package com.codeinsight.analyzer.service.analysis.rules;

import com.codeinsight.analyzer.domain.FindingCategory;
import com.codeinsight.analyzer.domain.QualityFinding;
import com.codeinsight.analyzer.domain.Severity;
import com.codeinsight.analyzer.service.analysis.ParsedDeclaration;
import com.codeinsight.analyzer.service.analysis.SourceFile;

import java.util.ArrayList;
import java.util.List;

public final class SolidRules {
    private SolidRules() {}

    public static AnalysisRule singleResponsibility(int maxMethods) {
        return new AnalysisRule() {
            @Override public String id() { return "SOLID-001"; }
            @Override public String name() { return "Single Responsibility Principle"; }
            @Override public List<QualityFinding> evaluate(SourceFile file, List<ParsedDeclaration> declarations) {
                List<QualityFinding> findings = new ArrayList<>();
                for (ParsedDeclaration d : declarations) {
                    if ("CLASS".equals(d.kind())) {
                        long methodCount = declarations.stream()
                                .filter(m -> "METHOD".equals(m.kind()))
                                .filter(m -> m.startLine() >= d.startLine() && m.endLine() <= d.endLine())
                                .count();
                        if (methodCount > maxMethods) {
                            findings.add(new QualityFinding(id(), name(), Severity.MAJOR, FindingCategory.SOLID_VIOLATION,
                                    "Class '" + d.name() + "' has " + methodCount + " methods (max: " + maxMethods + ")",
                                    "Many methods can indicate multiple responsibilities.",
                                    file.relativePath(), d.startLine(), d.endLine(), d.name(),
                                    "Consider extracting cohesive groups of methods into separate classes."));
                        }
                    }
                }
                return findings;
            }
        };
    }

    public static AnalysisRule interfaceSegregation(int maxMethods) {
        return new AnalysisRule() {
            @Override public String id() { return "SOLID-002"; }
            @Override public String name() { return "Interface Segregation Principle"; }
            @Override public List<QualityFinding> evaluate(SourceFile file, List<ParsedDeclaration> declarations) {
                List<QualityFinding> findings = new ArrayList<>();
                for (ParsedDeclaration d : declarations) {
                    if ("INTERFACE".equals(d.kind())) {
                        long methodCount = declarations.stream()
                                .filter(m -> "METHOD".equals(m.kind()))
                                .filter(m -> m.startLine() >= d.startLine() && m.endLine() <= d.endLine())
                                .count();
                        if (methodCount > maxMethods) {
                            findings.add(new QualityFinding(id(), name(), Severity.MINOR, FindingCategory.SOLID_VIOLATION,
                                    "Interface '" + d.name() + "' declares " + methodCount + " methods (max: " + maxMethods + ")",
                                    "Large interfaces force implementors to depend on unused methods.",
                                    file.relativePath(), d.startLine(), d.endLine(), d.name(),
                                    "Split the interface into smaller role-specific interfaces."));
                        }
                    }
                }
                return findings;
            }
        };
    }
}
