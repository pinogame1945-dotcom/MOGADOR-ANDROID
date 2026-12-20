# 設計メモ

## 現行（ブラウザ+Termux, display v59）
- Alldocube iPlay60 Pro / Android 15 / Tailscale + SSH (Termux)
- 表示: display.html + state.json（3秒ポーリング）
- 音声: ブラウザ SpeechRecognition ja-JP、常時待受、会話モード切替
- 自分の声の誤拾い対策: 読み上げ中は聞き取り停止、決まり文句フィルタ、重複送信抑制
- 家電: SwitchBot API（資格情報はタブレット内のみ）
- 限界: SET_ALARM権限がなく時計アプリへ直接設定不可、認識セッション切れ、ラグ（ポーリング5秒+思考）

## アプリ化で得るもの
- SET_ALARM / 通知 / フォアグラウンドサービス
- SpeechRecognizer + TextToSpeech 直接利用、エコー抑制
- 常時待受の安定化、再起動後自動復旧

## 制御ルール
- 最新の指揮官の発話を優先、自分の読み上げは無視、重複は1回だけ
- 会話モードOFF: 家電操作と呼びかけのみ反応（会議中対策）
- 表示文と読み上げ文は一致、履歴に残す
- 検証は PASS / FAIL / UNVERIFIED
