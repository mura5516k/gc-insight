package dev.gcinsight.core.model;

import java.util.Objects;

/** 診断ルール1件の評価結果。 */
public final class DiagnosisResult {

    private final Severity severity;
    private final String code;
    private final String title;
    private final String detail;
    private final String recommendation;

    public DiagnosisResult(Severity severity, String code, String title,
                           String detail, String recommendation) {
        this.severity = Objects.requireNonNull(severity);
        this.code = Objects.requireNonNull(code);
        this.title = Objects.requireNonNull(title);
        this.detail = Objects.requireNonNull(detail);
        this.recommendation = recommendation;
    }

    public Severity getSeverity() { return severity; }
    public String getCode() { return code; }
    public String getTitle() { return title; }
    public String getDetail() { return detail; }
    public String getRecommendation() { return recommendation; }

    @Override
    public String toString() {
        return "[" + severity + "] " + code + ": " + title;
    }
}
