package dev.gcinsight.core.diagnosis.rules;

import dev.gcinsight.core.diagnosis.Rule;
import dev.gcinsight.core.diagnosis.RuleConfig;
import dev.gcinsight.core.model.DiagnosisResult;
import dev.gcinsight.core.model.GcSample;
import dev.gcinsight.core.model.GcTimeSeries;
import dev.gcinsight.core.model.Severity;

import java.util.Locale;
import java.util.Optional;

/** Survivor領域がYGC後もほぼ満杯を維持している場合に発火する。 */
public final class SurvivorOverflowSuspectRule implements Rule {

    public static final String CODE = "SURVIVOR_OVERFLOW_SUSPECT";

    private final double utilizationPercent;
    private final double sampleRatio;

    public SurvivorOverflowSuspectRule(RuleConfig config) {
        this.utilizationPercent = config.getDouble("survivorOverflow.utilizationPercent", 90);
        this.sampleRatio = config.getDouble("survivorOverflow.sampleRatio", 0.6);
    }

    @Override
    public Optional<DiagnosisResult> evaluate(GcTimeSeries ts) {
        int evaluated = 0;
        int nearFull = 0;
        for (GcSample s : ts.getSamples()) {
            Double util = survivorUtilPercent(s);
            if (util == null) continue;
            evaluated++;
            if (util > utilizationPercent) nearFull++;
        }
        if (evaluated == 0) {
            return Optional.empty();
        }
        double ratio = (double) nearFull / evaluated;
        if (ratio < sampleRatio) {
            return Optional.empty();
        }
        String detail = String.format(Locale.ROOT,
                "評価対象%dサンプル中%d件（%.0f%%）でSurvivor領域の使用率が%.0f%%を超えています。"
                        + "Survivorに収まらないオブジェクトはYGC時にOld領域へ直接昇格（あふれ昇格）するため、"
                        + "Old領域の増加やFull GCの誘因になります。",
                evaluated, nearFull, ratio * 100, utilizationPercent);
        return Optional.of(new DiagnosisResult(Severity.INFO, CODE,
                "Survivor領域のあふれの疑い",
                detail,
                "-XX:SurvivorRatio の見直し（Survivor拡大）や -XX:MaxTenuringThreshold、"
                        + "-XX:+PrintTenuringDistribution（JDK8）/ -Xlog:gc+age（JDK9+）による昇格状況の確認を検討してください。"));
    }

    /** そのサンプルでのSurvivor使用率(%)。S0/S1のうち大きい方。算出不能ならnull。 */
    private static Double survivorUtilPercent(GcSample s) {
        if (s.getS0Pct() != null || s.getS1Pct() != null) {
            double s0 = s.getS0Pct() == null ? 0 : s.getS0Pct();
            double s1 = s.getS1Pct() == null ? 0 : s.getS1Pct();
            return Math.max(s0, s1);
        }
        Double u0 = ratio(s.getS0uMb(), s.getS0cMb());
        Double u1 = ratio(s.getS1uMb(), s.getS1cMb());
        if (u0 == null && u1 == null) return null;
        return Math.max(u0 == null ? 0 : u0, u1 == null ? 0 : u1);
    }

    private static Double ratio(Double used, Double capacity) {
        if (used == null || capacity == null || capacity <= 0) return null;
        return used / capacity * 100.0;
    }
}
