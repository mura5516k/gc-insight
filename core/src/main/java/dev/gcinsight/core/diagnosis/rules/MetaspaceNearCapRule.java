package dev.gcinsight.core.diagnosis.rules;

import dev.gcinsight.core.diagnosis.Rule;
import dev.gcinsight.core.diagnosis.RuleConfig;
import dev.gcinsight.core.model.DiagnosisResult;
import dev.gcinsight.core.model.GcSample;
import dev.gcinsight.core.model.GcTimeSeries;
import dev.gcinsight.core.model.Severity;

import java.util.Locale;
import java.util.Optional;

/** Metaspace使用率が上限に接近している場合に発火する。 */
public final class MetaspaceNearCapRule implements Rule {

    public static final String CODE = "METASPACE_NEAR_CAP";

    private final double warnPercent;
    private final double criticalPercent;

    public MetaspaceNearCapRule(RuleConfig config) {
        this.warnPercent = config.getDouble("metaspaceNearCap.warnPercent", 90);
        this.criticalPercent = config.getDouble("metaspaceNearCap.criticalPercent", 95);
    }

    @Override
    public Optional<DiagnosisResult> evaluate(GcTimeSeries ts) {
        Double util = ts.lastValue(GcSample::metaspaceUtilPercent);
        if (util == null || util <= warnPercent) {
            return Optional.empty();
        }
        Severity severity = util > criticalPercent ? Severity.CRITICAL : Severity.WARN;
        StringBuilder detail = new StringBuilder(
                String.format(Locale.ROOT, "Metaspace使用率が%.1f%%に達しています（閾値: WARN %.0f%% / CRITICAL %.0f%%）。",
                        util, warnPercent, criticalPercent));
        Double mu = ts.lastValue(GcSample::getMuMb);
        Double mc = ts.lastValue(GcSample::getMcMb);
        if (mu != null && mc != null) {
            detail.append(String.format(Locale.ROOT, "使用量%.1f MB / 容量%.1f MB。", mu, mc));
        }
        detail.append("クラスロードが継続するとFull GCやOutOfMemoryError（Metaspace）の原因になります。");
        return Optional.of(new DiagnosisResult(severity, CODE,
                "Metaspaceが上限に接近しています",
                detail.toString(),
                "-XX:MaxMetaspaceSize の引き上げ（現状値の1.5〜2倍を目安）を検討してください。"
                        + "動的クラス生成やクラスローダリークが原因の場合もあるため、増加が止まらない場合はヒープダンプで確認してください。"));
    }
}
