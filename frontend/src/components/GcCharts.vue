<script setup>
import { onMounted, onBeforeUnmount, ref, watch } from 'vue';
import {
  Chart,
  LineController,
  BarController,
  LineElement,
  BarElement,
  PointElement,
  CategoryScale,
  LinearScale,
  Filler,
  Legend,
  Tooltip,
} from 'chart.js';

Chart.register(
  LineController, BarController, LineElement, BarElement, PointElement,
  CategoryScale, LinearScale, Filler, Legend, Tooltip,
);

const props = defineProps({ result: { type: Object, required: true } });

const heapCanvas = ref(null);
const metaCanvas = ref(null);
const countCanvas = ref(null);
const timeCanvas = ref(null);
let charts = [];

const COLORS = {
  eden: 'rgba(64, 145, 108, 0.55)',
  survivor: 'rgba(233, 196, 106, 0.65)',
  old: 'rgba(231, 111, 81, 0.55)',
  oldCap: '#8d5b4c',
  metaUsed: '#1a5fb4',
  metaCap: '#9aa7b4',
  ygc: 'rgba(26, 95, 180, 0.75)',
  fgc: 'rgba(208, 52, 44, 0.85)',
  gct: '#5e548e',
};

function destroyAll() {
  charts.forEach((c) => c.destroy());
  charts = [];
}

function baseOptions() {
  return {
    responsive: true,
    maintainAspectRatio: false,
    animation: false,
    interaction: { mode: 'index', intersect: false },
    plugins: { legend: { position: 'bottom' } },
    scales: {
      x: { ticks: { maxTicksLimit: 12, autoSkip: true } },
      y: { beginAtZero: true },
    },
  };
}

/** 累積カウンタ列を時間バケット毎の増分に変換する。 */
function bucketDeltas(labels, cumulative, bucketCount = 40) {
  if (!cumulative) return null;
  const n = labels.length;
  const size = Math.max(1, Math.ceil(n / bucketCount));
  const outLabels = [];
  const outValues = [];
  for (let start = 0; start < n - 1; start += size) {
    const end = Math.min(start + size, n - 1);
    const a = cumulative[start];
    const b = cumulative[end];
    outLabels.push(labels[start]);
    outValues.push(a != null && b != null ? Math.max(0, b - a) : null);
  }
  return { labels: outLabels, values: outValues };
}

function buildHeapChart(r) {
  const s = r.series;
  const isGc = r.format === 'JSTAT_GC';
  const datasets = [];
  if (isGc) {
    datasets.push(
      { label: 'Eden使用量', data: s.edenUsedMb, backgroundColor: COLORS.eden, borderColor: COLORS.eden, fill: true, stack: 'heap', pointRadius: 0, borderWidth: 1 },
      { label: 'Survivor使用量', data: s.survivorUsedMb, backgroundColor: COLORS.survivor, borderColor: COLORS.survivor, fill: true, stack: 'heap', pointRadius: 0, borderWidth: 1 },
      { label: 'Old使用量', data: s.oldUsedMb, backgroundColor: COLORS.old, borderColor: COLORS.old, fill: true, stack: 'heap', pointRadius: 0, borderWidth: 1 },
      { label: 'Old容量', data: s.oldCapacityMb, borderColor: COLORS.oldCap, borderDash: [6, 4], fill: false, pointRadius: 0, borderWidth: 1.5 },
    );
  } else {
    datasets.push(
      { label: 'Eden使用率', data: s.edenPct, borderColor: COLORS.eden, fill: false, pointRadius: 0, borderWidth: 1.5 },
      { label: 'Survivor使用率', data: s.survivorPct, borderColor: COLORS.survivor, fill: false, pointRadius: 0, borderWidth: 1.5 },
      { label: 'Old使用率', data: s.oldPct, borderColor: COLORS.old, fill: false, pointRadius: 0, borderWidth: 1.5 },
    );
  }
  const options = baseOptions();
  if (isGc) {
    options.scales.y.stacked = true;
    options.scales.y.title = { display: true, text: 'MB' };
  } else {
    options.scales.y.max = 100;
    options.scales.y.title = { display: true, text: '%' };
  }
  return new Chart(heapCanvas.value, {
    type: 'line',
    data: { labels: r.labels, datasets },
    options,
  });
}

