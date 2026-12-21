# Origin Enhance

[APK ダウンロード / Download APK](https://github.com/niyabebebe/OriginEnhance/releases/latest) · [English](#english)

中国版 vivo X200 Pro で、ホームバーの長押しから「かこって検索」、電源ボタンの長押しから Gemini を呼び出す非公式アプリです。root は不要です。

## 使い方

1. Google アプリと Gemini を設定し、標準アシスタントに Google を選びます。旧 PowerGemini は停止してください。
2. [Shizuku](https://shizuku.rikka.app/) を起動し、Releases の OriginEnhance.apk をインストールします。
3. Origin Enhance で Shizuku の使用を許可し、使いたい機能をオンにします。再起動後は Shizuku を再接続し、各スイッチを確認してください。

| 操作 | 動作 | 初期値（調整範囲） |
|---|---|---|
| 縦画面でホームバー中央を長押し | Google のかこって検索 | 520 ms（350～1200 ms） |
| ロック解除中に電源を長押し | 押したまま Gemini を呼び出し、さらに押し続けると純正電源メニューを表示 | 530 ms（530～1500 ms） |

設定時間は判定のタイミングです。画面表示にはさらに時間がかかります。

### 動作確認と注意点

- 中国版 vivo X200 Pro（V2405A、OriginOS 6、Android 16、PD2405_A_16.1.25.1.W10）で確認しました。入力デバイスや非公開の Google API に依存するため、他機種や更新後の動作は未確認です。
- 検証端末では小Vの電源起動がオンで、Copilot 2種はユーザー0から削除済み、小Vのバックグラウンド動作は制限済みです。アプリはこれらの設定を変更しません。
- 電源由来の小Vサービスを検出すると、押下約527 ms以降にユーザー0の com.vivo.agent 全体を強制停止します。設定時間より早く他の小V処理も終了する場合があります。ガイドが一瞬表示されることがあります。
- 検知中は Shizuku 経由で対象の入力を読み取ります。入力を横取りせず、タッチ座標を保存・送信しません。検索時は Google が画面情報を取得する場合があります。
- 直前3秒以内の再押下、送信前の音量併用、消灯・ロック時は起動対象外です。送信後は取り消せません。緊急SOSの実通報試験は行っていません。問題があれば電源の検知だけをオフにできます。

## English

Origin Enhance adds two long-press shortcuts to the Chinese vivo X200 Pro without root. This is an unofficial project.

1. Set up the Google app and Gemini, select Google as the default assistant and stop any older PowerGemini service.
2. Start [Shizuku](https://shizuku.rikka.app/), install OriginEnhance.apk from Releases and grant Shizuku access in Origin Enhance. Reconnect Shizuku and check both switches after a reboot.
3. Enable either shortcut. Hold the center of the gesture bar in portrait for Circle to Search (520 ms, adjustable from 350 to 1200 ms). With the screen unlocked, hold Power for Gemini (530 ms, adjustable from 530 to 1500 ms). Keep holding for the system power menu. Display latency varies.

Tested on V2405A running OriginOS 6 and Android 16. The test phone had Jovi power activation enabled, two Copilot packages removed for user 0 and Jovi background activity restricted. The app leaves these settings unchanged. Device-specific input and private Google interfaces may change.

**Jovi side effects.** When the power-triggered Jovi service is detected, the app force-stops the entire com.vivo.agent package for user 0 starting around 527 ms. This can interrupt unrelated tasks before your chosen threshold. The guide may flash briefly.

**Input and privacy.** Shizuku reads input events without intercepting them. The app does not store or transmit touch coordinates. Google may access screen content during search. A repeat press within three seconds, volume chords before dispatch, a locked screen or a sleeping display block the request. Later input cannot retract it. Emergency SOS calls were not tested.

## 開発 / Development

配布APKは ECJ、D8、aapt、zipalign、apksigner で作成しました。Gradle設定は参考用で未検証です。署名鍵は含みません。

The published APK was built with ECJ, D8, aapt, zipalign and apksigner. The Gradle configuration is unverified. Signing keys are excluded.

JDK で判定テストを実行 / Run the standalone timing tests with a JDK

~~~sh
javac -d out src/PowerGate.java tests/GateTest.java
java -cp out local.origin.enhance.GateTest
~~~
