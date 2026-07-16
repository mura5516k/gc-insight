package dev.gcinsight.core.parser;

import dev.gcinsight.core.model.GcTimeSeries;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** 時刻決定の優先順位（日付行 > Timestamp列+基準日時 > 取得間隔）のテスト。 */
class TimeResolverTest {

    private static final String HEADER_T =
            "Timestamp S0 S1 E O M CCS YGC YGCT FGC FGCT CGC CGCT GCT";
    private static final String HEADER =
            "S0 S1 E O M CCS YGC YGCT FGC FGCT CGC CGCT GCT";

    private static String gcutilLine(Double ts) {
        String body = "0.00 45.50 60.25 30.10 80.00 70.00 10 0.100 0 0.000 2 0.010 0.110";
        return ts == null ? body : ts + " " + body;
    }

    @Test
    void 優先度1_日付行があれば基準日時より優先される() {
        String content = "2026-07-15 09:00:00\n" + HEADER_T + "\n"
                + gcutilLine(100.0) + "\n" + gcutilLine(160.0) + "\n";
        ParseResult pr = JstatParsers.parse(content);
        // baseDateTime を渡しても日付行が勝つ
        GcTimeSeries ts = TimeResolver.resolve(pr, LocalDateTime.of(2020, 1, 1, 0, 0), 60.0);

        assertTrue(ts.isAbsoluteTime());
        assertEquals(LocalDateTime.of(2026, 7, 15, 9, 0, 0), ts.getTimes().get(0));
        assertEquals(LocalDateTime.of(2026, 7, 15, 9, 1, 0), ts.getTimes().get(1));
        assertEquals(60.0, ts.getRelativeSeconds()[1]);
    }

    @Test
    void 優先度2_Timestamp列と基準日時で絶対時刻化() {
        String content = HEADER_T + "\n" + gcutilLine(1000.0) + "\n" + gcutilLine(1090.0) + "\n";
        ParseResult pr = JstatParsers.parse(content);
        GcTimeSeries ts = TimeResolver.resolve(pr, LocalDateTime.of(2026, 7, 15, 9, 0, 0), null);

        assertTrue(ts.isAbsoluteTime());
        assertEquals(LocalDateTime.of(2026, 7, 15, 9, 0, 0), ts.getTimes().get(0));
        assertEquals(LocalDateTime.of(2026, 7, 15, 9, 1, 30), ts.getTimes().get(1));
    }

    @Test
    void 優先度2_基準日時なしならTimestamp列による相対時間() {
        String content = HEADER_T + "\n" + gcutilLine(1000.0) + "\n" + gcutilLine(1090.0) + "\n";
        ParseResult pr = JstatParsers.parse(content);
        GcTimeSeries ts = TimeResolver.resolve(pr, null, null);

        assertFalse(ts.isAbsoluteTime());
        assertEquals(0.0, ts.getRelativeSeconds()[0]);
        assertEquals(90.0, ts.getRelativeSeconds()[1]);
    }

    @Test
    void 優先度3_Timestamp列も日付行もなければ取得間隔による相対時間() {
        String content = HEADER + "\n" + gcutilLine(null) + "\n" + gcutilLine(null) + "\n" + gcutilLine(null) + "\n";
        ParseResult pr = JstatParsers.parse(content);
        GcTimeSeries ts = TimeResolver.resolve(pr, null, 30.0);

        assertFalse(ts.isAbsoluteTime());
        assertEquals(0.0, ts.getRelativeSeconds()[0]);
        assertEquals(30.0, ts.getRelativeSeconds()[1]);
        assertEquals(60.0, ts.getRelativeSeconds()[2]);
    }

    @Test
    void 優先度3_取得間隔省略時はデフォルト60秒() {
        String content = HEADER + "\n" + gcutilLine(null) + "\n" + gcutilLine(null) + "\n";
        ParseResult pr = JstatParsers.parse(content);
        GcTimeSeries ts = TimeResolver.resolve(pr, null, null);
        assertEquals(60.0, ts.getRelativeSeconds()[1]);
    }
}
