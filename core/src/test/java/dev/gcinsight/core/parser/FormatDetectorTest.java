package dev.gcinsight.core.parser;

import dev.gcinsight.core.model.InputFormat;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class FormatDetectorTest {

    @Test
    void gcヘッダを判別できる() {
        String content = "S0C S1C S0U S1U EC EU OC OU MC MU CCSC CCSU YGC YGCT FGC FGCT CGC CGCT GCT\n";
        assertEquals(InputFormat.JSTAT_GC, FormatDetector.detect(content));
    }

    @Test
    void Timestamp付きgcヘッダを判別できる() {
        String content = "Timestamp S0C S1C S0U S1U EC EU OC OU MC MU CCSC CCSU YGC YGCT FGC FGCT CGC CGCT GCT\n";
        assertEquals(InputFormat.JSTAT_GC, FormatDetector.detect(content));
    }

    @Test
    void CGC列なし_JDK8形式_のgcヘッダを判別できる() {
        String content = "S0C S1C S0U S1U EC EU OC OU MC MU CCSC CCSU YGC YGCT FGC FGCT GCT\n";
        assertEquals(InputFormat.JSTAT_GC, FormatDetector.detect(content));
    }

    @Test
    void gcutilヘッダを判別できる() {
        String content = "S0 S1 E O M CCS YGC YGCT FGC FGCT CGC CGCT GCT\n";
        assertEquals(InputFormat.JSTAT_GCUTIL, FormatDetector.detect(content));
    }

    @Test
    void Timestamp付きgcutilヘッダを判別できる() {
        String content = "Timestamp S0 S1 E O M CCS YGC YGCT FGC FGCT CGC CGCT GCT\n";
        assertEquals(InputFormat.JSTAT_GCUTIL, FormatDetector.detect(content));
    }

    @Test
    void ヘッダより前にゴミ行があっても判別できる() {
        String content = "2026-07-15 10:00:00\nwarning: something\nS0 S1 E O M CCS YGC YGCT FGC FGCT CGC CGCT GCT\n";
        assertEquals(InputFormat.JSTAT_GCUTIL, FormatDetector.detect(content));
    }

    @Test
    void ヘッダが無い場合は例外() {
        assertThrows(JstatParseException.class, () -> FormatDetector.detect("hello world\n1 2 3\n"));
    }
}
