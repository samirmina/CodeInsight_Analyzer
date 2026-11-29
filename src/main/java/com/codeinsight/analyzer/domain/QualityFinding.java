package com.codeinsight.analyzer.domain;

import java.util.Objects;
import java.util.UUID;

public class QualityFinding {
    private final String id;
    private final String ruleId;
    private final String ruleName;
    private final Severity severity;
    private final FindingCategory category;
    private final String message;
    private final String description;
    private final String filePath;
    private final Integer startLine;
    private final Integer endLine;
    private final String elementName;
    private final String suggestion;

    public QualityFinding(String ruleId, String ruleName, Severity severity, FindingCategory category,
                          String message, String description, String filePath, Integer startLine,
                          Integer endLine, String elementName, String suggestion) {
        this.id = UUID.randomUUID().toString();
        this.ruleId = Objects.requireNonNull(ruleId);
        this.ruleName = Objects.requireNonNull(ruleName);
        this.severity = Objects.requireNonNull(severity);
        this.category = Objects.requireNonNull(category);
        this.message = Objects.requireNonNull(message);
        this.description = description == null ? "" : description;
        this.filePath = Objects.requireNonNull(filePath);
        this.startLine = startLine;
        this.endLine = endLine;
        this.elementName = elementName;
        this.suggestion = suggestion;
    }

    public String getId() { return id; }
    public String getRuleId() { return ruleId; }
    public String getRuleName() { return ruleName; }
    public Severity getSeverity() { return severity; }
    public FindingCategory getCategory() { return category; }
    public String getMessage() { return message; }
    public String getDescription() { return description; }
    public String getFilePath() { return filePath; }
    public Integer getStartLine() { return startLine; }
    public Integer getEndLine() { return endLine; }
    public String getElementName() { return elementName; }
    public String getSuggestion() { return suggestion; }
}
