package dev.gcinsight.core.parser;

import dev.gcinsight.core.model.GcTimeSeries;
import dev.gcinsight.core.model.InputFormat;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** cron追記された実運用ログ（繰り返しヘッダ・日付行・ゴミ行混在）のテスト。 */
class RealWorldLogTest {

    private static String fixture(String name) throws IOException {
        try (InputStream in = RealWorldLogTest.class.getResourceAsStream("/" + name)) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    @Test
    void 繰り返しヘッダと日付行とゴミ行を許容する() throws IOException {
        ParseResult pr = JstatParsers.parse(fixture("realworld_mixed.txt"));

        assertEquals(InputFormat.JSTAT_GC, pr.getFormat());
        assertEquals(4, pr.getSamples().size());
        // "Warning..." 行 + トークン数不足の行 = 2行スキップ（空行・日付行・ヘッダはスキップ数に含めない）
        assertEquals(2, pr.getSkippedLines());
        assertTrue(pr.hasDateAnchors());
        assertTrue(pr.hasTimestampColumn());
    }

    @Test
    void 日付行からタイムスタンプを復元できる() throws IOException {
        ParseResult pr = JstatParsers.parse(fixture("realworld_mixed.txt"));
        GcTimeSeries ts = TimeResolver.resolve(pr, null, null);

        assertTrue(ts.isAbsoluteTime());
        // 1ブロック目: 日付行 2026-07-15 10:00:00 がアンカー
        assertEquals(LocalDateTime.of(2026, 7, 15, 10, 0, 0), ts.getTimes().get(0));
        // 同一ブロック内はTimestamp列の差分（+60秒）
        assertEquals(LocalDateTime.of(2026, 7, 15, 10, 1, 0), ts.getTimes().get(1));
        // 2ブロック目: unix date形式の日付行で再アンカー（JVM再起動でTimestampが変わっても追従）
        assertEquals(LocalDateTime.of(2026, 7, 15, 11, 0, 0), ts.getTimes().get(2));
        assertEquals(LocalDateTime.of(2026, 7, 15, 11, 1, 0), ts.getTimes().get(3));
    }

    @Test
    void 空入力は例外() {
        assertThrows(JstatParseException.class, () -> JstatParsers.parse(""));
    }

    @Test
    void ヘッダのみでデータ行なしは例外() {
        assertThrows(JstatParseException.class, () -> JstatParsers.parse(
                "S0 S1 E O M CCS YGC YGCT FGC FGCT CGC CGCT GCT\n"));
    }
}
