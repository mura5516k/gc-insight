package dev.gcinsight.core.parser;

import dev.gcinsight.core.model.GcSample;
import dev.gcinsight.core.model.InputFormat;

import java.util.Set;

/** jstat -gc [-t] 出力のパーサ。容量・使用量はKB→MBへ正規化する。 */
public final class JstatGcParser extends AbstractJstatParser {

    @Override
    protected Set<String> knownColumns() {
        return FormatDetector.GC_COLUMNS;
    }

    @Override
    protected InputFormat format() {
        return InputFormat.JSTAT_GC;
    }

    @Override
    protected void assign(GcSample s, String column, Double v) {
        switch (column) {
            case "S0C" -> s.setS0cMb(kbToMb(v));
            case "S1C" -> s.setS1cMb(kbToMb(v));
            case "S0U" -> s.setS0uMb(kbToMb(v));
            case "S1U" -> s.setS1uMb(kbToMb(v));
            case "EC" -> s.setEcMb(kbToMb(v));
            case "EU" -> s.setEuMb(kbToMb(v));
            case "OC" -> s.setOcMb(kbToMb(v));
            case "OU" -> s.setOuMb(kbToMb(v));
            case "MC" -> s.setMcMb(kbToMb(v));
            case "MU" -> s.setMuMb(kbToMb(v));
            case "CCSC" -> s.setCcscMb(kbToMb(v));
            case "CCSU" -> s.setCcsuMb(kbToMb(v));
            case "YGC" -> s.setYgc(v);
            case "YGCT" -> s.setYgctSec(v);
            case "FGC" -> s.setFgc(v);
            case "FGCT" -> s.setFgctSec(v);
            case "CGC" -> s.setCgc(v);
            case "CGCT" -> s.setCgctSec(v);
            case "GCT" -> s.setGctSec(v);
            default -> { /* 未知列は無視（isHeaderで弾かれるため通常到達しない） */ }
        }
    }
}
