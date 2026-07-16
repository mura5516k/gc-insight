package dev.gcinsight.api.service;

import com.anthropic.client.AnthropicClient;
import com.anthropic.client.okhttp.AnthropicOkHttpClient;
import com.anthropic.models.messages.Message;
import com.anthropic.models.messages.MessageCreateParams;
import com.anthropic.models.messages.TextBlock;
import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.stereotype.Service;

import java.util.stream.Collectors;

/**
 * Claude APIによる総合診断（任意機能）。
 * 環境変数 ANTHROPIC_API_KEY が設定されている場合のみ有効。
 */
@Service
public class ClaudeSummaryService {

    private static final String MODEL = "claude-opus-4-8";

    private volatile AnthropicClient client;

    public boolean isEnabled() {
        String key = System.getenv("ANTHROPIC_API_KEY");
        return key != null && !key.isBlank();
    }

    public String summarize(JsonNode stats, JsonNode diagnoses) {
        String prompt = """
                あなたはJavaパフォーマンスチューニングの専門家です。
                以下はjstat出力を解析したGC統計サマリと、ルールベース診断の結果（JSON）です。
                経営者向けではなく開発者向けに、根拠となる数値を引用しながら、
                総合診断と次に取るべきアクションを日本語で300字程度にまとめてください。
                箇条書きは使わず、簡潔な文章で書いてください。

                ## 統計サマリ
                %s

                ## ルールベース診断結果
                %s
                """.formatted(stats == null ? "{}" : stats.toString(),
                diagnoses == null ? "[]" : diagnoses.toString());

        Message message = client().messages().create(MessageCreateParams.builder()
                .model(MODEL)
                .maxTokens(2048L)
                .addUserMessage(prompt)
                .build());

        return message.content().stream()
                .flatMap(block -> block.text().stream())
                .map(TextBlock::text)
                .collect(Collectors.joining());
    }

    private AnthropicClient client() {
        AnthropicClient c = client;
        if (c == null) {
            synchronized (this) {
                if (client == null) {
                    client = AnthropicOkHttpClient.fromEnv();
                }
                c = client;
            }
        }
        return c;
    }
}
