package dev.gcinsight.core.diagnosis.rules;

import dev.gcinsight.core.diagnosis.Rule;
import dev.gcinsight.core.diagnosis.RuleConfig;
import dev.gcinsight.core.model.DiagnosisResult;
import dev.gcinsight.core.model.GcSample;
import dev.gcinsight.core.model.GcTimeSeries;
import dev.gcinsight.core.model.Severity;

import java.util.Locale;
import java.util.Optional;

/** Young GCの平均ポーズ時間が長い場合に発火する。 */
public final class LongYgcPauseRule implements Rule {

    public static final String CODE = "LONG_YGC_PAUSE";

    private final double infoMs;

    public LongYgcPauseRule(RuleConfig config) {
        this.infoMs = config.getDouble("longYgcPause.infoMs", 100);
    }

    @Override
    public Optional<DiagnosisResult> evaluate(GcTimeSeries ts) {
        Double ygcDelta = ts.delta(GcSample::getYgc);
        Double ygctDelta = ts.delta(GcSample::getYgctSec);
        if (ygcDelta == null || ygctDelta == null || ygcDelta <= 0) {
            return Optional.empty();
        }
        double avgPauseMs = ygctDelta / ygcDelta * 1000.0;
        if (avgPauseMs <= infoMs) {
            return Optional.empty();
        }
        String detail = String.format(Locale.ROOT,
                "Young GCの平均ポーズが%.0fms（閾値%.0fms）です。観測期間中のYGC %d回で合計%.2f秒停止しています。"
                        + "レイテンシ要件のあるアプリケーションでは応答遅延の原因になり得ます。",
                avgPauseMs, infoMs, Math.round(ygcDelta), ygctDelta);
        return Optional.of(new DiagnosisResult(Severity.INFO, CODE,
                "Young GCのポーズ時間が長めです",
                detail,
                "Young領域が大きすぎる場合はコピー量が増えます。Survivor設定やGCスレッド数(-XX:ParallelGCThreads)、"
                        + "低レイテンシGC（G1/ZGC）への切り替えを検討してください。"));
    }
}
