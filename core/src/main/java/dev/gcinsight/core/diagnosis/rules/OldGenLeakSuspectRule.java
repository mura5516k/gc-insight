package dev.gcinsight.core.diagnosis.rules;

import dev.gcinsight.core.diagnosis.LinearRegression;
import dev.gcinsight.core.diagnosis.Rule;
import dev.gcinsight.core.diagnosis.RuleConfig;
import dev.gcinsight.core.diagnosis.StatsCalculator;
import dev.gcinsight.core.model.DiagnosisResult;
import dev.gcinsight.core.model.GcSample;
import dev.gcinsight.core.model.GcTimeSeries;
import dev.gcinsight.core.model.InputFormat;
import dev.gcinsight.core.model.Severity;

import java.util.Locale;
import java.util.Optional;

/**
 * Old領域使用量の線形回帰で単調増加トレンドを検出し、メモリリークの疑いを報告する。
 * -gc入力ではMB/h、-gcutil入力では%/hベースで評価する。
 */
public final class OldGenLeakSuspectRule implements Rule {

    public static final String CODE = "OLD_GEN_LEAK_SUSPECT";

    private final double minSlopeMbPerHour;
    private final double minSlopePctPerHour;
    private final double minCorrelation;

    public OldGenLeakSuspectRule(RuleConfig config) {
        this.minSlopeMbPerHour = config.getDouble("oldGenLeak.minSlopeMbPerHour", 5);
        this.minSlopePctPerHour = config.getDouble("oldGenLeak.minSlopePctPerHour", 1);
        this.minCorrelation = config.getDouble("oldGenLeak.minCorrelation", 0.7);
    }

    @Override
    public Optional<DiagnosisResult> evaluate(GcTimeSeries ts) {
        if (ts.sampleCount() < 5) {
            return Optional.empty();
        }
        boolean absolute = ts.getFormat() == InputFormat.JSTAT_GC;
        LinearRegression reg = StatsCalculator.regressionPerHour(
                ts, absolute ? GcSample::getOuMb : GcSample::getOPct);
        if (reg == null) {
            return Optional.empty();
        }
        double minSlope = absolute ? minSlopeMbPerHour : minSlopePctPerHour;
        if (reg.slope() < minSlope || reg.correlation() < minCorrelation) {
            return Optional.empty();
        }
        String unit = absolute ? "MB/時" : "%/時";
        String detail = String.format(Locale.ROOT,
                "Old領域の使用%sが約%.1f %sのペースで単調増加しています（線形回帰の相関係数%.2f）。"
                        + "Young GC後もベースラインが下がらない場合、オブジェクトがOld領域に蓄積し続けている可能性があります。",
                absolute ? "量" : "率", reg.slope(), unit, reg.correlation());
        return Optional.of(new DiagnosisResult(Severity.WARN, CODE,
                "Old領域の単調増加（メモリリークの疑い）",
                detail,
                "jmap -dump または -XX:+HeapDumpOnOutOfMemoryError でヒープダンプを取得し、"
                        + "Eclipse MAT等で増加しているオブジェクトの参照経路を調査してください。"
                        + "キャッシュの無制限成長やコレクションへの追加放置が典型例です。"));
    }
}
