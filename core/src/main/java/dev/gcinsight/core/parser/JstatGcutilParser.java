package dev.gcinsight.core.parser;

import dev.gcinsight.core.model.GcSample;
import dev.gcinsight.core.model.InputFormat;

import java.util.Set;

/** jstat -gcutil [-t] 出力のパーサ。各領域は使用率(%)として保持する。 */
public final class JstatGcutilParser extends AbstractJstatParser {

    @Override
    protected Set<String> knownColumns() {
        return FormatDetector.GCUTIL_COLUMNS;
    }

    @Override
    protected InputFormat format() {
        return InputFormat.JSTAT_GCUTIL;
    }

    @Override
    protected void assign(GcSample s, String column, Double v) {
        switch (column) {
            case "S0" -> s.setS0Pct(v);
            case "S1" -> s.setS1Pct(v);
            case "E" -> s.setEPct(v);
            case "O" -> s.setOPct(v);
            case "M" -> s.setMPct(v);
            case "CCS" -> s.setCcsPct(v);
            case "YGC" -> s.setYgc(v);
            case "YGCT" -> s.setYgctSec(v);
            case "FGC" -> s.setFgc(v);
            case "FGCT" -> s.setFgctSec(v);
            case "CGC" -> s.setCgc(v);
            case "CGCT" -> s.setCgctSec(v);
            case "GCT" -> s.setGctSec(v);
            default -> { /* 未知列は無視 */ }
        }
    }
}
