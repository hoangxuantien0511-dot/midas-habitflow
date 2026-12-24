# HabitFlow — MIDAS Studio Android Engineer Test

HabitFlow là ứng dụng habit tracker cho người dùng Mỹ 18–30 tuổi, được xây dựng cho bài test **MIDAS Studio Android Engineer Test**. Sản phẩm theo hướng "tiny wins, low-guilt" và sẵn sàng cho UA test qua TikTok Ads với monetization hybrid IAA + IAP (mock paywall).

- **Package:** `com.midas.habitflow`
- **GitHub repo (public):** https://github.com/hoangxuantien0511-dot/midas-habitflow — nhánh `main` (commit kiểm chứng push ban đầu `fd60038`; commit hiện hành sau nâng cấp toolchain + docs: `fa2192e`, lịch sử đầy đủ trên GitHub)
- **Trạng thái:** Phase 5 — Release & Submission: APK, README và product notes đã sẵn sàng; đã cộng thêm **Playful bento editorial redesign** (nền off-white ấm, card pastel phẳng không viền/shadow, số poster cỡ lớn, sticker/stamp xoay nhẹ, CTA pill đen, tab bar tối giản) thay cho Neo-brutalist, **UI Polish Pass (Option A)**, **launcher icon thiết kế lại** (adaptive icon nhiều lớp), **Ads Giai đoạn A + B** (UMP consent gate, Remote Config cache, debug overrides — `docs/ADS_PLAN.md` §13–§14), lần **chắt lọc placement theo hướng Mixora** (bỏ banner Home/Insights + native Insights; thay bằng **native collapsible `home_collapse`** với strip dưới bottom nav ở Home + thẻ lớn overlay — `docs/ADS_PLAN.md` §15) và **Ads Giai đoạn C** (app open, in-app interstitial, rewarded, gap gate 3 chiều, cờ RC theo từng vị trí, splash interstitial — `docs/ADS_PLAN.md` §16), cùng **Language screen giống Mixora + runtime i18n 18 ngôn ngữ** (RTL Arabic), **FAB `+ New habit` thu gọn khi cuộn** và bản sửa ngân sách consent của launch interstitial (4000 → 7000ms, `docs/ADS_PLAN.md` §17), và **giữ native Home ad khi chuyển tab Today ↔ Insights ↔ Settings** (`docs/ADS_PLAN.md` §18), và **nhắc nhở hằng ngày theo habit** (local notification theo giờ địa phương, timezone-safe, không cần server — `docs/PROGRESS.md` §27). **Đã push GitHub public** (2026-12-24, `docs/PROGRESS.md` §29); **chưa cấp quyền Firebase Viewer cho evaluator / chưa gửi email nộp bài** — đang chờ email Google của evaluator và PO duyệt nội dung email. Đã kiểm chứng **Firebase thật** (project `habitflow-4c968`): build với `app/google-services.json` thật (gitignored), Remote Config 30 key đã publish và `remote_config_fetched success=true source=firebase` — chi tiết `docs/PROGRESS.md` §28. **Cập nhật 2026-12-24 (đã push GitHub `main`, commit docs `fa2192e`):** toàn bộ dependency đã chuyển sang **Gradle version catalog** [`gradle/libs.versions.toml`](gradle/libs.versions.toml) và nâng lên bản mới nhất (Gradle `9.9.4`, AGP `9.5.3` built-in Kotlin, Kotlin/Compose plugin `2.5.0`, KSP `2.3.16`, Hilt `2.61`, Compose BOM `2026.12.00`, Room `2.8.5`, Firebase BoM `35.3.0`, Unity Ads `4.22.0`…); build sạch + test xanh + APK mới — chi tiết `docs/PROGRESS.md` §30.
- **Deadline nộp bài:** 12h00 ngày 26/12/2026.
- **APK bản nộp:** [`dist/habitflow-debug.apk`](dist/habitflow-debug.apk) — 27,738,761 bytes (~26.5 MiB), SHA-256 `4ec43b83592b104f89670177dc0a1370a281b4eaa77024ab4953ea1b3fd90168` (lưu trong [`dist/habitflow-debug.apk.sha256`](dist/habitflow-debug.apk.sha256)).
- **Product notes:** [`docs/PRODUCT_NOTES.md`](docs/PRODUCT_NOTES.md) — ý tưởng, tính năng, monetization, A/B testing & monitoring.

## Tính năng

