# Monetization — HabitFlow

Mục tiêu: hybrid **IAA (in-app advertising) + IAP (in-app purchase)** đủ thực tế để test UA, nhưng **không dùng Google Play Billing thật** và **không cam kết doanh thu**. Mọi số liệu giá/conversion là giả thuyết cần đo.

## 1. Mô hình doanh thu

| Nguồn | Cơ chế | Trạng thái trong bài test |
|---|---|---|
| IAA | Interstitial khi mở app (GMA Next-Gen Preloading) | Dùng AdMob **test ad units**; có thể tắt qua Remote Config |
| IAA mở rộng | Banner/native ở vị trí phụ (tùy chọn) | P1 nếu còn thời gian; không che CTA |
| IAP | Pro: unlimited habits, advanced insights, no ads, (P1) streak freeze, full templates | **Mock paywall**, lưu entitlement local, ghi rõ "Demo only. No payment" |
| Tương lai | Play Billing thật + server verify | Ngoài phạm vi; kiến trúc để mở |

## 2. Free vs Pro

| Tính năng | Free | Pro (mock) |
|---|---|---|
| Tạo habit cơ bản | Tối đa `free_habit_limit` (mặc định **3**) | Không giới hạn |
| Check-in, streak, lịch sử, best streak | Đầy đủ | Đầy đủ |
| Insights cơ bản (7 ngày) | Có | Có + chi tiết hơn (P1) |
| Interstitial khi mở app | Có (theo cấu hình) | Không |
| Template library | Quick picks cơ bản | Đầy đủ (P1) |
| Streak freeze/repair | Không (P1) | Có (P1) |
| Giá demo | — | Annual **$29.99/năm** (highlight, ~$2.50/tháng) · Weekly **$4.99/tuần** · (tùy chọn) Lifetime **$59.99** |

**Nguyên tắc:** core (tạo habit trong giới hạn, check-in, xem streak) luôn miễn phí; không khóa streak/check-in sau paywall. Nếu `paywall_enabled=false`, app coi như Pro demo (không giới hạn habit, không ads) — phục vụ test/UA khi muốn tắt monetization.

## 3. Mock paywall spec

### 3.1 Entry points
1. **Settings → Go Pro** (hoặc "Pro demo" khi đã mua).
2. **Vượt free habit limit** khi tạo habit thứ 4 → mở paywall với placement `habit_limit`.
3. **Home header "Try Pro"** (nếu `paywall_enabled=true`).
4. **Soft prompt sau N check-in** (`paywall_soft_prompt_after_checkins`, mặc định 3; 0 = tắt): sau khi check-in đạt mốc, hiện paywall một lần/user (lưu cờ local) — không lặp lại gây phiền. Có thể tắt mặc định trong bản demo nếu ảnh hưởng activation; quyết định cuối ghi trong product notes.
5. **Onboarding offer** (`paywall_show_onboarding_offer`, mặc định **false**): chỉ bật khi thí nghiệm chứng minh không giảm activation.

### 3.2 UI
- Tiêu đề "HabitFlow Pro"; danh sách lợi ích; plan cards Annual (badge "Best value", chọn mặc định) / Weekly; CTA "Simulate purchase" (hoặc "Start free trial" nhưng vẫn là mock); disclaimer **"Demo only. No payment or subscription."**; "Restore purchase" (mock đọc DataStore); "Not now".
- Không dark pattern: không countdown giả, không ẩn nút đóng, không buộc mua để dùng core.
- Nếu `paywall_enabled=false`: mọi entry point ẩn hoặc hiển thị thông báo "Pro features are unlocked for this demo."

### 3.3 State & persistence
- DataStore: `premium_mock: Boolean`, `premium_plan_id: String?`, `premium_activated_at: Long?`, `paywall_soft_prompt_shown: Boolean`.
- "Simulate purchase": delay giả lập 300–500ms → set `premium_mock=true` + plan → log `purchase_mock_completed` (kèm `plan_id`, `price`, `experiment_variant`) → UI cập nhật Pro ngay (unlimited habits, ẩn nút Try Pro, tắt launch ad).
- "Restore purchase": đọc `premium_mock`; nếu true → áp dụng; nếu false → thông báo không có giao dịch (demo).
- "Reset demo" trong Settings: xóa entitlement (và tùy chọn onboarding) để test lại; log `demo_reset`.
- Không gọi `BillingClient`, không thêm dependency Play Billing, không hiển thị giá như đang giao dịch thật. Trong product notes ghi rõ đây là mock để test UI/flow.

### 3.4 Analytics
`paywall_viewed` (placement, experiment_variant), `paywall_plan_selected` (plan_id), `purchase_mock_started`, `purchase_mock_completed` (plan_id, price, experiment_variant), `purchase_mock_cancelled`, `paywall_dismissed`, `demo_reset`. Xem `docs/ANALYTICS.md`.

## 4. Ads

