package dev.gcinsight.core.model;

/**
 * 観測期間のサマリ統計。値が算出できない場合はnull。
 */
public final class GcStats {

    private Double durationMinutes;
    private Long ygcTotal;
    private Double ygcAvgIntervalSec;
    private Double ygcAvgPauseMs;
    private Long fgcTotal;
    private Double fgcAvgPauseMs;
    private Double gcOverheadPercent;
    private Double metaspaceUtilPercent;
    /** Old領域使用量の傾き(MB/h)。-gc入力のみ。 */
    private Double oldGenTrendMbPerHour;
    /** Old領域使用率の傾き(%/h)。-gcutil入力のみ。 */
    private Double oldGenTrendPctPerHour;

    public Double getDurationMinutes() { return durationMinutes; }
    public void setDurationMinutes(Double v) { this.durationMinutes = v; }
    public Long getYgcTotal() { return ygcTotal; }
    public void setYgcTotal(Long v) { this.ygcTotal = v; }
    public Double getYgcAvgIntervalSec() { return ygcAvgIntervalSec; }
    public void setYgcAvgIntervalSec(Double v) { this.ygcAvgIntervalSec = v; }
    public Double getYgcAvgPauseMs() { return ygcAvgPauseMs; }
    public void setYgcAvgPauseMs(Double v) { this.ygcAvgPauseMs = v; }
    public Long getFgcTotal() { return fgcTotal; }
    public void setFgcTotal(Long v) { this.fgcTotal = v; }
    public Double getFgcAvgPauseMs() { return fgcAvgPauseMs; }
    public void setFgcAvgPauseMs(Double v) { this.fgcAvgPauseMs = v; }
    public Double getGcOverheadPercent() { return gcOverheadPercent; }
    public void setGcOverheadPercent(Double v) { this.gcOverheadPercent = v; }
    public Double getMetaspaceUtilPercent() { return metaspaceUtilPercent; }
    public void setMetaspaceUtilPercent(Double v) { this.metaspaceUtilPercent = v; }
    public Double getOldGenTrendMbPerHour() { return oldGenTrendMbPerHour; }
    public void setOldGenTrendMbPerHour(Double v) { this.oldGenTrendMbPerHour = v; }
    public Double getOldGenTrendPctPerHour() { return oldGenTrendPctPerHour; }
    public void setOldGenTrendPctPerHour(Double v) { this.oldGenTrendPctPerHour = v; }
}
