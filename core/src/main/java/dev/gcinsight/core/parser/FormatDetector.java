package dev.gcinsight.core.parser;

import dev.gcinsight.core.model.InputFormat;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * 入力テキストからjstatフォーマット（-gc / -gcutil）をヘッダ行の列名で自動判別する。
 * 列位置は固定にせず、列名の集合で判定する。
 */
public final class FormatDetector {

    /** jstat -gc の列名（Timestampは-t時のみ、CGC/CGCTはJDKにより無い場合あり）。 */
    static final Set<String> GC_COLUMNS = Set.of(
            "Timestamp", "S0C", "S1C", "S0U", "S1U", "EC", "EU", "OC", "OU",
            "MC", "MU", "CCSC", "CCSU", "YGC", "YGCT", "FGC", "FGCT", "CGC", "CGCT", "GCT");

    /** jstat -gcutil の列名。 */
    static final Set<String> GCUTIL_COLUMNS = Set.of(
            "Timestamp", "S0", "S1", "E", "O", "M", "CCS",
            "YGC", "YGCT", "FGC", "FGCT", "CGC", "CGCT", "GCT");

    private FormatDetector() {}

    /**
     * 入力全体からフォーマットを判別する。
     *
     * @throws JstatParseException ヘッダ行が1行も見つからない場合
     */
    public static InputFormat detect(String content) {
        for (String line : content.split("\\r?\\n")) {
            Optional<InputFormat> f = detectHeaderLine(line);
            if (f.isPresent()) return f.get();
        }
        throw new JstatParseException(
                "jstatのヘッダ行が見つかりません。jstat -gc / -gcutil の出力（ヘッダ行を含む）を貼り付けてください。");
    }

    /** 1行がヘッダ行であればフォーマットを返す。 */
    public static Optional<InputFormat> detectHeaderLine(String line) {
        List<String> tokens = tokenize(line);
        if (tokens.size() < 5 || !tokens.contains("YGC")) return Optional.empty();
        if (GC_COLUMNS.containsAll(tokens) && (tokens.contains("EC") || tokens.contains("EU"))) {
            return Optional.of(InputFormat.JSTAT_GC);
        }
        if (GCUTIL_COLUMNS.containsAll(tokens) && tokens.contains("E") && tokens.contains("O")) {
            return Optional.of(InputFormat.JSTAT_GCUTIL);
        }
        return Optional.empty();
    }

    static List<String> tokenize(String line) {
        String t = line.trim();
        if (t.isEmpty()) return List.of();
        return Arrays.asList(t.split("[\\s\\t]+"));
    }
}