### 4.1 Vị trí & tần suất
- **Interstitial khi mở app (cold launch):** placement bắt buộc theo đề bài. Một lần cho mỗi cold launch; không show khi resume từ background. Điều kiện: `ads_enabled=true`, `interstitial_open_enabled=true`, `!premium_mock`, đủ điều kiện frequency cap (`interstitial_open_min_interval_sec`, mặc định 0 cho demo/test, có thể đặt > 0 để giới hạn).
  - **Quyết định cho first launch (cập nhật 2026-12-23):** không chen interstitial giữa lúc đang onboarding lần đầu để bảo vệ activation, nhưng **mặc định `interstitial_on_first_launch=true`**: coordinator chờ tối đa 120s cho người dùng hoàn tất onboarding rồi load và hiện interstitial ngay khi vào Home; các cold launch tiếp theo hiện ngay khi mở app. Lý do đổi từ `false` → `true`: PO mở app lần đầu sau cài, hoàn tất onboarding trong cùng process (coordinator chỉ chạy một lần mỗi process) nên không thấy quảng cáo nào; mặc định cũ không đáp ứng kỳ vọng "interstitial xuất hiện ngay khi mở app" của đề bài. Muốn tắt cho lần đầu (bảo vệ activation) chỉ cần đặt `interstitial_on_first_launch=false`; khi đó event `ad_skipped(reason=first_launch)` vẫn được log.
  - Ngân sách load 8 giây cho toàn bộ init + preload (và fallback network); quá hạn/no-fill/offline/lỗi → vào app bình thường, không crash, không treo.
  - Khi ad dismissed/closed/failed → giải phóng coordinator; không load lại trong cùng launch.
- **Native collapsible ở Home (2026-12-23, thay thế banner Home/Insights + native Insights cũ — xem §11):** `home_collapse` — strip native nằm **dưới bottom nav** ở cả 3 tab Today/Insights/Settings và được giữ nguyên khi chuyển tab (không destroy/reload — `docs/ADS_PLAN.md` §18); khi vào/quay lại nhóm tab thì mở **thẻ lớn** overlay ở đáy màn hình theo template `NativeCollapseAd` của Mixora (media 16:9, icon 48dp, badge "Ad" vàng, headline/body, CTA pill lilac, nút thu nhỏ tròn), bấm thu nhỏ → trượt xuống thành strip cùng ad (không reload). Điều kiện: `!premium`, `paywall_enabled`, `ads_enabled`, `native_home_enabled`, consent `ALLOWED`, online. Load qua waterfall `admob_native_unit_ids` (trống → test native `ca-app-pub-3940256099942544/2247696110`), timeout `ad_load_timeout_ms` (5000ms), **không retry trong phiên**; rời Home/PAUSE → destroy ad; quay lại → load mới. `native_home_reload_gap_sec` (mặc định 0 = tắt) bật timer reload khi vẫn ở Home (shimmer tối thiểu 1200ms). Landscape hiển thị strip thu gọn thay vì thẻ lớn. Không dùng Preloading API (native dùng `NativeAdLoader.load` + `NativeAdView.registerNativeAd`).
- **Không có ad ở Insights, Settings, Habit detail, Onboarding, Create dialog, Paywall** (banner và native Insights của Giai đoạn A/B đã bị xoá theo yêu cầu PO).
- Không có rewarded/interstitial chen giữa thao tác check-in.

### 4.2 GMA Next-Gen SDK + Preloading (đã xác minh 2026-12-23)

Nguồn: quick start, ad-preloading, interstitial, test-ads (link ở README).

- Dependency: `implementation("com.google.android.libraries.ads.mobile.sdk:ads-mobile-sdk:1.7.0")`.
- Yêu cầu: `minSdk >= 24` (bootstrap dùng 26), `compileSdk >= 35` (dùng 36), Kotlin >= 1.9 (dùng 2.1.0).
- **Init (background thread):**
  ```kotlin
  CoroutineScope(Dispatchers.IO).launch {
      MobileAds.initialize(
          context,
          InitializationConfig.Builder(TEST_APP_ID).build()
      ) { status ->
          // Chỉ preload/load sau khi callback hoàn tất (đặc biệt khi dùng mediation)
      }
  }
  ```
  Không gọi trên main thread (nguy cơ ANR). Có thể chờ tối đa ~30 giây theo tài liệu; coordinator của app tự timeout 4–5 giây.
- **Preload interstitial:**
  ```kotlin
  val adRequest = AdRequest.Builder(TEST_INTERSTITIAL_ID).build()
  val preloadConfig = PreloadConfiguration(adRequest, bufferSize = 2)
  InterstitialAdPreloader.start(preloadId, preloadConfig) // preloadId mặc định = adUnitId
  ```
  Buffer khuyến nghị 2; app mặc định tối đa 6 preloaded ads toàn cục (theo tài liệu). Không giữ tham chiếu ad đã preload — SDK quản lý cache/refill/expiry.
- **Poll & show (tại thời điểm cần hiển thị, Activity RESUMED):**
  ```kotlin
  val ad = InterstitialAdPreloader.pollAd(preloadId) ?: return // no-fill/empty → fallback
  ad.adEventCallback = object : InterstitialAdEventCallback {
      override fun onAdImpression() { /* log ad_impression */ }
      override fun onAdDismissedFullScreenContent() { /* log ad_dismissed; finish */ }
      override fun onAdFailedToShowFullScreenContent(error: FullScreenContentError) { /* log ad_failed */ }
      override fun onAdClicked() { /* log ad_clicked */ }
  }
  ad.show(activity)
  ```
- **Quy tắc bắt buộc:** không gọi `start`/`pollAd`/`destroy` bên trong `PreloadCallback` (post sang main handler/queue như bootstrap `LaunchAds.kt` đang làm). `PreloadCallback` nhận `onAdPreloaded(preloadId, responseInfo)`, `onAdFailedToPreload(preloadId, adError)`, `onAdsExhausted(preloadId)`.
- **Destroy:** gọi `InterstitialAdPreloader.destroy(preloadId)`/`destroyAll()` khi không còn cần (Activity destroy, đổi network, hoàn tất launch) để tránh giữ cache/tài nguyên.
- **Test IDs (chính thức):**
  - App ID: `ca-app-pub-3940256099942544~3347511713` (Manifest meta-data `com.google.android.gms.ads.APPLICATION_ID`).
  - Interstitial: `ca-app-pub-3940256099942544/1033173712`.
  - Tham khảo nếu thêm format: App Open `.../9257395921`, Banner adaptive `.../9214589741`, Banner fixed `.../6300978111`, Rewarded `.../5224354917`.
  - Emulator được coi là test device tự động. Test unit của Google chỉ trả quảng cáo Google; mediation thật cần test device + test mode từng network và không hiển thị nhãn "Test Ad".

