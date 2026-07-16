package dev.gcinsight.core.diagnosis.rules;

import dev.gcinsight.core.diagnosis.Rule;
import dev.gcinsight.core.diagnosis.RuleConfig;
import dev.gcinsight.core.model.DiagnosisResult;
import dev.gcinsight.core.model.GcSample;
import dev.gcinsight.core.model.GcTimeSeries;
import dev.gcinsight.core.model.Severity;

import java.util.Locale;
import java.util.Optional;

/** 観測期間中にFull GCが発生した場合に発火する。 */
public final class FullGcOccurredRule implements Rule {

    public static final String CODE = "FULL_GC_OCCURRED";

    private final double criticalPerHour;

    public FullGcOccurredRule(RuleConfig config) {
        this.criticalPerHour = config.getDouble("fullGc.criticalPerHour", 3);
    }

    @Override
    public Optional<DiagnosisResult> evaluate(GcTimeSeries ts) {
        Double fgcDelta = ts.delta(GcSample::getFgc);
        if (fgcDelta == null || fgcDelta <= 0) {
            return Optional.empty();
        }
        long count = Math.round(fgcDelta);
        double durationSec = ts.durationSeconds();
        Double perHour = durationSec > 0 ? fgcDelta / (durationSec / 3600.0) : null;
        Severity severity = (perHour != null && perHour >= criticalPerHour)
                ? Severity.CRITICAL : Severity.WARN;

        StringBuilder detail = new StringBuilder(String.format(Locale.ROOT,
                "観測期間%.0f分の間にFull GCが%d回発生しました", durationSec / 60.0, count));
        if (perHour != null) {
            detail.append(String.format(Locale.ROOT, "（約%.1f回/時、CRITICAL閾値: %.0f回/時）", perHour, criticalPerHour));
        }
        detail.append("。");
        Double fgctDelta = ts.delta(GcSample::getFgctSec);
        if (fgctDelta != null && count > 0) {
            detail.append(String.format(Locale.ROOT, "Full GC合計停止時間は%.2f秒（平均%.0fms/回）です。",
                    fgctDelta, fgctDelta / count * 1000));
        }
        return Optional.of(new DiagnosisResult(severity, CODE,
                "Full GCが発生しています",
                detail.toString(),
                "Old領域の逼迫・Metaspace逼迫・System.gc()呼び出しなどの原因を特定してください。"
                        + "頻発している場合はヒープサイズ(-Xmx)や世代サイズの見直し、リーク調査を推奨します。"));
    }
}
