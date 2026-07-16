package dev.gcinsight.core.parser;

import dev.gcinsight.core.model.InputFormat;

/** フォーマット自動判別つきのパーサ入口。 */
public final class JstatParsers {

    private JstatParsers() {}

    /**
     * フォーマットを自動判別してパースする。
     *
     * @throws JstatParseException ヘッダ行が見つからない場合
     */
    public static ParseResult parse(String content) {
        InputFormat format = FormatDetector.detect(content);
        AbstractJstatParser parser = (format == InputFormat.JSTAT_GC)
                ? new JstatGcParser() : new JstatGcutilParser();
        ParseResult result = parser.parse(content);
        if (result.getSamples().isEmpty()) {
            throw new JstatParseException("解析可能なデータ行が1行もありませんでした。");
        }
        return result;
    }
}
