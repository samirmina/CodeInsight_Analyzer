package com.codeinsight.analyzer.service.analysis;

import java.util.List;

public record JavaParseResult(List<ParsedDeclaration> declarations, List<String> parseErrors) {
    public JavaParseResult {
        declarations = declarations == null ? List.of() : List.copyOf(declarations);
        parseErrors = parseErrors == null ? List.of() : List.copyOf(parseErrors);
    }

    @Override
    public List<ParsedDeclaration> declarations() { return List.copyOf(declarations); }
    @Override
    public List<String> parseErrors() { return List.copyOf(parseErrors); }
}
