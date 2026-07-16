package dev.gcinsight.core.diagnosis;

import dev.gcinsight.core.diagnosis.rules.FullGcOccurredRule;
import dev.gcinsight.core.diagnosis.rules.GcOverheadHighRule;
import dev.gcinsight.core.diagnosis.rules.LongYgcPauseRule;
import dev.gcinsight.core.diagnosis.rules.MetaspaceNearCapRule;
import dev.gcinsight.core.diagnosis.rules.OldGenLeakSuspectRule;
import dev.gcinsight.core.diagnosis.rules.SurvivorOverflowSuspectRule;
import dev.gcinsight.core.diagnosis.rules.YgcAcceleratingRule;
import dev.gcinsight.core.model.DiagnosisResult;
import dev.gcinsight.core.model.GcSample;
import dev.gcinsight.core.model.GcTimeSeries;
import dev.gcinsight.core.model.InputFormat;
import dev.gcinsight.core.model.Severity;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** 各診断ルールの発火/非発火の境界テスト。閾値はdiagnosis-rules.ymlのデフォルト値を前提とする。 */
class RuleTest {

    private final RuleConfig config = RuleConfig.loadDefault();

    /** 60分・61サンプル・健全ベースの-gc系列。 */
    private GcTimeSeries healthyGc() {
        return SeriesFixtures.build(InputFormat.JSTAT_GC, 61, 60.0, (i, s) -> {
            s.setMcMb(128.0);
            s.setMuMb(76.8);              // 60%
            s.setOcMb(1024.0);
            s.setOuMb(300.0 + (i % 3));   // ほぼ横ばい
            s.setS0cMb(32.0);
            s.setS1cMb(32.0);
            s.setS0uMb(i % 2 == 0 ? 10.0 : 0.0);
            s.setS1uMb(i % 2 == 0 ? 0.0 : 10.0);
            s.setYgc(100.0 + i / 3);      // 3分毎にYGC
            s.setYgctSec(1.0 + (i / 3) * 0.012);
            s.setFgc(2.0);                // 増分なし
            s.setFgctSec(0.5);
            s.setGctSec(1.5 + (i / 3) * 0.012);
        });
    }

    @Nested
    class Metaspace {
        @Test
        void 使用率91パーセントでWARN() {
            GcTimeSeries ts = SeriesFixtures.build(InputFormat.JSTAT_GC, 3, 60, (i, s) -> {
                s.setMcMb(100.0);
                s.setMuMb(91.0);
            });
            DiagnosisResult r = new MetaspaceNearCapRule(config).evaluate(ts).orElseThrow();
            assertEquals(Severity.WARN, r.getSeverity());
            assertEquals(MetaspaceNearCapRule.CODE, r.getCode());
            assertTrue(r.getDetail().contains("91.0%"));
        }

        @Test
        void 使用率96パーセントでCRITICAL() {
            GcTimeSeries ts = SeriesFixtures.build(InputFormat.JSTAT_GC, 3, 60, (i, s) -> {
                s.setMcMb(100.0);
                s.setMuMb(96.0);
            });
            assertEquals(Severity.CRITICAL,
                    new MetaspaceNearCapRule(config).evaluate(ts).orElseThrow().getSeverity());
        }

        @Test
        void 使用率90パーセント以下では発火しない() {
            GcTimeSeries ts = SeriesFixtures.build(InputFormat.JSTAT_GC, 3, 60, (i, s) -> {
                s.setMcMb(100.0);
                s.setMuMb(90.0);
            });
            assertTrue(new MetaspaceNearCapRule(config).evaluate(ts).isEmpty());
        }

        @Test
        void gcutil入力ではM列の値で判定する() {
            GcTimeSeries ts = SeriesFixtures.build(InputFormat.JSTAT_GCUTIL, 3, 60,
                    (i, s) -> s.setMPct(97.2));
            assertEquals(Severity.CRITICAL,
                    new MetaspaceNearCapRule(config).evaluate(ts).orElseThrow().getSeverity());
        }
    }