function buildMetaspaceChart(r) {
  const s = r.series;
  const isGc = r.format === 'JSTAT_GC';
  const datasets = isGc
    ? [
        { label: 'Metaspace使用量', data: s.metaspaceUsedMb, borderColor: COLORS.metaUsed, fill: false, pointRadius: 0, borderWidth: 1.5 },
        { label: 'Metaspace容量', data: s.metaspaceCapacityMb, borderColor: COLORS.metaCap, borderDash: [6, 4], fill: false, pointRadius: 0, borderWidth: 1.5 },
      ]
    : [
        { label: 'Metaspace使用率', data: s.metaspacePct, borderColor: COLORS.metaUsed, fill: false, pointRadius: 0, borderWidth: 1.5 },
      ];
  const options = baseOptions();
  options.scales.y.title = { display: true, text: isGc ? 'MB' : '%' };
  if (!isGc) options.scales.y.max = 100;
  return new Chart(metaCanvas.value, {
    type: 'line',
    data: { labels: r.labels, datasets },
    options,
  });
}

function buildGcCountChart(r) {
  const ygc = bucketDeltas(r.labels, r.series.ygcCount);
  const fgc = bucketDeltas(r.labels, r.series.fgcCount);
  const labels = (ygc ?? fgc)?.labels ?? [];
  const datasets = [];
  if (ygc) datasets.push({ label: 'YGC回数', data: ygc.values, backgroundColor: COLORS.ygc });
  if (fgc) datasets.push({ label: 'FGC回数', data: fgc.values, backgroundColor: COLORS.fgc });
  const options = baseOptions();
  options.scales.y.title = { display: true, text: '回' };
  return new Chart(countCanvas.value, {
    type: 'bar',
    data: { labels, datasets },
    options,
  });
}

function buildGcTimeChart(r) {
  const gct = r.series.gcTimeSec;
  const base = gct?.find((v) => v != null) ?? 0;
  const cumulative = gct?.map((v) => (v == null ? null : Math.round((v - base) * 1000) / 1000));
  const options = baseOptions();
  options.scales.y.title = { display: true, text: '秒' };
  return new Chart(timeCanvas.value, {
    type: 'line',
    data: {
      labels: r.labels,
      datasets: [
        { label: '累積GC時間（観測開始比）', data: cumulative, borderColor: COLORS.gct, fill: false, pointRadius: 0, borderWidth: 1.5 },
      ],
    },
    options,
  });
}

function render() {
  destroyAll();
  const r = props.result;
  if (!r) return;
  charts.push(buildHeapChart(r));
  charts.push(buildMetaspaceChart(r));
  charts.push(buildGcCountChart(r));
  charts.push(buildGcTimeChart(r));
}

onMounted(render);
watch(() => props.result, render);
onBeforeUnmount(destroyAll);
</script>

<template>
  <section class="panel">
    <h2>グラフ</h2>
    <div class="chart-box">
      <h3>{{ result.format === 'JSTAT_GC' ? 'ヒープ推移（積み上げ）' : 'ヒープ使用率推移' }}</h3>
      <div class="chart-wrap"><canvas ref="heapCanvas"></canvas></div>
    </div>
    <div class="chart-box">
      <h3>Metaspace</h3>
      <div class="chart-wrap"><canvas ref="metaCanvas"></canvas></div>
    </div>
    <div class="chart-box">
      <h3>GC頻度（時間バケット毎）</h3>
      <div class="chart-wrap"><canvas ref="countCanvas"></canvas></div>
    </div>
    <div class="chart-box">
      <h3>累積GC時間</h3>
      <div class="chart-wrap"><canvas ref="timeCanvas"></canvas></div>
    </div>
  </section>
</template>
