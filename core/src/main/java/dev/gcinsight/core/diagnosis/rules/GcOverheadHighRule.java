package dev.gcinsight.core.diagnosis.rules;

import dev.gcinsight.core.diagnosis.Rule;
import dev.gcinsight.core.diagnosis.RuleConfig;
import dev.gcinsight.core.model.DiagnosisResult;
import dev.gcinsight.core.model.GcSample;
import dev.gcinsight.core.model.GcTimeSeries;
import dev.gcinsight.core.model.Severity;

import java.util.Locale;
import java.util.Optional;

/** GC時間が経過時間に占める割合（GCオーバーヘッド）が高い場合に発火する。 */
public final class GcOverheadHighRule implements Rule {

    public static final String CODE = "GC_OVERHEAD_HIGH";

    private final double warnPercent;
    private final double criticalPercent;

    public GcOverheadHighRule(RuleConfig config) {
        this.warnPercent = config.getDouble("gcOverhead.warnPercent", 5);
        this.criticalPercent = config.getDouble("gcOverhead.criticalPercent", 10);
    }

    @Override
    public Optional<DiagnosisResult> evaluate(GcTimeSeries ts) {
        double durationSec = ts.durationSeconds();
        Double gctDelta = ts.delta(GcSample::getGctSec);
        if (durationSec <= 0 || gctDelta == null) {
            return Optional.empty();
        }
        double overhead = gctDelta / durationSec * 100.0;
        if (overhead <= warnPercent) {
            return Optional.empty();
        }
        Severity severity = overhead > criticalPercent ? Severity.CRITICAL : Severity.WARN;
        String detail = String.format(Locale.ROOT,
                "観測期間%.0f分のうちGCに%.1f秒を消費しており、GCオーバーヘッドは%.1f%%です"
                        + "（閾値: WARN %.0f%% / CRITICAL %.0f%%）。アプリケーションのスループットが低下しています。",
                durationSec / 60.0, gctDelta, overhead, warnPercent, criticalPercent);
        return Optional.of(new DiagnosisResult(severity, CODE,
                "GCオーバーヘッドが高すぎます",
                detail,
                "ヒープサイズの拡大、GCアルゴリズムの見直し（G1/ZGC等）、"
                        + "またはオブジェクト割り当ての削減を検討してください。Full GCが頻発している場合はその原因除去が先決です。"));
    }
}
