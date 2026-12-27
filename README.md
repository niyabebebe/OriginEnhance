# Origin Enhance

[APK ダウンロード / Download APK](https://github.com/niyabebebe/OriginEnhance/releases/latest) · [English](#english)

中国版 vivo X200 Pro（OriginOS 6 / 7）に、ライブ通知、フレーム生成、かこって検索、Gemini、ボタン操作などを足す非公式アプリです。root は不要で、[Shizuku](https://shizuku.rikka.app/) を使います。

**X200 Pro 以外の機種は動作未確認です。よければ、動作したら [Issues](https://github.com/niyabebebe/OriginEnhance/issues) で教えてください。**
機種名と OS のバージョンもあると助かります。0.6.1 からは、Android 16 / 17 の他の vivo・iQOO 機種でも各機能を試せます。端末の設定を大きく変える「通知とバッテリーの一括変更」だけは、確認済みの X200 Pro のビルドに限っています。

## ライブ通知（島あり版）

通話、ナビ、確認コード、届いた通知を、OriginOS 純正の島（Origin Island）にライブ通知として表示します。

- **確認コード**：届いたコードを島に大きく表示し、「コピー」で貼り付けられます
- **通話・ナビ**：進行中の通話や案内を島に表示します
- **通知**：届いた通知を島に表示します。アプリごとにオン・オフできます

音楽の表示は対象外です。

## 2種類の APK

| ファイル | ライブ通知 | パッケージ名 |
|---|---|---|
| OriginEnhance.apk（通常版） | なし | local.origin.enhance |
| OriginEnhance-island.apk（島あり版） | あり | com.autonavi.minimap |

ライブ通知を使うなら島あり版、それ以外は通常版を選んでください。以前の通常版は通常版で、以前の島あり版は島あり版で上書き更新できます。

**島あり版の注意：** OriginOS は決まったパッケージ名のアプリにしか島の表示を許しません。そのため島あり版は、高徳地図（Amap）と同じパッケージ名を使っています。
- 高徳地図が入っている端末には入れられません。使うには高徳地図の削除が必要で、アプリ内のデータも消えます。
- 島あり版を入れている間は、高徳地図を入れられません。アプリストアが高徳地図として更新を表示しても、更新しないでください。
- このアプリは高徳地図や Alibaba とは無関係で、そのコードや素材を含みません。
- 通常版と島あり版は別のアプリとして入ります。両方を同時に使わないでください。

## できること

| 機能 | 内容 |
|---|---|
| ライブ通知（島あり版のみ） | 通話・ナビ・確認コード・通知を島に表示 |
| かこって検索 | 縦画面でホームバー中央を長押し（初期値 520 ms、350～1200 ms） |
| Gemini | ロック解除中に電源を長押し（初期値 530 ms、530～1500 ms）。さらに押し続けると純正電源メニュー |
| 電源2回押し | カメラを起動 |
| 音量2回押し | 割り当てた操作を実行し、元の音量に戻す |
| フレーム生成（実験中） | 選んだゲームの動きを画面側で補間（60→120、45→90）。ゲームを開くとオン、離れるとオフ |
| 右下スワイプ | Origin Player のオン・オフと再登録 |
| 通知とバッテリー | 自動起動・連携起動・ポップアップ・電力の設定をまとめて変更。変更前の値を保存し、復元できます |
| Shizuku の自動開始 | 「接続」を押すと、ユーザー補助で Shizuku の「開始」を代わりに押します（任意） |

## 使い方

1. Google アプリと Gemini を設定し、標準アシスタントに Google を選びます。旧 PowerGemini は停止してください。
2. Shizuku を起動し、Releases の APK をインストールします。
3. Origin Enhance で「Shizuku に接続」を押して使用を許可し、使いたい機能をオンにします。端末の再起動後は、もう一度接続してください。

## 動作確認と注意点

- 確認した端末は中国版 vivo X200 Pro（V2405A）だけです。0.6.0 と 0.6.1 は OriginOS 7（Android 17、PD2405_A_17.2.15.7.W10）で確認しました。OriginOS 6（Android 16、PD2405_A_16.1.25.1.W10）は 0.5.0 までの確認で、0.6.0 以降では試していません。OS の非公開の仕組みに依存するため、他機種や他のビルドの動作は未確認です。
- フレーム生成は実験中です。原神で自動のオン・オフを確認しましたが、長時間の発熱、電池、遅延と、他のゲームは未確認です。ゲームが元の fps（60 または 45）を保てないと、効果が出ないことがあります。
- 電源由来の小Vサービスを検出すると、押下約 527 ms 以降に com.vivo.agent 全体を強制停止します。設定時間より早く、他の小V処理も終了する場合があります。
- 電源の検知は、直前3秒以内の再押下、音量の同時押し、消灯・ロック中を除外します。緊急 SOS の実通報試験は行っていません。問題があれば電源の検知だけをオフにできます。
- 端末の設定を変更する機能があります。変更は自己責任で行い、先に現在の値を保存してください。

## プライバシー

- 検知中は Shizuku 経由でタッチとボタンの入力を読み取ります。入力を横取りせず、座標を保存・送信しません。検索時は Google が画面情報を取得する場合があります。
- 島あり版は、許可すると通知を読み取ります。本文と確認コードは端末内だけで使い、保存も送信もしません。転送ログにはアプリ名と結果だけが残ります。
- アプリはインターネット権限を持ちません。

## English

Origin Enhance is an unofficial utility for the Chinese vivo X200 Pro on OriginOS 6 and 7. It needs [Shizuku](https://shizuku.rikka.app/), not root. The interface is in Japanese.

**Other models are untested. If it works on yours, please let us know in [Issues](https://github.com/niyabebebe/OriginEnhance/issues)**, ideally with the model and OS version. From 0.6.1, other vivo and iQOO phones on Android 16 or 17 can try the features. Only the batch notification and battery settings stay limited to the X200 Pro builds that were checked.

**Two APKs.** `OriginEnhance.apk` is the standard build (`local.origin.enhance`) and updates earlier standard builds in place. `OriginEnhance-island.apk` adds **live notifications**: calls, navigation, one-time codes with a copy button, and other notifications appear on the Origin Island. OriginOS allows island cards only from package names it knows, so the island build uses the package name of Amap, `com.autonavi.minimap`. It cannot be installed alongside Amap: you would have to remove Amap and its data first. Do not accept a store update offered for it as Amap. This project is not affiliated with Amap or Alibaba and contains none of their code or assets. Do not run both builds at once.

**Features.** Circle to Search by holding the gesture bar, Gemini by holding Power, camera by double-pressing Power, actions by double-pressing a volume key (the volume is restored), experimental frame generation for the games you choose (60 to 120 or 45 to 90), an Origin Player corner-swipe switch, batch notification and battery settings with saved values for restore, and optional automatic Shizuku start through an accessibility service.

**Limits.** Tested only on V2405A. Versions 0.6.0 and 0.6.1 were tested on OriginOS 7 (Android 17), build PD2405_A_17.2.15.7.W10; OriginOS 6 (Android 16), build PD2405_A_16.1.25.1.W10, was last tested with 0.5.0. Automatic on/off of frame generation was checked with Genshin Impact only; heat, battery use and input delay were not measured. It relies on private system interfaces that may change. When the power-triggered Jovi service is detected, the app force-stops the entire com.vivo.agent package, which can interrupt unrelated Jovi tasks. Emergency SOS calls were not tested. Some features change device settings; save the current values first.

**Privacy.** Input events are read through Shizuku without interception, and coordinates are never stored or sent. The island build reads notifications if you allow it; their text and codes stay on the device and are not stored. The app has no internet permission.

## 開発 / Development

配布 APK は ECJ、D8、aapt、zipalign、apksigner で作成しました。Gradle 設定（`standard` と `island`）は参考用で未検証です。署名鍵は含みません。

The published APKs were built with ECJ, D8, aapt, zipalign and apksigner. The Gradle configuration (flavors `standard` and `island`) is unverified. Signing keys are excluded.

JDK で判定テストを実行 / Run a standalone timing test with a JDK

~~~sh
javac -d out src/PowerGate.java tests/GateTest.java
java -cp out local.origin.enhance.GateTest
~~~

## ライセンス / License

[GPL-3.0](LICENSE)。かこって検索の起動処理は [MiCTS](https://github.com/parallelcc/MiCTS)（GPL-3.0）を参考にしました。Shizuku API を利用しています。ライブ通知は [Origin Isle](https://github.com/fvhde/origin-isle) に着想を得て独自に書いたもので、そのコードは含みません。

Licensed under GPL-3.0. The Circle to Search call was informed by [MiCTS](https://github.com/parallelcc/MiCTS) (GPL-3.0). Uses the Shizuku API. The live notification feature was inspired by [Origin Isle](https://github.com/fvhde/origin-isle) and written independently; it contains none of its code.