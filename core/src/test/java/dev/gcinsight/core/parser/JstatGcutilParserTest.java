package dev.gcinsight.core.parser;

import dev.gcinsight.core.model.GcSample;
import dev.gcinsight.core.model.InputFormat;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class JstatGcutilParserTest {

    @Test
    void Timestamp付きgcutilをパースできる() {
        String header = "Timestamp S0 S1 E O M CCS YGC YGCT FGC FGCT CGC CGCT GCT";
        String line = "100.0 0.00 45.50 60.25 30.10 95.50 89.00 10 0.100 1 0.050 2 0.010 0.160";
        ParseResult pr = JstatParsers.parse(header + "\n" + line + "\n");

        assertEquals(InputFormat.JSTAT_GCUTIL, pr.getFormat());
        GcSample s = pr.getSamples().get(0);
        assertEquals(100.0, s.getTimestampSec());
        assertEquals(0.00, s.getS0Pct());
        assertEquals(45.50, s.getS1Pct());
        assertEquals(60.25, s.getEPct());
        assertEquals(30.10, s.getOPct());
        assertEquals(95.50, s.getMPct());
        assertEquals(95.50, s.metaspaceUtilPercent());
        assertEquals(10.0, s.getYgc());
        // 容量系はgcutilでは取得不能
        assertNull(s.getEcMb());
        assertNull(s.getMcMb());
    }

    @Test
    void Timestampなしgcutilをパースできる() {
        String header = "S0 S1 E O M CCS YGC YGCT FGC FGCT CGC CGCT GCT";
        String line = "0.00 45.50 60.25 30.10 95.50 89.00 10 0.100 1 0.050 2 0.010 0.160";
        ParseResult pr = JstatParsers.parse(header + "\n" + line + "\n");
        assertEquals(InputFormat.JSTAT_GCUTIL, pr.getFormat());
        assertNull(pr.getSamples().get(0).getTimestampSec());
    }
}
