# Firebase thật — cần thêm gì vào project & cách app dùng `google-services.json`

Tài liệu này trả lời 2 câu hỏi:

1. Trên **Firebase Console** cần tạo/thêm những gì để HabitFlow dùng Firebase Remote Config + Analytics thật?
2. App nhận và dùng `google-services.json` như thế nào, và kiểm chứng thực tế ra sao?

> **Trạng thái kiểm tra ngày 2026-12-24, cập nhật 2026-12-25:** PO đã tạo Firebase project **`habitflow-4c968`** (bật Google Analytics), thêm Android app package `com.midas.habitflow`, đặt **`app/google-services.json` thật** vào máy local (đã gitignore, **không commit**) và publish Remote Config **30 tham số** từ `tools/firebase/remote_config_template.json` ngày 2026-12-24. **Cập nhật 2026-12-25:** template đã lên **38 tham số** (thêm 8 key cho Language native 1/2, Onboarding full-screen, Habit Detail banner); **Console vẫn đang giữ 30 tham số cũ — cần PO publish lại toàn bộ template 38 key** (xem checklist #5). 8 key mới hiện dùng default local (bật, CSV trống → test ID).
>
> **Đã kiểm chứng thật (2026-12-24)** trên Pixel_4 API 37: build sạch **BUILD SUCCESSFUL** (lần đầu với BoM `34.5.0`: 227 unit pass, 13 connected pass, lint 0 error/33 warning; **sau nâng cấp toolchain/catalog + BoM `35.3.0`**: build sạch 1m 42s, 227 unit pass, 13 connected pass, lint 0 error/6 warning/2 hint); `processDebugGoogleServices` sinh resource có `google_app_id`/`project_id`/`google_api_key`; cold launch 3962ms → log `ANALYTICS_EVENT name=remote_config_fetched params={success=true, updated=true, source=firebase}` + `FA: App measurement initialized, version: 199009` + launch interstitial `ad_impression` + DataStore `FirebaseHeartBeat…preferences_pb`. **Cập nhật 2026-12-25:** clean build với thiết kế placement mới + fix validator (`clean testDebugUnitTest connectedDebugAndroidTest lintDebug assembleDebug`) **BUILD SUCCESSFUL in 2m 48s**, 231 unit pass, 13 connected pass, lint 0 error/7 warning/2 hint; APK khi đó `dist/habitflow-debug.apk` **27,837,317 bytes**, SHA-256 `ac55186b709b9f33af807eab9c83ae94db5cf3b743ddeeffc282d706a45fe3c9` (bản trước 2026-12-24: 27,738,761 bytes, SHA-256 `4ec43b83592b104f89670177dc0a1370a281b4eaa77024ab4953ea1b3fd90168`; trước nâng cấp: 20,307,201 bytes). **Cập nhật Language compact (code/APK 2026-12-25, docs 2026-12-29):** clean build `clean testDebugUnitTest connectedDebugAndroidTest lintDebug assembleDebug` **BUILD SUCCESSFUL in 3m 48s** (99 tasks), 231 unit pass, 13 connected pass, lint 0 error/7 warning/2 hint; APK nộp hiện hành `dist/habitflow-debug.apk` **27,837,317 bytes**, SHA-256 `2d338aa6ad7a2f4fdc8fbbf9432adb0aa3e04ce91490ccca08311bdf590bb230` (vẫn build kèm `google-services.json` thật → APK có Firebase). Chi tiết: `docs/PROGRESS.md` §28, §30, §31 và §32.
>
> **Còn thiếu phía Firebase Console:** (1) **publish lại Remote Config 38 tham số**; (2) cấp role **Firebase Viewer** cho email evaluator (chưa có email). **Chưa kiểm chứng:** xem event trên Console DebugView, đổi 1 flag trên Console rồi Refresh để thấy giá trị mới áp dụng (đã verify Settings `Firebase: Configured`, Refresh → snackbar `Remote config refreshed from Firebase.`, log `updated=false, source=firebase`), airplane-mode fetch-fail với project thật. File `app/google-services.json` thật chỉ tồn tại local, không được commit.
>
> Môi trường hiện tại không có `firebase`/`gcloud` CLI và không có credential Google, nên không thể tự thay đổi Firebase Console; các thao tác Console do PO thực hiện.

## 1. Checklist trên Firebase Console

| # | Việc cần làm | Giá trị chính xác | Bắt buộc? |
|---|---|---|---|
| 1 | Tạo Firebase project (hoặc dùng project có sẵn) + bật **Google Analytics (GA4)** | Gói **Spark (miễn phí)** là đủ cho Analytics + Remote Config | Có |
| 2 | Thêm **Android app** trong Project settings → Your apps | Package name: `com.midas.habitflow` (trùng `applicationId` trong `app/build.gradle`); nickname `HabitFlow` | Có |
| 3 | SHA-1 / SHA-256 | **Bỏ qua** — Analytics và Remote Config không cần; chỉ cần nếu sau này thêm Google Sign-In / App Check / Dynamic Links | Không |
| 4 | Tải **`google-services.json`** và đặt vào `app/google-services.json` | File tải từ Project settings → Your apps → HabitFlow → `google-services.json`. **Không commit** (đã có trong `.gitignore`: `**/google-services.json`) | Có |
| 5 | Publish **Remote Config** với **38 tham số** | Remote Config → Parameters → menu `⋮` → **Publish from a file** → chọn `tools/firebase/remote_config_template.json` → **Publish**. **Cập nhật 2026-12-25:** Console mới có 30 tham số cũ, cần publish lại để thêm 8 key mới (`native_language_1_enabled`, `admob_native_language_1_unit_ids`, `native_language_2_enabled`, `admob_native_language_2_unit_ids`, `native_onboarding_full_enabled`, `admob_native_onboarding_unit_ids`, `banner_habit_detail_enabled`, `admob_banner_habit_detail_unit_ids`) | Có (để bật/tắt từ xa; thiếu vẫn chạy bằng defaults trong code nhưng không toggle từ Console được) |
| 6 | Cấp quyền xem cho evaluator | Project settings → **Users and permissions** → **Add user** → email evaluator → role **Firebase Viewer** (read-only toàn bộ Firebase, gồm Analytics + Remote Config). Nếu Console chỉ cho chọn role cơ bản, thêm **Viewer** + **Firebase Analytics Viewer** (và **Firebase Remote Config Viewer** nếu cần xem template) | Có (theo đề bài) |
| 7 | DebugView để kiểm thử event thời gian thực | Bật bằng `adb shell setprop debug.firebase.analytics.app com.midas.habitflow` → Console → Analytics → **DebugView** | Không (chỉ để test) |

**Không cần làm gì thêm cho ads trong Firebase:**

- App đang dùng AdMob **test IDs** trong code (`AdUnitCatalog`); các key `admob_*_unit_id` trong Remote Config để trống `""` sẽ tự fallback về test ID. Khi có ad unit production mới điền vào Remote Config.
- Không cần link AdMob app vào Firebase, không cần UMP form production (UMP testing vẫn chạy với debug build; xem `docs/MONETIZATION.md` §5).
- Không cần Blaze billing, Cloud Functions hay BigQuery cho phạm vi bài test.

### 1.1 Remote Config template có sẵn

File [`tools/firebase/remote_config_template.json`](../tools/firebase/remote_config_template.json) được sinh khớp 1-1 với `app/src/main/res/xml/remote_config_defaults.xml` (**38 key**: 13 BOOLEAN, 9 NUMBER, 16 STRING; kèm `description` ngắn trong Console). Danh mục đầy đủ + ý nghĩa từng key: [`docs/ANALYTICS.md`](ANALYTICS.md) §3. **Trạng thái Console 2026-12-25:** mới publish 30 key cũ; 8 key mới (4 BOOLEAN + 4 STRING) chưa có trên Console — publish lại template 38 key để dùng.

Lưu ý khi publish:

- **Publish from a file thay thế toàn bộ template hiện có** của project. Nếu project đã có tham số khác, hãy dùng project mới hoặc gộp tham số trước khi publish (hoặc tải template hiện tại bằng **Download current config file** rồi thêm 38 key vào).
- Nếu Console báo file không đúng định dạng template: làm theo cách an toàn nhất là **Download current config file** trước, sau đó thêm khối `parameters` từ file trong repo vào template vừa tải (giữ nguyên `version`/`conditions` của project) rồi publish lại.
- Sau khi publish, Remote Config cần được **bật/tạo configuration** (Console tự tạo khi bạn publish file đầu tiên).
- Các thay đổi trên Console có hiệu lực ngay với lần fetch kế tiếp; app debug fetch tối đa 1 lần/60 giây, bấm **Refresh remote config** trong Settings để fetch ngay.

### 1.2 Kiểm tra nhanh file `google-services.json` thật

Mở file (đừng dán nội dung/API key vào chat/log) và đối chiếu:

- `project_info.project_id` là tên project thật của bạn (không phải `habitflow-placeholder`).
- `client[0].client_info.android_client_info.package_name == "com.midas.habitflow"`.
- `client[0].client_info.mobilesdk_app_id` có dạng `1:<project_number>:android:<hash>` với `project_number` trùng `project_info.project_number`.
- Có `client[0].api_key[0].current_key` và `services.appinvite_service` (hoặc các service khác do Firebase sinh).

Nếu package name không khớp, build sẽ fail ở task `processDebugGoogleServices` với lỗi `No matching client found for package name 'com.midas.habitflow'` — nghĩa là bạn đã thêm sai package trong Console.

## 2. App dùng `google-services.json` như thế nào (không cần sửa code)

### 2.1 Lúc build

`app/build.gradle` đã cấu hình sẵn:

```groovy
if (file('google-services.json').exists()) apply plugin: 'com.google.gms.google-services'
...
buildConfigField 'boolean', 'FIREBASE_ENABLED', "${file('google-services.json').exists()}"
```

Khi có `app/google-services.json`:

1. Plugin `com.google.gms.google-services:4.6.0` đọc file và sinh resource (`values.xml` chứa `google_app_id`, `gcm_defaultSenderId`, `google_api_key`, `project_id`) tại `app/build/generated/res/processDebugGoogleServices/values/values.xml` (đường dẫn thực tế với AGP 9.5.3; tên task có thể khác giữa các variant/AGP).
2. `BuildConfig.FIREBASE_ENABLED` chuyển thành `true`.
3. Thư viện `firebase-common` (kéo theo từ BoM `35.3.0`) khai báo `FirebaseInitProvider`, tự khởi tạo default `FirebaseApp` từ resource trước khi `Application.onCreate()` chạy.

Khi **không** có file: plugin không apply, `FIREBASE_ENABLED=false`, không có `google_app_id` → app dùng dev fallback (không giả lập Firebase, xem §2.4).

Lưu ý: đổi file (thêm/xoá/thay) phải build lại; Gradle đánh giá `file('google-services.json').exists()` ở pha configuration.

### 2.2 Lúc chạy — chọn implement Firebase hay local

`app/src/main/java/com/midas/habitflow/di/AppModule.kt`:

- `provideFeatureFlagRepository`: nếu `BuildConfig.FIREBASE_ENABLED` **và** `FirebaseApp.getApps(context).isNotEmpty()` → tạo `FirebaseFeatureFlagRepository` (bọc `Firebase.remoteConfig` + `DataStoreRemoteConfigCache`). Ngược lại → `LocalFeatureFlagRepository`.
- `provideAnalyticsTracker`: nếu điều kiện trên đúng → `CompositeAnalyticsTracker(logcat, FirebaseAnalyticsTracker(Firebase.analytics))` (event vừa ghi Logcat vừa gửi Firebase). Ngược lại → `LogcatAnalyticsTracker`.
- Ở debug build, repo còn được bọc bởi `DebugOverriddenFeatureFlagRepository` để dialog `Ads debug` override tạm trên máy; không ghi đè giá trị Remote Config/cache thật.

### 2.3 Luồng Remote Config & Analytics thật

1. `HabitFlowRoot` tạo `AppViewModel`; `AppViewModel.init` gọi `featureFlagRepository.initialize()`.
2. `FirebaseFeatureFlagRepository.configureAndFetch()`:
   - Đọc last-known-good cache từ DataStore (`RemoteConfigCache`), merge với defaults trong code (`RemoteConfigFlags.mergeDefaults`) → cập nhật `StateFlow<AppFlags>` ngay (app không chờ mạng).
   - `setConfigSettingsAsync(...)`: minimum fetch interval **60s** ở debug, **3600s** ở release.
   - `setDefaultsAsync(mergedDefaults)` rồi `fetchAndActivate()`.
   - Thành công: đọc giá trị bằng `remoteConfig.getString(key)` cho 38 key → parse/clamp qua `RemoteConfigFlags.fromLookup` → cập nhật `StateFlow<AppFlags>` → ghi cache → log event `remote_config_fetched` với `success=true`, `source=firebase`, `updated=<bool>`. (Với 8 key chưa có trên Console, `getString` trả default đã set từ `remote_config_defaults.xml`.)
   - Lỗi (mất mạng, sai project, throttle…): giữ cache/defaults, log `remote_config_fetched` `success=false` + `error_code` + `remote_config_fetch_failed`.
3. Settings → **Refresh remote config** gọi `featureFlagRepository.refresh()` → chạy lại `configureAndFetch()` và hiện snackbar:
   - `"Remote config refreshed from Firebase."` khi thành công và `FIREBASE_ENABLED=true`.
   - `"Couldn't refresh remote config. Keeping current values."` khi lỗi.
4. Analytics: mọi event đi qua `AnalyticsTracker`. `FirebaseAnalyticsTracker` đổi params sang `Bundle` (String cắt ≤100 ký tự, Boolean → `"true"/"false"`, Int/Long → `long`, Float/Double → `double`) và gọi `analytics.logEvent(name, bundle)`; `setUserProperty` cho `premium_status`, `onboarding_completed`, `experiment_variant`. Tên event đều ≤ 40 ký tự, snake_case, không trùng reserved list của Firebase (`app_open`, `ad_impression` là suggested event hợp lệ, không bị drop). Danh sách 41 event: `docs/ANALYTICS.md` §4.

> **Lưu ý về dòng "Firebase" trong Settings:** `SettingsScreen` hiển thị `Configured` / `Dev fallback (local flags)` dựa trên `BuildConfig.FIREBASE_ENABLED` (có file `google-services.json` hay không), **không** phải trạng thái fetch thành công. Vì vậy một file placeholder cũng làm Settings hiện `Configured`; muốn chắc chắn Firebase thật đang hoạt động, kiểm tra event `remote_config_fetched` trong logcat/DebugView (hoặc đổi 1 flag trên Console rồi Refresh).

### 2.4 Dev fallback (khi không có `google-services.json`)

- `LocalFeatureFlagRepository`: luôn trả `AppFlags.defaults`; `refresh()` trả success nhưng không gọi mạng.
- `LogcatAnalyticsTracker`: log `Log.i("HabitFlowAnalytics", "ANALYTICS_EVENT name=... params={...}")`.
- Không có network call tới Firebase, không gửi Analytics, không lưu cache RC.

## 3. Kiểm chứng sau khi có file thật

```bash
# Git Bash trên Windows (JDK 17)
export JAVA_HOME="/c/Users/tienh/scoop/apps/temurin17-jdk/current"
export PATH="$JAVA_HOME/bin:$PATH"
export ANDROID_HOME="/c/Users/tienh/AppData/Local/Android/Sdk"
export PATH="$ANDROID_HOME/platform-tools:$PATH"
cd /d/MIDAS-HabitFlow

# 1. Xoá placeholder giả (nếu còn), copy file thật vào app/google-services.json
#    (không commit; kiểm tra `git status` không thấy file này)

# 2. Build lại debug APK
./gradlew assembleDebug

# 3. Cài lên emulator/thiết bị
adb install -r app/build/outputs/apk/debug/app-debug.apk

# 4. Xem log event của app (bao gồm remote_config_fetched)
adb logcat -s HabitFlowAnalytics

# 5. (Tùy chọn) bật DebugView cho Firebase Analytics
adb shell setprop debug.firebase.analytics.app com.midas.habitflow
#    ... kiểm tra Console → Analytics → DebugView ...
#    tắt khi xong:
adb shell setprop debug.firebase.analytics.app .none.
```

Checklist kiểm chứng tối thiểu (cập nhật 2026-12-24):

- [x] `./gradlew assembleDebug` thành công; `app/build/generated/res/processDebugGoogleServices/values/values.xml` tồn tại và có `google_app_id` thật (không in giá trị ra log).
- [x] Mở app → logcat có `ANALYTICS_EVENT name=remote_config_fetched params={success=true, updated=true, source=firebase}` (lần đầu sau khi publish template; các lần sau `updated=false` cũng chấp nhận, `success=true` mới là điều cần xác nhận).
- [x] Analytics SDK khởi tạo: log `FA: App measurement initialized, version: 199009`; DataStore có `FirebaseHeartBeat…preferences_pb`; ads/consent vẫn chạy cùng phiên (`ad_impression interstitial launch`).
- [x] Settings hiện `Firebase: Configured`; bấm **Refresh remote config** → snackbar `Remote config refreshed from Firebase.` — 2026-12-24 (log `remote_config_fetched success=true, updated=false, source=firebase`).
- [ ] Đổi 1 flag trên Console (ví dụ `free_habit_limit`: `3` → `1`), Publish; trong app bấm **Refresh remote config** rồi tạo habit thứ 2 ở tài khoản Free → phải mở paywall `habit_limit` (chứng minh giá trị thật từ Firebase đã được áp dụng). Đổi lại `3` sau khi test.
- [ ] Bật DebugView (`adb shell setprop debug.firebase.analytics.app com.midas.habitflow`), thao tác onboarding/check-in/paywall → thấy các event `app_open`, `onboarding_*`, `habit_checked_in`, `paywall_viewed`, `ad_*` (tùy luồng) trong Console → Analytics → DebugView. Analytics dạng báo cáo chuẩn (Realtime/Events) có thể cần vài phút đến 24h mới tổng hợp.
- [ ] Tắt mạng (airplane mode) rồi mở app → log `remote_config_fetched success=false` (hoặc `remote_config_fetch_failed`) và app vẫn dùng defaults/cache, không crash.
- [ ] Kiểm tra đã cấp quyền **Firebase Viewer** cho email evaluator và email này nhận được lời mời/thấy project `habitflow-4c968` trong Firebase Console.

### 3.1 Sau khi kiểm chứng thành công

- **Đã hoàn tất (2026-12-24):** rebuild APK bản nộp có Firebase thật; sau nâng cấp toolchain/version catalog (BoM `35.3.0`), APK khi đó `dist/habitflow-debug.apk` 27,738,761 bytes, SHA-256 `4ec43b83592b104f89670177dc0a1370a281b4eaa77024ab4953ea1b3fd90168` (trước nâng cấp: 20,307,201 bytes, SHA-256 `dd5024d0ada430f02b24253d4e4d7ec0fe879e0597702277bab4f124e5bfed80`). **Cập nhật 2026-12-25:** APK sau placement mới + fix validator: `dist/habitflow-debug.apk` **27,837,317 bytes**, SHA-256 `ac55186b709b9f33af807eab9c83ae94db5cf3b743ddeeffc282d706a45fe3c9`. **Cập nhật Language compact (code/APK 2026-12-25, docs 2026-12-29):** APK hiện hành `dist/habitflow-debug.apk` **27,837,317 bytes**, SHA-256 `2d338aa6ad7a2f4fdc8fbbf9432adb0aa3e04ce91490ccca08311bdf590bb230`; đã ghi project ID `habitflow-4c968` và ngày kiểm chứng vào `docs/PROGRESS.md` §28, §30, §31, §32, README và `docs/SUBMISSION.md`. Còn lại: PO publish lại Remote Config 38 key trên Console.
- **Không commit `app/google-services.json`.** APK có Firebase sẽ chứa `google-services.json` đã compile (API key client là công khai theo thiết kế của Firebase, nhưng vẫn tuân thủ quy tắc repo: không commit file gốc/không dán key vào tài liệu).
- Ghi chú giới hạn: hiện chỉ build debug (fetch interval 60s); khi build release cần ký release + interval 3600s và kiểm chứng lại.

## 4. Xử lý sự cố thường gặp

| Hiện tượng | Nguyên nhân / cách xử lý |
|---|---|
| Build fail `No matching client found for package name 'com.midas.habitflow'` | `google-services.json` tải từ project chưa thêm app với đúng package `com.midas.habitflow` (hoặc file của project khác). Thêm lại Android app trong Console rồi tải file mới. |
| Settings hiện `Dev fallback (local flags)` dù đã có file | File không nằm đúng `app/google-services.json` hoặc build chưa chạy lại sau khi thêm file. Kiểm tra `BuildConfig.FIREBASE_ENABLED`/build lại. |
| Settings hiện `Configured` nhưng log `remote_config_fetched success=false` | File là placeholder/sai project, hoặc project chưa bật Remote Config/publish template, hoặc mất mạng. Kiểm tra `project_id` và `error_code`. |
| `remote_config_fetched` không xuất hiện / fetch bị throttle | Debug fetch tối đa 1 lần/60s (`DEBUG_FETCH_INTERVAL`). Chờ đủ 60s hoặc bấm Refresh; lần đầu app khởi động sẽ tự fetch. |
| Event không thấy trên DebugView | Chưa bật `debug.firebase.analytics.app`; DebugView cần Analytics đã bật trong project; thử mở app vài giây và kiểm tra tên thiết bị trong DebugView. Báo cáo tổng hợp có độ trễ tới 24h. |
| `Publish from a file` báo file không đúng định dạng Remote Config | Dùng `Download current config file` của project rồi thêm 38 parameter từ `tools/firebase/remote_config_template.json` vào trước khi publish (xem §1.1). |
| Placement mới (Language, Onboarding full, Habit Detail banner) không tắt được từ Console | Console chưa publish 8 key mới (vẫn 30 key cũ); publish lại template 38 key rồi Refresh remote config trong Settings. |
| API key bị giới hạn (Android app restriction) | Không tự bật API restriction cho key này khi chưa thêm SHA-1; mặc định key client không bị giới hạn cho Android app vừa tạo. Không cần thêm SHA-1 cho Analytics/Remote Config. |

## 5. Nguồn chính thức (kiểm tra 2026-12-24)

- Thêm Firebase vào Android project: https://firebase.google.com/docs/android/setup
- Remote Config templates — publish from a file: https://firebase.google.com/docs/remote-config/templates
- Remote Config client template / REST v1 (kiểu `BOOLEAN`/`NUMBER`/`STRING`, `valueType`): https://firebase.google.com/docs/reference/remote-config/rest/v1/RemoteConfig
- Remote Config parameters (data types): https://firebase.google.com/docs/remote-config/parameters
- Firebase IAM roles (Firebase Viewer, Firebase Analytics Viewer, Remote Config Viewer): https://firebase.google.com/docs/projects/iam/roles-predefined-all-products
- Firebase Analytics DebugView / debug mode: https://firebase.google.com/docs/analytics/debugview
- Firebase Analytics event naming + reserved events: https://firebase.google.com/docs/reference/android/com/google/firebase/analytics/FirebaseAnalytics.Event
