package com.codeinsight.analyzer.service.analysis;

import com.github.javaparser.JavaParser;
import com.github.javaparser.ParseResult;
import com.github.javaparser.Problem;
import com.github.javaparser.ast.CompilationUnit;
import com.github.javaparser.ast.body.ClassOrInterfaceDeclaration;
import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.expr.BinaryExpr;
import com.github.javaparser.ast.expr.ConditionalExpr;
import com.github.javaparser.ast.stmt.CatchClause;
import com.github.javaparser.ast.stmt.DoStmt;
import com.github.javaparser.ast.stmt.ForEachStmt;
import com.github.javaparser.ast.stmt.ForStmt;
import com.github.javaparser.ast.stmt.IfStmt;
import com.github.javaparser.ast.stmt.SwitchEntry;
import com.github.javaparser.ast.expr.SwitchExpr;
import com.github.javaparser.ast.stmt.WhileStmt;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Component
public class JavaSourceAnalyzer {

    private final JavaParser parser;

    public JavaSourceAnalyzer() {
        com.github.javaparser.ParserConfiguration config = new com.github.javaparser.ParserConfiguration();
        config.setLanguageLevel(com.github.javaparser.ParserConfiguration.LanguageLevel.BLEEDING_EDGE);
        this.parser = new JavaParser(config);
    }

    public JavaParseResult parse(SourceFile file) {
        List<ParsedDeclaration> declarations = new ArrayList<>();
        ParseResult<CompilationUnit> result = parser.parse(file.content());
        if (!result.isSuccessful() || result.getResult().isEmpty()) {
            String problems = result.getProblems().stream()
                    .limit(3)
                    .map(Problem::getMessage)
                    .collect(Collectors.joining("; "));
            String msg = problems.isBlank() ? "Unknown parse failure" : problems;
            return new JavaParseResult(List.of(), List.of(file.relativePath() + ": " + truncate(msg, 300)));
        }
        CompilationUnit cu = result.getResult().get();
        List<String> parseErrors = new ArrayList<>();
        if (!result.getProblems().isEmpty()) {
            String problems = result.getProblems().stream().limit(2).map(Problem::getMessage).collect(Collectors.joining("; "));
            parseErrors.add(file.relativePath() + ": partial parse - " + truncate(problems, 250));
        }
        cu.findAll(ClassOrInterfaceDeclaration.class).forEach(cls -> {
            int start = cls.getBegin().map(p -> p.line).orElse(1);
            int end = cls.getEnd().map(p -> p.line).orElse(start);
            String kind = cls.isInterface() ? "INTERFACE" : "CLASS";
            declarations.add(new ParsedDeclaration(cls.getNameAsString(), kind, start, end, 1, 0));
        });
        cu.findAll(MethodDeclaration.class).forEach(method -> {
            int start = method.getBegin().map(p -> p.line).orElse(1);
            int end = method.getEnd().map(p -> p.line).orElse(start);
            declarations.add(new ParsedDeclaration(
                    method.getNameAsString(),
                    "METHOD",
                    start,
                    end,
                    cyclomaticComplexity(method),
                    method.getParameters().size()
            ));
        });
        return new JavaParseResult(declarations, parseErrors);
    }

    @Deprecated(forRemoval = false)
    public List<ParsedDeclaration> parseDeclarations(SourceFile file) {
        return parse(file).declarations();
    }

    private int cyclomaticComplexity(MethodDeclaration method) {
        int complexity = 1;
        complexity += method.findAll(IfStmt.class).size();
        complexity += method.findAll(ForStmt.class).size();
        complexity += method.findAll(ForEachStmt.class).size();
        complexity += method.findAll(WhileStmt.class).size();
        complexity += method.findAll(DoStmt.class).size();
        complexity += method.findAll(CatchClause.class).size();
        complexity += method.findAll(ConditionalExpr.class).size();
        complexity += method.findAll(SwitchEntry.class).stream().filter(e -> !e.getLabels().isEmpty()).count();
        complexity += method.findAll(SwitchExpr.class).stream()
                .mapToInt(se -> (int) se.getEntries().stream().filter(e -> !e.getLabels().isEmpty()).count())
                .sum();
        complexity += (int) method.findAll(BinaryExpr.class).stream()
                .filter(be -> be.getOperator() == BinaryExpr.Operator.AND || be.getOperator() == BinaryExpr.Operator.OR)
                .count();
        return complexity;
    }

    private String truncate(String value, int max) {
        if (value == null || value.length() <= max) return value;
        return value.substring(0, max) + "...";
    }
}