| Nhóm | Tính năng |
|---|---|
| Onboarding | 3 bước (goal → chọn habit nhanh → ready/ready-plan) + Skip; minh họa riêng từng bước (Canvas), chuyển bước slide/fade, progress dots động; lưu trạng thái hoàn tất |
| Core loop | Tạo habit (dialog có preview + chọn icon/color, validate trùng/tên trống, giới hạn 3 habit miễn phí), check-in/undo hằng ngày với celebration (confetti + check bounce + haptic), 2 card bento `DAILY GOAL` (số poster `done/total`) và `STREAK` (số ngày + stamp `KEEP GOING`), chip `Timezone-safe streak`, 7-day strip, streak hiển thị theo timezone người dùng |
| Quản lý habit | Habit detail (hero theo màu habit, stats, lịch sử/calendar tô theo màu habit, ghi chú "Streaks follow your local timezone — even when you travel."), đổi icon & màu, rename, archive, delete |
| Cá nhân hóa | 8 màu × 12 icon (Canvas tự vẽ, không thêm dependency `material-icons-extended`), gợi ý icon/màu theo tên habit, lưu trong cột nullable `iconKey`/`colorKey` sẵn có (không cần migration) |
| Nhắc nhở | Nhắc nhở hằng ngày cho từng habit theo giờ địa phương (timezone-safe, không cần server): bật/tắt trong Habit detail, chọn giờ bằng Material3 `TimePicker`, xin quyền thông báo Android 13+; notification có tên habit + streak ("Keep your {0}-day streak going — tap to check in." / "A tiny win is waiting — tap to check in."), tap mở thẳng Habit detail; bỏ qua nếu đã check-in hôm nay; tự hẹn lại ngày kế tiếp; reschedule khi reboot/đổi giờ/đổi timezone; Settings → `Notifications` mở cài đặt thông báo hệ thống |
| Khác | Insights (completion 7 ngày, tổng check-in, top habit, biểu đồ bar animate, empty state có minh họa); Settings (plan, refresh remote config, reset onboarding, reset demo entitlement, debug status); **Language screen giống Mixora** (first run chọn ngôn ngữ trước onboarding, đổi lại trong Settings → Language) với **18 ngôn ngữ** (mặc định thiết bị + English, Español, Deutsch, Português, हिन्दी, Tiếng Việt, العربية, Français, Bahasa Indonesia, Filipino, ไทย, 中文, 日本語, 한국어, Italiano, Nederlands, Türkçe), RTL cho Arabic, đổi ngôn ngữ tức thời không cần restart; FAB **`+ New habit`** nổi góc dưới-phải, thu gọn thành nút tròn khi cuộn và giãn lại khi đứng yên |
| Launcher icon | Adaptive icon nhiều lớp PNG (nền gradient pine → teal, đỉnh đồi mint, vòng cung mint 270°, dấu check trắng có bóng, chấm sun amber) + lớp `monochrome` vector cho themed icons; render lại bằng `java tools/icon/IconGen.java app/src/main/res` |
| Paywall mock | `HabitFlow Pro` với hero bento Lilac + minh họa landscape phẳng + stamp `PRO`, Weekly `$4.99/week` và Annual `$29.99/year` (badge "Best value · Save 88%" tính động từ giá), gói đang chọn được highlight; placements `habit_limit`, `home_header`, `settings`, `soft_prompt`, `onboarding_offer`; "Simulate purchase" (mock, không dùng Play Billing), mô phỏng processing, cancel, restore; disclaimer "Demo only. No payment or subscription." |
| Ads | GMA Next-Gen SDK 1.7.0 + Preloading API, UMP consent gate (`user-messaging-platform:4.0.0`), AdMob **test** IDs, **launch interstitial hiện trên splash** (chờ `LaunchSplashScreen` tới khi ad đóng/skip; kể cả lần đầu `interstitial_on_first_launch=true`), **app open** khi warm resume (TTL 4h, bỏ qua foreground đầu tiên), **in-app interstitial** sau khi đóng paywall không mua, **rewarded** opt-in trong dialog `Free slots full` (`Watch video · +1 slot`, tối đa 1 slot/ngày), **native collapsible `home_collapse`** (strip dưới bottom nav ở cả 3 tab Today/Insights/Settings + thẻ lớn overlay; giữ nguyên cùng ad khi chuyển tab — không destroy/reload; thu nhỏ không reload; rời nhóm tab hoặc background mới destroy; landscape dùng strip); **gap gate 3 chiều** mặc định inter↔inter 30s, open↔open 7s, inter↔open 7s (DataStore + mirror in-memory), chặn chuỗi ad `after_ad_click`/`after_rewarded`, `FullScreenGate` 1 ad toàn màn hình/lúc; router đa mạng (`admob`, `unity`), timeout 8000ms; **không có ad** ở Insights/Settings/Habit detail |
| Firebase | Remote Config 30 key bật/tắt **từng vị trí** (launch, in-app, app open, rewarded, native Home, ads tổng) + gap/paywall/limit/experiment + Analytics event taxonomy (`ad_paid`, `ad_reward_earned`, `reward_granted`, …); **dev fallback** tự động khi thiếu `google-services.json` |

## Kiến trúc & công nghệ

- **Stack:** Kotlin 2.5.0, Jetpack Compose (BOM 2026.12.00) + Material 3, MVVM + Clean Architecture, Hilt 2.61, Room 2.8.5, DataStore 1.3.0, Coroutines/Flow/StateFlow 1.11.0; mọi version quản lý tập trung tại [`gradle/libs.versions.toml`](gradle/libs.versions.toml) (Gradle version catalog, alias `libs.*`).
- **SDK:** AGP 9.5.3 (built-in Kotlin, bỏ plugin `org.jetbrains.kotlin.android`), Gradle 9.9.4, `compileSdk 37` + `compileSdkMinor 1` (API 37.1 do Compose 1.13.1 yêu cầu), `targetSdk 37`, `minSdk 26`, `versionCode 1`, `versionName "1.0"`; **Gradle Groovy DSL** (`settings.gradle`, `app/build.gradle` — không dùng `.kts`/Kotlin DSL); GMA Next-Gen `ads-mobile-sdk:1.7.0`, UMP `4.0.0`, Unity Ads `4.22.0` (tùy chọn), Firebase BoM `35.3.0` (chỉ bật khi có `app/google-services.json`).
- **Module đơn** `app` với ranh giới package rõ ràng:
  - `core/` — design system (theme light/dark), time provider (broadcast đổi timezone/midnight ticker), `i18n/` (`AppLanguage` 18 ngôn ngữ, `AppStrings` nạp `assets/i18n/<code>.json`, `tr(...)`/`LocalStrings`, `localizedMessage`)
  - `domain/` — model, repository interfaces, use case, `StreakCalculator` + `TravelReconciler` (pure Kotlin), `reminder/` (`ReminderSchedule` tính giờ nhắc theo local wall-clock/DST, `ReminderScheduler`)
  - `data/` — Room (`habitflow.db`, schema v2 với `MIGRATION_1_2` thêm cột `reminderMinuteOfDay`), DataStore (preferences, paywall), Firebase adapters (Remote Config, Analytics), dev fallbacks
  - `ads/` — `AdsInitializer`/`AdConsent` (UMP), `LaunchAdCoordinator`, `AdNetworkRouter`, `GmaInterstitialSource`, `UnityInterstitialSource`, `AdGapGate`, `FullScreenGate`, `AppOpenAdCoordinator`/`GmaAppOpenSource`, `InAppInterstitialCoordinator`, `RewardedAdCoordinator`/`GmaRewardedSource`, `HomeCollapseAdViewModel`/`GmaNativeSource`/`NativeAdPolicy`, `HomeCollapseAdSlot` (thẻ lớn + strip), `AdWaterfall`, `AdUnitCatalog`, `RemoteConfigCache`/`DebugAdOverrides`
  - `feature/` — language, onboarding, home, habit detail, insights, settings, paywall (mỗi feature có ViewModel + UI state `StateFlow`/`stateIn(WhileSubscribed(5000))`)
  - `reminder/` — `AlarmReminderScheduler` (`AlarmManager.setAndAllowWhileIdle`, inexact, không cần `SCHEDULE_EXACT_ALARM`), `ReminderReceiver` (bỏ qua nếu đã check-in hôm nay, hiện notification rồi hẹn lại ngày kế tiếp), `ReminderRescheduleReceiver` (BOOT_COMPLETED / TIME_SET / TIMEZONE_CHANGED / MY_PACKAGE_REPLACED), `ReminderNotifier` (channel `habit_reminders`, icon `ic_notification`, tap mở Habit detail)
  - `navigation/` — `HabitFlowRoot` (Compose Navigation, bottom nav Today/Insights/Settings, `LaunchSplashScreen` gate cho launch ad, gate first-run Language → Onboarding, deep link từ notification → `habit/{id}`)