    @Nested
    class FullGc {
        @Test
        void 増分ありでWARN() {
            // 2時間で2回 → 1回/時 < 3 → WARN
            GcTimeSeries ts = SeriesFixtures.build(InputFormat.JSTAT_GC, 121, 60, (i, s) -> {
                s.setFgc(i < 60 ? 0.0 : (i < 100 ? 1.0 : 2.0));
                s.setFgctSec(s.getFgc() * 0.3);
            });
            DiagnosisResult r = new FullGcOccurredRule(config).evaluate(ts).orElseThrow();
            assertEquals(Severity.WARN, r.getSeverity());
        }

        @Test
        void 一時間あたり3回以上でCRITICAL() {
            GcTimeSeries ts = SeriesFixtures.build(InputFormat.JSTAT_GC, 61, 60, (i, s) -> {
                s.setFgc((double) (i / 10));   // 1時間で6回
                s.setFgctSec(s.getFgc() * 0.3);
            });
            assertEquals(Severity.CRITICAL,
                    new FullGcOccurredRule(config).evaluate(ts).orElseThrow().getSeverity());
        }

        @Test
        void 増分ゼロでは発火しない() {
            GcTimeSeries ts = SeriesFixtures.build(InputFormat.JSTAT_GC, 61, 60, (i, s) -> s.setFgc(5.0));
            assertTrue(new FullGcOccurredRule(config).evaluate(ts).isEmpty());
        }
    }

    @Nested
    class OldGenLeak {
        @Test
        void 単調増加傾向でWARN_MB毎時を含む() {
            // 1時間で12MB増（0.2MB/サンプル）→ 閾値5MB/hを超える
            GcTimeSeries ts = SeriesFixtures.build(InputFormat.JSTAT_GC, 61, 60,
                    (i, s) -> s.setOuMb(100.0 + i * 0.2));
            DiagnosisResult r = new OldGenLeakSuspectRule(config).evaluate(ts).orElseThrow();
            assertEquals(Severity.WARN, r.getSeverity());
            assertTrue(r.getDetail().contains("MB/時"));
        }

        @Test
        void 横ばいでは発火しない() {
            GcTimeSeries ts = SeriesFixtures.build(InputFormat.JSTAT_GC, 61, 60,
                    (i, s) -> s.setOuMb(300.0 + (i % 5)));
            assertTrue(new OldGenLeakSuspectRule(config).evaluate(ts).isEmpty());
        }

        @Test
        void gcutil入力では使用率の傾きで判定する() {
            // 1時間で+6% → 閾値1%/hを超える
            GcTimeSeries ts = SeriesFixtures.build(InputFormat.JSTAT_GCUTIL, 61, 60,
                    (i, s) -> s.setOPct(30.0 + i * 0.1));
            DiagnosisResult r = new OldGenLeakSuspectRule(config).evaluate(ts).orElseThrow();
            assertTrue(r.getDetail().contains("%/時"));
        }
    }

    @Nested
    class YgcAccelerating {
        @Test
        void 後半で間隔が30パーセント以上短縮したら発火() {
            // 前半: 4分毎、後半: 2分毎（50%短縮）
            GcTimeSeries ts = SeriesFixtures.build(InputFormat.JSTAT_GC, 81, 60, (i, s) -> {
                double ygc = i <= 40 ? i / 4 : 10 + (i - 40) / 2.0;
                s.setYgc(Math.floor(ygc));
            });
            assertTrue(new YgcAcceleratingRule(config).evaluate(ts).isPresent());
        }

        @Test
        void 間隔一定なら発火しない() {
            GcTimeSeries ts = SeriesFixtures.build(InputFormat.JSTAT_GC, 81, 60,
                    (i, s) -> s.setYgc((double) (i / 3)));
            assertTrue(new YgcAcceleratingRule(config).evaluate(ts).isEmpty());
        }
    }

    @Nested
    class GcOverhead {
        private GcTimeSeries withOverhead(double percent) {
            // 60分観測、GCT増分 = 3600 * percent / 100
            return SeriesFixtures.build(InputFormat.JSTAT_GC, 61, 60,
                    (i, s) -> s.setGctSec(10.0 + i * 60 * percent / 100.0));
        }

        @Test
        void オーバーヘッド6パーセントでWARN() {
            assertEquals(Severity.WARN,
                    new GcOverheadHighRule(config).evaluate(withOverhead(6)).orElseThrow().getSeverity());
        }

