package dev.gcinsight.api.controller;

import dev.gcinsight.api.dto.AnalyzeRequest;
import dev.gcinsight.api.dto.AnalyzeResponse;
import dev.gcinsight.api.service.AnalyzeService;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;

@RestController
@RequestMapping("/api")
public class AnalyzeController {

    private final AnalyzeService analyzeService;

    public AnalyzeController(AnalyzeService analyzeService) {
        this.analyzeService = analyzeService;
    }

    /** 貼り付けテキスト（JSON）での解析。 */
    @PostMapping(value = "/analyze", consumes = MediaType.APPLICATION_JSON_VALUE)
    public AnalyzeResponse analyzeJson(@RequestBody AnalyzeRequest request) {
        return analyzeService.analyze(
                request.getContent(), request.getIntervalSeconds(), request.getBaseDateTime());
    }

    /** ファイルアップロード（multipart）での解析。 */
    @PostMapping(value = "/analyze", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public AnalyzeResponse analyzeFile(
            @RequestPart("file") MultipartFile file,
            @RequestParam(value = "intervalSeconds", required = false) Double intervalSeconds,
            @RequestParam(value = "baseDateTime", required = false) String baseDateTime) {
        String content;
        try {
            content = new String(file.getBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException("アップロードファイルの読み込みに失敗しました。", e);
        }
        return analyzeService.analyze(content, intervalSeconds, baseDateTime);
    }
}
