package dev.gcinsight.api.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.greaterThan;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class AnalyzeControllerTest {

    @Autowired
    private MockMvc mockMvc;

    private static final String CONTENT =
            "Timestamp S0C S1C S0U S1U EC EU OC OU MC MU CCSC CCSU YGC YGCT FGC FGCT CGC CGCT GCT\\n"
            + "100.0 1024.0 1024.0 512.0 0.0 8192.0 1024.0 20480.0 10240.0 4096.0 3072.0 1024.0 512.0 10 0.100 1 0.050 2 0.010 0.160\\n"
            + "160.0 1024.0 1024.0 512.0 0.0 8192.0 2048.0 20480.0 10300.0 4096.0 3072.0 1024.0 512.0 10 0.100 1 0.050 2 0.010 0.160\\n";

    @Test
    void 解析リクエストが成功する() throws Exception {
        String body = "{\"content\": \"" + CONTENT + "\", \"intervalSeconds\": 60}";
        mockMvc.perform(post("/api/analyze")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.format").value("JSTAT_GC"))
                .andExpect(jsonPath("$.sampleCount").value(2))
                .andExpect(jsonPath("$.skippedLines").value(0))
                .andExpect(jsonPath("$.labels.length()").value(2))
                .andExpect(jsonPath("$.series.edenUsedMb[1]").value(2.0))
                .andExpect(jsonPath("$.stats.durationMinutes").value(1.0))
                .andExpect(jsonPath("$.diagnoses.length()").value(greaterThan(0)));
    }

    @Test
    void 空のcontentは400() throws Exception {
        mockMvc.perform(post("/api/analyze")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"content\": \"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").exists());
    }

    @Test
    void 解析不能なテキストは400() throws Exception {
        mockMvc.perform(post("/api/analyze")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"content\": \"hello world\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").exists());
    }

    @Test
    void サンプルデータを取得できる() throws Exception {
        mockMvc.perform(get("/api/samples/healthy"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/samples/unknown"))
                .andExpect(status().isNotFound());
    }

    @Test
    void 設定情報を取得できる() throws Exception {
        mockMvc.perform(get("/api/config"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.summarizeEnabled").isBoolean());
    }
}
