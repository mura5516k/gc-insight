package dev.gcinsight.core.model;

import java.time.LocalDateTime;

/**
 * jstat出力の1行分のサンプル。
 * <p>
 * -gc 由来の容量/使用量はMBに正規化して保持する。-gcutil 由来の値は%として保持する。
 * 該当列が入力に存在しない場合はnull。
 */
public final class GcSample {

    /** -t オプションのTimestamp列（JVM起動からの経過秒）。列が無ければnull。 */
    private Double timestampSec;
    /** 直前の日付行から復元した絶対時刻アンカー。無ければnull。 */
    private LocalDateTime dateAnchor;

    // ---- jstat -gc（MB正規化） ----
    private Double s0cMb, s1cMb, s0uMb, s1uMb;
    private Double ecMb, euMb, ocMb, ouMb;
    private Double mcMb, muMb, ccscMb, ccsuMb;

    // ---- jstat -gcutil（%） ----
    private Double s0Pct, s1Pct, ePct, oPct, mPct, ccsPct;

    // ---- 共通カウンタ ----
    private Double ygc, ygctSec, fgc, fgctSec, cgc, cgctSec, gctSec;

    public Double getTimestampSec() { return timestampSec; }
    public void setTimestampSec(Double v) { this.timestampSec = v; }
    public LocalDateTime getDateAnchor() { return dateAnchor; }
    public void setDateAnchor(LocalDateTime v) { this.dateAnchor = v; }

    public Double getS0cMb() { return s0cMb; }
    public void setS0cMb(Double v) { this.s0cMb = v; }
    public Double getS1cMb() { return s1cMb; }
    public void setS1cMb(Double v) { this.s1cMb = v; }
    public Double getS0uMb() { return s0uMb; }
    public void setS0uMb(Double v) { this.s0uMb = v; }
    public Double getS1uMb() { return s1uMb; }
    public void setS1uMb(Double v) { this.s1uMb = v; }
    public Double getEcMb() { return ecMb; }
    public void setEcMb(Double v) { this.ecMb = v; }
    public Double getEuMb() { return euMb; }
    public void setEuMb(Double v) { this.euMb = v; }
    public Double getOcMb() { return ocMb; }
    public void setOcMb(Double v) { this.ocMb = v; }
    public Double getOuMb() { return ouMb; }
    public void setOuMb(Double v) { this.ouMb = v; }
    public Double getMcMb() { return mcMb; }
    public void setMcMb(Double v) { this.mcMb = v; }
    public Double getMuMb() { return muMb; }
    public void setMuMb(Double v) { this.muMb = v; }
    public Double getCcscMb() { return ccscMb; }
    public void setCcscMb(Double v) { this.ccscMb = v; }
    public Double getCcsuMb() { return ccsuMb; }
    public void setCcsuMb(Double v) { this.ccsuMb = v; }

    public Double getS0Pct() { return s0Pct; }
    public void setS0Pct(Double v) { this.s0Pct = v; }
    public Double getS1Pct() { return s1Pct; }
    public void setS1Pct(Double v) { this.s1Pct = v; }
    public Double getEPct() { return ePct; }
    public void setEPct(Double v) { this.ePct = v; }
    public Double getOPct() { return oPct; }
    public void setOPct(Double v) { this.oPct = v; }
    public Double getMPct() { return mPct; }
    public void setMPct(Double v) { this.mPct = v; }
    public Double getCcsPct() { return ccsPct; }
    public void setCcsPct(Double v) { this.ccsPct = v; }

    public Double getYgc() { return ygc; }
    public void setYgc(Double v) { this.ygc = v; }
    public Double getYgctSec() { return ygctSec; }
    public void setYgctSec(Double v) { this.ygctSec = v; }
    public Double getFgc() { return fgc; }
    public void setFgc(Double v) { this.fgc = v; }
    public Double getFgctSec() { return fgctSec; }
    public void setFgctSec(Double v) { this.fgctSec = v; }
    public Double getCgc() { return cgc; }
    public void setCgc(Double v) { this.cgc = v; }
    public Double getCgctSec() { return cgctSec; }
    public void setCgctSec(Double v) { this.cgctSec = v; }
    public Double getGctSec() { return gctSec; }
    public void setGctSec(Double v) { this.gctSec = v; }

    /** Survivor使用量合計(MB)。-gc入力のみ。 */
    public Double survivorUsedMb() {
        if (s0uMb == null || s1uMb == null) return null;
        return s0uMb + s1uMb;
    }

    /** Metaspace使用率(%)。-gcはMU/MC、-gcutilはM列。 */
    public Double metaspaceUtilPercent() {
        if (mPct != null) return mPct;
        if (muMb != null && mcMb != null && mcMb > 0) return muMb / mcMb * 100.0;
        return null;
    }
}
