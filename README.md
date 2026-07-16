# gc-insight

jstatの出力を貼り付ける（またはアップロードする）だけで、JVMのヒープ・GC挙動をグラフ化し、
日本語の診断コメントを提示するWebツールです。

![screenshot](docs/screenshot.jpg)
<!-- デモURL: https://xxxx (デプロイ後に記載) -->

## 背景

実運用のJavaシステムでは、`jstat -gc` をcronで定期実行してログに追記し、障害調査のたびに
Excelへ貼り付けてグラフ化する——という運用が今も広く残っています。
Metaspace逼迫やOld領域のリーク調査を何度も経験する中で、
**「cronで追記された生ログをそのまま食わせて、すぐグラフと所見が出るツール」** が欲しくなり作りました。

## 特徴

- **実運用ログをそのまま解析できる**（最大の差別化ポイント）
  - cron追記による**繰り返しヘッダ行**を許容
  - `date`コマンド出力などの**日付行**が混在していれば、タイムスタンプ復元に利用
  - 空行・ゴミ行は読み飛ばしてスキップ行数を表示
  - 列位置固定ではなく**ヘッダ列名で動的マッピング**（CGC/CGCT列が無いJDKにも対応）
- **jstat -gc / -gcutil を自動判別**（`-t` オプションの有無も両対応）
- **日本語のルールベース診断**: 「なぜそう判断したか」の数値根拠を必ず提示
- **Claude APIによる総合診断**（任意。`ANTHROPIC_API_KEY` 設定時のみ有効化）
- **ステートレス設計**: 解析データはサーバに保存されません

## アーキテクチャ

```
gc-insight/
├── core/       Gradleサブプロジェクト（フレームワーク非依存の純Java）
│   ├── parser/     JstatGcParser / JstatGcutilParser / FormatDetector / TimeResolver
│   ├── model/      GcSample / GcTimeSeries / DiagnosisResult / GcStats
│   └── diagnosis/  DiagnosisEngine + Rule実装群（閾値はdiagnosis-rules.ymlに外出し）
├── api/        Spring Boot 3 (REST)
├── frontend/   Vue 3 + Vite + Chart.js（日本語UI）
└── docker-compose.yml
```

- Java 17 / Gradle マルチプロジェクト
- パーサ・診断エンジンは `core` に分離し、JUnit 5で網羅的にテスト（Springに依存しない）
- 時刻決定の優先順位: **(1) データ中の日付行 → (2) Timestamp列＋基準日時 → (3) 取得間隔による相対時間**

## 診断ルール一覧

| code | 条件（デフォルト閾値） | severity |
|---|---|---|
| METASPACE_NEAR_CAP | Metaspace使用率 > 90% | WARN（95%超でCRITICAL） |
| FULL_GC_OCCURRED | 観測中にFGC増分 > 0 | WARN（3回/時以上でCRITICAL） |
| OLD_GEN_LEAK_SUSPECT | Old使用量の線形回帰の傾きが+5MB/h以上かつ相関0.7以上 | WARN |
| YGC_ACCELERATING | YGC平均間隔が観測前半→後半で30%以上短縮 | WARN |
| GC_OVERHEAD_HIGH | GC時間/経過時間 > 5% | WARN（10%超でCRITICAL） |
| LONG_YGC_PAUSE | YGC平均ポーズ > 100ms | INFO |
| SURVIVOR_OVERFLOW_SUSPECT | Survivor使用率90%超のサンプルが6割以上 | INFO |
| HEALTHY | 上記いずれも非該当 | INFO |

閾値は `core/src/main/resources/diagnosis-rules.yml` で調整できます。

## ローカル起動

### 開発モード

```bash
# APIサーバ (http://localhost:8080)
./gradlew :api:bootRun

# フロントエンド (http://localhost:5173 → /api は8080へプロキシ)
cd frontend
npm install
npm run dev
```

### Docker Compose

```bash
./gradlew :api:bootJar
docker compose up --build
# → http://localhost/ を開く
```

Docker Desktop上での起動・nginx経由でのAPI連携（`/api/analyze`等）を含め動作確認済みです。

AI総合診断を有効にする場合は環境変数を設定してから起動します:

```bash
ANTHROPIC_API_KEY=sk-ant-... docker compose up --build
```

### テスト

```bash
./gradlew test
```

## API

```
POST /api/analyze        テキスト解析（JSON: content / intervalSeconds / baseDateTime、またはmultipart: file）
POST /api/summarize      Claude APIによる総合診断（ANTHROPIC_API_KEY設定時のみ。未設定なら404）
GET  /api/samples/{name} デモ用サンプル（healthy / metaspace-pressure / leak-suspect）
GET  /api/config         フロント向け設定（summarizeEnabled）
```

デモ用サンプルは合成データです（`tools/generate-samples.mjs` で生成。繰り返しヘッダ・日付行・
ゴミ行を混ぜて実運用ログを再現しています）。

## 制約と今後

- v1はjstat出力のみ対応。JDK9+統合GCログ（`-Xlog:gc*`）/ JDK8 GCログ（PrintGCDetails）は未対応
- チューニング前後の複数ファイル比較は未対応（v2で対応予定）
- 小数点カンマのロケールは対象外（区切りはタブ/連続スペース両対応）
- 空行・日付行・繰り返しヘッダはスキップ行数に**含めません**（意味を解釈して処理するため）。
  カウントされるのは解析不能なゴミ行のみです
