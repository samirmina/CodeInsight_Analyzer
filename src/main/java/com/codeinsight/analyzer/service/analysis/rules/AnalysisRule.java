package com.codeinsight.analyzer.service.analysis.rules;

import com.codeinsight.analyzer.domain.QualityFinding;
import com.codeinsight.analyzer.service.analysis.ParsedDeclaration;
import com.codeinsight.analyzer.service.analysis.SourceFile;

import java.util.List;

public interface AnalysisRule {
    String id();
    String name();
    List<QualityFinding> evaluate(SourceFile file, List<ParsedDeclaration> declarations);
}