- Một Activity duy nhất (`MainActivity`); `HabitFlowApp` khởi tạo MobileAds trên background thread.

### Timezone-aware streak (điểm khác biệt cốt lõi)

- Mỗi check-in lưu `Instant` + `localDate` theo timezone thiết bị + `zoneId` + `utcOffsetSeconds`; **không** dùng UTC epoch day làm "ngày".
- "Hôm nay" và trạng thái checked-in tính theo timezone hiện tại; UI tự cập nhật khi hệ thống đổi timezone.
- Bay về phía đông qua đổi ngày: ghi bridge cho ngày không tồn tại — không tăng streak, không phá streak. Bay về phía tây (ngày lặp lại): không mất streak, không cộng trùng ngày. Ngày bỏ lỡ thật sự phá streak.
- Chi tiết thuật toán + test cases: [`docs/TIMEZONE_STRATEGY.md`](docs/TIMEZONE_STRATEGY.md). Đã kiểm chứng thủ công Honolulu ↔ Kiritimati trên emulator (xem `docs/PROGRESS.md` §14).

### Monetization, ads & Firebase

- Chi tiết paywall, ads placement, router đa mạng, Remote Config keys: [`docs/MONETIZATION.md`](docs/MONETIZATION.md).
- Event taxonomy + KPIs: [`docs/ANALYTICS.md`](docs/ANALYTICS.md); kế hoạch A/B test: [`docs/AB_TESTING.md`](docs/AB_TESTING.md).
- **Repo không chứa `google-services.json`.** Khi thiếu file này, app chạy bằng local/default flags + analytics logger nội bộ (dev fallback) và Settings hiển thị "Dev fallback (local flags)". Khi đặt `app/google-services.json` thật (đã gitignore), plugin Google Services bật và app dùng Firebase Remote Config/Analytics thật. Không âm thầm giả lập Firebase. **Đã kiểm chứng 2026-12-24** với project `habitflow-4c968` (30 key Remote Config publish từ `tools/firebase/remote_config_template.json`): build tạo resource `google_app_id`/`project_id`, `Firebase.remoteConfig` fetch/activate thành công (`remote_config_fetched success=true, source=firebase`), `Firebase.analytics` khởi tạo (`FA: App measurement initialized`); chi tiết `docs/PROGRESS.md` §28 và [`docs/FIREBASE_SETUP.md`](docs/FIREBASE_SETUP.md).
- **UMP consent (Giai đoạn A, 2026-12-23):** `user-messaging-platform:4.0.0` là cổng bắt buộc cho mọi ad request; `AdsInitializer` xử lý `requestConsentInfoUpdate` → `loadAndShowConsentFormIfRequired` → init GMA (thread nền) → ALLOWED khi `canRequestAds()`; Settings có hàng `Privacy options` khi UMP yêu cầu; debug build có `Ads debug` (override flags trên máy) và `-PumpDebugEea=true` để test form EEA (không dùng cho bản nộp).
- **Home collapse ad (2026-12-23, cập nhật 2026-12-24 — chắt lọc theo hướng Mixora):** strip nằm trong `Scaffold.bottomBar` **dưới bottom nav** và hiển thị ở **cả 3 tab** Today/Insights/Settings (cùng một `NativeAd`, không reload khi đổi tab) nên bottom nav dịch lên nhường chỗ; ở Home, thẻ lớn overlay (bám đáy, rộng tối đa 620dp) mở theo template `NativeCollapseAd` của Mixora — media 16:9, icon, badge "Ad" vàng, headline/body, CTA pill lilac, nút chevron thu nhỏ — bấm thu nhỏ trượt xuống thành strip cùng ad (không reload). Rời nhóm tab (Habit detail/Paywall/Language) hoặc app xuống background → destroy ad; quay lại → load mới (waterfall `admob_native_unit_ids`, trống → test native ID; `native_home_enabled=true`, `native_home_reload_gap_sec=0`, `ad_load_timeout_ms=5000`). Landscape: thẻ lớn bị bỏ qua, strip hiển thị dạng thu nhỏ; xoay dọc lại mở thẻ lớn với cùng ad. Banner Home/Insights và native Insights của Giai đoạn A/B đã bị xoá.
- **Ads Giai đoạn C (2026-12-24 — học từ Mixora + đối thủ):** 5 vị trí, mỗi vị trí có cờ RC riêng: `launch` (interstitial trên splash), `in_app` (đóng paywall không mua), `app_open` (warm resume), `extra_habit_slot` (rewarded opt-in khi hết free slot), `home_collapse` (native Home). Gap 3 chiều: `inter_ad_gap_sec=30`, `open_ad_gap_sec=7`, `open_ad_inter_ad_gap_sec=7`; `after_ad_click`/`after_rewarded` chặn chuỗi app open; `FullScreenGate` chặn 2 ad toàn màn hình cùng lúc. Rewarded cấp tối đa **1 bonus habit slot/ngày** (DataStore theo `localDate`). `LaunchSplashScreen` giữ splash tới khi `LaunchAdCoordinator.launchGateDone` nên interstitial thấy rõ khi mở app. `Ads debug` trong Settings (debug only) có toggle cho từng vị trí. Chi tiết + nguồn nghiên cứu đối thủ: `docs/ADS_PLAN.md` §16.
- **AdMob test IDs** (công khai, không phải secret): app `ca-app-pub-3940256099942544~3347511713`, interstitial `ca-app-pub-3940256099942544/1033173712`, native `ca-app-pub-3940256099942544/2247696110`, app open `ca-app-pub-3940256099942544/9257395921`, rewarded `ca-app-pub-3940256099942544/5224354917`. Unity Ads chỉ được cấu hình khi truyền `unity_game_id`/`unity_interstitial_placement_id` (Gradle property hoặc Remote Config), mặc định trống → bỏ qua an toàn.

