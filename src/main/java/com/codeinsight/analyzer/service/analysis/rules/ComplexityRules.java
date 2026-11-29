package com.codeinsight.analyzer.service.analysis.rules;

import com.codeinsight.analyzer.domain.FindingCategory;
import com.codeinsight.analyzer.domain.QualityFinding;
import com.codeinsight.analyzer.domain.Severity;
import com.codeinsight.analyzer.service.analysis.ParsedDeclaration;
import com.codeinsight.analyzer.service.analysis.SourceFile;

import java.util.ArrayList;
import java.util.List;

public final class ComplexityRules {
    private ComplexityRules() {}

    public static AnalysisRule longMethod(int maxLines) {
        return new AnalysisRule() {
            @Override public String id() { return "COMPLEXITY-001"; }
            @Override public String name() { return "Long Method"; }
            @Override public List<QualityFinding> evaluate(SourceFile file, List<ParsedDeclaration> declarations) {
                List<QualityFinding> findings = new ArrayList<>();
                for (ParsedDeclaration d : declarations) {
                    if ("METHOD".equals(d.kind())) {
                        int lines = d.endLine() - d.startLine() + 1;
                        if (lines > maxLines) {
                            findings.add(new QualityFinding(id(), name(), Severity.MAJOR, FindingCategory.COMPLEXITY,
                                    "Method '" + d.name() + "' is too long (" + lines + " lines, max: " + maxLines + ")",
                                    "Long methods are harder to understand and maintain.",
                                    file.relativePath(), d.startLine(), d.endLine(), d.name(),
                                    "Extract smaller methods with single responsibilities."));
                        }
                    }
                }
                return findings;
            }
        };
    }

    public static AnalysisRule highCyclomaticComplexity(int maxComplexity) {
        return new AnalysisRule() {
            @Override public String id() { return "COMPLEXITY-002"; }
            @Override public String name() { return "High Cyclomatic Complexity"; }
            @Override public List<QualityFinding> evaluate(SourceFile file, List<ParsedDeclaration> declarations) {
                List<QualityFinding> findings = new ArrayList<>();
                for (ParsedDeclaration d : declarations) {
                    if ("METHOD".equals(d.kind()) && d.complexity() > maxComplexity) {
                        findings.add(new QualityFinding(id(), name(), Severity.MAJOR, FindingCategory.COMPLEXITY,
                                "Method '" + d.name() + "' has high cyclomatic complexity (" + d.complexity() + ", max: " + maxComplexity + ")",
                                "High complexity makes code hard to test and maintain.",
                                file.relativePath(), d.startLine(), d.endLine(), d.name(),
                                "Reduce branching and extract helper methods."));
                    }
                }
                return findings;
            }
        };
    }

    public static AnalysisRule largeClass(int maxLines) {
        return new AnalysisRule() {
            @Override public String id() { return "COMPLEXITY-003"; }
            @Override public String name() { return "Large Class"; }
            @Override public List<QualityFinding> evaluate(SourceFile file, List<ParsedDeclaration> declarations) {
                List<QualityFinding> findings = new ArrayList<>();
                for (ParsedDeclaration d : declarations) {
                    if (("CLASS".equals(d.kind()) || "INTERFACE".equals(d.kind()))) {
                        int lines = d.endLine() - d.startLine() + 1;
                        if (lines > maxLines) {
                            findings.add(new QualityFinding(id(), name(), Severity.MAJOR, FindingCategory.COMPLEXITY,
                                    "Class '" + d.name() + "' is too large (" + lines + " lines, max: " + maxLines + ")",
                                    "Large classes often violate Single Responsibility Principle.",
                                    file.relativePath(), d.startLine(), d.endLine(), d.name(),
                                    "Split the class into smaller focused classes."));
                        }
                    }
                }
                return findings;
            }
        };
    }
}