### 4.3 Multi ad network

**Yêu cầu:** "Ưu tiên multi ad network handling: tích hợp nhiều ad network và có thể chuyển đổi giữa chúng."

**Thiết kế:**
- `ad_network_priority` (Remote Config, mặc định `"admob,unity"` hoặc `"admob"` để an toàn) quyết định thứ tự thử.
- Mỗi network là một implementation của `InterstitialAdSource`; `AdNetworkRouter` thử lần lượt:
  1. Network đầu tiên khả dụng (đã cấu hình ID/consent) → preload/show.
  2. Nếu fail/no-fill/timeout → thử network kế tiếp (trong cùng ngân sách timeout nếu có thể; hoặc network kế tiếp cho lần mở sau để không kéo dài splash).
  3. Ghi `ad_network_selected`, `ad_loaded`, `ad_impression`/`ad_failed` kèm `network`.
- **AdMob (primary):** GMA Next-Gen + Preloading. Network thực tế của mediation lấy từ `ad.getResponseInfo().mediationAdapterClassName` (theo tài liệu Next-Gen mediation) và log vào analytics.
- **Network thứ hai — chọn 1 trong 2 hướng:**
  - **A. Direct SDK (đơn giản, không cần tài khoản AdMob mediation):** Unity Ads SDK (`com.unity3d.ads:unity-ads`, bootstrap đang dùng `4.16.2`; phiên bản mới hơn cần kiểm tra tương thích) với `UnityAds.initialize/load/show`; cần `Unity Game ID` + placement ID (có thể truyền qua `gradle.properties`/BuildConfig, không commit giá trị thật; để trống thì bỏ qua network này). Mặc định dùng test mode (`testMode=true` trong debug). Đây là hướng bootstrap hiện đang đi (`LaunchAds.kt`).
  - **B. AdMob Mediation adapter (khuyến nghị nếu PO có tài khoản AdMob):** dùng mediation để AdMob tự đấu giá/waterfall giữa Google và mạng thứ ba. Adapter Next-Gen đã xác minh với `ads-mobile-sdk:1.7.0`:
    - **Meta Audience Network** (bidding-only): `com.google.ads.mediation:facebook:6.22.1.0` (Meta SDK 6.22.1); hỗ trợ banner/interstitial/rewarded/native.
    - **Pangle:** cần thêm repo `https://artifact.bytedance.com/repository/pangle/` trong `settings.gradle`; `com.google.ads.mediation:pangle:8.5.0.2.0`; hỗ trợ bidding + waterfall.
    - **Unity Ads:** `com.unity3d.ads:unity-ads:4.22.0` + `com.google.ads.mediation:unity:4.22.0.0` (bidding-only); adapter có `UnityMediationAdapter.setTestMode()`.
    - **AppLovin:** `com.google.ads.mediation:applovin:13.7.1.0` (bidding + waterfall).
    - Khi thêm adapter phải loại trừ toàn cục legacy SDK:
      ```kotlin
      configurations.configureEach {
          exclude(group = "com.google.android.gms", module = "play-services-ads")
          exclude(group = "com.google.android.gms", module = "play-services-ads-lite")
      }
      ```
    - Cần mediation group/ad source mapping trên AdMob UI + tài khoản từng network + test mode; **không thể có fill thật nếu không có các tài khoản này**.
- **Trạng thái trong bài test (trung thực):** không có tài khoản ad network/AdMob mediation trong workspace. Vì vậy bản demo dùng test IDs của Google và (nếu có Game ID test của Unity) có thể test direct SDK ở test mode; fill từ mạng thứ ba thật sẽ không xuất hiện. Kiến trúc router + analytics network đã sẵn sàng để cắm ID/account khi PO cung cấp. Không tuyên bố đã có fill đa mạng thật nếu chưa kiểm chứng.
- **Ưu tiên triển khai:** hoàn thành AdMob Next-Gen Preloading trước (bắt buộc), sau đó direct Unity fallback (đã có bootstrap), sau đó (nếu còn thời gian và PO có account) thêm mediation adapter. Không thêm nhiều adapter cùng lúc gây nặng APK và rủi ro build.

### 4.4 Remote Config keys cho ads/paywall

