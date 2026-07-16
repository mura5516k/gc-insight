package dev.gcinsight.api.controller;

import org.springframework.core.io.ClassPathResource;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.Map;

/** デモ用サンプルデータの配信。 */
@RestController
@RequestMapping("/api")
public class SampleController {

    private static final Map<String, String> SAMPLES = Map.of(
            "healthy", "samples/healthy.txt",
            "metaspace-pressure", "samples/metaspace-pressure.txt",
            "leak-suspect", "samples/leak-suspect.txt");

    @GetMapping("/samples/{name}")
    public ResponseEntity<String> sample(@PathVariable("name") String name) {
        String path = SAMPLES.get(name);
        if (path == null) {
            return ResponseEntity.notFound().build();
        }
        try {
            String content = new String(
                    new ClassPathResource(path).getInputStream().readAllBytes(),
                    StandardCharsets.UTF_8);
            return ResponseEntity.ok()
                    .contentType(new MediaType(MediaType.TEXT_PLAIN, StandardCharsets.UTF_8))
                    .body(content);
        } catch (IOException e) {
            throw new UncheckedIOException("サンプルデータの読み込みに失敗しました: " + name, e);
        }
    }
}
