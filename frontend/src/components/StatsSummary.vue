<script setup>
import { computed } from 'vue';

const props = defineProps({ stats: { type: Object, required: true } });

const items = computed(() => {
  const s = props.stats;
  const list = [
    { name: '観測時間', value: s.durationMinutes, unit: '分' },
    { name: 'YGC回数', value: s.ygcTotal, unit: '回' },
    { name: 'YGC平均間隔', value: s.ygcAvgIntervalSec, unit: '秒' },
    { name: 'YGC平均ポーズ', value: s.ygcAvgPauseMs, unit: 'ms' },
    { name: 'FGC回数', value: s.fgcTotal, unit: '回' },
    { name: 'FGC平均ポーズ', value: s.fgcAvgPauseMs, unit: 'ms' },
    { name: 'GCオーバーヘッド', value: s.gcOverheadPercent, unit: '%' },
    { name: 'Metaspace使用率', value: s.metaspaceUtilPercent, unit: '%' },
    { name: 'Old増加傾向', value: s.oldGenTrendMbPerHour, unit: 'MB/時' },
    { name: 'Old増加傾向', value: s.oldGenTrendPctPerHour, unit: '%/時' },
  ];
  return list.filter((x) => x.value !== null && x.value !== undefined);
});
</script>

<template>
  <section class="panel">
    <h2>サマリ統計</h2>
    <div class="stats-grid">
      <div v-for="(item, i) in items" :key="i" class="stat">
        <div class="name">{{ item.name }}</div>
        <div>
          <span class="value">{{ item.value }}</span>
          <span class="unit">{{ item.unit }}</span>
        </div>
      </div>
    </div>
  </section>
</template>