## Build & test

Yêu cầu: **JDK 17** (không dùng Java 11 mặc định trên PATH của máy hiện tại), Android SDK với `compileSdk 37` (platform 37.1), biến môi trường `ANDROID_HOME`.

```bash
# Git Bash trên Windows
export JAVA_HOME="/c/Users/tienh/scoop/apps/temurin17-jdk/current"
export PATH="$JAVA_HOME/bin:$PATH"
export ANDROID_HOME="/c/Users/tienh/AppData/Local/Android/Sdk"

./gradlew assembleDebug              # APK debug → app/build/outputs/apk/debug/app-debug.apk
./gradlew testDebugUnitTest          # 227 unit tests
./gradlew lintDebug                  # 0 error, 6 warning (+2 hint)
./gradlew connectedDebugAndroidTest  # 13 instrumented tests, cần emulator/device (Pixel_4 / emulator-5554)
./gradlew assembleDebug -PumpDebugEea=true  # (tùy chọn, debug-only) bật ConsentDebugSettings EEA để thấy form UMP; không dùng cho bản nộp
```

- Nếu `./gradlew clean` fail trên Windows do file trong `build/` bị khoá, chạy `./gradlew --stop` rồi `./gradlew clean`.
- `connectedDebugAndroidTest` sẽ cài bản test và gỡ app sau khi chạy; cài lại bản nộp bằng `adb install -r dist/habitflow-debug.apk`.
- **Clone sạch** (thiếu `local.properties`, `google-services.json`, `factory/`, PDF) vẫn build được. Đã thử lại sau nâng cấp toolchain từ clone sạch của commit local `fe86ccd` (JDK 17 + `ANDROID_HOME`, `./gradlew testDebugUnitTest assembleDebug --console=plain`) → **BUILD SUCCESSFUL in 1m 21s**, **227 unit test pass**, APK dev fallback **27,736,657 bytes** (không gọi Firebase thật); bản `dist/habitflow-debug.apk` (**27,738,761 bytes**) là bản build kèm `google-services.json` thật. Lần clone sạch trên GitHub trước nâng cấp (commit `fd60038`) cũng đã pass 227 test — xem `docs/PROGRESS.md` §29 và §30.
- Script tiện ích kiểm tra thủ công trên emulator: `adb shell cmd alarm set-timezone Pacific/Kiritimati`, `adb shell cmd connectivity airplane-mode enable`, `adb shell cmd uimode night yes`, `adb shell settings put system font_scale 2.0`.

### Kết quả kiểm chứng (2026-12-24, build sạch từ `clean` trên cây code cuối)

