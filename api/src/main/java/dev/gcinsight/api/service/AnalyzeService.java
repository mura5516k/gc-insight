package dev.gcinsight.api.service;

import dev.gcinsight.api.dto.AnalyzeResponse;
import dev.gcinsight.api.dto.SeriesDto;
import dev.gcinsight.core.diagnosis.DiagnosisEngine;
import dev.gcinsight.core.diagnosis.StatsCalculator;
import dev.gcinsight.core.model.GcSample;
import dev.gcinsight.core.model.GcStats;
import dev.gcinsight.core.model.GcTimeSeries;
import dev.gcinsight.core.model.InputFormat;
import dev.gcinsight.core.parser.JstatParsers;
import dev.gcinsight.core.parser.ParseResult;
import dev.gcinsight.core.parser.TimeResolver;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

@Service
public class AnalyzeService {

    /** テキスト入力の上限（10MB）。 */
    private static final int MAX_CONTENT_LENGTH = 10 * 1024 * 1024;

    private static final DateTimeFormatter LABEL_FORMAT = DateTimeFormatter.ofPattern("MM/dd HH:mm:ss");

    private final DiagnosisEngine engine = new DiagnosisEngine();

    public AnalyzeResponse analyze(String content, Double intervalSeconds, String baseDateTime) {
        if (content == null || content.isBlank()) {
            throw new IllegalArgumentException("解析対象のテキストが空です。jstatの出力を貼り付けてください。");
        }
        if (content.length() > MAX_CONTENT_LENGTH) {
            throw new IllegalArgumentException("入力サイズが上限（10MB）を超えています。");
        }
        LocalDateTime base = parseBaseDateTime(baseDateTime);

        ParseResult pr = JstatParsers.parse(content);
        GcTimeSeries ts = TimeResolver.resolve(pr, base, intervalSeconds);
        GcStats stats = StatsCalculator.calculate(ts);

        AnalyzeResponse res = new AnalyzeResponse();
        res.setFormat(ts.getFormat().name());
        res.setSampleCount(ts.sampleCount());
        res.setSkippedLines(ts.getSkippedLines());
        res.setAbsoluteTime(ts.isAbsoluteTime());
        res.setLabels(buildLabels(ts));
        res.setSeries(buildSeries(ts));
        res.setStats(stats);
        res.setDiagnoses(engine.diagnose(ts));
        return res;
    }

    private static LocalDateTime parseBaseDateTime(String baseDateTime) {
        if (baseDateTime == null || baseDateTime.isBlank()) {
            return null;
        }
        try {
            return LocalDateTime.parse(baseDateTime.trim());
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException(
                    "基準日時の形式が不正です（例: 2026-07-15T09:00:00）: " + baseDateTime);
        }
    }

    private static List<String> buildLabels(GcTimeSeries ts) {
        List<String> labels = new ArrayList<>(ts.sampleCount());
        if (ts.isAbsoluteTime()) {
            for (LocalDateTime t : ts.getTimes()) {
                labels.add(t.format(LABEL_FORMAT));
            }
        } else {
            for (double rel : ts.getRelativeSeconds()) {
                labels.add(formatRelative(rel));
            }
        }
        return labels;
    }

    /** 相対秒を "m:ss" / "h:mm:ss" 形式で整形する。 */
    static String formatRelative(double seconds) {
        long total = Math.round(seconds);
        long h = total / 3600;
        long m = (total % 3600) / 60;
        long s = total % 60;
        if (h > 0) {
            return String.format("%d:%02d:%02d", h, m, s);
        }
        return String.format("%d:%02d", m, s);
    }

    private static SeriesDto buildSeries(GcTimeSeries ts) {
        SeriesDto dto = new SeriesDto();
        if (ts.getFormat() == InputFormat.JSTAT_GC) {
            dto.setEdenUsedMb(collect(ts, GcSample::getEuMb));
            dto.setEdenCapacityMb(collect(ts, GcSample::getEcMb));
            dto.setSurvivorUsedMb(collect(ts, GcSample::survivorUsedMb));
            dto.setOldUsedMb(collect(ts, GcSample::getOuMb));
            dto.setOldCapacityMb(collect(ts, GcSample::getOcMb));
            dto.setMetaspaceUsedMb(collect(ts, GcSample::getMuMb));
            dto.setMetaspaceCapacityMb(collect(ts, GcSample::getMcMb));
        } else {
            dto.setEdenPct(collect(ts, GcSample::getEPct));
            dto.setSurvivorPct(collect(ts, s -> {
                Double s0 = s.getS0Pct();
                Double s1 = s.getS1Pct();
                if (s0 == null && s1 == null) return null;
                return Math.max(s0 == null ? 0 : s0, s1 == null ? 0 : s1);
            }));
            dto.setOldPct(collect(ts, GcSample::getOPct));
            dto.setMetaspacePct(collect(ts, GcSample::getMPct));
        }
        dto.setYgcCount(collect(ts, GcSample::getYgc));
        dto.setYgcTimeSec(collect(ts, GcSample::getYgctSec));
        dto.setFgcCount(collect(ts, GcSample::getFgc));
        dto.setFgcTimeSec(collect(ts, GcSample::getFgctSec));
        dto.setGcTimeSec(collect(ts, GcSample::getGctSec));
        return dto;
    }

    private static List<Double> collect(GcTimeSeries ts, Function<GcSample, Double> getter) {
        List<Double> values = new ArrayList<>(ts.sampleCount());
        boolean any = false;
        for (GcSample s : ts.getSamples()) {
            Double v = getter.apply(s);
            if (v != null) any = true;
            values.add(v == null ? null : Math.round(v * 100.0) / 100.0);
        }
        return any ? values : null;
    }
}
