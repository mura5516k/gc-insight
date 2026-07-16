package dev.gcinsight.core.parser;

import dev.gcinsight.core.model.GcSample;
import dev.gcinsight.core.model.InputFormat;

import java.util.List;

/** パース直後（時刻解決前）の結果。 */
public final class ParseResult {

    private final InputFormat format;
    private final List<GcSample> samples;
    private final int skippedLines;
    /** Timestamp列（-t）が存在したか。 */
    private final boolean hasTimestampColumn;
    /** データ中に日付行が存在したか。 */
    private final boolean hasDateAnchors;

    public ParseResult(InputFormat format, List<GcSample> samples, int skippedLines,
                       boolean hasTimestampColumn, boolean hasDateAnchors) {
        this.format = format;
        this.samples = List.copyOf(samples);
        this.skippedLines = skippedLines;
        this.hasTimestampColumn = hasTimestampColumn;
        this.hasDateAnchors = hasDateAnchors;
    }

    public InputFormat getFormat() { return format; }
    public List<GcSample> getSamples() { return samples; }
    public int getSkippedLines() { return skippedLines; }
    public boolean hasTimestampColumn() { return hasTimestampColumn; }
    public boolean hasDateAnchors() { return hasDateAnchors; }
}
