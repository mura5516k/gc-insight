async function handle(res) {
  if (!res.ok) {
    let message = `HTTPエラー (${res.status})`;
    try {
      const body = await res.json();
      if (body.error) message = body.error;
    } catch {
      /* JSONでないエラーはそのまま */
    }
    throw new Error(message);
  }
  return res.json();
}

export async function analyze({ content, intervalSeconds, baseDateTime }) {
  const res = await fetch('/api/analyze', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ content, intervalSeconds, baseDateTime }),
  });
  return handle(res);
}

export async function analyzeFile(file, { intervalSeconds, baseDateTime }) {
  const form = new FormData();
  form.append('file', file);
  if (intervalSeconds != null) form.append('intervalSeconds', intervalSeconds);
  if (baseDateTime) form.append('baseDateTime', baseDateTime);
  const res = await fetch('/api/analyze', { method: 'POST', body: form });
  return handle(res);
}

export async function fetchSample(name) {
  const res = await fetch(`/api/samples/${name}`);
  if (!res.ok) throw new Error('サンプルデータの取得に失敗しました。');
  return res.text();
}

export async function fetchConfig() {
  try {
    const res = await fetch('/api/config');
    if (!res.ok) return { summarizeEnabled: false };
    return res.json();
  } catch {
    return { summarizeEnabled: false };
  }
}

export async function summarize(stats, diagnoses) {
  const res = await fetch('/api/summarize', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ stats, diagnoses }),
  });
  return handle(res);
}
