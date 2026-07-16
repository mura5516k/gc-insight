package dev.gcinsight.core.model;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;

/**
 * 時刻解決済みのjstat時系列データ。診断エンジンへの入力となる。
 */
public final class GcTimeSeries {

    private final InputFormat format;
    private final List<GcSample> samples;
    private final int skippedLines;
    /** 各サンプルの絶対時刻。復元できなかった場合はnull。 */
    private final List<LocalDateTime> times;
    /** 先頭サンプルからの相対経過秒。常に利用可能。 */
    private final double[] relativeSeconds;

    public GcTimeSeries(InputFormat format, List<GcSample> samples, int skippedLines,
                        List<LocalDateTime> times, double[] relativeSeconds) {
        this.format = Objects.requireNonNull(format);
        this.samples = List.copyOf(samples);
        this.skippedLines = skippedLines;
        this.times = times;
        this.relativeSeconds = relativeSeconds;
        if (relativeSeconds.length != this.samples.size()) {
            throw new IllegalArgumentException("relativeSeconds size mismatch");
        }
        if (times != null && times.size() != this.samples.size()) {
            throw new IllegalArgumentException("times size mismatch");
        }
    }

    public InputFormat getFormat() { return format; }
    public List<GcSample> getSamples() { return samples; }
    public int getSkippedLines() { return skippedLines; }
    public List<LocalDateTime> getTimes() { return times; }
    public double[] getRelativeSeconds() { return relativeSeconds; }

    public boolean isAbsoluteTime() { return times != null; }
    public int sampleCount() { return samples.size(); }
    public GcSample first() { return samples.get(0); }
    public GcSample last() { return samples.get(samples.size() - 1); }

    /** 観測期間（秒）。サンプル1件以下なら0。 */
    public double durationSeconds() {
        if (samples.size() < 2) return 0;
        return relativeSeconds[samples.size() - 1] - relativeSeconds[0];
    }

    /** getterで取得した値の、先頭側で最初にnullでない値。 */
    public Double firstValue(Function<GcSample, Double> getter) {
        for (GcSample s : samples) {
            Double v = getter.apply(s);
            if (v != null) return v;
        }
        return null;
    }

    /** getterで取得した値の、末尾側で最初にnullでない値。 */
    public Double lastValue(Function<GcSample, Double> getter) {
        for (int i = samples.size() - 1; i >= 0; i--) {
            Double v = getter.apply(samples.get(i));
            if (v != null) return v;
        }
        return null;
    }

    /** 観測期間中の増分（最終値 - 初期値）。どちらか欠損ならnull。 */
    public Double delta(Function<GcSample, Double> getter) {
        Double first = firstValue(getter);
        Double last = lastValue(getter);
        if (first == null || last == null) return null;
        return last - first;
    }
}
