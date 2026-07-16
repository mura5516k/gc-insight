<script setup>
defineProps({ diagnoses: { type: Array, required: true } });

const severityLabel = {
  CRITICAL: 'CRITICAL',
  WARN: 'WARN',
  INFO: 'INFO',
};
</script>

<template>
  <section class="panel">
    <h2>診断結果</h2>
    <div
      v-for="(d, i) in diagnoses"
      :key="i"
      class="diagnosis-card"
      :class="d.severity"
    >
      <div class="head">
        <span class="badge">{{ severityLabel[d.severity] ?? d.severity }}</span>
        <span class="title">{{ d.title }}</span>
      </div>
      <p class="detail">{{ d.detail }}</p>
      <p v-if="d.recommendation" class="recommendation">対応: {{ d.recommendation }}</p>
    </div>
  </section>
</template>
