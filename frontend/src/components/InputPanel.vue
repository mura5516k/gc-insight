<script setup>
import { ref } from 'vue';
import { fetchSample } from '../api.js';

const emit = defineEmits(['analyze']);
defineProps({ loading: Boolean });

const tab = ref('paste');
const content = ref('');
const file = ref(null);
const fileName = ref('');
const intervalSeconds = ref(60);
const baseDateTime = ref('');
const sampleError = ref('');

const MAX_PASTE = 2 * 1024 * 1024;

function onFileChange(e) {
  const f = e.target.files[0];
  file.value = f ?? null;
  fileName.value = f ? f.name : '';
}

async function loadSample(name) {
  sampleError.value = '';
  try {
    content.value = await fetchSample(name);
    tab.value = 'paste';
  } catch (e) {
    sampleError.value = e.message;
  }
}

function submit() {
  emit('analyze', {
    mode: tab.value,
    content: content.value,
    file: file.value,
    intervalSeconds: intervalSeconds.value ? Number(intervalSeconds.value) : null,
    baseDateTime: baseDateTime.value || null,
  });
}
</script>

<template>
  <section class="panel">
    <h2>入力</h2>
    <div class="tabs">
      <button :class="{ active: tab === 'paste' }" @click="tab = 'paste'">貼り付け</button>
      <button :class="{ active: tab === 'file' }" @click="tab = 'file'">ファイル</button>
    </div>

    <div v-if="tab === 'paste'">
      <textarea
        v-model="content"
        class="paste-area"
        :maxlength="MAX_PASTE"
        placeholder="jstat -gc / -gcutil の出力を貼り付けてください（ヘッダ行を含む）。&#10;cronで追記したログ（繰り返しヘッダ・日付行入り）もそのまま解析できます。"
      ></textarea>
    </div>
    <div v-else>
      <input type="file" accept=".txt,.log" @change="onFileChange" />
      <span v-if="fileName" style="margin-left: 8px">{{ fileName }}</span>
      <p style="color: var(--muted); font-size: 12px; margin: 6px 0 0">
        .txt / .log、最大10MB
      </p>
    </div>

    <div class="options-row">
      <div>
        <label>取得間隔（秒）※Timestamp列・日付行が無い場合に使用</label>
        <input v-model="intervalSeconds" type="number" min="1" style="width: 120px" />
      </div>
      <div>
        <label>基準日時（任意）</label>
        <input v-model="baseDateTime" type="datetime-local" step="1" />
      </div>
      <button class="primary" :disabled="loading" @click="submit">
        {{ loading ? '解析中…' : '解析する' }}
      </button>
    </div>

    <div class="samples">
      <span class="label">サンプルデータ:</span>
      <button class="secondary" @click="loadSample('healthy')">健全</button>
      <button class="secondary" @click="loadSample('metaspace-pressure')">Metaspace逼迫</button>
      <button class="secondary" @click="loadSample('leak-suspect')">リーク疑い</button>
    </div>
    <div v-if="sampleError" class="error-box">{{ sampleError }}</div>
  </section>
</template>