| Kiểm tra | Kết quả |
|---|---|
| `./gradlew testDebugUnitTest` | **227 pass, 0 failed** (216 cũ + `ReminderScheduleTest` 6 + `SetHabitReminderUseCaseTest` 5) |
| `./gradlew connectedDebugAndroidTest` | **13 pass, 0 failed** trên Pixel_4 API 37 (Room 5, DataStore 6, `HabitFlowMigrationTest` 1 — migration 1→2 giữ nguyên habit cũ và thêm cột `reminderMinuteOfDay` nullable, Compose UI flow chính 1) |
| `./gradlew lintDebug` | **0 error, 6 warning, 2 hint** (8 issue): `ConfigurationScreenWidthHeight` ×3, `DataExtractionRules`, `ObsoleteSdkInt` cho `mipmap-anydpi-v26` do minSdk 26, `UnusedResources` cho `remote_config_defaults.xml`; hint `AutoboxingStateCreation` ×2; không còn `NewerVersionAvailable` |
| `./gradlew assembleDebug` | BUILD SUCCESSFUL (có `app/google-services.json` thật của project `habitflow-4c968`); APK 27,738,761 bytes; SHA-256 `4ec43b83592b104f89670177dc0a1370a281b4eaa77024ab4953ea1b3fd90168` khớp `dist/habitflow-debug.apk.sha256` |
| Nâng cấp toolchain + Gradle version catalog (2026-12-24) | Clean build (`clean testDebugUnitTest connectedDebugAndroidTest lintDebug assembleDebug --console=plain`): **BUILD SUCCESSFUL in 1m 42s** (99 tasks); 227 unit pass, 13 connected pass trên Pixel_4 API 37; lint 0 error/6 warning/2 hint; Gradle `9.9.4`, AGP `9.5.3`, Kotlin `2.5.0`, Hilt `2.61`, Compose BOM `2026.12.00`, Room `2.8.5`, Firebase BoM `35.3.0`, Unity Ads `4.22.0` — catalog `gradle/libs.versions.toml`. Manual trên emulator với APK mới + Firebase thật: cold launch 3962ms, `FA: App measurement initialized 199009`, `remote_config_fetched success=true updated=true source=firebase`, launch interstitial `ad_loaded` 2936ms → `ad_impression`/`ad_paid`, Language 18 ngôn ngữ → onboarding → Home native `home_collapse` `ad_loaded` 1232ms → `ad_impression`/`ad_paid`, strip giữ nguyên khi sang Insights, tạo habit `Drink water` + check-in `1/1` / `1-day streak`; clone sạch commit `fe86ccd` (không `google-services.json`/`local.properties`): `testDebugUnitTest assembleDebug` **BUILD SUCCESSFUL in 1m 21s**, 227 unit pass, APK dev fallback 27,736,657 bytes. Chi tiết `docs/PROGRESS.md` §30 |
| Firebase thật (manual + logcat, 2026-12-24) | Cài APK lên Pixel_4, `pm clear` → cold launch 4340ms → `app_open` → `consent_info_updated` → **`remote_config_fetched params={success=true, updated=true, source=firebase}`** (lúc 16:00:53, sau khi Remote Config 30 key publish) → `ad_impression` launch interstitial; log `FA: App measurement initialized, version: 199009`; file DataStore `FirebaseHeartBeat…` xuất hiện; `app/build/generated/res/processDebugGoogleServices/values/values.xml` có `google_app_id`, `project_id`, `google_api_key`. Chi tiết `docs/PROGRESS.md` §28 |
| Nhắc nhở hằng ngày theo habit (manual, 2026-12-24) | Bật reminder trong Habit detail (English) → notification tới giờ kèm tên habit + body; đổi giờ → lưu đúng; đã check-in hôm nay → không nhắc; Settings → `Notifications` mở cài đặt thông báo hệ thống; đổi ngôn ngữ sang Tiếng Việt → notification và màn hình vi; archive habit → alarm bị huỷ; kill process (giữ alarm) → notification vẫn nổ đúng giờ và tap vào mở thẳng Habit detail từ cold start; đổi timezone Bangkok ↔ Los Angeles → alarm được đặt lại đúng giờ địa phương mới; từ chối quyền thông báo → dialog hệ thống → `Don’t allow` → snackbar "Notifications are off…", switch vẫn OFF, không tạo alarm; streak 1 ngày (check-in 23/12 bằng timezone Honolulu rồi về Bangkok 24/12) → notification `Keep your 1-day streak going — tap to check in.`; reboot (`BOOT_COMPLETED` → `ReminderRescheduleReceiver` đặt lại alarm, notification nổ 15:03:12 sau reboot khi app không mở). Chi tiết `docs/PROGRESS.md` §27 |
| Giữ native Home ad khi đổi tab (manual, 2026-12-24) | Home: native `home_collapse` load (1 `ad_requested`/`ad_loaded`/`ad_impression`/`ad_paid`) → thẻ lớn → `Minimize ad` → strip dưới bottom nav → tab **Insights**: strip vẫn còn nguyên → tab **Settings**: strip vẫn còn nguyên → tab **Today**: strip vẫn còn nguyên, không shimmer, không mở lại thẻ lớn; cả phiên chỉ **1** request/load cho `home_collapse`. Chi tiết `docs/PROGRESS.md` §26 |
| Language screen + i18n + FAB + launch interstitial (manual, 2026-12-24) | Fresh data + `dist` APK: cold launch 2673ms → `consent_info_updated` → `ad_requested launch` → `ad_loaded` 3224ms → `ad_impression`/`ad_paid` → AdMob test interstitial trên splash → `Choose your language` → `Tiếng Việt` → `Start now` → onboarding vi → Home vi (`Hôm nay`, `Thử Pro`, `MỤC TIÊU HÀNG NGÀY`, `CHUỖI NGÀY`, `Chuỗi ngày an toàn múi giờ`) → native `home_collapse` + validator test → thu nhỏ strip dưới bottom nav → FAB pill `Thói quen mới` → dialog tạo habit vi; Settings → `Ngôn ngữ`: `Ngôn ngữ mặc định`/`Ngôn ngữ thiết bị`, `Vietnamese` chọn sẵn, nút `Áp dụng`; trước đó: đổi `English` ↔ vi ↔ `العربية` tức thời, RTL Settings/Home, FAB pill ↔ tròn khi cuộn ↔ pill khi dừng, RTL lật góc dưới-trái. Chi tiết `docs/PROGRESS.md` §25 |
| Ads Giai đoạn C — app open, in-app interstitial, rewarded, gap, cờ theo vị trí, splash (manual, 2026-12-24) | Fresh data → cold start: launch interstitial hiện **trên splash** (`ad_loaded` ~2.1–3.1s) → đóng → `ad_skipped app_open gap`; onboarding Skip → Home + native `home_collapse`; tạo 3 habit → habit 4 mở `Free slots full` → `Watch video · +1 slot` → AdMob test rewarded → `ad_reward_earned` + `reward_granted` → habit 4 được tạo → `ad_skipped app_open after_rewarded`; background 9s → resume hiện app open test ad → đóng → `gap` + reload 1302ms; đóng paywall không mua → in-app interstitial → đóng → `gap`; gap open→inter 7s, inter→open 7s, inter→inter 30s (`not_ready` → preload 1351ms → `gap`); Settings 6 toggle theo vị trí; tắt `App open ad` → `disabled`, bật lại → `ad_impression app_open`; airplane → `offline`. Chi tiết `docs/PROGRESS.md` §24 |
| Home collapse ad — hướng Mixora (manual, 2026-12-23) | Fresh data → onboarding → Skip → interstitial → thẻ native lớn overlay (validator AdMob test "No implementation issues found") → `Minimize ad` → trượt xuống strip dưới bottom nav (Today/Insights/Settings dịch lên) → Insights không có ad → quay lại Home load thẻ lớn mới → `Ads debug` (2 toggle + `Use Remote Config values`), tắt `Native on Home` → `ad_skipped disabled` + ẩn strip, Pro → ẩn ad → xoay ngang hiện strip cùng ad, xoay dọc lại mở thẻ lớn không reload → dark mode reload OK; cài `dist/habitflow-debug.apk`: cold launch 3049ms, interstitial, thẻ lớn Home → thu nhỏ strip dưới nav. Chi tiết `docs/PROGRESS.md` §23 |
| Ads Giai đoạn B — Native Insights (manual, 2026-12-23) | Insights load `insights_native` (1 request, không tốn request banner trước đó) → card native hiện + validator AdMob test "No implementation issues found" → `ad_loaded` → `ad_impression` → `ad_paid`; tắt `Native on Insights` → `ad_skipped disabled` + fallback `insights_banner`; bật lại → native thay banner; Pro → ẩn toàn bộ; xoay ngang reload OK; dark mode CTA tương phản đúng; bấm CTA → `ad_clicked`; rời màn dừng load, vào lại giữ ad cũ (TTL 30 phút). Chi tiết `docs/PROGRESS.md` §22 |
| Ads Giai đoạn A (manual, 2026-12-23) | Dev fallback: UMP consent log → launch interstitial (load 1947/1263ms) → Home banner `ad_loaded` 1007/890/1065ms + `ad_impression` + `ad_paid` → Insights banner 772ms; `Ads debug` tắt banner Home → `ad_skipped home_banner disabled`; Pro → `ad_skipped … premium`; airplane → `offline`; xoay ngang reload 915ms; EEA build (`-PumpDebugEea=true`) form consent + Settings `Privacy options` → form → banner load |
| Playful bento editorial redesign (manual, 2026-12-23) | Fresh data (`pm clear`) → onboarding 3 bước (nền Butter/Mint/Lilac, minh họa phẳng) → AdMob test interstitial hiện → đóng → Home (2 card `DAILY GOAL`/`STREAK` số poster, stamp `KEEP GOING`, chip `Timezone-safe streak`, `Last 7 days`, grid 2 cột) → check-in `Drink water` → "1-day streak" + `DONE TODAY` + `Longest active: 1d` → Habit detail (hero Sky, 3 stat Butter/Peach/Sky, calendar tô màu habit, `Undo today's check-in`) → Insights (`7%`, `1`, chart bar Lilac/Butter) → Settings → Paywall (hero Lilac, stamp `PRO`, `Best value · Save 88%`) → `Simulate purchase` → `Pro demo`; dark mode Home + Habit detail; cài `dist/habitflow-debug.apk` → cold launch 2747ms OK |
| Neo-brutalist sticker redesign (manual, 2026-12-23) | Fresh data (`pm clear`) → onboarding 3 bước (goal/habit chips, ReadyStep card, Back/Continue) → AdMob test interstitial hiện → đóng → Home 0/1 (hero lime, starburst GO, Last 7 days, sticker "1 habit"); check-in → confetti + "1/1 All done!" + "YAY!" + "1-day streak" + nền lime; `Try Pro` → paywall (scrim rõ chữ, `Best value · Save 88%`) → `Simulate purchase` → `Pro demo`; Insights, Settings, Create habit dialog; dark mode Home + Habit detail; cài `dist/habitflow-debug.apk` → cold launch 3166ms OK |
| Ads sau khi sửa timeout/first-launch | Fresh data (`pm clear`) → Skip onboarding → interstitial AdMob test hiện sau ~4.2s (`ad_requested`→`ad_loaded` 4171ms→`ad_impression`); cold launch lại → load 4246ms → hiện; ảnh chụp "This is an interstitial test ad." |
| Icon launcher (manual, 2026-12-23) | Cài `dist/habitflow-debug.apk` lên Pixel_4 → icon hiển thị đúng trên home grid, app drawer và dock: nền gradient xanh pine, vòng cung mint, check trắng, chấm amber; không lỗi cắt/xén; xem `docs/PROGRESS.md` §18 |
| Smoke + manual UI (sau UI Polish Pass) | `adb install -r` bản debug → Success; onboarding 3 bước (minh họa + dots) → Home hero gradient; check-in "Drink water" thấy confetti, check bounce, "1-day streak", pill "Longest active: 1d"; tạo "Practice guitar" với icon heart + màu violet, preview cập nhật; Habit detail đổi icon leaf + màu teal và lưu đúng; paywall hiện "Best value · Save 88%"; Insights/Settings; dark mode; font 200%; empty state Home/Insights; cold relaunch hiện AdMob test interstitial rồi đóng bình thường |
| Manual matrix (Phase 4) | Timezone bay Honolulu ↔ Kiritimati, offline/airplane, dark/light, font 200%, cold launch ×10 (1689–1886ms), process death, rotation, 20 habit, accessibility ≥48dp, reset demo — chi tiết `docs/PROGRESS.md` §14 |

