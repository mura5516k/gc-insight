package dev.gcinsight.core.parser;

import java.time.LocalDateTime;
import java.time.Month;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * ログに混入した「日付らしき行」を解釈する。
 * cronで {@code date >> log; jstat ... >> log} と追記された実運用ログを想定。
 */
public final class DateLineParser {

    private DateLineParser() {}

    // 例: 2026-07-15 13:00:01 / 2026/07/15 13:00 / 2026-07-15T13:00:01
    private static final Pattern ISO_LIKE = Pattern.compile(
            "^(\\d{4})[-/](\\d{1,2})[-/](\\d{1,2})[ T](\\d{1,2}):(\\d{2})(?::(\\d{2}))?\\s*$");

    // 例: Tue Jul 15 13:00:01 JST 2026（dateコマンド英語ロケール出力）
    private static final Pattern UNIX_DATE = Pattern.compile(
            "^\\w{3} (\\w{3}) +(\\d{1,2}) (\\d{1,2}):(\\d{2}):(\\d{2}) \\S+ (\\d{4})\\s*$");

    private static final Map<String, Month> MONTHS = Map.ofEntries(
            Map.entry("Jan", Month.JANUARY), Map.entry("Feb", Month.FEBRUARY),
            Map.entry("Mar", Month.MARCH), Map.entry("Apr", Month.APRIL),
            Map.entry("May", Month.MAY), Map.entry("Jun", Month.JUNE),
            Map.entry("Jul", Month.JULY), Map.entry("Aug", Month.AUGUST),
            Map.entry("Sep", Month.SEPTEMBER), Map.entry("Oct", Month.OCTOBER),
            Map.entry("Nov", Month.NOVEMBER), Map.entry("Dec", Month.DECEMBER));

    /** 日付行として解釈できればその時刻を返す。 */
    public static Optional<LocalDateTime> parse(String line) {
        String trimmed = line.trim();
        Matcher iso = ISO_LIKE.matcher(trimmed);
        if (iso.matches()) {
            try {
                int sec = iso.group(6) == null ? 0 : Integer.parseInt(iso.group(6));
                return Optional.of(LocalDateTime.of(
                        Integer.parseInt(iso.group(1)), Integer.parseInt(iso.group(2)),
                        Integer.parseInt(iso.group(3)), Integer.parseInt(iso.group(4)),
                        Integer.parseInt(iso.group(5)), sec));
            } catch (RuntimeException e) {
                return Optional.empty();
            }
        }
        Matcher unix = UNIX_DATE.matcher(trimmed);
        if (unix.matches()) {
            Month month = MONTHS.get(unix.group(1));
            if (month == null) return Optional.empty();
            try {
                return Optional.of(LocalDateTime.of(
                        Integer.parseInt(unix.group(6)), month,
                        Integer.parseInt(unix.group(2)), Integer.parseInt(unix.group(3)),
                        Integer.parseInt(unix.group(4)), Integer.parseInt(unix.group(5))));
            } catch (RuntimeException e) {
                return Optional.empty();
            }
        }
        // ISO_LOCAL_DATE_TIME のフル形式（ナノ秒付き等）のフォールバック
        try {
            return Optional.of(LocalDateTime.parse(trimmed, DateTimeFormatter.ISO_LOCAL_DATE_TIME));
        } catch (DateTimeParseException e) {
            return Optional.empty();
        }
    }
}
