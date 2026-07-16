package dev.gcinsight.core.parser;

import dev.gcinsight.core.model.GcSample;
import dev.gcinsight.core.model.InputFormat;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * jstat出力パーサの共通処理。
 * <p>
 * 実運用ログ（cron追記）を想定し、以下を許容する:
 * <ul>
 *   <li>繰り返しヘッダ行（実行毎に挟まる）→ 列マッピングを更新して読み飛ばし</li>
 *   <li>日付らしき行 → 次のデータ行のタイムスタンプ復元アンカーとして利用</li>
 *   <li>空行 → 読み飛ばし（スキップ数には含めない）</li>
 *   <li>解析不能な行 → スキップ数をカウントして読み飛ばし</li>
 * </ul>
 * 列位置は固定にせず、ヘッダ行の列名からインデックスを動的にマッピングする
 * （CGC/CGCT列が無いJDKの出力にも対応）。
 */
public abstract class AbstractJstatParser {

    /** このパーサが受理する列名の集合。 */
    protected abstract Set<String> knownColumns();

    protected abstract InputFormat format();

    /**
     * 列名に対応する値をサンプルへ設定する。
     *
     * @param value パース済みの数値（"-" はnull）
     */
    protected abstract void assign(GcSample sample, String column, Double value);

    public ParseResult parse(String content) {
        List<GcSample> samples = new ArrayList<>();
        int skipped = 0;
        List<String> columns = null;
        LocalDateTime pendingDate = null;
        boolean sawTimestampColumn = false;
        boolean sawDateAnchor = false;

        for (String rawLine : content.split("\\r?\\n")) {
            List<String> tokens = FormatDetector.tokenize(rawLine);
            if (tokens.isEmpty()) {
                continue; // 空行は無害として読み飛ばし
            }
            if (isHeader(tokens)) {
                columns = tokens; // 繰り返しヘッダ: マッピングを更新
                if (tokens.contains("Timestamp")) sawTimestampColumn = true;
                continue;
            }
            Optional<LocalDateTime> date = DateLineParser.parse(rawLine);
            if (date.isPresent()) {
                pendingDate = date.get();
                sawDateAnchor = true;
                continue;
            }
            if (columns == null || tokens.size() != columns.size()) {
                skipped++;
                continue;
            }
            GcSample sample = parseDataLine(tokens, columns);
            if (sample == null) {
                skipped++;
                continue;
            }
            if (pendingDate != null) {
                sample.setDateAnchor(pendingDate);
                pendingDate = null;
            }
            samples.add(sample);
        }
        return new ParseResult(format(), samples, skipped, sawTimestampColumn, sawDateAnchor);
    }

    private boolean isHeader(List<String> tokens) {
        return tokens.size() >= 5 && knownColumns().containsAll(tokens) && tokens.contains("YGC");
    }

    private GcSample parseDataLine(List<String> tokens, List<String> columns) {
        GcSample sample = new GcSample();
        for (int i = 0; i < columns.size(); i++) {
            String token = tokens.get(i);
            Double value;
            if ("-".equals(token)) {
                value = null; // 一部JDKはCGC/CGCT等を "-" で出力する
            } else {
                try {
                    value = Double.parseDouble(token);
                } catch (NumberFormatException e) {
                    return null; // 数値以外を含む行はゴミ行として扱う
                }
            }
            String column = columns.get(i);
            if ("Timestamp".equals(column)) {
                sample.setTimestampSec(value);
            } else {
                assign(sample, column, value);
            }
        }
        return sample;
    }

    /** KB単位の値をMBへ正規化する。 */
    protected static Double kbToMb(Double kb) {
        return kb == null ? null : kb / 1024.0;
    }
}