## Demo walkthrough (2–3 phút)

1. Mở app lần đầu → (nếu chưa chọn ngôn ngữ) màn `Choose your language` → chọn ngôn ngữ → `Start now` → onboarding 3 bước → `Start my streak` (hoặc `Skip`). Đổi ngôn ngữ sau này ở `Settings → Language`.
2. `New habit` → nhập tên → chọn icon/màu (hoặc để hệ thống gợi ý theo tên) → `Create habit` → toggle check-in trên Home (confetti + check bounce) → streak hiển thị; toggle lại để undo.
3. Tạo tới habit thứ 4 khi đang Free → mock paywall `HabitFlow Pro` mở với placement `habit_limit`.
4. `Simulate purchase` → `Pro demo`; mở habit detail để đổi icon & màu, rename/archive/delete; xem Insights và Settings.
5. Cold launch (force-stop rồi mở lại) khi online + Free → splash → AdMob test interstitial hiện sau khi load; đóng ad → vào Home. Ở lần mở đầu tiên sau cài, ad cũng hiện ngay trên splash.
6. Tạo habit thứ 4 khi Free → dialog `Free slots full` → `Watch video · +1 slot` → AdMob test rewarded → `Reward granted` → habit được tạo (1 slot/ngày).
7. Đóng paywall không mua (từ `Try Pro`) → in-app interstitial; đưa app ra background ~10s rồi mở lại → app open test ad (nếu đủ gap); `Ads debug` trong Settings để tắt/bật từng vị trí.
8. Settings → `Reset demo entitlement` để quay lại Free; `Refresh remote config` để xem trạng thái dev fallback.
9. (Tùy chọn) đổi timezone thiết bị sang `Pacific/Kiritimati` rồi quay lại → "Today" và streak cập nhật theo timezone mới.
10. Mở habit detail → bật `Daily reminder` → chọn giờ → khi tới giờ, notification hiện kể cả khi app đã tắt hẳn; tap notification mở thẳng habit; nếu đã check-in hôm nay thì không nhắc. `Settings → Notifications` mở cài đặt thông báo hệ thống.

## Cấu trúc repo

