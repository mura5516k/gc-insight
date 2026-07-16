package dev.gcinsight.core.parser;

import dev.gcinsight.core.model.GcSample;
import dev.gcinsight.core.model.InputFormat;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JstatGcParserTest {

    private static final String HEADER_T_CGC =
            "Timestamp S0C S1C S0U S1U EC EU OC OU MC MU CCSC CCSU YGC YGCT FGC FGCT CGC CGCT GCT";
    private static final String LINE_T_CGC =
            "100.0 1024.0 1024.0 512.0 0.0 8192.0 4096.0 20480.0 10240.0 4096.0 3072.0 1024.0 512.0 10 0.100 1 0.050 2 0.010 0.160";

    @Test
    void Timestamp_CGC列ありをパースしMBへ正規化する() {
        ParseResult pr = JstatParsers.parse(HEADER_T_CGC + "\n" + LINE_T_CGC + "\n");
        assertEquals(InputFormat.JSTAT_GC, pr.getFormat());
        assertEquals(1, pr.getSamples().size());
        assertTrue(pr.hasTimestampColumn());

        GcSample s = pr.getSamples().get(0);
        assertEquals(100.0, s.getTimestampSec());
        assertEquals(1.0, s.getS0cMb());       // 1024KB → 1MB
        assertEquals(0.5, s.getS0uMb());
        assertEquals(8.0, s.getEcMb());
        assertEquals(4.0, s.getEuMb());
        assertEquals(20.0, s.getOcMb());
        assertEquals(10.0, s.getOuMb());
        assertEquals(4.0, s.getMcMb());
        assertEquals(3.0, s.getMuMb());
        assertEquals(10.0, s.getYgc());
        assertEquals(0.100, s.getYgctSec());
        assertEquals(1.0, s.getFgc());
        assertEquals(2.0, s.getCgc());
        assertEquals(0.160, s.getGctSec());
        assertEquals(75.0, s.metaspaceUtilPercent());
    }

    @Test
    void Timestampなし_CGC列なし_JDK8形式をパースできる() {
        String header = "S0C S1C S0U S1U EC EU OC OU MC MU CCSC CCSU YGC YGCT FGC FGCT GCT";
        String line = "1024.0 1024.0 0.0 512.0 8192.0 2048.0 20480.0 5120.0 4096.0 3072.0 1024.0 512.0 5 0.050 0 0.000 0.050";
        ParseResult pr = JstatParsers.parse(header + "\n" + line + "\n");

        assertEquals(InputFormat.JSTAT_GC, pr.getFormat());
        assertFalse(pr.hasTimestampColumn());
        GcSample s = pr.getSamples().get(0);
        assertNull(s.getTimestampSec());
        assertNull(s.getCgc());
        assertNull(s.getCgctSec());
        assertEquals(2.0, s.getEuMb());
    }

    @Test
    void ハイフン値はnullとして扱う() {
        String header = "S0C S1C S0U S1U EC EU OC OU MC MU CCSC CCSU YGC YGCT FGC FGCT CGC CGCT GCT";
        String line = "1024.0 1024.0 0.0 512.0 8192.0 2048.0 20480.0 5120.0 4096.0 3072.0 1024.0 512.0 5 0.050 0 0.000 - - 0.050";
        ParseResult pr = JstatParsers.parse(header + "\n" + line + "\n");
        GcSample s = pr.getSamples().get(0);
        assertNull(s.getCgc());
        assertEquals(0.050, s.getGctSec());
    }

    @Test
    void タブ区切りもパースできる() {
        String content = HEADER_T_CGC.replace(" ", "\t") + "\n" + LINE_T_CGC.replace(" ", "\t") + "\n";
        ParseResult pr = JstatParsers.parse(content);
        assertEquals(1, pr.getSamples().size());
    }
}
