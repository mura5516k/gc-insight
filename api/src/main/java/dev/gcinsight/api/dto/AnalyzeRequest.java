package dev.gcinsight.api.dto;

/** /api/analyze のJSONリクエスト。 */
public class AnalyzeRequest {

    private String content;
    private Double intervalSeconds;
    /** ISO-8601（例: 2026-07-15T09:00:00）。任意。 */
    private String baseDateTime;

    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }
    public Double getIntervalSeconds() { return intervalSeconds; }
    public void setIntervalSeconds(Double intervalSeconds) { this.intervalSeconds = intervalSeconds; }
    public String getBaseDateTime() { return baseDateTime; }
    public void setBaseDateTime(String baseDateTime) { this.baseDateTime = baseDateTime; }
}