```text
AGENTS.md                        # Hướng dẫn cho AI agent: vai trò, phase gate, quy tắc, build
.qoder/skills/<role>/SKILL.md    # 10 project skills cho AI Agent Team
docs/                            # tài liệu sản phẩm & kỹ thuật (xem bảng dưới)
app/                             # Android app (single module)
  src/main/java/com/midas/habitflow/
  src/test/                      # unit tests (JUnit + fakes)
  src/androidTest/               # Room/DataStore + Compose UI test
dist/
  habitflow-debug.apk            # APK nộp bài
  habitflow-debug.apk.sha256     # Checksum
tools/
  icon/IconGen.java              # Sinh launcher icon PNG
  i18n/                          # extract_keys.py, translate.mjs, keys.json, overrides/ (công cụ dev, không vào APK)
gradle/libs.versions.toml       # Gradle version catalog: versions, libraries, plugins
gradle/, gradlew, gradlew.bat    # Gradle wrapper 9.9.4
```

> Chuỗi UI nằm trong `app/src/main/assets/i18n/<code>.json` (16 file, 212 key, key là chuỗi tiếng Anh); chuỗi mới thêm vào code bằng `tr("...")` thì chạy lại `python tools/i18n/extract_keys.py` rồi `node tools/i18n/translate.mjs` (cần mạng) để bổ sung bản dịch.

> Hai file nháp Phase 0 (`Home.kt`, `LaunchAds.kt`) đã được loại khỏi source set và không nằm trong APK; bản gốc được lưu ở `archive/phase0-drafts/` (đã gitignore). `HabitCompatibility.kt` (alias cũ chỉ phục vụ draft) đã được xoá.

## Tài liệu

| Tài liệu | Nội dung |
|---|---|
| [AGENTS.md](AGENTS.md) | Hướng dẫn cho AI agent: vai trò, phase gate, quy tắc bất biến, build |
| [docs/REQUIREMENTS.md](docs/REQUIREMENTS.md) | Yêu cầu đề bài, acceptance criteria, quality gates |
| [docs/PRODUCT_NOTES.md](docs/PRODUCT_NOTES.md) | Product notes nộp bài: quá trình làm sản phẩm từ ý tưởng, ý tưởng/định vị, tính năng, monetization, A/B testing & monitoring, kiểm chứng, giới hạn, demo script |
| [docs/SUBMISSION.md](docs/SUBMISSION.md) | Checklist push GitHub, cấp quyền Firebase View, email nộp bài (chờ PO duyệt) |
| [docs/PRODUCT_STRATEGY.md](docs/PRODUCT_STRATEGY.md) | Định vị, người dùng mục tiêu, chiến lược MVP |
| [docs/MARKET_RESEARCH.md](docs/MARKET_RESEARCH.md) | Phân tích thị trường/đối thủ, giả định cần kiểm chứng |
| [docs/PRD.md](docs/PRD.md) | Persona, user stories, đặc tả tính năng |
| [docs/UI_UX.md](docs/UI_UX.md) | Design system, screen spec, accessibility |
| [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) | Kiến trúc, package, schema, quyết định kỹ thuật |
| [docs/TIMEZONE_STRATEGY.md](docs/TIMEZONE_STRATEGY.md) | Thuật toán streak theo timezone và test cases |
| [docs/MONETIZATION.md](docs/MONETIZATION.md) | Mock paywall, ads placement, GMA Next-Gen, UMP consent, Home collapse ad, multi-network |
| [docs/ADS_PLAN.md](docs/ADS_PLAN.md) | Kế hoạch & kết quả ads theo giai đoạn (UMP → load ads → Remote Config), Giai đoạn A + B + C DONE, §15 Home collapse, §16 Giai đoạn C + nghiên cứu đối thủ, §17 kiểm tra lại launch interstitial + đối chiếu Habit Diary, §18 giữ native Home ad khi chuyển tab |
| [docs/ANALYTICS.md](docs/ANALYTICS.md) | Analytics event taxonomy, Remote Config catalog |
| [docs/FIREBASE_SETUP.md](docs/FIREBASE_SETUP.md) | Firebase thật: cần thêm gì vào Firebase Console, cách app dùng `google-services.json`, kiểm chứng Remote Config/Analytics |
| [docs/AB_TESTING.md](docs/AB_TESTING.md) | Kế hoạch A/B test và KPI |
| [docs/TEST_PLAN.md](docs/TEST_PLAN.md) | Test pyramid, matrix, exit criteria |
| [docs/IMPLEMENTATION_PLAN.md](docs/IMPLEMENTATION_PLAN.md) | Kế hoạch triển khai theo phase và milestone |
| [docs/PROGRESS.md](docs/PROGRESS.md) | Trạng thái, bằng chứng kiểm chứng từng phase, bug log, giới hạn |

## Giới hạn đã biết / chưa kiểm chứng

