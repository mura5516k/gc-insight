// デモ用サンプルデータ生成スクリプト。
// 実運用のcron追記ログを模した合成jstat出力を api/src/main/resources/samples に生成する。
// 実行: node tools/generate-samples.mjs
import { mkdirSync, writeFileSync } from 'node:fs';
import { dirname, join } from 'node:path';
import { fileURLToPath } from 'node:url';

const root = join(dirname(fileURLToPath(import.meta.url)), '..');
const outDir = join(root, 'api', 'src', 'main', 'resources', 'samples');
mkdirSync(outDir, { recursive: true });

const f1 = (v) => v.toFixed(1);
const f3 = (v) => v.toFixed(3);
const pad = (n) => String(n).padStart(2, '0');
const isoDate = (d) =>
  `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())} ${pad(d.getHours())}:${pad(d.getMinutes())}:${pad(d.getSeconds())}`;

// 疑似乱数（再現性のためシード付き）
function rng(seed) {
  let s = seed;
  return () => {
    s = (s * 1103515245 + 12345) % 2147483648;
    return s / 2147483648;
  };
}

const HEADER_T =
  'Timestamp        S0C         S1C         S0U         S1U          EC           EU           OC           OU          MC         MU       CCSC      CCSU     YGC     YGCT     FGC    FGCT     CGC    CGCT       GCT';
const HEADER =
  '   S0C         S1C         S0U         S1U          EC           EU           OC           OU          MC         MU       CCSC      CCSU     YGC     YGCT     FGC    FGCT     CGC    CGCT       GCT';

function row(state, withTs) {
  const cols = [
    f1(state.s0c), f1(state.s1c), f1(state.s0u), f1(state.s1u),
    f1(state.ec), f1(state.eu), f1(state.oc), f1(state.ou),
    f1(state.mc), f1(state.mu), f1(state.ccsc), f1(state.ccsu),
    String(state.ygc), f3(state.ygct), String(state.fgc), f3(state.fgct),
    String(state.cgc), f3(state.cgct),
    f3(state.ygct + state.fgct + state.cgct),
  ];
  const body = cols.map((c) => c.padStart(11)).join(' ');
  return withTs ? `${f1(state.ts).padStart(12)} ${body}` : body;
}

/**
 * 共通生成器。cronによる時間ブロック追記（date行 + ヘッダ + N行）を模す。
 */
function generate({
  file, seed, blocks, samplesPerBlock, withTs, startDate, dateStyle,
  intervalSec, ygcIntervalSecAt, ouAt, muAt, mc, fgcAt, garbageLines,
}) {
  const rand = rng(seed);
  const state = {
    ts: 3600.0,
    s0c: 32768.0, s1c: 32768.0, s0u: 0.0, s1u: 11264.0,
    ec: 524288.0, eu: 120000.0, oc: 1048576.0, ou: 0,
    mc, mu: 0, ccsc: 16384.0, ccsu: 9216.0,
    ygc: 240, ygct: 2.88, fgc: 0, fgct: 0.0, cgc: 12, cgct: 0.041,
  };
  const lines = [];
  const total = blocks * samplesPerBlock;
  let sinceYgc = 0;
  const monthEn = ['Jan','Feb','Mar','Apr','May','Jun','Jul','Aug','Sep','Oct','Nov','Dec'];
  const dayEn = ['Sun','Mon','Tue','Wed','Thu','Fri','Sat'];

  for (let b = 0; b < blocks; b++) {
    const blockDate = new Date(startDate.getTime() + b * samplesPerBlock * intervalSec * 1000);
    if (dateStyle === 'unix') {
      lines.push(
        `${dayEn[blockDate.getDay()]} ${monthEn[blockDate.getMonth()]} ${blockDate.getDate()} ` +
        `${pad(blockDate.getHours())}:${pad(blockDate.getMinutes())}:${pad(blockDate.getSeconds())} JST ${blockDate.getFullYear()}`);
    } else {
      lines.push(isoDate(blockDate));
    }
    lines.push(withTs ? HEADER_T : HEADER);

    for (let j = 0; j < samplesPerBlock; j++) {
      const i = b * samplesPerBlock + j;
      const progress = i / total;
      const ygcInterval = ygcIntervalSecAt(progress);
      const allocPerSample = (state.ec * 0.95 * intervalSec) / ygcInterval;

      state.eu += allocPerSample * (0.9 + rand() * 0.2);
      sinceYgc += intervalSec;
      if (state.eu > state.ec * 0.93) {
        // Young GC発生
        state.ygc += 1;
        state.ygct += 0.010 + rand() * 0.006;
        state.eu = 15000 + rand() * 30000;
        const surv = 8000 + rand() * 6000;
        if (state.ygc % 2 === 0) { state.s0u = surv; state.s1u = 0.0; }
        else { state.s1u = surv; state.s0u = 0.0; }
        sinceYgc = 0;
      }
      state.ou = ouAt(progress, rand);
      state.mu = muAt(progress, rand);

      const fgcTarget = fgcAt(progress);
      while (state.fgc < fgcTarget) {
        state.fgc += 1;
        state.fgct += 0.28 + rand() * 0.15;
        state.ou = Math.max(150000, state.ou * 0.85);
      }
      if (i % 10 === 9) {
        state.cgc += 2;
        state.cgct += 0.004;
      }

      lines.push(row(state, withTs));
      state.ts += intervalSec;

      // 実運用らしいゴミ行・空行を時々混入させる
      const g = garbageLines.find((x) => x.at === i);
      if (g) lines.push(...g.lines);
    }
    lines.push('');
  }
  writeFileSync(join(outDir, file), lines.join('\n') + '\n', 'utf8');
  console.log(`generated: ${file} (${lines.length} lines)`);
}

