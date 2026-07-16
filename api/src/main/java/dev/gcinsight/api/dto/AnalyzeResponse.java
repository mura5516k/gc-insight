package dev.gcinsight.api.dto;

import dev.gcinsight.core.model.DiagnosisResult;
import dev.gcinsight.core.model.GcStats;

import java.util.List;

/** /api/analyze のレスポンス。 */
public class AnalyzeResponse {

    private String format;
    private int sampleCount;
    private int skippedLines;
    /** 絶対時刻を復元できたか（falseなら相対時間表示）。 */
    private boolean absoluteTime;
    /** X軸ラベル（整形済み文字列）。 */
    private List<String> labels;
    private SeriesDto series;
    private GcStats stats;
    private List<DiagnosisResult> diagnoses;

    public String getFormat() { return format; }
    public void setFormat(String v) { this.format = v; }
    public int getSampleCount() { return sampleCount; }
    public void setSampleCount(int v) { this.sampleCount = v; }
    public int getSkippedLines() { return skippedLines; }
    public void setSkippedLines(int v) { this.skippedLines = v; }
    public boolean isAbsoluteTime() { return absoluteTime; }
    public void setAbsoluteTime(boolean v) { this.absoluteTime = v; }
    public List<String> getLabels() { return labels; }
    public void setLabels(List<String> v) { this.labels = v; }
    public SeriesDto getSeries() { return series; }
    public void setSeries(SeriesDto v) { this.series = v; }
    public GcStats getStats() { return stats; }
    public void setStats(GcStats v) { this.stats = v; }
    public List<DiagnosisResult> getDiagnoses() { return diagnoses; }
    public void setDiagnoses(List<DiagnosisResult> v) { this.diagnoses = v; }
}
