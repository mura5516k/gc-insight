package dev.gcinsight.core.diagnosis;

import dev.gcinsight.core.diagnosis.rules.FullGcOccurredRule;
import dev.gcinsight.core.diagnosis.rules.GcOverheadHighRule;
import dev.gcinsight.core.diagnosis.rules.LongYgcPauseRule;
import dev.gcinsight.core.diagnosis.rules.MetaspaceNearCapRule;
import dev.gcinsight.core.diagnosis.rules.OldGenLeakSuspectRule;
import dev.gcinsight.core.diagnosis.rules.SurvivorOverflowSuspectRule;
import dev.gcinsight.core.diagnosis.rules.YgcAcceleratingRule;
import dev.gcinsight.core.model.DiagnosisResult;
import dev.gcinsight.core.model.GcTimeSeries;
import dev.gcinsight.core.model.Severity;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * 全ルールを評価し、重大度の高い順に診断結果を返す。
 * どのルールにも該当しない場合はHEALTHYを返す。
 */
public final class DiagnosisEngine {

    public static final String HEALTHY_CODE = "HEALTHY";

    private final List<Rule> rules;

    public DiagnosisEngine() {
        this(RuleConfig.loadDefault());
    }

    public DiagnosisEngine(RuleConfig config) {
        this.rules = List.of(
                new MetaspaceNearCapRule(config),
                new FullGcOccurredRule(config),
                new OldGenLeakSuspectRule(config),
                new YgcAcceleratingRule(config),
                new GcOverheadHighRule(config),
                new LongYgcPauseRule(config),
                new SurvivorOverflowSuspectRule(config));
    }

    public List<DiagnosisResult> diagnose(GcTimeSeries ts) {
        List<DiagnosisResult> results = new ArrayList<>();
        for (Rule rule : rules) {
            rule.evaluate(ts).ifPresent(results::add);
        }
        if (results.isEmpty()) {
            results.add(new DiagnosisResult(Severity.INFO, HEALTHY_CODE,
                    "健全なGC挙動です",
                    "Metaspace逼迫・Full GC・リーク傾向・GCオーバーヘッド超過など、"
                            + "警告に該当する兆候は検出されませんでした。",
                    "現状のGC設定を維持して問題ありません。定期的な観測の継続を推奨します。"));
        }
        results.sort(Comparator.comparing((DiagnosisResult r) -> r.getSeverity() == null
                ? -1 : r.getSeverity().ordinal(), Comparator.reverseOrder()));
        return results;
    }
}
