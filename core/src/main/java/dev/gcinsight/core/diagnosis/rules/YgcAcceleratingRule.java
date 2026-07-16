package dev.gcinsight.core.diagnosis.rules;

import dev.gcinsight.core.diagnosis.Rule;
import dev.gcinsight.core.diagnosis.RuleConfig;
import dev.gcinsight.core.model.DiagnosisResult;
import dev.gcinsight.core.model.GcSample;
import dev.gcinsight.core.model.GcTimeSeries;
import dev.gcinsight.core.model.Severity;

import java.util.List;
import java.util.Locale;
import java.util.Optional;

/** 観測前半と後半でYGC平均間隔が大きく短縮している場合に発火する。 */
public final class YgcAcceleratingRule implements Rule {

    public static final String CODE = "YGC_ACCELERATING";

    private final double shorteningRatio;

    public YgcAcceleratingRule(RuleConfig config) {
        this.shorteningRatio = config.getDouble("ygcAccelerating.shorteningRatio", 0.3);
    }

    @Override
    public Optional<DiagnosisResult> evaluate(GcTimeSeries ts) {
        if (ts.sampleCount() < 4 || ts.durationSeconds() <= 0) {
            return Optional.empty();
        }
        double[] rel = ts.getRelativeSeconds();
        List<GcSample> samples = ts.getSamples();
        double half = rel[0] + ts.durationSeconds() / 2.0;
        int mid = samples.size() - 1;
        for (int i = 0; i < samples.size(); i++) {
            if (rel[i] >= half) {
                mid = i;
                break;
            }
        }
        if (mid <= 0 || mid >= samples.size() - 1) {
            return Optional.empty();
        }
        Double firstInterval = avgYgcIntervalSec(samples, rel, 0, mid);
        Double secondInterval = avgYgcIntervalSec(samples, rel, mid, samples.size() - 1);
        if (firstInterval == null || secondInterval == null) {
            return Optional.empty();
        }
        double shortened = 1.0 - secondInterval / firstInterval;
        if (shortened < shorteningRatio) {
            return Optional.empty();
        }
        String detail = String.format(Locale.ROOT,
                "Young GCの平均間隔が観測前半の%.0f秒から後半は%.0f秒へ短縮しています（%.0f%%短縮、閾値%.0f%%）。"
                        + "オブジェクト割り当てレートの増加、またはEden領域の相対的な不足を示唆します。",
                firstInterval, secondInterval, shortened * 100, shorteningRatio * 100);
        return Optional.of(new DiagnosisResult(Severity.WARN, CODE,
                "Young GCの頻度が上昇しています",
                detail,
                "負荷増加に伴う正常な変化かを確認のうえ、継続的な短縮であれば"
                        + "Young領域サイズ（-Xmn, -XX:NewRatio）の拡大や割り当てホットスポットの調査を検討してください。"));
    }

    /** 区間[from, to]のYGC平均間隔（秒）。YGC増分が0なら null。 */
    private static Double avgYgcIntervalSec(List<GcSample> samples, double[] rel, int from, int to) {
        Double ygcFrom = samples.get(from).getYgc();
        Double ygcTo = samples.get(to).getYgc();
        if (ygcFrom == null || ygcTo == null) return null;
        double delta = ygcTo - ygcFrom;
        double duration = rel[to] - rel[from];
        if (delta <= 0 || duration <= 0) return null;
        return duration / delta;
    }
}
