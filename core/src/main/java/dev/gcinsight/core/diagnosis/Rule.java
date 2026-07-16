package dev.gcinsight.core.diagnosis;

import dev.gcinsight.core.model.DiagnosisResult;
import dev.gcinsight.core.model.GcTimeSeries;

import java.util.Optional;

/** 診断ルール。該当しない場合は {@link Optional#empty()} を返す。 */
public interface Rule {
    Optional<DiagnosisResult> evaluate(GcTimeSeries ts);
}
