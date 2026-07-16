package dev.gcinsight.core.diagnosis;

/** 最小二乗法による単回帰。傾きと相関係数を返す。 */
public final class LinearRegression {

    private final double slope;
    private final double correlation;

    private LinearRegression(double slope, double correlation) {
        this.slope = slope;
        this.correlation = correlation;
    }

    public double slope() { return slope; }
    public double correlation() { return correlation; }

    /** データ点が2未満、またはxの分散が0の場合はnull。 */
    public static LinearRegression fit(double[] xs, double[] ys) {
        int n = xs.length;
        if (n < 2 || ys.length != n) return null;
        double sumX = 0, sumY = 0;
        for (int i = 0; i < n; i++) {
            sumX += xs[i];
            sumY += ys[i];
        }
        double meanX = sumX / n, meanY = sumY / n;
        double sxx = 0, syy = 0, sxy = 0;
        for (int i = 0; i < n; i++) {
            double dx = xs[i] - meanX, dy = ys[i] - meanY;
            sxx += dx * dx;
            syy += dy * dy;
            sxy += dx * dy;
        }
        if (sxx == 0) return null;
        double slope = sxy / sxx;
        double correlation = (syy == 0) ? 0 : sxy / Math.sqrt(sxx * syy);
        return new LinearRegression(slope, correlation);
    }
}