// 1) 健全: 6時間、YGC間隔ほぼ一定、Old安定、Metaspace 60%
generate({
  file: 'healthy.txt', seed: 42,
  blocks: 6, samplesPerBlock: 60, withTs: true,
  startDate: new Date(2026, 6, 14, 9, 0, 0), dateStyle: 'iso', intervalSec: 60,
  ygcIntervalSecAt: () => 180,
  ouAt: (p, rand) => 320000 + Math.sin(p * 20) * 4000 + rand() * 2000,
  muAt: (p, rand) => 78600 + rand() * 300,
  mc: 131072.0,
  fgcAt: () => 0,
  garbageLines: [
    { at: 30, lines: ['Picked up JAVA_TOOL_OPTIONS: -Dfile.encoding=UTF-8'] },
    { at: 120, lines: ['', '3720.5 32768.0'] },
    { at: 250, lines: ['Warning: Unable to attach to remote host, retrying...'] },
  ],
});

// 2) Metaspace逼迫: 4時間、MU 87%→98%、終盤にFull GC 3回
generate({
  file: 'metaspace-pressure.txt', seed: 7,
  blocks: 4, samplesPerBlock: 60, withTs: false,
  startDate: new Date(2026, 6, 15, 13, 0, 0), dateStyle: 'unix', intervalSec: 60,
  ygcIntervalSecAt: () => 240,
  ouAt: (p, rand) => 480000 + Math.sin(p * 15) * 8000 + rand() * 3000,
  muAt: (p, rand) => 230000 + p * 26500 + rand() * 200,
  mc: 262144.0,
  fgcAt: (p) => (p > 0.95 ? 3 : p > 0.9 ? 2 : p > 0.85 ? 1 : 0),
  garbageLines: [
    { at: 45, lines: [''] },
    { at: 130, lines: ['error: connection reset by peer'] },
  ],
});

// 3) リーク疑い: 8時間、Old +15MB/h単調増加、YGC間隔が前半→後半で短縮
generate({
  file: 'leak-suspect.txt', seed: 99,
  blocks: 8, samplesPerBlock: 60, withTs: true,
  startDate: new Date(2026, 6, 13, 22, 0, 0), dateStyle: 'iso', intervalSec: 60,
  ygcIntervalSecAt: (p) => (p < 0.5 ? 280 : 120),
  ouAt: (p, rand) => 204800 + p * 8 * 15360 + rand() * 3000, // 15MB/h ≒ 15360KB/h × 8h
  muAt: (p, rand) => 96000 + rand() * 400,
  mc: 163840.0,
  fgcAt: (p) => (p > 0.97 ? 1 : 0),
  garbageLines: [
    { at: 200, lines: ['', 'jstat: could not attach'] },
  ],
});