- **Nhắc nhở hằng ngày (local reminder):** đã kiểm chứng trên emulator (bật/đổi giờ, bỏ qua khi đã check-in, archive huỷ alarm, notification khi process đã bị kill, deep link warm/cold, đổi timezone Bangkok ↔ Los Angeles, tiếng Việt, từ chối quyền thông báo → snackbar, body có streak > 0, reboot/`BOOT_COMPLETED` đặt lại alarm và nổ thông báo). **Chưa kiểm chứng:** cập nhật app đè (`MY_PACKAGE_REPLACED`), đổi giờ hệ thống (`TIME_SET`), cửa sổ inexact alarm/Doze trên máy thật (có thể trễ vài phút; emulator trễ 0–3 phút), nhánh đã cấp quyền nhưng tắt thông báo trong system settings, chỉ nhắc theo ngày (chưa có weekday/snooze/unarchive), TalkBack/rotation khi dialog mở. Chi tiết: `docs/PROGRESS.md` §27.3.
- **Firebase thật** đã kiểm chứng `Remote Config fetch/activate` trên Pixel_4 ngày 2026-12-24 với project `habitflow-4c968`: log `remote_config_fetched params={success=true, updated=true, source=firebase}`, resource `google_app_id`/`project_id` được sinh khi build, `FA: App measurement initialized` và DataStore `FirebaseHeartBeat…` xuất hiện (Analytics SDK chạy trong app). **Chưa kiểm chứng:** xem event realtime trên Firebase Console **DebugView** (cần đăng nhập Console), đổi 1 flag trên Console rồi Refresh để thấy giá trị mới áp dụng (đã verify Settings hiện `Firebase: Configured`, nút Refresh → snackbar `Remote config refreshed from Firebase.` + log `updated=false, source=firebase`), báo cáo Realtime/Events tổng hợp, airplane-mode fetch-fail với project thật. File `app/google-services.json` thật chỉ nằm ở máy local (gitignored, không commit/không nằm trong repo), APK nộp kèm resource Firebase đã compile. Các bước cấu hình + kiểm chứng thêm: [`docs/FIREBASE_SETUP.md`](docs/FIREBASE_SETUP.md) và `docs/PROGRESS.md` §28.
- **UMP consent thật** (AdMob account + Privacy & messaging form) chưa kiểm chứng; form chỉ thấy qua `ConsentDebugSettings` EEA khi build debug với `-PumpDebugEea=true` (không dùng cho bản nộp). Ở testing phase của UMP, chọn "Do not consent" vẫn có thể trả `canRequestAds()=true` — app vẫn gate đúng theo `canRequestAds()`; xem `docs/MONETIZATION.md` §5.
- **Home collapse ad** đã chạy với AdMob **test native ad** trên emulator (có validator "No implementation issues found"); **ad native thật không có validator**. Luồng fail/disabled → ẩn strip có unit test; airplane-specific cho native Home, font 200%/TalkBack cho thẻ ad mới, tablet (thẻ lớn `widthIn(max=620.dp)`) chưa kiểm tra.
- **Ads Giai đoạn C** (app open, in-app interstitial, rewarded, gap gate, splash) đã chạy với AdMob **test ads** + dev fallback trên emulator; chưa kiểm chứng ad production, xoay màn hình/process death đúng lúc ad đang load/show, font 200%/TalkBack cho splash và dialog `Free slots full`, nhánh mua xong không show in-app interstitial (code-verified). Chi tiết: `docs/ADS_PLAN.md` §16.5.
- **Unity Ads fill thật** và mediation đa mạng ngoài Google chưa kiểm chứng (cần game ID/tài khoản/mediation group thật); router + direct Unity source đã có unit test.
- **Sau nâng cấp thư viện (2026-12-24):** APK debug tăng từ ~20.3 MB lên ~27.7 MB do Compose/Lifecycle/Room/Kotlin mới (debug, chưa R8); `UnityInterstitialSource` vẫn dùng API `UnityAds` legacy nay bị deprecated ở Unity Ads `4.22.0` (còn compile, chưa kiểm chứng runtime vì chưa có game ID); cảnh báo compile còn lại không chặn build: `runCatching` unused return value, tên tham số callback GMA lệch supertype, `createEmptyComposeRule` deprecated (androidTest, gợi ý v2), `Locale` constructor trong test, `quadraticBezierTo` → `quadraticTo`.
- **Kịch bản skipped-day bridge** (mất hẳn 1 ngày do bay về phía đông) không tái hiện thủ công được trên emulator Play Store (không đổi được clock) — đã chứng minh bằng unit test TZ-08/09/12/17 + Room integration test TZ-06..08.
- **Bản dịch:** 15 ngôn ngữ ngoài tiếng Việt/tiếng Anh là **bản dịch máy** (pipeline `tools/i18n/translate.mjs`, Google Translate endpoint công khai; tiếng Việt đã rà soát tay trong `tools/i18n/overrides/vi.json`), chưa có native speaker review. Arabic RTL mới kiểm tra Settings/Home/Language. Font 200%/rotation/TalkBack cho màn Language chưa chụp lại.
- **Habit Diary & Daily Planner** (đối thủ PO gửi link) không cài được trên emulator (không có Google account, mirror APK bị chặn) — so sánh trong `docs/ADS_PLAN.md` §17.2 chỉ dựa trên nghiên cứu, chưa quan sát trực tiếp.
- **TalkBack** phát âm thực tế và đo contrast bằng công cụ chưa kiểm chứng (đã kiểm tra touch target ≥48dp, content-desc, ảnh light/dark).
- **Thiết bị thật**, **release build/R8/minify**, xoay màn hình đúng lúc interstitial đang load chưa kiểm chứng.
- App ID/ad unit trong manifest là **AdMob test ID** (phù hợp bản demo/test); khi phát hành thật cần ID production và Play Billing thật thay mock paywall.
- Chi tiết đầy đủ: `docs/PROGRESS.md` §14.5.

## Quy tắc bảo mật

- **Không commit API key hoặc secret**: `google-services.json`, keystore (`*.jks`, `*.keystore`), `local.properties`, `.env`, token, mật khẩu. `.gitignore` đã bao phủ các file này cùng `archive/`, build outputs và PDF đề bài.
- Không log secret/PII: analytics chỉ ghi event name + tham số ẩn danh (không tên habit, không email).
- Trước khi commit/push: kiểm tra `git status` và `git diff --cached`.
- Secret scan cuối (2026-12-24): `git ls-files` không có file nhạy cảm; không có API key/private key trong code/tài liệu; chỉ có AdMob test ID công khai. Thay đổi reminder chỉ thêm quyền `POST_NOTIFICATIONS` + `RECEIVE_BOOT_COMPLETED` và 2 receiver `exported=false`.

## Nguồn tham khảo chính thức (kiểm tra 2026-12-23)

- GMA Next-Gen quick start: https://developers.google.com/admob/android/next-gen/quick-start
- GMA Next-Gen preloading: https://developers.google.com/admob/android/next-gen/ad-preloading
- GMA Next-Gen interstitial: https://developers.google.com/admob/android/next-gen/interstitial
- GMA Next-Gen test ads: https://developers.google.com/admob/android/next-gen/test-ads
- GMA Next-Gen app open: https://developers.google.com/admob/android/next-gen/app-open (kiểm tra 2026-12-24)
- GMA Next-Gen rewarded: https://developers.google.com/admob/android/next-gen/rewarded (kiểm tra 2026-12-24)
- GMA Next-Gen mediation: https://developers.google.com/admob/android/next-gen/mediation
- GMA privacy & consent (UMP) — Android: https://developers.google.com/admob/android/privacy
- Firebase Remote Config (Android): https://firebase.google.com/docs/remote-config/android/get-started
- Firebase Analytics (Android): https://firebase.google.com/docs/analytics/android/get-started
- Firebase Android release notes: https://firebase.google.com/support/release-notes/android
