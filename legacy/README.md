# legacy（Termux稼働システムの複製・仕様）
秘密情報・個人情報・会話履歴は含まない。デバイスIDはダミー化済み。

## 構成
- display.html: 表示画面（時計・天気・洗濯・お知らせ・カレンダー月表示・会話モード・常時待受・家電メニュー・履歴・ステータス）
- server.py: タブレット内ローカルサーバー（静的配信、/ask 質問受付、/switchbot 家電、/log 認識ログ、/save-switchbot 資格情報保存）
- switchbot.py: SwitchBot API署名・実行（資格情報は端末内ファイルのみ、ここには含まない）
- listen.py: 旧・端末内音声認識ループ（停止中）
- state.sample.json: 表示状態データ構造サンプル

## 本体通信仕様
- 質問: display -> POST /ask {q} -> inbox.jsonl -> モガドール本体が5秒間隔で取得
- 返事: 本体が state.json の message/history を更新して端末へ配置、読み上げは端末TTS
- 表示更新: 朝7時に天気・洗濯・お知らせ・カレンダー（2アカウント）を更新、声なし
- 家電: display -> POST /switchbot -> SwitchBot公式API（IR: ライト/ライト2/扇風機/エアコン）

## 起動・依存
- Termux + Termux:API/Boot、Tailscale、SSH。起動時に sshd と server.py 自動開始
- Python標準ライブラリのみ

## 全機能一覧
表示、会話モード、常時待受、音声認識・読み上げ、自分の声フィルタ、重複抑制、家電操作、履歴、ステータス、アニメーション、カレンダー更新、予定追加・キャンセル（本体経由）、通知、朝の表示更新、操作チャネル連携、音声アラーム