| Key | Kiểu | Mặc định local | Ý nghĩa |
|---|---|---|---|
| `ads_enabled` | bool | `true` | Bật/tắt toàn bộ quảng cáo |
| `interstitial_open_enabled` | bool | `true` | Bật/tắt interstitial khi mở app (launch, hiện trên splash) |
| `interstitial_inapp_enabled` | bool | `true` | Bật/tắt in-app interstitial (sau khi đóng paywall không mua) |
| `app_open_enabled` | bool | `true` | Bật/tắt app open ad khi app trở lại foreground (warm resume) |
| `rewarded_enabled` | bool | `true` | Bật/tắt rewarded ad (nút "Watch video · +1 slot" khi hết free slot) |
| `inter_ad_gap_sec` | long | `30` | Gap tối thiểu inter→inter (launch + in-app); 0 = tắt luật |
| `open_ad_gap_sec` | long | `7` | Gap tối thiểu app open→app open |
| `open_ad_inter_ad_gap_sec` | long | `7` | Gap chéo inter↔app open (cả hai chiều) |
| `admob_app_open_unit_id` | string | `""` | Ad unit app open (trống → test ID ở debug) |
| `admob_rewarded_unit_id` | string | `""` | Ad unit rewarded (trống → test ID ở debug) |
| `interstitial_on_first_launch` | bool | `true` | Cho phép interstitial ở lần mở đầu tiên: chờ onboarding hoàn tất (tối đa 120s) rồi hiện trên Home; đặt `false` để bỏ qua lần đầu (`ad_skipped reason=first_launch`) |
| `interstitial_open_min_interval_sec` | long | `0` | Khoảng cách tối thiểu giữa 2 lần show launch interstitial (0 = mỗi cold launch nếu đủ điều kiện) |
| `interstitial_preload_buffer_size` | long | `2` | Buffer preload (khuyến nghị 2) |
| `ad_network_priority` | string | `"admob"` | Danh sách network theo thứ tự, phân tách dấu phẩy; ví dụ `"admob,unity"` |
| `admob_interstitial_unit_id` | string | test interstitial ID | Ad unit interstitial (để trống → dùng default test ID ở debug) |
| `paywall_enabled` | bool | `true` | Bật/tắt paywall; false = mở khóa Pro demo |
| `free_habit_limit` | long | `3` | Số habit tối đa cho free |
| `paywall_show_onboarding_offer` | bool | `false` | Hiện offer ở cuối onboarding |
| `paywall_soft_prompt_after_checkins` | long | `0` | Số check-in để hiện soft paywall (0 = tắt) |
| `paywall_experiment_variant` | string | `"control"` | Variant A/B (annual-first vs weekly-first) |
| `paywall_default_plan` | string | `"annual"` | Plan mặc định được chọn |
| `paywall_annual_price` | string | `"$29.99/year"` | Giá hiển thị (mock) |
| `paywall_weekly_price` | string | `"$4.99/week"` | Giá hiển thị (mock) |
| `admob_native_unit_ids` | string (CSV) | `""` | Danh sách native unit ID theo thứ tự waterfall cho Home collapse ad; trống → test native ID |
| `native_home_enabled` | bool | `true` | Bật/tắt native collapsible ad dưới bottom nav ở Home |
| `native_home_reload_gap_sec` | long | `0` | Chu kỳ tự reload ad Home khi vẫn ở Home (0 = chỉ load khi quay lại Home; clamp 0..600) |
| `ad_load_timeout_ms` | long | `5000` | Timeout load native Home (clamp 1000..15000) |
| `native_language_1_enabled` | bool | `true` | Bật/tắt native ad slot 1 ở Language screen (first run) |
| `admob_native_language_1_unit_ids` | string (CSV) | `""` | Waterfall native unit ID cho Language slot 1; trống → test native ID; floor `high` |
| `native_language_2_enabled` | bool | `true` | Bật/tắt native ad slot 2 ở Language screen (preload, crossfade khi chạm ngôn ngữ lần đầu) |
| `admob_native_language_2_unit_ids` | string (CSV) | `""` | Waterfall native unit ID cho Language slot 2; trống → test native ID; floor `normal` |
| `native_onboarding_full_enabled` | bool | `true` | Bật/tắt native full-screen giữa bước onboarding 2→3 |
| `admob_native_onboarding_unit_ids` | string (CSV) | `""` | Waterfall native unit ID cho onboarding full-screen; trống → test native ID |
| `banner_habit_detail_enabled` | bool | `true` | Bật/tắt anchored adaptive banner ở Habit detail (bottomBar) |
| `admob_banner_habit_detail_unit_ids` | string (CSV) | `""` | Waterfall banner unit ID cho Habit detail; trống → `TEST_BANNER` (`ca-app-pub-3940256099942544/6300978111`) |

Defaults phải nằm trong code/resource để app hoạt động offline ngay lần đầu; Remote Config chỉ override khi fetch thành công. Firebase thật lưu **last-known-good cache** trong DataStore (`RemoteConfigCache`, dạng `key:base64url(value)`), merge với defaults khi fetch lỗi/offline; cache sai định dạng hoặc key lạ bị bỏ qua. Debug build có **debug override** (`DebugAdOverrides` + dialog `Ads debug` trong Settings) để QA bật/tắt từng vị trí (**10 toggle:** `ads_enabled`, `interstitial_open_enabled`, `interstitial_inapp_enabled`, `app_open_enabled`, `rewarded_enabled`, `native_home_enabled`, `native_language_1_enabled`, `native_language_2_enabled`, `native_onboarding_full_enabled`, `banner_habit_detail_enabled`) mà không cần build lại — chỉ áp dụng trên máy, không ghi vào RC. Chi tiết Firebase: `docs/ANALYTICS.md`. (Tổng **38 key**; 6 key banner/Insights của Giai đoạn A/B đã bỏ ngày 2026-12-23 — xem §11; 8 key của Giai đoạn C thêm ngày 2026-12-24 — xem §12; 8 key của placement mở rộng thêm ngày 2026-12-25 — xem §13. Template 38 key khớp 1-1 `remote_config_defaults.xml`; Firebase Console mới publish 30 key cũ, 8 key mới đang dùng default local — cần PO publish lại.)

## 5. Consent & policy (Giai đoạn A, 2026-12-23)

