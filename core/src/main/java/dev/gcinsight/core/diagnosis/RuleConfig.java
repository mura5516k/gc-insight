package dev.gcinsight.core.diagnosis;

import org.yaml.snakeyaml.Yaml;

import java.io.InputStream;
import java.util.Map;

/**
 * 診断ルールの閾値設定。クラスパス上の diagnosis-rules.yml から読み込む。
 * 閾値を外出しすることで、コード変更なしにチューニングできる。
 */
public final class RuleConfig {

    private final Map<String, Object> root;

    private RuleConfig(Map<String, Object> root) {
        this.root = root == null ? Map.of() : root;
    }

    public static RuleConfig loadDefault() {
        InputStream in = RuleConfig.class.getResourceAsStream("/diagnosis-rules.yml");
        if (in == null) {
            return new RuleConfig(Map.of());
        }
        return fromYaml(in);
    }

    public static RuleConfig fromYaml(InputStream in) {
        Map<String, Object> map = new Yaml().load(in);
        return new RuleConfig(map);
    }

    /** ドット区切りパス（例: "metaspaceNearCap.warnPercent"）で数値を取得する。 */
    @SuppressWarnings("unchecked")
    public double getDouble(String path, double defaultValue) {
        Object current = root;
        for (String key : path.split("\\.")) {
            if (!(current instanceof Map)) return defaultValue;
            current = ((Map<String, Object>) current).get(key);
        }
        if (current instanceof Number number) {
            return number.doubleValue();
        }
        return defaultValue;
    }
}
