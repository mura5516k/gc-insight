package dev.gcinsight.core.parser;

/** 入力全体が解析不能な場合に送出する例外。 */
public class JstatParseException extends RuntimeException {
    public JstatParseException(String message) {
        super(message);
    }
}