- **UMP (Google User Messaging Platform) `com.google.android.ump:user-messaging-platform:4.0.0`** là cổng bắt buộc cho mọi ad request (interstitial + banner + native). Luồng trong `ads/AdsInitializer.kt`: `requestConsentInfoUpdate(activity, params, ...)` → `loadAndShowConsentFormIfRequired(activity, ...)` → `onConsentGathered` → `MobileAds.initialize` trên thread `gma-init` (chỉ sau callback) → `AdConsentStatus.ALLOWED` khi `canRequestAds()`; lỗi mạng/update → `FAILED` và không request ad (`ad_skipped reason=consent/consent_pending`). Không chặn app: từ chối consent vẫn dùng đủ tính năng, không có ads.
- **Privacy options:** khi `privacyOptionsRequirementStatus` yêu cầu, Settings hiện hàng `Privacy options` → `showPrivacyOptions(activity)` (form UMP chuẩn); log `privacy_options_opened`/`privacy_options_result`.
- **Debug geography EEA:** chỉ bật khi `BuildConfig.DEBUG && BuildConfig.UMP_DEBUG_EEA` (build bằng `-PumpDebugEea=true`, không dùng cho bản nộp) để QA thấy form consent trên emulator. Không đặt test device hash trong code.
- **Lưu ý UMP testing phase:** với test App ID, sau khi chọn "Do not consent" `canRequestAds()` vẫn có thể trả `true` (hành vi đã biết của UMP test mode). App vẫn gate đúng theo `canRequestAds()` — đây không phải bug app; muốn kiểm chứng nhánh chặn thật cần AdMob account + Privacy & messaging thật. Nguồn đối chiếu (kiểm tra 2026-12-23): [StackOverflow 77665962](https://stackoverflow.com/questions/77665962/in-android-ump-canrequestads-doesnt-return-false-when-user-select-do-not-c), [Unity Discussions — IronSource/UMP](https://discussions.unity.com/t/ironsource-with-google-consent-management-platform-cmp-and-user-messaging-platform-ump/936903?page=2), [StackOverflow 79371638](https://stackoverflow.com/questions/79371638/how-to-setup-ad-mediation-sources-to-use-gdpr-and-coppa-us-user-choices-got-f).
- **Policy AdMob:** không tự click ad, không đặt ad che nút CTA/check-in; ad không đặt trong Create dialog/Paywall/Insights/Settings. Placement hiện tại: launch interstitial trên splash, in-app interstitial sau khi đóng paywall không mua, app open khi quay lại app, rewarded opt-in ở dialog giới hạn habit, native Home (strip dưới bottom nav + thẻ lớn có nút thu nhỏ), native Language 1/2 (trong layout, không overlay), native full-screen giữa onboarding bước 2→3 (có nút `Close`), banner Habit Detail (trong `bottomBar`, không đè nội dung). Popup AdMob Native Validator (test ad) đã bị tắt bằng `setNativeValidatorDisabled()` vì che CTA `Start now` — validator đã xác nhận "No implementation issues found". Ad SDK không thu thập dữ liệu ngoài mục đích quảng cáo; Privacy dialog trong Settings mô tả ngắn gọn AdMob test ads + Firebase Analytics ẩn danh. Trước khi release thật cần UMP account thật, data safety declaration và age gate (ngoài phạm vi bài test).

## 6. KPI & giả thuyết

| Chỉ số | Định nghĩa | Giả thuyết cần đo |
|---|---|---|
| Ad impressions/DAU | Số impression interstitial / DAU | 0.5–1.5 (tùy tần suất) |
| Launch ad show rate | Số lần show / số cold launch đủ điều kiện | ≥ 70% khi online |
| Launch ad latency | Thời gian từ onCreate đến khi show xong | ≤ 3–4 giây (timeout 4.5s) |
| Paywall view rate | Số user thấy paywall / DAU | 5–15% |
| Mock purchase rate | Mock purchase / paywall view | 2–5% (giả thuyết) |
| Pro take rate | User mock Pro / user active | 1–3% (giả thuyết) |
| ARPDAU (mock) | (ads giả định eCPM + mock IAP) / DAU | Chỉ minh họa, không cam kết |

**Không cam kết doanh thu/eCPM/fill rate** vì không có dữ liệu thật và không có tài khoản mạng quảng cáo. Trong product notes, ghi rõ đây là giả thuyết và cách đo bằng công cụ thật (AdMob reporting, Firebase/Analytics, BigQuery).

## 7. Rủi ro & giảm thiểu

| Rủi ro | Giảm thiểu |
|---|---|
| Interstitial treo app khi mạng chậm | Timeout cứng, không chặn UI, kiểm tra RESUMED/offline, destroy preloader |
| Ad SDK gây ANR do init main thread | Init trên background thread; chờ callback; không gọi preload trước khi init xong |
| Multi-network làm tăng phức tạp/APK | Chỉ tích hợp 1 network phụ; router đơn giản; bật/tắt qua config |
| Paywall gây hiểu nhầm thu tiền | Ghi rõ "Demo only. No payment"; không dùng billing thật |
| Vượt free limit gây khó chịu | Giới hạn 3 habit hợp lý; có "Not now"; có thể tắt paywall qua Remote Config |
| Thiếu tài khoản mạng thứ ba | Dùng test IDs/direct SDK; ghi rõ giới hạn; chuẩn bị sẵn cấu hình cho PO cung cấp |

## 8. Ghi chú triển khai Phase 3 (2026-12-23)

- **Luồng launch ad:** `MainActivity.onCreate` → `LaunchAdCoordinator.triggerOnce(activity, lifecycleScope)` (chỉ 1 lần mỗi process nhờ `AtomicBoolean`; warm resume không show lại). Thứ tự kiểm tra: premium / `paywall_enabled=false` → `premium`; `!ads_enabled || !interstitial_open_enabled` → `disabled`; chưa onboard → nếu `interstitial_on_first_launch=false` thì skip `first_launch`; mặc định `true` thì chờ tối đa 120s cho onboarding xong rồi đi tiếp; `interstitial_open_min_interval_sec` so với `last_interstitial_shown_at` đã lưu trong DataStore → `frequency_cap`; offline → `offline`; Activity chưa RESUMED → `not_resumed`.
- **Ngân sách load:** 8000ms tổng cho toàn bộ init+preload (và fallback network) đo bằng `AdClock` (monotonic); hết ngân sách → `ad_failed(stage=timeout)` + `ad_skipped(reason=timeout)` rồi vào app bình thường. Không chặn UI/splash. (Tăng từ 4500ms sau khi PO báo không thấy ad: trên emulator mạng chậm, GMA init+load thực tế 4–6 giây nên 4500ms cắt ngang ngay lúc request vừa gửi.)
- **GMA Next-Gen (`ads/GmaInterstitialSource.kt`):** `MobileAds.initialize` trên background thread (chỉ gọi lại nếu `!MobileAds.isInitialized`), chờ callback rồi mới `InterstitialAdPreloader.start(preloadId, PreloadConfiguration(AdRequest(unitId), bufferSize))`; `pollAd` khi show; `PreloadCallback` chỉ post sang main handler, không gọi `start`/`pollAd`/`destroy` trong callback; `destroy(preloadId)` sau khi show/timeout/lỗi. Unit ID lấy từ `admob_interstitial_unit_id`, trống → test ID `ca-app-pub-3940256099942544/1033173712`. `bufferSize` clamp 1..5 (mặc định 2).
- **Multi-network (`ads/AdNetworkRouter.kt` + `UnityInterstitialSource.kt`):** `ad_network_priority` là danh sách id cách nhau dấu phẩy (`admob`, `unity`); network chưa cấu hình bị bỏ qua (Unity cần `unity_game_id` hoặc Gradle property `unityGameId`, mặc định trống → không được chọn; placement mặc định `Interstitial_Android`; test mode = `BuildConfig.DEBUG`). Fallback sang network kế tiếp khi load fail/timeout hoặc show fail trong cùng ngân sách 8000ms. Mediation adapter của GMA không thêm để tránh phình APK và cần tài khoản thật.
- **Paywall entry points & A/B:** `habit_limit`, `home_header` (nút `Try Pro`/`Pro demo` ở header Home; tên cũ `home_banner` đổi 2026-12-23 vì không còn banner), `settings`, `soft_prompt` (sau khi tổng check-in đạt `paywall_soft_prompt_after_checkins` > 0, một lần duy nhất — lưu `paywall_soft_prompt_shown`), `onboarding_offer` (khi `paywall_show_onboarding_offer=true`, một lần khi hoàn tất onboarding). `paywall_experiment_variant=weekly_first` → chọn Weekly mặc định, ngược lại dùng `paywall_default_plan`. Đóng paywall lúc đang xử lý purchase → log `purchase_mock_cancelled`. `paywall_enabled=false` → ẩn Try Pro/Go Pro, không giới hạn free habit, bỏ qua ads (coi như Pro demo).
- **Chưa kiểm chứng thật:** fill quảng cáo ngoài Google/Unity cần game ID + tài khoản thật; Remote Config/Analytics trên Firebase Console cần `google-services.json` (không có trong repo). Trên emulator `Pixel_4` (mạng chậm): sau khi tăng ngân sách lên 8000ms, fresh data → Skip onboarding → AdMob test interstitial hiện sau ~4.2s (`ad_loaded latency_ms=4171`), cold launch lại load 4246ms và hiện; trước đó với 4500ms có lần bị timeout ngay lúc GMA vừa gửi request. Trước đây (mặc định `interstitial_on_first_launch=false`) lần mở đầu sau cài luôn skip `first_launch`.


## 9. Ghi chú triển khai Giai đoạn A — UMP + banner + RC cache (2026-12-23) *(banner đã bỏ 2026-12-23 — xem §11)*

Kế hoạch gốc và kết quả chi tiết: `docs/ADS_PLAN.md` (§13), bằng chứng kiểm chứng: `docs/PROGRESS.md` §21.

- **Class chính:** `ads/AdConsent.kt` (enum `AdConsentStatus`, interface `AdConsentGate` với `status`, `privacyOptionsRequired`, `ensureStarted(activity)`, `awaitAllowed(timeoutMs)`, `showPrivacyOptions(activity)`; implementation `AdConsentRepository` dùng UMP + `AdsInitializer`), `ads/AdsInitializer.kt` (init GMA dùng chung trên thread `gma-init`, mutex tránh init trùng; `MobileAds.isInitialized` guard; `resolveAppId` từ manifest meta-data fallback test App ID), `ads/AdUnitCatalog.kt`, `ads/AdWaterfall.kt`, `ads/BannerPolicy.kt`, `ads/GmaBannerSource.kt`, `ads/BannerAdViewModel.kt`, `ads/AdBannerSlot.kt`.
- **Thứ tự khởi tạo:** `MainActivity.onCreate` → `adConsentGate.ensureStarted(this)` (không chặn main thread) song song `launchAdCoordinator.triggerOnce(...)`; interstitial chờ `awaitAllowed(4000ms)` rồi mới chọn network; banner chỉ load khi status `ALLOWED`; nếu consent chưa xong, banner ở trạng thái `consent_pending` (ẩn, không log skip).
- **Banner state:** `BannerAdViewModel` combine `flags`, `premium`, `consent`, `placement` → `reconcile`: Hide → `releaseCurrentView()` + log `ad_skipped` một lần cho mỗi lý do; Show → nếu đã có view thì giữ, nếu không → `startLoad(activity)` (waterfall có timeout, retry 3 lần); `onResume` → reconcile/load lại nếu cần; `onPause` → dừng timer; `onScreenDisposed` → `tearDown()` destroy. View được giữ trong `StateFlow<AdView?>` và gắn bằng `AndroidView(factory = { view })` với `key(view)` để đổi view khi reload/xoay.
- **Analytics banner:** `ad_requested`/`ad_loaded`/`ad_failed` (stage `init`/`load`/`timeout`/`no_units`, `error_code`, `unit_index`, `unit_source`), `ad_impression`, `ad_clicked`, `ad_paid` (`value_micros`, `currency`), `ad_skipped` (`reason` = `premium`/`disabled`/`consent`/`offline`). Interstitial launch giữ nguyên event cũ, thêm `reason=consent` khi consent không ALLOWED.
- **Debug override:** dialog `Ads debug` trong Settings (chỉ hiện ở debug build) có 4 toggle (`ads_enabled`, `banner_home_enabled`, `banner_insights_enabled`, `native_insights_enabled`) và nút `Use Remote Config values` để xoá override; lưu trong DataStore riêng (`DebugAdOverrides`), không đụng RC/cache.
- **UI test hook:** `MainActivity.EXTRA_DISABLE_ADS` (chỉ `BuildConfig.DEBUG`) đặt `debugAdOverrides.setAdsEnabled(false)` trước khi trigger launch ad để test Compose không bị interstitial AdMob che; app thật không dùng.
- **Giới hạn:** banner chỉ compose khi cuộn tới cuối Home/Insights (end-of-scroll); không có shimmer; chưa kiểm chứng Firebase thật/UMP form thật/fill ngoài Google.

## 10. Ghi chú triển khai Giai đoạn B — Native Insights (2026-12-23) *(đã bỏ 2026-12-23 — xem §11)*

Kế hoạch gốc và kết quả chi tiết: `docs/ADS_PLAN.md` (§14), bằng chứng kiểm chứng: `docs/PROGRESS.md` §22.

- **Class chính:** `ads/GmaNativeSource.kt` (`NativeAdSource` + `NativeAdEvents`; `NativeAdLoader.load(NativeAdRequest.Builder(unitId, listOf(NATIVE)).build(), ...)`, gán `NativeAdEventCallback` cho `ad_impression`/`ad_clicked`/`ad_paid`, destroy ad khi coroutine bị cancel), `ads/NativeAdPolicy.kt`, `ads/NativeInsightsViewModel.kt` (`NativeInsightsState`: `Idle`/`Loading`/`Ready(ad)`/`Failed`, cờ `decided`), `ads/AdInsightsSlot.kt` (thay `AdBannerSlot(INSIGHTS)` trong `InsightsScreen`), `feature/insights/NativeAdCard.kt` (`NativeAdView` + `MediaView` trong `AndroidView`, destroy `view` + `ad` khi dispose).
- **Chọn giữa native và banner:** `decided=false` (chưa resume lần đầu) → không compose gì; `Ready` → `NativeAdCard`; `Loading` → không compose gì (tránh nháy banner); `Idle`/`Failed` khi `decided=true` → `AdBannerSlot(INSIGHTS)`. Native fail/timeout/`no_units` không retry → banner thay thế.
- **Analytics native:** cùng bộ event với banner, `ad_format=native`, `placement=insights_native`, `network=admob`, `unit_index`, `unit_source`; `ad_paid` (`value_micros`, `currency`); `ad_skipped` không log `consent_pending`.
- **Test ad:** Google hiện overlay "AdMob native ad validator – No implementation issues found" với test unit ID (chỉ test/debug); chứng tỏ đăng ký asset hợp lệ, không có với ad thật.
- **Giới hạn:** chưa kiểm chứng native fail→banner trên UI thật (đã có unit test), ad thật không validator, font 200%/TalkBack cho native card, airplane riêng cho native (policy đã unit test), fill ngoài Google, Firebase thật.

## 11. Thay đổi placement theo hướng Mixora — Home collapse ad (2026-12-23)

PO yêu cầu dùng template native collapsible của Mixora, đặt ad **dưới bottom nav ở Home**, bỏ native ad ở Insights và chắt lọc placement. Chi tiết kế hoạch/quyết định: `docs/ADS_PLAN.md` §15; bằng chứng: `docs/PROGRESS.md` §23.

- **Placement cuối cùng:** (1) `launch` interstitial cold launch (không đổi, bắt buộc theo đề bài); (2) `home_collapse` native collapsible ở Home — strip nằm dưới bottom nav, mở thẻ lớn overlay khi vào/quay lại Home, nút thu nhỏ trượt xuống thành strip cùng ad. **Không có ad** ở Insights, Settings, Habit detail.
- **Đã xoá:** `AdBannerSlot`, `BannerAdViewModel`, `BannerPolicy`, `GmaBannerSource`, `AdInsightsSlot`, `NativeInsightsViewModel`, `feature/insights/NativeAdCard` và 6 RC key banner/Insights. Tổng RC còn **22 key**. Debug override còn `ads_enabled` + `native_home_enabled`.
- **Class mới:** `ads/HomeCollapseAdViewModel.kt` (`HomeCollapseAdState`: `Hidden`/`Loading`/`Large(ad)`/`Small(ad)`; combine flags/premium/consent; analytics `ad_requested`/`ad_loaded`/`ad_failed`/`ad_impression`/`ad_clicked`/`ad_paid`/`ad_skipped` với `placement=home_collapse`; destroy ad khi rời Home/reload/onCleared), `ads/HomeCollapseAdSlot.kt` (`HomeCollapseAdStrip` trong bottom bar, `HomeCollapseAdOverlay` thẻ lớn, shimmer, view builder theo template Mixora, `BentoLilac` CTA).
- **Hành vi:** xem §4.1 và `docs/ADS_PLAN.md` §15.1. Landscape dùng strip thu gọn thay vì thẻ lớn.

## 12. Ads Giai đoạn C — App Open, in-app interstitial, rewarded, gap gate, cờ theo vị trí, splash interstitial (2026-12-24)

Kế hoạch/quyết định/trade-off: `docs/ADS_PLAN.md` §16; bằng chứng: `docs/PROGRESS.md` §24.

- **4 vị trí full-screen/native (đều có cờ RC riêng):** `launch` interstitial hiện **trên splash** (`LaunchSplashScreen` chờ `LaunchAdCoordinator.launchGateDone`); `in_app` interstitial sau khi đóng paywall không mua (`onPaywallClosedWithoutPurchase`, chỉ khi `purchaseCompleted=false`); `app_open` khi `MainActivity` warm resume (bỏ qua foreground đầu tiên, TTL 4h, preload khi consent ALLOWED + `ProcessLifecycleOwner.onStop`); `extra_habit_slot` rewarded opt-in trong dialog `Free slots full` khi tạo habit thứ 4 (tối đa 1 bonus slot/ngày, lưu `localDate` trong DataStore); `home_collapse` native Home (không đổi).
- **Gap gate (`AdGapGate`):** `inter_ad_gap_sec=30` (inter→inter), `open_ad_gap_sec=7` (open→open), `open_ad_inter_ad_gap_sec=7` (inter↔open); lưu `lastInterstitialShownAt`/`lastAppOpenShownAt` trong DataStore + mirror in-memory; skip `gap` khi chưa đủ; `FullScreenGate` đảm bảo 1 ad toàn màn hình một lúc (`busy`).
- **Chống chuỗi ad:** click bất kỳ ad full-screen → app open kế tiếp skip `after_ad_click`; vừa xem rewarded → app open skip `after_rewarded`.
- **Remote Config 30 key (8 key mới của Giai đoạn C; tổng hiện 38 key sau placement mở rộng 2026-12-25 — xem §13):** `interstitial_inapp_enabled`, `app_open_enabled`, `rewarded_enabled`, `inter_ad_gap_sec`, `open_ad_gap_sec`, `open_ad_inter_ad_gap_sec`, `admob_app_open_unit_id`, `admob_rewarded_unit_id`. Test IDs: app open `ca-app-pub-3940256099942544/9257395921`, rewarded `ca-app-pub-3940256099942544/5224354917`. `Ads debug` có toggle cho từng vị trí + `Use Remote Config values`.
- **Class mới:** `ads/AdGapGate.kt`, `ads/FullScreenGate.kt`, `ads/AppOpenAdCoordinator.kt`, `ads/GmaAppOpenSource.kt`, `ads/InAppInterstitialCoordinator.kt` (`@InAppAdRouter`), `ads/RewardedAdCoordinator.kt`, `ads/GmaRewardedSource.kt`, `navigation/LaunchSplashScreen.kt`, `domain/repository/RewardSlotRepository.kt`, `data/repository/DataStoreRewardSlotRepository.kt`.
- **Hạn chế:** chỉ kiểm chứng bằng AdMob test ads + dev fallback; chưa kiểm chứng Firebase thật, UMP form thật, fill Unity/mediation, xoay/process-death giữa lúc ad đang show, TalkBack/font 200% cho dialog/splash mới.

## 13. Placement mở rộng — Language native, Onboarding full-screen, Habit Detail banner (2026-12-25)

Kế hoạch/quyết định/trade-off: `docs/ADS_PLAN.md` §19; bằng chứng kiểm chứng: `docs/PROGRESS.md` §31.

- **Language screen:** 2 native slot `language_native_1` (floor `high`, hiện trước) + `language_native_2` (preload sẵn, floor `normal`); chạm chọn ngôn ngữ lần đầu → crossfade sang slot 2; waterfall riêng `admob_native_language_1_unit_ids` / `admob_native_language_2_unit_ids`; `AdUnitCatalog.floorTier(csv, index, total)` gắn `floor_tier` (`test`/`high`/`normal`) vào event ad.
- **Onboarding full-screen:** native overlay `onboarding_native_full` hiện giữa bước 2 (`habits`) và bước 3 (`ready`); preload từ Language screen; chỉ show khi ad ready + consent ALLOWED + online + chưa Premium + cờ bật; đóng → `ad_dismissed` (`shown_duration_ms`) rồi vào bước 3; waterfall `admob_native_onboarding_unit_ids`.
- **Habit detail:** anchored adaptive banner `habit_detail_banner` gắn `Scaffold.bottomBar` (`HabitDetailBannerSlot`, `WeakReference<Activity>`, shimmer, teardown khi rời màn); waterfall `admob_banner_habit_detail_unit_ids`, fallback `AdUnitCatalog.TEST_BANNER`.
- **Home collapse:** palette-aware light/dark (`rememberAdPalette()`), `MediaView` `FIT_CENTER`.
- **Remote Config 38 key, `Ads debug` 10 toggle, `NativeAdPolicy.decide(..., placementEnabled)`**; 8 key mới chưa publish lên Firebase Console (default local đang bật + test unit ID).
