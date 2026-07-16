package dev.gcinsight.core.diagnosis;

import dev.gcinsight.core.model.GcSample;
import dev.gcinsight.core.model.GcStats;
import dev.gcinsight.core.model.GcTimeSeries;
import dev.gcinsight.core.model.InputFormat;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/** 観測期間のサマリ統計を算出する。 */
public final class StatsCalculator {

    private StatsCalculator() {}

    public static GcStats calculate(GcTimeSeries ts) {
        GcStats stats = new GcStats();
        double durationSec = ts.durationSeconds();
        stats.setDurationMinutes(round1(durationSec / 60.0));

        Double ygcDelta = ts.delta(GcSample::getYgc);
        Double ygctDelta = ts.delta(GcSample::getYgctSec);
        if (ygcDelta != null) {
            stats.setYgcTotal(Math.round(ygcDelta));
            if (ygcDelta > 0) {
                if (durationSec > 0) {
                    stats.setYgcAvgIntervalSec(round1(durationSec / ygcDelta));
                }
                if (ygctDelta != null) {
                    stats.setYgcAvgPauseMs(round1(ygctDelta / ygcDelta * 1000));
                }
            }
        }

        Double fgcDelta = ts.delta(GcSample::getFgc);
        Double fgctDelta = ts.delta(GcSample::getFgctSec);
        if (fgcDelta != null) {
            stats.setFgcTotal(Math.round(fgcDelta));
            if (fgcDelta > 0 && fgctDelta != null) {
                stats.setFgcAvgPauseMs(round1(fgctDelta / fgcDelta * 1000));
            }
        }

        Double gctDelta = ts.delta(GcSample::getGctSec);
        if (gctDelta != null && durationSec > 0) {
            stats.setGcOverheadPercent(round2(gctDelta / durationSec * 100));
        }

        Double metaUtil = ts.lastValue(GcSample::metaspaceUtilPercent);
        if (metaUtil != null) {
            stats.setMetaspaceUtilPercent(round1(metaUtil));
        }

        if (ts.getFormat() == InputFormat.JSTAT_GC) {
            LinearRegression reg = regressionPerHour(ts, GcSample::getOuMb);
            if (reg != null) {
                stats.setOldGenTrendMbPerHour(round1(reg.slope()));
            }
        } else {
            LinearRegression reg = regressionPerHour(ts, GcSample::getOPct);
            if (reg != null) {
                stats.setOldGenTrendPctPerHour(round2(reg.slope()));
            }
        }
        return stats;
    }

    /** x=経過時間(h)、y=getter値 の回帰。null値は除外する。 */
    public static LinearRegression regressionPerHour(GcTimeSeries ts, Function<GcSample, Double> getter) {
        List<double[]> points = new ArrayList<>();
        double[] rel = ts.getRelativeSeconds();
        List<GcSample> samples = ts.getSamples();
        for (int i = 0; i < samples.size(); i++) {
            Double y = getter.apply(samples.get(i));
            if (y != null) {
                points.add(new double[]{rel[i] / 3600.0, y});
            }
        }
        double[] xs = new double[points.size()];
        double[] ys = new double[points.size()];
        for (int i = 0; i < points.size(); i++) {
            xs[i] = points.get(i)[0];
            ys[i] = points.get(i)[1];
        }
        return LinearRegression.fit(xs, ys);
    }

    public static Double round1(double v) {
        return Math.round(v * 10.0) / 10.0;
    }

    public static Double round2(double v) {
        return Math.round(v * 100.0) / 100.0;
    }
}
