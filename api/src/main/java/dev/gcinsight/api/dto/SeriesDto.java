package dev.gcinsight.api.dto;

import java.util.List;

/**
 * グラフ描画用の時系列配列。入力フォーマットにより存在しない系列はnull
 * （JSONではフィールドごと省略される）。
 */
public class SeriesDto {

    // ---- jstat -gc（絶対量, MB） ----
    private List<Double> edenUsedMb;
    private List<Double> edenCapacityMb;
    private List<Double> survivorUsedMb;
    private List<Double> oldUsedMb;
    private List<Double> oldCapacityMb;
    private List<Double> metaspaceUsedMb;
    private List<Double> metaspaceCapacityMb;

    // ---- jstat -gcutil（使用率, %） ----
    private List<Double> edenPct;
    private List<Double> survivorPct;
    private List<Double> oldPct;
    private List<Double> metaspacePct;

    // ---- 共通 ----
    private List<Double> ygcCount;
    private List<Double> ygcTimeSec;
    private List<Double> fgcCount;
    private List<Double> fgcTimeSec;
    private List<Double> gcTimeSec;

    public List<Double> getEdenUsedMb() { return edenUsedMb; }
    public void setEdenUsedMb(List<Double> v) { this.edenUsedMb = v; }
    public List<Double> getEdenCapacityMb() { return edenCapacityMb; }
    public void setEdenCapacityMb(List<Double> v) { this.edenCapacityMb = v; }
    public List<Double> getSurvivorUsedMb() { return survivorUsedMb; }
    public void setSurvivorUsedMb(List<Double> v) { this.survivorUsedMb = v; }
    public List<Double> getOldUsedMb() { return oldUsedMb; }
    public void setOldUsedMb(List<Double> v) { this.oldUsedMb = v; }
    public List<Double> getOldCapacityMb() { return oldCapacityMb; }
    public void setOldCapacityMb(List<Double> v) { this.oldCapacityMb = v; }
    public List<Double> getMetaspaceUsedMb() { return metaspaceUsedMb; }
    public void setMetaspaceUsedMb(List<Double> v) { this.metaspaceUsedMb = v; }
    public List<Double> getMetaspaceCapacityMb() { return metaspaceCapacityMb; }
    public void setMetaspaceCapacityMb(List<Double> v) { this.metaspaceCapacityMb = v; }

    public List<Double> getEdenPct() { return edenPct; }
    public void setEdenPct(List<Double> v) { this.edenPct = v; }
    public List<Double> getSurvivorPct() { return survivorPct; }
    public void setSurvivorPct(List<Double> v) { this.survivorPct = v; }
    public List<Double> getOldPct() { return oldPct; }
    public void setOldPct(List<Double> v) { this.oldPct = v; }
    public List<Double> getMetaspacePct() { return metaspacePct; }
    public void setMetaspacePct(List<Double> v) { this.metaspacePct = v; }

    public List<Double> getYgcCount() { return ygcCount; }
    public void setYgcCount(List<Double> v) { this.ygcCount = v; }
    public List<Double> getYgcTimeSec() { return ygcTimeSec; }
    public void setYgcTimeSec(List<Double> v) { this.ygcTimeSec = v; }
    public List<Double> getFgcCount() { return fgcCount; }
    public void setFgcCount(List<Double> v) { this.fgcCount = v; }
    public List<Double> getFgcTimeSec() { return fgcTimeSec; }
    public void setFgcTimeSec(List<Double> v) { this.fgcTimeSec = v; }
    public List<Double> getGcTimeSec() { return gcTimeSec; }
    public void setGcTimeSec(List<Double> v) { this.gcTimeSec = v; }
}
