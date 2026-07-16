<script setup>
import { onMounted, ref } from 'vue';
import InputPanel from './components/InputPanel.vue';
import DiagnosisCards from './components/DiagnosisCards.vue';
import StatsSummary from './components/StatsSummary.vue';
import GcCharts from './components/GcCharts.vue';
import { analyze, analyzeFile, fetchConfig, summarize } from './api.js';

const result = ref(null);
const loading = ref(false);
const error = ref('');
const summarizeEnabled = ref(false);
const summary = ref('');
const summaryLoading = ref(false);
const summaryError = ref('');

onMounted(async () => {
  const config = await fetchConfig();
  summarizeEnabled.value = !!config.summarizeEnabled;
});

async function onAnalyze({ mode, content, file, intervalSeconds, baseDateTime }) {
  error.value = '';
  summary.value = '';
  summaryError.value = '';
  loading.value = true;
  try {
    if (mode === 'file') {
      if (!file) throw new Error('ファイルを選択してください。');
      result.value = await analyzeFile(file, { intervalSeconds, baseDateTime });
    } else {
      result.value = await analyze({ content, intervalSeconds, baseDateTime });
    }
  } catch (e) {
    error.value = e.message;
    result.value = null;
  } finally {
    loading.value = false;
  }
}

async function onSummarize() {
  summaryError.value = '';
  summaryLoading.value = true;
  try {
    const res = await summarize(result.value.stats, result.value.diagnoses);
    summary.value = res.summary;
  } catch (e) {
    summaryError.value = e.message;
  } finally {
    summaryLoading.value = false;
  }
}
</script>

<template>
  <header class="app-header">
    <div class="container">
      <h1>gc-insight</h1>
      <span class="subtitle">jstat出力の解析・可視化・日本語診断</span>
    </div>
  </header>

  <main class="container">
    <InputPanel :loading="loading" @analyze="onAnalyze" />
    <div v-if="error" class="error-box">{{ error }}</div>

    <template v-if="result">
      <div v-if="result.skippedLines > 0" class="warn-box">
        解析できない行を {{ result.skippedLines }} 行スキップしました（ゴミ行・不完全な行など）。
      </div>

      <DiagnosisCards :diagnoses="result.diagnoses" />
      <StatsSummary :stats="result.stats" />
      <GcCharts :result="result" />

      <section v-if="summarizeEnabled" class="panel">
        <h2>AIによる総合診断</h2>
        <button
          v-if="!summary"
          class="primary"
          :disabled="summaryLoading"
          @click="onSummarize"
        >
          {{ summaryLoading ? '生成中…' : 'AIによる総合診断を生成' }}
        </button>
        <div v-if="summaryError" class="error-box">{{ summaryError }}</div>
        <p v-if="summary" class="summary-text">{{ summary }}</p>
      </section>
    </template>
  </main>

  <footer class="app-footer">
    gc-insight はステートレスに動作します。貼り付け・アップロードされたデータはサーバに保存されません。
  </footer>
</template>
