package dev.gcinsight.api.controller;

import com.fasterxml.jackson.databind.JsonNode;
import dev.gcinsight.api.service.ClaudeSummaryService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api")
public class SummarizeController {

    private final ClaudeSummaryService summaryService;

    public SummarizeController(ClaudeSummaryService summaryService) {
        this.summaryService = summaryService;
    }

    /** フロントが機能の有効/無効を判定するための設定情報。 */
    @GetMapping("/config")
    public Map<String, Object> config() {
        return Map.of("summarizeEnabled", summaryService.isEnabled());
    }

    /** Claude APIによる総合診断。ANTHROPIC_API_KEY未設定時は404。 */
    @PostMapping("/summarize")
    public ResponseEntity<Map<String, String>> summarize(@RequestBody JsonNode body) {
        if (!summaryService.isEnabled()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("error", "総合診断機能は無効です（ANTHROPIC_API_KEY未設定）。"));
        }
        String summary = summaryService.summarize(body.get("stats"), body.get("diagnoses"));
        return ResponseEntity.ok(Map.of("summary", summary));
    }
}
