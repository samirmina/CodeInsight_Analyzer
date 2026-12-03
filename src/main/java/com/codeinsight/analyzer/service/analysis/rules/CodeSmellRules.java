package com.codeinsight.analyzer.service.analysis.rules;

import com.codeinsight.analyzer.domain.FindingCategory;
import com.codeinsight.analyzer.domain.QualityFinding;
import com.codeinsight.analyzer.domain.Severity;
import com.codeinsight.analyzer.service.analysis.ParsedDeclaration;
import com.codeinsight.analyzer.service.analysis.SourceFile;

import java.util.ArrayList;
import java.util.List;

public final class CodeSmellRules {
    private CodeSmellRules() {}

    public static AnalysisRule godClass(int maxMethods, int maxLines) {
        return new AnalysisRule() {
            @Override public String id() { return "SMELL-001"; }
            @Override public String name() { return "God Class"; }
            @Override public List<QualityFinding> evaluate(SourceFile file, List<ParsedDeclaration> declarations) {
                List<QualityFinding> findings = new ArrayList<>();
                for (ParsedDeclaration d : declarations) {
                    if ("CLASS".equals(d.kind())) {
                        int lines = d.endLine() - d.startLine() + 1;
                        long methodCount = declarations.stream()
                                .filter(m -> "METHOD".equals(m.kind()))
                                .filter(m -> m.startLine() >= d.startLine() && m.endLine() <= d.endLine())
                                .count();
                        if (lines > maxLines && methodCount > maxMethods) {
                            findings.add(new QualityFinding(id(), name(), Severity.MAJOR, FindingCategory.CODE_SMELL,
                                    "Class '" + d.name() + "' looks like a God Class (" + lines + " lines, " + methodCount + " methods)",
                                    "God classes centralize too much behavior and are hard to maintain.",
                                    file.relativePath(), d.startLine(), d.endLine(), d.name(),
                                    "Decompose by responsibility and delegate to collaborators."));
                        }
                    }
                }
                return findings;
            }
        };
    }

    public static AnalysisRule longParameterList(int maxParams) {
        return new AnalysisRule() {
            @Override public String id() { return "SMELL-002"; }
            @Override public String name() { return "Long Parameter List"; }
            @Override public List<QualityFinding> evaluate(SourceFile file, List<ParsedDeclaration> declarations) {
                List<QualityFinding> findings = new ArrayList<>();
                for (ParsedDeclaration d : declarations) {
                    if ("METHOD".equals(d.kind()) && d.parameterCount() > maxParams) {
                        findings.add(new QualityFinding(id(), name(), Severity.MINOR, FindingCategory.CODE_SMELL,
                                "Method '" + d.name() + "' has too many parameters (" + d.parameterCount() + ", max: " + maxParams + ")",
                                "Long parameter lists are hard to read and call correctly.",
                                file.relativePath(), d.startLine(), d.endLine(), d.name(),
                                "Introduce a parameter object or split the method."));
                    }
                }
                return findings;
            }
        };
    }

    public static AnalysisRule emptyCatchBlock() {
        return new AnalysisRule() {
            @Override public String id() { return "SMELL-003"; }
            @Override public String name() { return "Empty Catch Block"; }
            @Override public List<QualityFinding> evaluate(SourceFile file, List<ParsedDeclaration> declarations) {
                List<QualityFinding> findings = new ArrayList<>();
                String content = file.content();
                if (content == null) return findings;
                // Heuristic: catch (...) { } or catch(...) {\n}
                java.util.regex.Pattern p = java.util.regex.Pattern.compile("catch\\s*\\([^)]*\\)\\s*\\{\\s*\\}", java.util.regex.Pattern.DOTALL);
                java.util.regex.Matcher m = p.matcher(content);
                while (m.find()) {
                    int line = 1;
                    for (int i = 0; i < m.start(); i++) if (content.charAt(i) == '\n') line++;
                    findings.add(new QualityFinding(id(), name(), Severity.MAJOR, FindingCategory.CODE_SMELL,
                            "Empty catch block swallows exceptions",
                            "Swallowed exceptions hide failures and make debugging difficult.",
                            file.relativePath(), line, line, null,
                            "Handle the exception, log it with context, or rethrow a typed exception."));
                }
                return findings;
            }
        };
    }

    public static AnalysisRule excessiveMethodCount(int maxMethods) {
        return new AnalysisRule() {
            @Override public String id() { return "SMELL-004"; }
            @Override public String name() { return "Excessive Method Count"; }
            @Override public List<QualityFinding> evaluate(SourceFile file, List<ParsedDeclaration> declarations) {
                List<QualityFinding> findings = new ArrayList<>();
                for (ParsedDeclaration d : declarations) {
                    if ("CLASS".equals(d.kind())) {
                        long methodCount = declarations.stream()
                                .filter(m -> "METHOD".equals(m.kind()))
                                .filter(m -> m.startLine() >= d.startLine() && m.endLine() <= d.endLine())
                                .count();
                        if (methodCount > maxMethods) {
                            findings.add(new QualityFinding(id(), name(), Severity.MINOR, FindingCategory.CODE_SMELL,
                                    "Class '" + d.name() + "' has too many methods (" + methodCount + ", max: " + maxMethods + ")",
                                    "Many methods can indicate the class is doing too much.",
                                    file.relativePath(), d.startLine(), d.endLine(), d.name(),
                                    "Group related behavior and extract collaborators."));
                        }
                    }
                }
                return findings;
            }
        };
    }
}
