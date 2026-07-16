package dev.gcinsight.core.parser;

import dev.gcinsight.core.model.GcSample;
import dev.gcinsight.core.model.GcTimeSeries;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 各サンプルの時刻を決定する。優先順:
 * <ol>
 *   <li>データ中の日付行（アンカー）から復元</li>
 *   <li>-t のTimestamp列 + 基準日時（基準日時省略時は相対時間）</li>
 *   <li>取得間隔（intervalSeconds）による相対時間（基準日時があれば絶対化）</li>
 * </ol>
 */
public final class TimeResolver {

    public static final double DEFAULT_INTERVAL_SECONDS = 60.0;

    private TimeResolver() {}

    public static GcTimeSeries resolve(ParseResult pr, LocalDateTime baseDateTime, Double intervalSeconds) {
        double interval = (intervalSeconds == null || intervalSeconds <= 0)
                ? DEFAULT_INTERVAL_SECONDS : intervalSeconds;
        List<GcSample> samples = pr.getSamples();
        int n = samples.size();
        double[] relative = new double[n];
        List<LocalDateTime> times = null;

        if (pr.hasDateAnchors()) {
            times = resolveByAnchors(samples, interval);
        } else if (pr.hasTimestampColumn()) {
            Double ts0 = firstTimestamp(samples);
            for (int i = 0; i < n; i++) {
                Double ts = samples.get(i).getTimestampSec();
                relative[i] = (ts != null && ts0 != null) ? ts - ts0 : i * interval;
            }
            if (baseDateTime != null) {
                times = new ArrayList<>(n);
                for (int i = 0; i < n; i++) {
                    times.add(baseDateTime.plus(Duration.ofMillis(Math.round(relative[i] * 1000))));
                }
            }
        } else {
            for (int i = 0; i < n; i++) {
                relative[i] = i * interval;
            }
            if (baseDateTime != null) {
                times = new ArrayList<>(n);
                for (int i = 0; i < n; i++) {
                    times.add(baseDateTime.plus(Duration.ofMillis(Math.round(relative[i] * 1000))));
                }
            }
        }

        if (times != null) {
            LocalDateTime t0 = times.get(0);
            for (int i = 0; i < n; i++) {
                relative[i] = Duration.between(t0, times.get(i)).toMillis() / 1000.0;
            }
        }
        return new GcTimeSeries(pr.getFormat(), samples, pr.getSkippedLines(), times, relative);
    }

    /**
     * 日付アンカーからの復元。アンカー以降のサンプルは、Timestamp列があれば
     * その差分、無ければ取得間隔の積み上げでオフセットする。
     * （日付行毎に再アンカーするため、JVM再起動によるTimestamp列のリセットにも追従できる）
     */
    private static List<LocalDateTime> resolveByAnchors(List<GcSample> samples, double interval) {
        int n = samples.size();
        int firstAnchorIdx = -1;
        for (int i = 0; i < n; i++) {
            if (samples.get(i).getDateAnchor() != null) {
                firstAnchorIdx = i;
                break;
            }
        }
        List<LocalDateTime> times = new ArrayList<>(n);
        int anchorIdx = firstAnchorIdx;
        LocalDateTime anchorTime = samples.get(firstAnchorIdx).getDateAnchor();
        for (int i = 0; i < n; i++) {
            if (i > firstAnchorIdx && samples.get(i).getDateAnchor() != null) {
                anchorIdx = i;
                anchorTime = samples.get(i).getDateAnchor();
            }
            times.add(anchorTime.plus(Duration.ofMillis(Math.round(offsetSeconds(samples, anchorIdx, i, interval) * 1000))));
        }
        return times;
    }

    private static double offsetSeconds(List<GcSample> samples, int anchorIdx, int i, double interval) {
        Double tsAnchor = samples.get(anchorIdx).getTimestampSec();
        Double ts = samples.get(i).getTimestampSec();
        if (tsAnchor != null && ts != null) {
            return ts - tsAnchor;
        }
        return (i - anchorIdx) * interval;
    }

    private static Double firstTimestamp(List<GcSample> samples) {
        for (GcSample s : samples) {
            if (s.getTimestampSec() != null) return s.getTimestampSec();
        }
        return null;
    }
}
