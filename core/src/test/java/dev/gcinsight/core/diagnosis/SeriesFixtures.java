package dev.gcinsight.core.diagnosis;

import dev.gcinsight.core.model.GcSample;
import dev.gcinsight.core.model.GcTimeSeries;
import dev.gcinsight.core.model.InputFormat;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;

/** 診断ルールテスト用の合成時系列ビルダ。 */
final class SeriesFixtures {

    private SeriesFixtures() {}

    /**
     * n個のサンプルをintervalSec間隔で生成する。
     * fillerで各サンプル（インデックス, サンプル）に値を設定する。
     */
    static GcTimeSeries build(InputFormat format, int n, double intervalSec,
                              BiConsumer<Integer, GcSample> filler) {
        List<GcSample> samples = new ArrayList<>(n);
        double[] relative = new double[n];
        for (int i = 0; i < n; i++) {
            GcSample s = new GcSample();
            filler.accept(i, s);
            samples.add(s);
            relative[i] = i * intervalSec;
        }
        return new GcTimeSeries(format, samples, 0, null, relative);
    }
}