        @Test
        void オーバーヘッド12パーセントでCRITICAL() {
            assertEquals(Severity.CRITICAL,
                    new GcOverheadHighRule(config).evaluate(withOverhead(12)).orElseThrow().getSeverity());
        }

        @Test
        void オーバーヘッド1パーセントでは発火しない() {
            assertTrue(new GcOverheadHighRule(config).evaluate(withOverhead(1)).isEmpty());
        }
    }

    @Nested
    class LongYgcPause {
        @Test
        void 平均ポーズ150msでINFO() {
            GcTimeSeries ts = SeriesFixtures.build(InputFormat.JSTAT_GC, 61, 60, (i, s) -> {
                s.setYgc((double) i);
                s.setYgctSec(i * 0.150);
            });
            DiagnosisResult r = new LongYgcPauseRule(config).evaluate(ts).orElseThrow();
            assertEquals(Severity.INFO, r.getSeverity());
        }

        @Test
        void 平均ポーズ20msでは発火しない() {
            GcTimeSeries ts = SeriesFixtures.build(InputFormat.JSTAT_GC, 61, 60, (i, s) -> {
                s.setYgc((double) i);
                s.setYgctSec(i * 0.020);
            });
            assertTrue(new LongYgcPauseRule(config).evaluate(ts).isEmpty());
        }
    }

    @Nested
    class SurvivorOverflow {
        @Test
        void 大半のサンプルでほぼ満杯ならINFO() {
            GcTimeSeries ts = SeriesFixtures.build(InputFormat.JSTAT_GC, 10, 60, (i, s) -> {
                s.setS0cMb(32.0);
                s.setS1cMb(32.0);
                s.setS0uMb(i < 8 ? 31.0 : 5.0);   // 80%のサンプルで97%使用
                s.setS1uMb(0.0);
            });
            assertTrue(new SurvivorOverflowSuspectRule(config).evaluate(ts).isPresent());
        }

        @Test
        void 使用率が低ければ発火しない() {
            GcTimeSeries ts = SeriesFixtures.build(InputFormat.JSTAT_GC, 10, 60, (i, s) -> {
                s.setS0cMb(32.0);
                s.setS1cMb(32.0);
                s.setS0uMb(10.0);
                s.setS1uMb(0.0);
            });
            assertTrue(new SurvivorOverflowSuspectRule(config).evaluate(ts).isEmpty());
        }
    }

    @Nested
    class Engine {
        @Test
        void 健全な系列ではHEALTHYのみ() {
            var results = new DiagnosisEngine(config).diagnose(healthyGc());
            assertEquals(1, results.size());
            assertEquals(DiagnosisEngine.HEALTHY_CODE, results.get(0).getCode());
            assertEquals(Severity.INFO, results.get(0).getSeverity());
        }

        @Test
        void 重大度の高い順にソートされる() {
            // Metaspace CRITICAL + LongYgcPause INFO を同時に発火させる
            GcTimeSeries ts = SeriesFixtures.build(InputFormat.JSTAT_GC, 61, 60, (i, s) -> {
                s.setMcMb(100.0);
                s.setMuMb(97.0);
                s.setYgc((double) i);
                s.setYgctSec(i * 0.150);
            });
            var results = new DiagnosisEngine(config).diagnose(ts);
            assertTrue(results.size() >= 2);
            assertEquals(Severity.CRITICAL, results.get(0).getSeverity());
            for (int i = 1; i < results.size(); i++) {
                assertTrue(results.get(i - 1).getSeverity().ordinal()
                        >= results.get(i).getSeverity().ordinal());
            }
        }
    }

    @Test
    void 統計計算_基本値() {
        var stats = StatsCalculator.calculate(healthyGc());
        assertEquals(60.0, stats.getDurationMinutes());
        assertEquals(20L, stats.getYgcTotal());       // 100 → 120
        assertEquals(180.0, stats.getYgcAvgIntervalSec());
        assertEquals(12.0, stats.getYgcAvgPauseMs());
        assertEquals(0L, stats.getFgcTotal());
        assertEquals(60.0, stats.getMetaspaceUtilPercent());
        Optional.ofNullable(stats.getGcOverheadPercent())
                .ifPresent(v -> assertTrue(v < 1.0));
    }
}
