package com.codeinsight.analyzer.service.analysis;

import com.github.javaparser.JavaParser;
import com.github.javaparser.ParseResult;
import com.github.javaparser.ast.CompilationUnit;
import com.github.javaparser.ast.body.ClassOrInterfaceDeclaration;
import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.stmt.CatchClause;
import com.github.javaparser.ast.stmt.DoStmt;
import com.github.javaparser.ast.stmt.ForEachStmt;
import com.github.javaparser.ast.stmt.ForStmt;
import com.github.javaparser.ast.stmt.IfStmt;
import com.github.javaparser.ast.stmt.SwitchEntry;
import com.github.javaparser.ast.stmt.WhileStmt;
import com.github.javaparser.ast.expr.ConditionalExpr;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
public class JavaSourceAnalyzer {

    private final JavaParser parser = new JavaParser();

    public List<ParsedDeclaration> parseDeclarations(SourceFile file) {
        List<ParsedDeclaration> declarations = new ArrayList<>();
        ParseResult<CompilationUnit> result = parser.parse(file.content());
        if (!result.isSuccessful() || result.getResult().isEmpty()) {
            return declarations;
        }
        CompilationUnit cu = result.getResult().get();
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
        return declarations;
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
        return complexity;
    }
}
