# Ads Plan — HabitFlow (UMP → Load ads → Remote Config)

Ngày lập: 2026-12-23 · Cập nhật: 2026-12-29 (Language screen compact, không đổi logic ad) · Trạng thái: **Giai đoạn A DONE 2026-12-23** (§13), **Giai đoạn B DONE 2026-12-23** (§14, sau đó bỏ native Insights ở §15), **Home collapse refactor 2026-12-23** (§15), **Giai đoạn C DONE 2026-12-24** (§16: app open, in-app interstitial, rewarded, gap gate, splash interstitial), **giữ native Home khi chuyển tab 2026-12-24** (§18), **placement mở rộng 2026-12-25** (§19: native Language 1/2, native full-screen Onboarding, banner Habit Detail, Home palette-aware, tắt popup Native Validator), **Language compact 2026-12-25/29** (§20: grid 2 cột, ad vẫn dưới grid/CTA) · Tổng **38 RC key**, **10 debug toggle** · Deadline nộp bài gốc: 12h00 ngày 26/12/2026 (đã nộp; Round 3 phỏng vấn 11h00 31/12/2026).

Tài liệu này trả lời yêu cầu của PO: *"đặt vị trí ads, tham khảo Mixora từ khâu UMP → load ads → Remote Config"*. Nguồn tham chiếu là code thật của Mixora (`D:\wavez\Mixora`, package `com.summers.djmusicmixer`) đã đọc ngày 2026-12-23; HabitFlow hiện tại đã đọc cùng ngày. Mọi tên class/file Mixora trong tài liệu là để đối chiếu, **không copy nguyên** — HabitFlow giữ single-module, ít class, đúng phạm vi MVP.

## 1. Tóm tắt điều hành (đề xuất)

| Hạng mục | Đề xuất cho HabitFlow |
|---|---|
| Định dạng quảng cáo | **Giai đoạn A (làm ngay):** interstitial cold-launch (đã có) + **adaptive banner trên Home** + **adaptive banner trên Insights**. **Giai đoạn B (P1):** native card cuối Insights. **Giai đoạn C (P2, mặc định tắt):** App Open, interstitial in-app, rewarded "extra habit slot". |
| UMP | Thêm `com.google.android.ump:user-messaging-platform:4.0.0`; consent là **cổng bắt buộc** cho mọi ad request; theo đúng thứ tự Mixora `Ads.kt`; thêm hàng **"Privacy options"** trong Settings khi UMP yêu cầu; form không chặn app (từ chối consent → app vẫn chạy đủ tính năng, không ads). |
| Load ads | Tách phần init GMA dùng chung (`AdsInitializer`) thay vì để `GmaInterstitialSource` tự init; thêm `AdWaterfall` (thử lần lượt danh sách ad unit ID như Mixora `WaterfallLoader`); banner có state holder sống theo vòng đời Compose (load khi RESUMED, auto-reload có gap, destroy khi rời màn); **giữ GMA Next-Gen Preloading API** cho interstitial để không mất yêu cầu R6. |
| Remote Config | Giữ nguyên key cũ (tương thích ngược), thêm key theo placement (`banner_home_enabled`, `banner_insights_enabled`, `native_insights_enabled`, …) + danh sách unit ID dạng CSV; **last-known-good cache** trong DataStore (như Mixora `AppPreferences`); fetch lúc app start; debug override trong Settings (chỉ bản debug) để QA bật/tắt placement mà không build lại. |
| Mặc định cho demo | **Tất cả placement Giai đoạn A bật mặc định** (`ads_enabled=true`, `banner_home_enabled=true`, `banner_insights_enabled=true`) để người chấm mở app tươi thấy ngay interstitial + banner; tắt từng cái qua RC khi cần. |
| Không làm | Không đặt ad ở Onboarding, Create Habit dialog, Paywall, Habit detail, cạnh nút check-in/New habit; không overlay che CTA; không rewarded/in-app interstitial/App Open mặc định; không thêm mediation adapter (chưa có tài khoản thật); không Adjust (HabitFlow không dùng Adjust). |
| Ước lượng | Giai đoạn A: ~0,5–0,75 ngày công (1 phiên làm việc + build/test/manual/APK). Giai đoạn B: ~0,4 ngày. Giai đoạn C: ~1 ngày (chỉ làm nếu còn thời gian và PO muốn). |

## 2. Hiện trạng & khoảng trống

### 2.1 HabitFlow đang có (kiểm chứng từ code, 2026-12-23)

- `ads/LaunchAdCoordinator.kt` — interstitial cold launch 1 lần/process: kiểm tra premium → disabled → first_launch/onboarding → frequency cap (`lastInterstitialShownAt` trong DataStore) → offline → host RESUMED; load budget `LOAD_BUDGET_MS = 8000`; log `network_selected`, `ad_requested`, `ad_loaded(latency_ms)`, `ad_impression`, `ad_clicked`, `ad_dismissed`, `ad_failed`, `ad_skipped(reason)`.
- `ads/GmaInterstitialSource.kt` — tự gọi `MobileAds.initialize` (background) rồi `InterstitialAdPreloader.start(...)` + `pollAd` + `destroy`; unit ID từ `admob_interstitial_unit_id`, trống → test ID `ca-app-pub-3940256099942544/1033173712`.
- `ads/AdNetworkRouter.kt` + `UnityInterstitialSource.kt` — router theo `ad_network_priority`, fallback network kế tiếp.
- `domain/model/AppFlags.kt` + `data/firebase/RemoteConfigFlags.kt` + `res/xml/remote_config_defaults.xml` — 18 key (ads/paywall/onboarding); `LocalFeatureFlagRepository` (dev fallback) / `FirebaseFeatureFlagRepository` (chỉ khi có `google-services.json`).
- **Chưa có:** UMP/consent, banner, native, app open, rewarded, in-app interstitial, per-placement switch, waterfall nhiều unit ID, last-known-good cache, "Privacy options", debug override flag.

### 2.2 Mixora đang có (đọc từ `D:\wavez\Mixora\app\src\main\java\com\summers\djmusicmixer\core\ads`)

| File Mixora | Vai trò | Điều HabitFlow nên học |
|---|---|---|
| `Ads.kt` (178 dòng) | UMP + init + privacy options | `requestConsentInfoUpdate` → `canRequestAds()` → `MediationSdks.applyConsent` + `MobileAds.initialize` (IO thread, callback về main) → `loadAndShowConsentFormIfRequired` → `onConsentGathered`; `showPrivacyOptionsForm`; `isPrivacyOptionsRequired`; debug `ConsentDebugSettings` |
| `WaterfallLoader.kt` (25 dòng) | Thử lần lượt danh sách unit ID | Rất gọn, có thể port gần nguyên ý tưởng |
| `AdUnitIds.kt` (104 dòng) | Test ID + slot production | Dùng test ID Google; production để trống chờ tài khoản thật |
| `RemoteConfig.kt` | Defaults + cache last-known-good + per-placement switch + gap | `setDefaultsAsync` seed từ cache → `fetchAndActivate` → persist; `isReady: StateFlow` |
| `AdGapGate.kt`, `FullScreenGate.kt`, `FullScreenAdDismissGuard.kt` | Cooldown toàn app, khoá 1 full-screen, fallback dismiss callback | Chỉ cần cho Giai đoạn C (in-app interstitial / app open) |
| `AppOpenAds.kt` (90 dòng) | App Open TTL 4h, `onReturnToForeground`, `skipNextResume` | Giai đoạn C, mặc định tắt |
| `InterstitialAds.kt` (156 dòng) | Interstitial in-app có placement state | Giai đoạn C |
| `BannerAds.kt` + `BannerSlotReloader.kt` | Anchored adaptive `AdView`, shimmer, reload timer | Giai đoạn A (bỏ shimmer phức tạp, chỉ placeholder nhẹ + collapse khi fail) |
| `NativeAds.kt` (486 dòng) + `NativeCollapseAd.kt` | Pool native nhiều placement, TTL, preload, collapsible | Giai đoạn B: chỉ 1 placement `insights_native`, pool tối giản 1 slot + TTL 30 phút — không port cả pool |
| `RewardedAds.kt` + `RewardOnce.kt` | Rewarded load khi user bấm, cấp thưởng 1 lần | Giai đoạn C |
| `AdjustRevenueLogger.kt` | `onAdPaid` → Adjust | **Không áp dụng** (HabitFlow không có Adjust); chỉ log `ad_paid` nội bộ |
| `MediationSdks.kt` | Consent cho Pangle/Mintegral | **Không áp dụng** giai đoạn này (chưa có adapter/tài khoản) |
| `DJMusicMixerApp.kt` + `SplashActivity.kt` | Consent-on-resume, splash chờ RC + UMP + preload | HabitFlow không có splash: `MainActivity` chạy nền trong lúc onboarding/Home hiển thị |

## 3. Bản đồ đặt quảng cáo (Placement map)

Nguyên tắc: **không chặn core loop** (tạo habit, check-in, xem streak luôn miễn phí và không bị ad chen ngang); ad chỉ nằm ở "khe" người dùng đã xong việc hoặc đang nghỉ; mọi placement đều có công tắc RC riêng + tôn trọng `ads_enabled`, `premium`, `paywall_enabled=false`, `canRequestAds()`.

### 3.1 Catalog placement

| ID (analytics) | Format | Vị trí cụ thể | Trigger | Tần suất | Mặc định | Giai đoạn |
|---|---|---|---|---|---|---|
| `launch` | Interstitial (GMA Next-Gen Preloading) | Cold launch: sau khi onboarding xong (lần đầu) hoặc ngay khi mở app (các lần sau) | 1 lần/process | `interstitial_open_min_interval_sec` (0 = mỗi cold launch đủ điều kiện) | **ON** | Đã có — giữ, chỉ thêm cổng consent |
| `home_collapse` | Native collapsible (GMA Next-Gen `NativeAdLoader` + `NativeAdView`) | Home: **dưới bottom nav** (strip thu gọn); lúc mới load / quay lại Home thì mở **thẻ lớn** overlay ở đáy màn hình, bấm nút thu nhỏ (chevron) → trượt xuống thành strip cùng ad đó, không reload | Home RESUMED + flags + consent + online | Load khi vào/quay lại Home; tự reload sau `native_home_reload_gap_sec` (mặc định 0 = không timer); rời Home/PAUSE → destroy ad, quay lại → load mới | **ON** | Đã làm (thay banner Home/Insights + native Insights cũ — xem §15) |
| `app_open` | App Open (TTL 4h) | Warm resume từ background | Foreground (bỏ qua lần đầu, onboarding, paywall, sau ad click) | `open_ad_gap` mặc định 4h (TTL); `open_ad_inter_ad_gap` | **OFF** | C (P2) |
| `inapp_interstitial` | Interstitial | Sau khi user đóng paywall bằng `Not now` (không phải sau check-in/undo) | `AdGapGate` toàn app | `inter_ad_gap` 90s; tối đa 1 lần/phiên | **OFF** | C (P2) |
| `reward_unlock` | Rewarded | Nút "Watch ad for +1 habit slot today" trong paywall/dialog giới hạn | User chủ động bấm | Không prewarm; mỗi lần xem cấp 1 slot dùng trong ngày (DataStore) | **OFF** | C (P2) |

Ghi chú: `home_banner`/`insights_banner`/`insights_native` (Giai đoạn A/B) đã được **thay thế** ngày 2026-12-23 bằng `home_collapse` theo yêu cầu PO (template collapsible của Mixora, đặt dưới bottom nav ở Home, bỏ ad ở Insights) — chi tiết §15. Insights/Settings/Habit detail **không có quảng cáo**.

### 3.2 Nơi **không** đặt quảng cáo (và lý do)

- **Onboarding (3 bước):** bảo vệ activation; interstitial lần đầu chỉ hiện *sau* khi onboarding xong (hiện trạng).
- **Create/Edit habit dialog & Habit detail:** đang thao tác với dữ liệu người dùng, dễ click nhầm; Habit detail đã có nhiều nội dung + nút Undo.
- **Paywall:** cạnh nút `Simulate purchase` là click fraud/giảm conversion; AdMob policy cấm đặt ad gần CTA gây nhầm.
- **Bottom bar / overlay nổi:** không che `New habit`, toggle check-in, tab bar.
- **Ngay sau check-in/undo:** core loop thiêng liêng, ad sẽ phá "tiny wins" và tăng uninstall.
- **Sau khi mua Pro (mock) hoặc `paywall_enabled=false`:** `isAdFree = premium || !paywallEnabled` → không init/không load/không compose banner; nếu đang hiển thị thì gỡ ngay.
- **Khi `canRequestAds()==false` (UMP) hoặc consent lỗi/timeout:** không request ad nào.

## 4. Luồng UMP consent (port từ Mixora `Ads.kt`)

### 4.1 Dependency & cấu hình

- `com.google.android.ump:user-messaging-platform:4.0.0` (cùng version Mixora đang dùng, `gradle/libs.versions.toml` Mixora). Kiểm tra lại trên Maven/official docs trước khi thêm (AGENTS §2.2); ghi link + ngày vào `docs/MONETIZATION.md`.
- `AndroidManifest.xml` đã có `com.google.android.gms.ads.APPLICATION_ID` = test app ID `ca-app-pub-3940256099942544~3347511713` — UMP đọc App ID này; khi PO có AdMob account thật thì thay cả App ID lẫn unit ID (không commit file secret; App ID/unit ID không phải secret nhưng cần PO cung cấp).
- Không thêm file cấu hình consent thủ công; form được tạo trên AdMob Console (Privacy & messaging) khi có tài khoản thật. Với test App ID, UMP chạy ở chế độ test của Google.

### 4.2 Trạng thái & thứ tự khởi tạo

`AdsInitializer` (mới, singleton Hilt) giữ `StateFlow<AdConsentStatus>`:

```text
NotStarted → Updating → (FormRequired → ShowingForm →) Allowed | Denied | Failed
```

Thứ tự (bám `Mixora Ads.kt` `initialize(activity)`):

1. `UserMessagingPlatform.getConsentInformation(activity)`
2. `requestConsentInfoUpdate(activity, ConsentRequestParameters, onSuccess, onFailure)`
   - `onSuccess`: nếu `consentInformation.canRequestAds()` → `initializeSdk()` (MobileAds.initialize trên `Dispatchers.IO`, callback về main); sau đó luôn gọi `loadAndShowConsentFormIfRequired(activity) { onConsentGathered(...) }`
   - `onFailure`: `onConsentGathered(...)` (không chặn app; coi như chưa được phép request ads nếu `canRequestAds()==false`)
3. `onConsentGathered`: đánh dấu `consentGathered=true`; nếu `canRequestAds()` → `initializeSdk()` (nếu chưa) → `Allowed`; ngược lại → `Denied` (user từ chối hoặc chưa có consent)
4. `initializeSdk()` chỉ chạy **một lần** (guard `MobileAds.isInitialized` + mutex), callback xong mới cho phép preload interstitial (đúng ràng buộc GMA Next-Gen với mediation).
5. `showPrivacyOptions(activity)`: gọi `UserMessagingPlatform.showPrivacyOptionsForm(activity, ...)`; `isPrivacyOptionsRequired` = `privacyOptionsRequirementStatus == REQUIRED` → hiện hàng "Privacy options" trong Settings.

Cổng chặn: `LaunchAdCoordinator`, `BannerAdSlot`, `NativeAdSlot` đều phải chờ `AdsInitializer.status == Allowed` (hoặc `awaitAllowed(budgetMs)`) trước khi request ad; nếu `Denied`/`Failed` → log `ad_skipped(reason="consent")` (một lần/process) và không request.

Debug: trong `BuildConfig.DEBUG` thêm `ConsentDebugSettings.Builder(activity)` với `setDebugGeography(DEBUG_GEOGRAPHY_EEA)` bật qua hằng/`BuildConfig` hoặc adb prop để QA thấy form ở Việt Nam; **không bật ở release**. (Mixora để sẵn builder nhưng comment dòng debug geography — HabitFlow làm tương tự, có công tắc debug rõ ràng.)

### 4.3 Ảnh hưởng tới launch interstitial (giữ "ad hiện ngay khi mở app")

- Ngân sách mới: `CONSENT_BUDGET_MS = 4000` (chờ `requestConsentInfoUpdate` + form nếu có) rồi `LOAD_BUDGET_MS = 8000` (init + preload như hiện tại).
- Ngoài EEA (đa số user Mỹ/Việt Nam, test trên emulator): `canRequestAds()` true ngay sau bước 2, không có form → tổng thời gian thêm ~0,5–1,5s so với hiện tại; các lần mở sau đó UMP trả kết quả nhanh.
- Trong EEA lần đầu: form hiện trước, user chọn xong mới preload → interstitial hiện sau đó; nếu user từ chối → không có ad, app vào Home bình thường.
- Trong lúc chờ consent, UI Home/Onboarding đã render (không splash, không overlay); coordinator chạy nền như hiện tại.
- Report `ad_skipped(reason)` thêm giá trị `consent`; `reason=timeout` vẫn giữ.

## 5. Kiến trúc load ads (đề xuất file/class)

```text
app/src/main/java/com/midas/habitflow/ads/
  AdsInitializer.kt        # MỚI: UMP + MobileAds.initialize dùng chung + StateFlow<AdConsentStatus> + showPrivacyOptions
  AdConsentStatus.kt       # MỚI: enum NotStarted/Updating/FormRequired/Allowed/Denied/Failed
  AdUnitCatalog.kt         # MỚI: test IDs + parse danh sách unit ID CSV từ AppFlags (bỏ phần tử rỗng)
  AdWaterfall.kt           # MỚI: thử lần lượt unit ID (port ý tưởng WaterfallLoader Mixora, ~30 dòng)
  BannerAdSlot.kt          # MỚI: state holder cho 1 banner (load/reload/destroy/lifecycle) + factory cho GMA
  GmaBannerSource.kt       # MỚI: AdView + anchored adaptive size (BannerAdRequest), callback loaded/failed/clicked
  NativeAdSlot.kt          # MỚI (Giai đoạn B): 1 native ad + TTL
  GmaNativeSource.kt       # MỚI (Giai đoạn B): NativeAdLoader/NativeAdView
  LaunchAdCoordinator.kt   # SỬA: chờ AdsInitializer Allowed, log placement="launch", giữ nguyên hành vi còn lại
  GmaInterstitialSource.kt # SỬA: dùng AdsInitializer (bỏ tự init), giữ Preloading API
  AdNetworkRouter.kt / InterstitialAdSource.kt / UnityInterstitialSource.kt / AdEnvironment.kt  # giữ nguyên
feature/home/BannerSlot.kt (Compose)     # MỚI: composable bọc AndroidView<AdView>, collapse khi fail
feature/insights/NativeAdCard.kt         # MỚI (Giai đoạn B)
di/AdModule.kt                            # MỚI/SỬA: cung cấp AdsInitializer, AdUnitCatalog, factory banner
```

Quyết định & trade-off:
- **Gộp init vào `AdsInitializer`** thay vì để từng source tự `MobileAds.initialize`: Mixora đã gặp/bịt rủi ro init trùng và consent phải áp trước khi init; HabitFlow hiện chỉ có `GmaInterstitialSource` tự init nên khi thêm banner sẽ có 2 nơi init → gộp 1 chỗ, chờ callback rồi mới preload/load (đúng GMA Next-Gen).
- **`AdWaterfall` đơn giản:** chỉ cho banner/native (interstitial giữ router admob/unity + `admob_interstitial_unit_id` hiện tại để không phá test/behavior đã kiểm chứng). Danh sách unit ID đọc từ RC dạng CSV (`admob_banner_unit_ids`, `admob_native_unit_ids`); trống → test ID. Không thêm "high floor" phức tạp ở MVP.
- **Banner trong Compose:** dùng `AndroidView` bọc `AdView` của GMA Next-Gen, load khi `Lifecycle.State.RESUMED`, destroy trong `DisposableEffect.onDispose`, auto-reload bằng coroutine trong slot (không dùng timer toàn cục). Nếu load fail/timeout 5s lần đầu → slot trả `height = 0` để không để khoảng trống xấu; khi có ad → hiện với chiều cao cố định theo `AdSize` để tránh layout shift lớn.
- **Không dùng shimmer/placeholder phức tạp** như Mixora `BannerAds.kt`: habit tracker UI bento cần sạch; nếu muốn có thể thêm khung giữ chỗ mờ tối giản (tùy chọn).
- **Không giữ tham chiếu ad preload** của interstitial (đúng ràng buộc GMA Next-Gen); banner/native giữ trong slot có lifecycle rõ ràng.
- **Không thêm AdLoadingOverlay, FullScreenGate, FullScreenAdDismissGuard** ở Giai đoạn A (chỉ áp dụng cho full-screen in-app ở Giai đoạn C).
- **Không đụng domain/timezone/paywall logic.** Banner chỉ đọc `FeatureFlagRepository` + trạng thái premium/entitlement hiện có (`PaywallRepository`/entitlement flow).

## 6. Remote Config & feature flags

### 6.1 Key mới (giữ toàn bộ key cũ)

| Key | Kiểu | Mặc định | Ý nghĩa |
|---|---|---|---|
| `native_home_enabled` | bool | `true` | Bật/tắt native collapsible ad ở Home (dưới bottom nav) |
| `native_home_reload_gap_sec` | long | `0` | Chu kỳ tự reload ad Home khi vẫn ở Home (0 = chỉ load khi quay lại Home); clamp 0..600 |
| `ad_load_timeout_ms` | long | `5000` | Timeout load native ad Home; clamp 1000..15000 |
| `admob_native_unit_ids` | string | `""` | Danh sách unit ID native (CSV, thử lần lượt); trống → test ID |
| `app_open_enabled` | bool | `false` | App Open (Giai đoạn C — chưa làm, key dành sẵn) |
| `interstitial_inapp_enabled` | bool | `false` | Interstitial sau khi đóng paywall (Giai đoạn C — chưa làm) |
| `inter_ad_gap_sec` | long | `90` | Cooldown interstitial in-app (Giai đoạn C) |
| `open_ad_gap_sec` | long | `14400` | TTL App Open 4h (Giai đoạn C) |
| `reward_unlock_enabled` | bool | `false` | Rewarded extra habit slot (Giai đoạn C — chưa làm) |

> **Cập nhật 2026-12-23 (§15):** 6 key của Giai đoạn A/B (`banner_home_enabled`, `banner_insights_enabled`, `native_insights_enabled`, `banner_refresh_interval_sec`, `banner_fail_timeout_ms`, `admob_banner_unit_ids`) đã bị **xoá** khỏi `AppFlags`/`RemoteConfigFlags`/`remote_config_defaults.xml`; tổng còn **22 key** (key Giai đoạn C ở trên vẫn chỉ là dự kiến, chưa có trong code).

Quy ước đặt tên theo phong cách HabitFlow hiện có (`*_enabled`, `*_sec`, `*_ms`, `*_ids`), không theo `*_on_off` của Mixora. Key Giai đoạn C không cần thêm vào `AppFlags` cho tới khi làm; ghi trước trong catalog để PO biết hướng.

Key cũ giữ nguyên: `ads_enabled`, `interstitial_open_enabled`, `interstitial_on_first_launch`, `interstitial_open_min_interval_sec`, `interstitial_preload_buffer_size`, `ad_network_priority`, `admob_interstitial_unit_id`, `unity_game_id`, `unity_interstitial_placement_id` + nhóm paywall/onboarding.

### 6.2 Last-known-good cache (học từ `RemoteConfig.kt` Mixora)

- Hiện tại: `FirebaseFeatureFlagRepository` chỉ `setDefaultsAsync(static)` → `fetchAndActivate` → đọc `getString`; nếu offline/khởi động nhanh, flag rơi về static default và mất giá trị RC đã fetch trước đó (Firebase có cache nội bộ nhưng không phải mọi key/giá trị đều đọc được ngay trước fetch).
- Đề xuất: thêm `RemoteConfigCacheStore` (DataStore preferences, key `rc_last_good` = JSON `key→value` của bản fetch thành công gần nhất):
  1. App start (`initialize()`): đọc cache → merge lên static defaults → `setDefaultsAsync(merged)` → state = `RemoteConfigFlags.fromLookup(merged)` (UI/banner có flag ngay).
  2. `fetchAndActivate()`: nếu thành công → cập nhật state + ghi cache; nếu fail → giữ state từ cache/defaults, log như hiện tại.
  3. `isReady: StateFlow<Boolean>` sau lần fetch đầu (hoặc sau cache load cho dev fallback).
- Dev fallback (không có `google-services.json`): vẫn dùng `AppFlags.defaults` + debug override (dưới đây); log `rc_source=local`.
- `onboarding_steps_enabled`, `paywall_*` không đổi hành vi.

### 6.3 Debug override (chỉ `BuildConfig.DEBUG`)

Thêm dialog **"Ads debug"** trong Settings (chỉ debug build): bật/tắt `ads_enabled` và `native_home_enabled` (cập nhật 2026-12-23: trước là 4 toggle banner/Insights — xem §15), lưu vào DataStore `debug_ad_overrides` và merge sau `FeatureFlagRepository` (ưu tiên override). Mục đích: QA bật/tắt placement, thấy `ad_skipped(reason=disabled)` mà không build lại. Không ảnh hưởng release.

## 7. Analytics (bổ sung vào `docs/ANALYTICS.md`)

Event cũ đã có: `network_selected`, `ad_requested`, `ad_loaded`, `ad_impression`, `ad_clicked`, `ad_dismissed`, `ad_failed`, `ad_skipped`.

Thêm/siết params:
- Tất cả event ad: `placement` (`launch` | `home_collapse`), `ad_format` (`interstitial` | `native`), `network` (`admob` | `unity`) (cập nhật 2026-12-23 — banner và `insights_native` đã bỏ, xem §15).
- `ad_loaded`: `latency_ms`, `unit_index` (vị trí trong waterfall, 0-based), `unit_source` (`test` | `rc`).
- `ad_failed`: `stage` (`consent` | `init` | `load` | `timeout` | `show`), `error_code`, `unit_index`.
- `ad_impression` banner: `placement`, `ad_format=banner`; native: `placement`, `ad_format=native`.
- `ad_paid` (mới, tùy chọn): `placement`, `ad_format`, `value_micros`, `currency` (`USD`), `network` — từ `OnPaidEventListener` nếu GMA Next-Gen API có; **không** thay thế Adjust/mediation revenue; log nội bộ + Firebase.
- `ad_skipped` thêm `reason=consent` (ngoài các reason hiện có).
- Consent events (mới): `consent_info_updated` (`status`: `obtained`/`required`/`unknown`/`failed`, `can_request_ads`), `consent_form_shown`, `consent_form_result` (`obtained`/`dismissed`/`failed`), `privacy_options_opened`.
- `remote_config_fetched` giữ; thêm `source` (`firebase` | `cache` | `defaults`).
- Không thêm PII; không log tên habit/email; tên unit ID đầy đủ không log (chỉ index/source).

## 8. Settings & privacy UI

- Thêm hàng **"Privacy options"** trong mục About/Privacy (cạnh `Privacy policy`), chỉ hiện khi `AdsInitializer.isPrivacyOptionsRequired == true`; bấm → `showPrivacyOptionsForm(activity)`.
- Debug info (mục Developer/Debug hiện có) thêm: `Consent` (`Allowed`/`Denied`/`Not required`/`Failed`), `Banner Home`, `Banner Insights`, `Native Insights`, `Ad units` (`test`/`rc`).
- Nội dung dialog `Privacy policy` (đang là placeholder) bổ sung 1 câu: app dùng quảng cáo (Google AdMob) và có thể hiển thị quảng cáo cá nhân hóa theo consent; có thể đổi trong Privacy options. (Giữ ngắn gọn; bản đầy đủ là việc của production.)

## 9. Kế hoạch triển khai theo giai đoạn

### Giai đoạn A — Consent + Banner + RC (khuyến nghị làm ngay sau khi PO duyệt)

Thứ tự công việc:
1. **A1 — Dependency & UMP:** thêm UMP 4.0.0; `AdConsentStatus`, `AdsInitializer` (UMP flow + init dùng chung + privacy options + debug geography); `GmaInterstitialSource` bỏ tự init; `LaunchAdCoordinator` chờ consent (budget consent 4s + load 8s), log placement `launch`, thêm `reason=consent`; unit tests cho coordinator (consent denied → skip; consent allowed → chạy như cũ).
2. **A2 — Flags & RC:** mở rộng `AppFlags` (+6 key Giai đoạn A), `RemoteConfigFlags.defaultsMap/fromLookup`, `remote_config_defaults.xml`; `RemoteConfigCacheStore` + merge cache trong `FirebaseFeatureFlagRepository` + `LocalFeatureFlagRepository` debug override; unit tests (`RemoteConfigFlagsTest` mở rộng, `RemoteConfigCacheTest`).
3. **A3 — Ad units & waterfall:** `AdUnitCatalog` (test banner `ca-app-pub-3940256099942544/6300978111`, interstitial `.../1033173712`; production trống), `AdWaterfall` + test.
4. **A4 — Banner:** `GmaBannerSource` + `BannerAdSlot` + composable `BannerSlot`; gắn `home_banner` cuối Home và `insights_banner` cuối Insights; điều kiện hiện: `ads_enabled && banner_*_enabled && !isAdFree && consent Allowed`; auto-reload theo `banner_refresh_interval_sec`; collapse khi fail; destroy khi rời màn; unit test `BannerVisibility` (logic thuần) + manual emulator.
5. **A5 — Settings/Analytics:** hàng Privacy options + debug info; event consent + ad params; dialog Ads debug (debug only).
6. **A6 — Kiểm chứng:** `testDebugUnitTest`, `connectedDebugAndroidTest`, `lintDebug`, `assembleDebug`; manual emulator (danh sách §10); cập nhật tài liệu (`MONETIZATION.md`, `ANALYTICS.md`, `TEST_PLAN.md`, `PROGRESS.md`, `README.md`, `PRODUCT_NOTES.md`, `AGENTS.md` §10); cập nhật `dist/habitflow-debug.apk` + `.sha256`; Conventional Commits nhỏ.

Ước lượng: 0,5–0,75 ngày công; không đổi schema Room, không đổi domain.

### Giai đoạn B — Native Insights (P1, nếu còn thời gian trước deadline) — **DONE 2026-12-23**

- `GmaNativeSource` + `NativeInsightsViewModel`/`AdInsightsSlot` (1 slot, TTL 30 phút, không pool) + `NativeAdCard` Compose (media/headline/body/CTA + nhãn "Ad"); ưu tiên hiển thị native thay banner Insights khi `native_insights_enabled && native loaded`; fail → quay về `insights_banner`.
- Test ID native `ca-app-pub-3940256099942544/2247696110`; key `admob_native_unit_ids`; manual kiểm chứng + unit test slot logic.
- Kết quả: xem §14.

### Giai đoạn C — App Open / in-app interstitial / rewarded (P2, sau khi nộp hoặc nếu PO yêu cầu)

- App Open: port ý tưởng `AppOpenAds` (TTL 4h, `onReturnToForeground`, skip lần đầu/onboarding/paywall/sau ad click), `AdGapGate` toàn app, mặc định **tắt**.
- In-app interstitial: chỉ sau khi đóng paywall bằng `Not now` (không sau check-in), `AdLoadingOverlay`/`FullScreenGate`/`FullScreenAdDismissGuard` theo Mixora, mặc định **tắt**.
- Rewarded "Watch ad for +1 habit slot today": cần thêm state vào DataStore + logic free limit theo ngày + analytics; làm sau khi chốt với PO (có thể ảnh hưởng logic paywall/free limit).
- Chỉ port `AdGapGate`/`FullScreenGate`/`FullScreenAdDismissGuard` khi thực sự có full-screen thứ hai; không thêm trước.

## 10. Test plan bổ sung

### 10.1 Unit tests (JUnit, fakes)

| ID | Nội dung | Kỳ vọng |
|---|---|---|
| AD-13 | `LaunchAdCoordinator` + consent `Denied`/`Failed` | Không request ad; log `ad_skipped(reason=consent)`; vào app bình thường |
| AD-14 | `LaunchAdCoordinator` + consent `Allowed` (hết budget 4s) | Chạy đúng luồng hiện tại (premium/disabled/first_launch/frequency/offline/not_resumed) |
| AD-15 | `BannerVisibility` logic: `ads_enabled=false`, `banner_home_enabled=false`, premium, `paywall_enabled=false`, consent chưa Allowed, offline | Banner không load/không compose; log lý do đúng |
| AD-16 | `AdUnitCatalog` + `AdWaterfall` | CSV rỗng → test ID; CSV nhiều ID → thử lần lượt; bỏ phần tử rỗng; hết danh sách → fail có `unit_index` |
| AD-17 | `RemoteConfigFlags` key mới | Default đúng (`banner_*_enabled=true`, `banner_refresh_interval_sec=60`, clamp); parse bool/long/CSV |
| AD-18 | `RemoteConfigCacheStore` | Fetch fail → giữ last-known-good; fetch ok → ghi cache; cache rỗng → defaults |
| AD-19 | Banner slot lifecycle (fake source) | Load khi RESUMED; reload sau interval; dừng khi dispose; fail lần đầu → collapse; retry tối đa 3 |
| AD-20 | `NativeAdPolicy` (`NativeAdPolicyTest`) | Show khi free + ONLINE + consent Allowed + `native_insights_enabled`; Hide `premium`/`disabled`/`consent`/`consent_pending`/`offline` đúng thứ tự ưu tiên |
| AD-21 | `NativeInsightsViewModel` (`NativeInsightsViewModelTest`, fake `NativeAdSource`) | Load khi RESUMED → `ad_requested` → `ad_loaded(latency_ms)` → `ad_impression`/`ad_clicked`/`ad_paid`; waterfall `unit_index`/`unit_source`; fail/timeout → `ad_failed` không retry → `Failed` (UI quay về banner); ẩn theo flag/premium/offline/consent, `consent_pending` không log `ad_skipped`; giữ ad qua pause, reload sau TTL 30 phút; dispose hủy load đang chạy |

### 10.2 Manual trên emulator `Pixel_4` (sau khi implement)

1. Fresh data (`pm clear`), online, dev fallback (không `google-services.json`): onboarding → launch interstitial hiện như hiện tại → Home có banner test AdMob ở cuối scroll (không che `New habit`/habit card) → Insights có banner.
2. Điều hướng qua lại Home ↔ Insights: banner load lại đúng, không nhấp nháy, không leak (logcat không có `ActivityLeaked`).
3. `Ads debug` (debug build): tắt `banner_home_enabled` → banner Home biến mất, log `ad_skipped(reason=disabled, placement=home_banner)`; bật lại.
4. `Simulate purchase` → Pro: banner + launch interstitial biến mất; Settings debug `Ads`/banner `Disabled` do Pro.
5. UMP debug geography EEA (debug build): lần đầu hiện form consent → từ chối → không có interstitial/banner, app vẫn dùng đủ; vào Settings → Privacy options mở lại form → đồng ý → ads hoạt động trở lại sau lần mở kế tiếp (hoặc refresh).
6. Airplane mode: không treo, banner collapse, interstitial skip `offline`; bật mạng lại → banner load ở lần vào màn kế tiếp.
7. Dark mode + font 200%: banner không vỡ layout, CTA vẫn bấm được.
8. Cold launch ×5: interstitial vẫn hiện trong ngân sách (ghi `latency_ms`), banner không làm chậm khởi động.
9. Xoay màn hình khi banner đang hiện: không crash, banner reload đúng kích thước adaptive mới.
10. `adb logcat` kiểm tra chuỗi `consent_info_updated` → `ad_requested(placement=home_banner)` → `ad_loaded` → `ad_impression`; không log secret/PII.
11. (Giai đoạn B) Native Insights hiện với nhãn "Ad"; tắt `native_insights_enabled` → banner Insights quay lại; native fail → banner thay thế.

Test IDs dùng cho debug: app `ca-app-pub-3940256099942544~3347511713`; interstitial `ca-app-pub-3940256099942544/1033173712`; banner `ca-app-pub-3940256099942544/6300978111`; native (B) `ca-app-pub-3940256099942544/2247696110`. (Đối chiếu `docs/REQUIREMENTS`/GMA Next-Gen test-ads trước khi dùng — đã thấy trong Mixora `AdUnitIds.kt`; HabitFlow interstitial đã dùng đúng ID này từ Phase 3.)

**Giới hạn kiểm chứng trước khi làm:** UMP với test App ID có thể luôn trả `FORM_NOT_REQUIRED`/`canRequestAds=true` → form thật chỉ thấy khi có AdMob account/consent form thật hoặc dùng debug geography EEA/test device hash; kiểm chứng được đến đâu sẽ ghi rõ trong báo cáo.

## 11. Rủi ro, policy, việc cần PO

| Rủi ro | Giảm thiểu |
|---|---|
| UMP làm chậm/không hiện interstitial cold launch | Consent budget 4s + load budget 8s; ngoài EEA không form; log `ad_skipped(reason=consent/timeout)`; giữ mặc định bật |
| Banner gây khó chịu/giảm retention | Chỉ 2 vị trí cuối scroll (Home/Insights), không overlay, không cạnh CTA; tắt tức thời bằng RC `banner_*_enabled=false` |
| Init GMA trùng/race giữa interstitial và banner | Gộp vào `AdsInitializer` (mutex, callback), chỉ load sau khi init xong + consent Allowed |
| Banner leak Activity khi đổi màn | Slot dùng `DisposableEffect` destroy `AdView`; kiểm tra logcat + xoay màn hình |
| Policy AdMob (click nhầm, ad giả, tự click) | Không test click; ad cách CTA ≥ 8dp + padding bento; nhãn "Ad" cho native; không đặt trong dialog/paywall |
| Thiếu `google-services.json` | Dev fallback + defaults + debug override; RC thật chỉ kiểm chứng khi PO cấp file (không commit) |
| Chưa có AdMob account/unit thật | Test ID; production unit để trống trong catalog/RC; không commit ID thật (đề nghị PO cung cấp khi có) |
| Không có Adjust/mediation | Không thêm; `ad_paid` chỉ log nội bộ; mediation để Giai đoạn C khi có tài khoản |
| Thời gian (deadline 26/12 12h) | Giai đoạn A nhỏ, độc lập domain; B/C chỉ làm khi A xong sạch; không đánh đổi test/QA |

**Cần PO quyết định trước khi code:**
1. Phê duyệt **Giai đoạn A** (UMP + banner Home/Insights + RC cache + debug override) làm ngay.
2. Có làm **Giai đoạn B (native Insights)** không, hay chỉ dừng ở banner?
3. Mặc định banner **ON** cho cả fresh install (để người chấm thấy ngay) — xác nhận; hay muốn OFF cho lần đầu và bật sau N ngày (giảm khó chịu nhưng khó demo).
4. Có cung cấp AdMob App ID/unit ID thật không (hiện chỉ có test ID); nếu chưa, tiếp tục test ID và ghi rõ trong product notes.
5. P5.4 (push GitHub/Firebase View/email) vẫn chờ duyệt riêng — không tự làm.

## 12. Definition of Done (Giai đoạn A)

- [x] UMP dependency + `AdsInitializer`; mọi ad request đi qua cổng consent; `showPrivacyOptions` hoạt động; Settings có hàng "Privacy options" khi cần.
- [x] Banner adaptive trên Home + Insights, chỉ hiện khi đủ điều kiện (ads/paywall/premium/consent/flags), auto-reload theo gap, collapse khi fail, destroy đúng lifecycle.
- [x] Key RC mới + defaults XML + `AppFlags` + last-known-good cache + debug override (debug only).
- [x] Analytics event/params mới (consent, placement, ad_format, unit_index) — không PII.
- [x] `testDebugUnitTest` (150 pass, +23), `connectedDebugAndroidTest` (9 pass trên Pixel_4), `lintDebug` 0 error/32 warning, `assembleDebug` OK — chạy thật trong phiên.
- [x] Manual emulator theo §10.2 (ghi rõ mục pass/chưa kiểm chứng được, đặc biệt UMP EEA với test App ID) — xem §13.3.
- [x] Cập nhật `docs/MONETIZATION.md`, `docs/ANALYTICS.md`, `docs/TEST_PLAN.md`, `docs/PROGRESS.md`, `README.md`, `docs/PRODUCT_NOTES.md`, `AGENTS.md` §10, `docs/IMPLEMENTATION_PLAN.md`; refresh `dist/habitflow-debug.apk` + `.sha256` + `sha256sum -c`.
- [x] Không commit secret; không push GitHub; không gửi email.

## 13. Kết quả triển khai Giai đoạn A (2026-12-23)

### 13.1 File thêm/sửa chính

- **Mới:** `ads/AdConsent.kt`, `ads/AdsInitializer.kt`, `ads/AdUnitCatalog.kt`, `ads/AdWaterfall.kt`, `ads/BannerPolicy.kt`, `ads/GmaBannerSource.kt`, `ads/BannerAdViewModel.kt`, `ads/AdBannerSlot.kt`, `core/ActivityExt.kt`, `data/firebase/RemoteConfigCache.kt`, `data/firebase/DebugOverriddenFeatureFlagRepository.kt`, `data/prefs/DebugAdOverrides.kt`.
- **Sửa:** `app/build.gradle` (UMP 4.0.0 + `UMP_DEBUG_EEA`), `ads/GmaInterstitialSource.kt` (bỏ tự init), `ads/LaunchAdCoordinator.kt` (chờ consent), `domain/model/AppFlags.kt`, `data/firebase/RemoteConfigFlags.kt`, `data/firebase/FirebaseFeatureFlagRepository.kt`, `data/prefs/UserPreferencesDataStore.kt`, `di/AppModule.kt`, `res/xml/remote_config_defaults.xml`, `MainActivity.kt` (consent gate + hook debug `EXTRA_DISABLE_ADS`), `feature/home/HomeScreen.kt`, `feature/insights/InsightsScreen.kt`, `feature/settings/SettingsViewModel.kt`, `feature/settings/SettingsScreen.kt`.
- **Test mới:** `BannerPolicyTest.kt`, `AdWaterfallTest.kt`, `RemoteConfigCacheTest.kt`, `DebugOverriddenFeatureFlagRepositoryTest.kt`; **mở rộng:** `LaunchAdCoordinatorTest.kt`, `SettingsViewModelTest.kt`, `RemoteConfigFlagsTest.kt`, `testing/Fakes.kt`, `HabitFlowUiTest.kt`.
- **Không đổi:** schema Room, domain model, timezone/streak, paywall pricing, copy test-critical (contentDescription); không thêm mediation adapter/native/rewarded/app open.

### 13.2 Quyết định triển khai (trade-off)

- **Banner không shimmer/placeholder:** khi chưa đủ điều kiện hoặc load fail/timeout, slot collapse hoàn toàn để không tạo khoảng trống/nhấp nháy; đổi lại người dùng không thấy skeleton — chấp nhận được cho vị trí end-of-scroll.
- **Banner là item cuối `LazyColumn`:** chỉ compose khi cuộn tới → không làm chậm màn hình đầu, không che CTA; đổi lại impression đến muộn hơn so với banner ghim cố định.
- **Consent gate ở coordinator + banner:** interstitial chờ tối đa `CONSENT_BUDGET_MS=4000L` rồi mới chọn network; nếu chưa ALLOWED → `ad_skipped(reason=consent)` (không log `consent_pending` cho banner để tránh nhiễu). Code gate đúng theo `canRequestAds()`; lưu ý hành vi UMP testing-phase (chọn "Do not consent" vẫn có thể trả `true`) được ghi rõ trong `docs/MONETIZATION.md` §5.
- **Last-known-good cache:** lưu dạng `key:base64url(value)` trong DataStore, merge với `defaultsMap` khi fetch lỗi/offline; giá trị cache sai định dạng bị bỏ qua; chỉ chấp nhận key đã biết (25 key).
- **Debug override tách khỏi flags thật:** `DebugOverriddenFeatureFlagRepository` combine `flags` + `DebugAdOverrides` (DataStore riêng, chỉ UI debug ghi); không ảnh hưởng `RemoteConfigFlags` hay giá trị production.
- **UI test deterministic:** hook `EXTRA_DISABLE_ADS` chỉ hoạt động khi `BuildConfig.DEBUG`, ghi `DebugAdOverrides.setAdsEnabled(false)` trước khi `LaunchAdCoordinator` chạy → tránh interstitial AdMob che Compose UI giữa flow; app thật không có intent extra này.

### 13.3 Kết quả kiểm chứng

- Build sạch từ `clean` (`./gradlew --stop`; `rm -rf app/build build`; `./gradlew testDebugUnitTest connectedDebugAndroidTest lintDebug assembleDebug`): **BUILD SUCCESSFUL in 3m 4s**; `testDebugUnitTest` **150 pass**; `connectedDebugAndroidTest` **9 pass** trên Pixel_4 (`emulator-5554`); `lintDebug` **0 error, 32 warning**; APK `dist/habitflow-debug.apk` 19,994,227 bytes, SHA-256 `4e2ae8ffcf700a7607c3addbe27b193fba8b4fd0909f48d45b7f8faccba0a6e7`, `sha256sum -c` OK.
- Manual emulator (§10.2): **1–5, 7–10 pass** trong dev fallback (chi tiết log/latency ở `docs/PROGRESS.md` §21.2). Mục 5 (EEA) chỉ pass với `ConsentDebugSettings` EEA (`-PumpDebugEea=true`, debug-only): form hiện, `privacy_options_required=true`, Settings → Privacy options mở lại form; "Do not consent" trong testing phase của UMP vẫn có thể trả `canRequestAds()=true` (giới hạn của UMP test mode, không phải bug app).
- **Chưa kiểm chứng:** Firebase thật (`google-services.json`), UMP form thật với AdMob account, fill ngoài Google/Unity, mediation adapter, native Insights (Giai đoạn B — đã làm ở §14), app open/in-app interstitial/rewarded (Giai đoạn C), font 200%/TalkBack riêng cho banner. Không push GitHub/không gửi email (P5.4 chờ PO).

## 14. Kết quả triển khai Giai đoạn B — Native Insights (2026-12-23)

### 14.1 File thêm/sửa chính

- **Mới:** `ads/GmaNativeSource.kt` (`NativeAdSource` + `NativeAdEvents` + `NativeAdLoader.load`/`NativeAdEventCallback`), `ads/NativeAdPolicy.kt`, `ads/NativeInsightsViewModel.kt`, `ads/AdInsightsSlot.kt`, `feature/insights/NativeAdCard.kt`.
- **Sửa:** `di/AppModule.kt` (`bindNativeAdSource`), `feature/insights/InsightsScreen.kt` (`AdBannerSlot(INSIGHTS)` → `AdInsightsSlot()`).
- **Test mới:** `ads/NativeAdPolicyTest.kt` (5 test), `ads/NativeInsightsViewModelTest.kt` (10 test, fake `NativeAdSource` + `NativeAd` proxy, fake clock/network/consent).
- **Không đổi:** schema Room, domain, timezone/streak, paywall, `AppFlags`/`RemoteConfigFlags`/`remote_config_defaults.xml` (key `native_insights_enabled`, `admob_native_unit_ids` đã có từ Giai đoạn A; giá trị mặc định `true` từ trước — đã đúng với kế hoạch "ON khi làm xong"), Settings (toggle `Native on Insights` đã có sẵn trong dialog `Ads debug`), `AdBannerSlot`/banner Home nguyên vẹn.

### 14.2 Quyết định triển khai (trade-off)

- **Slot 3 trạng thái thay vì "native hay banner" song song:** `NativeInsightsViewModel` giữ `NativeInsightsState` (`Idle`/`Loading`/`Ready`/`Failed`) + cờ `decided`. `Idle`/`Failed` (sau khi đã quyết định) → `AdBannerSlot(INSIGHTS)`; `Loading` → không compose gì (tránh nháy banner rồi đổi sang native); `Ready` → `NativeAdCard`. Trước khi `onResume` chạy lần đầu (`decided=false`) → không compose gì để không bắn request banner thừa trên mỗi lần vào màn; nếu chính sách ẩn native (`premium`/`disabled`/`consent`/`offline`), `decided=true` ngay và banner (với policy riêng của nó) quay lại.
- **Không retry native:** khác banner (retry 3 lần 5s/15s/30s), native fail/timeout (`banner_fail_timeout_ms` 5000ms) → `ad_failed` → `Failed` → banner Insights hiển thị. Lý do: native là ad thay thế banner (không phải slot duy nhất), retry sẽ giữ slot trống lâu và tăng request; người dùng vẫn thấy ad (banner) ngay.
- **TTL 30 phút + 1 ad/lần vào màn:** `NativeInsightsViewModel` giữ `Ready(ad)` khi pause; resume trước TTL không load lại; quá TTL → `Loading` → load ad mới. `onScreenDisposed` (rời màn/xoay màn) reset `Idle`, `decided=false`, `loadedAtMs=null`; `NativeAdCard` dispose gọi `view.destroy()` + `ad.destroy()` (ad không bị giữ lại sau khi view bị hủy). Xoay màn/đổi dark mode tạo activity mới → native load lại (đã kiểm chứng landscape + dark mode).
- **Native card dựng bằng Android View trong `AndroidView`:** `NativeAdView` (FrameLayout) + `LinearLayout` gồm hàng badge "Ad" (lilac) + advertiser, headline, body, `MediaView` (168dp, `CENTER_CROP`), footer icon 40dp + CTA pill; đăng ký đủ `headlineView`/`bodyView`/`callToActionView`/`iconView`/`advertiserView` + `registerNativeAd(ad, media)`. Màu lấy từ `MaterialTheme` (surface/onSurface) + `BentoLilac`/`BentoInk` → tự hợp dark mode; CTA dùng `onSurface`/`surface` để tương phản ở cả light/dark (bản đầu dùng `BentoInk`/`BentoPaper` bị chìm trên card tối, đã sửa). Không tạo `AdChoicesView` thủ công (SDK tự overlay theo `NativeAdView`); không dùng `NativeAdView` trong XML layout để giữ single-module không thêm resource layout.
- **Trải nghiệm test ad:** với test unit ID, SDK hiện overlay "AdMob native ad validator — No implementation issues found" (chỉ có ở test ad/debug); đây là công cụ của Google xác nhận đăng ký asset đúng, không phải bug app và không xuất hiện với ad thật.
- **Analytics:** dùng chung taxonomy với banner (`ad_requested`, `ad_loaded`, `ad_failed`, `ad_impression`, `ad_clicked`, `ad_paid`, `ad_skipped`) với `ad_format=native`, `placement=insights_native`, `network=admob`, `unit_index`, `unit_source`; `ad_paid` lấy từ `NativeAdEventCallback.onAdPaid`.

### 14.3 Kết quả kiểm chứng

- Build sạch từ `clean` (`./gradlew --stop`; `rm -rf app/build build`; `./gradlew testDebugUnitTest connectedDebugAndroidTest lintDebug assembleDebug`): **BUILD SUCCESSFUL in 2m 55s**; `testDebugUnitTest` **165 pass** (+15: `NativeAdPolicyTest` 5, `NativeInsightsViewModelTest` 10); `connectedDebugAndroidTest` **9 pass** trên Pixel_4 (`emulator-5554`); `lintDebug` **0 error, 32 warning**; APK `dist/habitflow-debug.apk` 20,026,995 bytes, SHA-256 `6cbf213d3c69c1c569f3aad6d984142877c5ba0da07c714a2c78b23257b2f20e`, `sha256sum -c` OK.
- Manual emulator (dev fallback, test ID native):
  - Vào Insights lần đầu: log `ad_requested(native, insights_native, unit_index=0, unit_source=test)` → `ad_loaded(latency_ms=1054)` → `ad_impression` → `ad_paid(value_micros=0, currency=USD)`; không có `ad_requested(banner, insights_banner)` thừa; UI hiện card bento với badge "Ad", headline "Test Ad: Google Ads", body, ảnh media, icon + CTA `INSTALL`; AdMob native validator báo "No implementation issues found".
  - `Ads debug` → tắt `Native on Insights` → về Insights: `ad_skipped(native, reason=disabled)` → banner Insights load (`insights_banner` `ad_loaded` 926ms + `ad_impression`) hiện "Test Ad"; bật lại → native load lại (643ms) thay banner.
  - `Simulate purchase` → Pro → Insights: `ad_skipped` (native `premium` khi premium đổi, banner `premium` khi vào màn), không request ad, không có card/banner; `Reset demo entitlement` → free trở lại, native load lại (666ms).
  - Xoay ngang khi native đang hiện: activity tạo lại → native load mới (666ms) + validator OK, không crash; xoay lại dọc → load mới (754ms). Tap CTA (lỡ tay khi xoay) mở Google Play và log `ad_clicked(native)` đúng.
  - Dark mode: card tối, chữ sáng, CTA pill sáng chữ tối tương phản; đổi dark mode → native load mới (674ms) + validator OK.
  - Cài `dist/habitflow-debug.apk` sạch: cold launch `am start -W` TotalTime 5586ms (lần đầu sau cài mới), onboarding → Skip → interstitial launch hiện (2716ms) → Insights native `ad_loaded` 1330ms + `ad_impression`/`ad_paid`.
- **Chưa kiểm chứng:** native fail → banner fallback trên UI thật (đã có unit test `ad_failed` → `Failed`; UI fallback đã thấy qua nhánh `disabled`, cùng đường `Idle/Failed → AdBannerSlot`), native với ad thật (không có validator overlay), airplane mode riêng cho native (consent/offline policy đã unit test; banner offline đã manual ở Giai đoạn A), font 200%/TalkBack cho native card, fill ngoài Google/mediation, Firebase thật. Không push GitHub/không gửi email (P5.4 chờ PO).

## 15. Thay đổi placement theo hướng Mixora — Home collapse ad (2026-12-23)

PO phản hồi sau Giai đoạn B: template ads chưa giống Mixora, vị trí đặt sai (banner phải nằm **dưới bottom nav** ở Home), và **bỏ native ad ở Insights**; yêu cầu "động não và chắt lọc" thay vì copy cả 13 placement của Mixora. Kết quả: giữ đúng **2 placement** cho HabitFlow — (1) interstitial cold launch (bắt buộc theo đề bài, không đổi), (2) **`home_collapse`** native collapsible dưới bottom nav ở Home.

### 15.1 Đã làm

- **Xoá banner + native Insights:** xoá `AdBannerSlot`, `BannerAdViewModel`, `BannerPolicy`, `GmaBannerSource`, `AdInsightsSlot`, `NativeInsightsViewModel`, `feature/insights/NativeAdCard` (+ test `BannerPolicyTest`, `NativeInsightsViewModelTest`); bỏ `AdBannerSlot` khỏi `HomeScreen` và `AdInsightsSlot` khỏi `InsightsScreen` → **Insights/Settings/Habit detail không có ad**.
- **Template Mixora (port giao diện, không port pool):** `ads/HomeCollapseAdSlot.kt` dựng `NativeAdView` bằng code (không thêm XML layout): thẻ lớn bg `#2C2C2C` gồm `MediaView` 16:9 (tỉ lệ theo chiều rộng, tối thiểu 120dp, chỉ thêm khi có video/main image), hàng icon 48dp bo 6dp + badge "Ad" vàng `#FFC700` + headline 16sp `sans-serif-medium` `#FBFBFB` (1 dòng, ellipsize) + body 12sp `#8C929C`, CTA pill 44dp bo 100dp chữ in hoa; nút đóng tròn 24dp (`#87878780` + chevron trắng) ở góc trên-trái, touch target 48dp. Strip thu gọn dùng `NativeAdView` riêng (icon + badge + headline/body bên trái, CTA bên phải) đăng ký lại **cùng `NativeAd`** với `registerNativeAd(ad, null)`. Màu CTA đổi thành `BentoLilac` `#CFC4F7` + chữ `BentoInk` `#17150F` cho khớp thương hiệu HabitFlow (Mixora dùng xanh `#4354E6`/trắng). Shimmer skeleton (48dp block + 2 dòng 18/24dp, band sáng chạy ngang 1200ms) khi đang load/reload.
- **Vị trí & hành vi (`ads/HomeCollapseAdViewModel.kt` + `navigation/HabitFlowRoot.kt`):**
  - Strip nằm trong `Scaffold.bottomBar` **dưới hàng tab** Today/Insights/Settings, chỉ render khi `currentRoute == ROUTE_HOME` (chuyển sang Insights/Settings là biến mất ngay); bottom nav tự dịch lên trên strip.
  - Khi Home RESUMED + đủ điều kiện → `Loading` (shimmer strip) → `Large(ad)`: overlay thẻ lớn đặt đáy màn hình (trên system nav bar, `navigationBarsPadding`, rộng tối đa 620dp) phủ lên nội dung/bottom nav như Mixora, có nút "Minimize ad".
  - Bấm thu nhỏ: trượt xuống 300ms → `Small(ad)` = strip dưới bottom nav; **không reload**, không request thêm, cùng một `NativeAd`.
  - Rời Home / ON_PAUSE → teardown: huỷ timer + load, `ad.destroy()`, về `Hidden`; quay lại Home → load ad mới (waterfall `admob_native_unit_ids` → test native ID, timeout `ad_load_timeout_ms`, không retry trong phiên) → mở `Large` như Mixora.
  - `native_home_reload_gap_sec`: 0 (mặc định HabitFlow) = chỉ reload khi quay lại Home; đặt > 0 (Mixora dùng 15s) → timer reload khi vẫn ở Home, reload có shimmer tối thiểu 1200ms và destroy ad cũ.
  - Policy: `NativeAdPolicy.decide(flags, premium, consent, online)` — premium/`paywall_enabled=false` → `premium`; `!ads_enabled || !native_home_enabled` → `disabled`; consent DENIED/FAILED → `consent`; NOT_STARTED/UPDATING → `consent_pending` (không log skip, tự load khi ALLOWED); offline → `offline`. Skip chỉ log 1 lần cho mỗi lý do.
  - Landscape: `isLandscape()` → không vẽ overlay `Large` (16:9 media tại 620dp sẽ cao hơn màn ngang, che mất CTA/badge); thay vào đó hiển thị strip thu gọn dưới bottom nav, ad vẫn sống, xoay lại portrait mở lại thẻ lớn không reload.
  - Analytics: `ad_requested`/`ad_loaded(latency_ms)`/`ad_failed(stage,error_code)`/`ad_impression`/`ad_clicked`/`ad_paid(value_micros,currency)`/`ad_skipped(reason)` với `ad_format=native`, `placement=home_collapse`, `network=admob`, `unit_index`, `unit_source`.
- **RC / flags / debug:** `AppFlags` bỏ 6 field banner/Insights, thêm `nativeHomeEnabled=true`, `nativeHomeReloadGapSec=0` (clamp 0..600), `adLoadTimeoutMs=5000` (clamp 1000..15000); `admobNativeUnitIds` giữ nguyên. Tổng RC còn **22 key**; `remote_config_defaults.xml`, `RemoteConfigFlags`, `RemoteConfigFlagsTest` cập nhật theo. `DebugAdOverrides`/`DebugOverrideState` rút còn `adsEnabled` + `nativeHomeEnabled`; Settings debug hiện `Native Home: Enabled/Disabled`, dialog `Ads debug` còn 2 toggle `Ads enabled` + `Native ad on Home` + `Use Remote Config values`.
- **Paywall placement `home_banner` → `home_header`:** nút `Try Pro` ở header Home log `paywall_viewed(placement=home_header)` (tên cũ trùng với placement banner đã bỏ; đây là entry point của paywall, không phải ad).
- **Test:** `HomeCollapseAdViewModelTest` **14 test** (load + analytics lifecycle, collapse giữ nguyên ad không reload, rời Home destroy + quay lại load mới, waterfall `n1` fail → `n2`, fail ẩn slot không retry, timeout ẩn slot + double `onHomeVisible` không double load, flag tắt skip, consent pending không log skip rồi tự load khi ALLOWED, premium ẩn, vừa mua Pro giữa phiên destroy ad, offline skip, reload gap 15s + shimmer tối thiểu, gap 0 không timer, dispose huỷ load không log `ad_failed`). Cập nhật `NativeAdPolicyTest`, `AdWaterfallTest`, `SettingsViewModelTest`, `DebugOverriddenFeatureFlagRepositoryTest`, `RemoteConfigFlagsTest`, `RemoteConfigCacheTest`, `PaywallViewModelTest`. Tổng unit **164**.
- **Không đổi:** schema Room, domain, timezone/streak, paywall logic, interstitial launch/Preloading/multi-network, UMP consent, Firebase fallback, onboarding/core loop.

### 15.2 Quyết định (trade-off)

- **Bỏ hẳn banner + native Insights thay vì giữ song song:** PO muốn bản "chắt lọc" giống Mixora; 2 ad placement (launch interstitial + Home native) là đủ cho UA test, giảm code/RC key/debug toggle và tránh cảm giác "nhồi ad" ở mọi màn. Đánh đổi: mất doanh thu banner end-of-scroll (chấp nhận cho MVP; có thể thêm lại nếu PO muốn).
- **Strip dưới bottom nav + overlay thẻ lớn khi load:** đúng hành vi Mixora (mở thẻ lớn mỗi lần reload, user thu nhỏ để đọc nội dung app), đồng thời đáp ứng yêu cầu PO "banner nằm dưới bottom nav ở Home". Đánh đổi: thẻ lớn tạm che nội dung cuối Home cho tới khi user bấm thu nhỏ — giảm bằng `navigationBarsPadding`, nút thu nhỏ to 48dp, và không reload tự động mặc định (`gap=0`).
- **Landscape dùng strip thu gọn:** thay vì thu nhỏ media/CTA, giữ đúng template bằng cách chỉ bỏ overlay khi màn ngang — tránh cắt nội dung ad và giữ trải nghiệm đọc.
- **Compose là chủ state, VM destroy `NativeAd` (không gọi `view.destroy()`):** `NativeAdView` được tạo theo `ad` (`remember(ad)`) và gắn lại khi đổi giữa thẻ lớn/strip; `view.destroy()` chỉ gỡ đăng ký asset view nên nếu gọi sẽ làm hỏng view còn dùng; `ad.destroy()` do ViewModel gọi khi rời Home/reload/onCleared (giống Mixora: view lớn cũ không destroy khi collapse).
- **Reload gap mặc định 0 (khác Mixora 15s):** HabitFlow đã có interstitial mỗi cold launch; tự reload native liên tục khi đang ở Home dễ gây khó chịu và tăng request trong lúc test; vẫn có key RC để bật lại giống Mixora.

### 15.3 Dự kiến kiểm chứng

- Build sạch từ `clean`: `testDebugUnitTest` **164 pass**, `connectedDebugAndroidTest` **9 pass** trên Pixel_4, `lintDebug` **0 error, 32 warning**, `assembleDebug` OK; APK `dist/habitflow-debug.apk` 20,026,895 bytes, SHA-256 `bcf6fe347d0ce045b7224f70cac555a548bb24bfeec33cefaf808d94b7039d1c` → xem số liệu đầy đủ trong `docs/PROGRESS.md` §23.
- Manual emulator: fresh data → Skip onboarding → interstitial launch → Home thẻ lớn (template Mixora, badge "Ad", validator test OK) → `Minimize ad` → strip dưới bottom nav → Insights không có ad → về Home thẻ lớn ad mới → `Ads debug` tắt `Ads enabled`/`Native ad on Home` → strip ẩn, bật lại → ad mới → `Simulate purchase` (Pro) → không ad → `Reset demo entitlement` → ad mới → xoay ngang strip thu gọn + xoay dọc lại thẻ lớn → dark mode.
- Chi tiết đầy đủ + giới hạn: `docs/PROGRESS.md` §23.

## 16. Giai đoạn C — App Open, in-app interstitial, rewarded, gap gate, cờ bật/tắt theo vị trí, splash interstitial (2026-12-24)

PO yêu cầu: "Giai đoạn C ads: app open ad, in-app interstitial, rewarded — chưa làm. Tham khảo Mixora nhé: có gap giữa các inter vs open, inter vs inter, open vs open; phần Remote Config ads bật tắt cho từng vị trí nữa; phần splash mở app sao không thấy inter; nghiên cứu xem app đối thủ đặt ads như thế nào nữa và làm theo cho tôi". Tham chiếu Mixora (`D:\wavez\Mixora`): `AdGapGate`, `AppOpenAds`, `InterstitialAds` (slot `IN_APP`), `RewardedAds`, `SplashActivity` gate. Tài liệu chính thức đã đối chiếu (kiểm tra 2026-12-24): [GMA Next-Gen app open](https://developers.google.com/admob/android/next-gen/app-open) (test unit `ca-app-pub-3940256099942544/9257395921`, `AppOpenAd.load`/`AppOpenAdEventCallback`, TTL 4 giờ, không show ở lần mở đầu tiên, hiện từ loading screen), [GMA Next-Gen rewarded](https://developers.google.com/admob/android/next-gen/rewarded) (test unit `ca-app-pub-3940256099942544/5224354917`, `RewardedAd.load` single-load, `RewardedAdEventCallback`, `onUserEarnedReward(RewardItem)`).

### 16.1 Nghiên cứu đối thủ & quyết định placement

Nguồn (truy cập 2026-12-24):
- Adapty — Interstitial ads best practices/FAQ: https://adapty.io/blog/mobile-interstitial-ads/ (interstitial nên ở điểm chuyển tự nhiên, có frequency cap; tránh lúc mở app/đóng app/giữa thao tác quan trọng; Google khuyến nghị không quá ~1 interstitial/giờ).
- Google AdMob Help — Appropriate frequency cap: https://support.google.com/admob/thread/393168665/appropriate-frequency-cap?hl=en
- Unity Blog — Interstitial best practices: https://unity.com/blog/best-practices-for-maximizing-revenue-from-interstitial-ads-in-your-app
- Habitsss — Best free habit tracker Android: https://habitsss.app/blog/best-free-habit-tracker-android (Habitify free 3 habit, trả phí; Habitica "Contains ads" + subscription/gems; Loop Habit Tracker không ads; HabitNow mua một lần).
- Habi — Habitify alternatives: https://habi.app/insights/habitify-alternatives/
- Routinery — Best free routine/habit apps: https://www.routinery.app/blog/best-free-routine-habit-apps-no-paywall-core-features
- Google Play — HabitNow/Tickit listing: https://play.google.com/store/apps/details?id=habittracker.todolist.tickit.daily.planner
- KawaiiFrame (App Store) — streak revival rewarded ad: https://apps.apple.com/id/app/kawaiiframe/id6761825663
- Vibemart — Ad-supported productivity apps: https://www.vibemart.app/learn/productivity-apps/ad-supported
- HabitBox — 10 Best Free Habit Tracker Apps in 2026 (updated 2026-12-18, số liệu đọc từ listing US ngày 2026-11-04): https://habitbox.app/blog/free-habit-tracker (chỉ Habit Diary trong top 10 có nhãn "Contains ads" trên Google Play; Loop/Table Habit/HabitShare/HabitNow/TickTick/HabitBox/HabitKit/Strides không có nhãn; Habit Diary 10M+ installs, 4.7★/136.100 review, IAP $7.99–$29.99)
- HabitKit Help Center — Free Habit Tracker Apps (updated 2026-11): https://habitkit.app/help/guides/free-habit-tracker-apps (HabitKit free 4 habit, không ads; Pro screen hiện sau khi setup, sau app update, dịp New Year và khi bấm tính năng Pro)
- Habit Doom — Best Habit Tracker for Android (updated 2026-12-17): https://habitdoom.com/blog/best-habit-tracker-android-2026 (Habit Diary: "a full-screen video ad played before the habit list on our install. Free users can unlock more habits by watching ads"; Premium = sub năm + trial 7 ngày, $7.99–$29.99; Do It Now: ads + IAP; HabitNow 7 habit free + one-time $0.99–$11.99)
- ProdApps — Habit Diary review analysis (2026-12-05, 1.416 review): https://productivity-apps.com/apps/habit-diary/advisor ("The ad that blocks the launch costs stars the rewarded ads do not": 69 review/11,6% negative về free tier; người chọn xem rewarded để mở thêm habit thấy fair, người bị ad chặn lúc mở app phàn nàn chờ 30–40s/ad treo)
- HabitBox — Habitica Review 2026 (2026-10-12): https://habitbox.app/blog/habitica-review (Habitica "Contains ads" chỉ trên Google Play Android, iOS không; sub $4.99/tháng–$47.99/năm + gem pack $0.99–$19.99; vị trí ad cụ thể không công bố)

Kết luận áp dụng cho HabitFlow (giữ tinh thần "chắt lọc" như §15, không nhồi ad):
1. **Rewarded (opt-in) là placement giá trị nhất** cho habit tracker: đối thủ dùng rewarded để "cứu streak"/mở thêm slot. HabitFlow gắn rewarded vào **giới hạn free 3 habit**: khi user tạo habit thứ 4, dialog `Free slots full` đề nghị "Watch video · +1 slot" (tối đa **1 bonus slot/ngày**, lưu theo `localDate` trong DataStore) song song nút `Go Pro` và `Not now`. Không tự động show, không phạt nếu bỏ qua.
2. **In-app interstitial ở điểm dừng tự nhiên, không giữa thao tác quan trọng:** HabitFlow đặt ở việc **đóng paywall không mua** (`onPaywallClosedWithoutPurchase`, chỉ khi `purchaseCompleted == false`) — user vừa rời paywall, đã hết "luồng mua", ad là bước đệm trước khi về Home. Không đặt ở check-in, tạo habit, onboarding, habit detail.
3. **App Open ad khi quay lại app từ background** (warm resume): theo Mixora và hướng dẫn GMA (app open dành cho loading/foreground trở lại), HabitFlow preload khi `ProcessLifecycleOwner.onStop`/consent ALLOWED, show ở `MainActivity` resume nếu không phải lần foreground đầu tiên (`firstForeground`), TTL 4 giờ; skip nếu vừa click ad khác (`after_ad_click`) hoặc vừa xem rewarded (`after_rewarded`) để tránh chuỗi ad liên tiếp.
4. **Launch interstitial hiện trên splash (sửa lỗi "splash mở app sao không thấy inter"):** trước đây `Home/Onboarding` được compose ngay và interstitial chỉ chờ `Activity.RESUMED`; nay `HabitFlowRoot` hiển thị `LaunchSplashScreen` cho đến khi `LaunchAdCoordinator.launchGateDone == true` (show xong + đóng, hoặc skip xong). Interstitial vì vậy luôn load/hiện **trên splash** thay vì nháy Home/Onboarding, kể cả lần mở đầu tiên sau cài (`interstitial_on_first_launch=true`, chờ onboarding xong nếu user đang ở onboarding — không còn trường hợp onboarding xong trong cùng process mà không có ad).
5. **Gap gate ba chiều (persistent qua DataStore + mirror in-memory):** `inter_ad_gap_sec=30` (inter→inter: launch + in-app), `open_ad_gap_sec=7` (open→open), `open_ad_inter_ad_gap_sec=7` (inter↔open cả hai chiều). Trước đây launch interstitial chỉ có `interstitial_open_min_interval_sec` (mặc định 0, so 2 launch với nhau). `AdGapGate` đọc/ghi `lastInterstitialShownAt`/`lastAppOpenShownAt` (đã có trong DataStore từ Phase 3), cộng mirror `@Volatile` để write chưa kịp flush không gây show lặp (sửa race giữa `record*Shown` và resume kế tiếp). Cả 3 format full-screen dùng chung `FullScreenGate` (một ad toàn màn hình tại một thời điểm), nên khi một ad đang show, các ad khác skip `busy` thay vì chồng lên nhau.

**Đối chiếu app mẫu đối thủ (bổ sung 2026-12-24):** Habit Diary (Leap Fitness) là app mẫu gần HabitFlow nhất vì cũng có nhãn "Contains ads" + rewarded mở thêm habit: full-screen video ad trước habit list khi mở app, free user xem video để mở thêm habit, Premium sub năm bỏ ads + cap. Phân tích 1.416 review chỉ ra ad chặn launch bị chê (69 review, 11,6% negative, chờ 30–40s) trong khi rewarded để mở thêm habit được gọi là "fair". HabitFlow giữ launch interstitial vì đề bài yêu cầu "interstitial xuất hiện ngay khi mở app", giảm đau bằng splash loading + load budget 8s + gap + cờ RC tắt từng vị trí; rewarded +1 slot/ngày lấy đúng pattern Habit Diary; paywall cap 3 habit theo Habitify/HabitKit/Strides. Chưa làm (chờ PO): rewarded cứu streak kiểu KawaiiFrame, bật soft prompt sau N check-in kiểu HabitKit (hiện `paywall_soft_prompt_after_checkins=0`).

### 16.2 Đã làm

- **Splash gate:** `navigation/LaunchSplashScreen.kt` (logo bento mint + check + progress indicator + "Getting things ready"); `LaunchAdCoordinator` expose `launchGateDone: StateFlow<Boolean>` (set `true` trong `finally` sau khi show+đóng hoặc skip); `HabitFlowRoot` compose `LaunchSplashScreen` khi `!launchGateDone` rồi mới tới Onboarding/Home. `AppViewModel.launchGateDone` bắc cầu sang Compose.
- **`ads/AdGapGate.kt` (mới, `@Singleton`):** `canShowInterstitial(interInterGapMs, interOpenGapMs)`, `canShowAppOpen(openOpenGapMs, interOpenGapMs)`, `recordInterstitialShown()`, `recordAppOpenShown()`; đọc `UserPreferencesRepository.lastInterstitialShownAt`/`lastAppOpenShownAt` + mirror in-memory `latest(inMemory, persisted)`; gap ≤ 0 tắt luật; `nowMs` injectable cho test. `DataStoreUserPreferencesRepository` thêm `setLastInterstitialShownAt`/`setLastAppOpenShownAt` (key `PreferenceKeys` đã có từ Phase 3).
- **`ads/AppOpenAdCoordinator.kt` + `ads/GmaAppOpenSource.kt` (mới):** `GmaAppOpenSource` load bằng `AppOpenAd.load` (single-load, không giữ tham chiếu sau khi show; `adEventCallback` gồm `onAdImpression`/`onAdClicked`/`onAdPaid`/`onAdFailedToShowFullScreenContent`, coroutine cancel → `destroy`); `AppOpenAdCoordinator` (`@Singleton`) preload khi consent `ALLOWED` và `ProcessLifecycleOwner.onStop`, show qua `handleForeground(host, skipReason)` với thứ tự check: `premium` → `disabled` (`ads_enabled && app_open_enabled`) → `onboarding` → skip lý do (`after_ad_click`/`after_rewarded`) → `offline` → `consent` → `gap` → `not_resumed` → `busy` → `not_ready` (hết TTL 4h) → show; sau show ghi `AdGapGate.recordAppOpenShown()` và reload nền. `skipNextResume(reason)` thay boolean cũ; click ad đặt `REASON_AFTER_AD_CLICK`; `RewardedAdCoordinator` đặt `REASON_AFTER_REWARDED` trước khi show rewarded để resume sau rewarded không chuỗi app open. `HabitFlowApp.onActivityResumed` chỉ gọi cho `MainActivity` và bỏ qua foreground đầu tiên.
- **`ads/InAppInterstitialCoordinator.kt` (mới):** dùng `@InAppAdRouter` (`AdNetworkRouter` riêng cho in-app, vẫn `admob`/`unity` từ `ad_network_priority`, waterfall + timeout `8000ms`); `preload(scope)` khi `MainActivity.onResume` sau `launchGateDone` và khi app foreground; `maybeShow(activity, scope)` gọi từ `HabitFlowRoot` sau khi paywall đóng với `purchaseCompleted=false`; `runShow`: `premium` → `disabled` (`ads_enabled && interstitial_inapp_enabled`) → `not_ready` (skip im lặng + preload) → `offline` → `consent` → `gap` → `not_resumed` → `busy` → show → `ad_dismissed` + `AdGapGate.recordInterstitialShown()`; click đặt `after_ad_click`. Ad đã preload được giữ khi skip (không destroy oan).
- **`ads/RewardedAdCoordinator.kt` + `ads/GmaRewardedSource.kt` (mới):** load on-demand (`RewardedAd.load` single-load, `adEventCallback` gồm impression/click/paid/failed, `show(activity) { rewardItem -> onUserEarnedReward }`); `show(activity, placement = "extra_habit_slot")`: `premium` → `disabled` (`ads_enabled && rewarded_enabled`) → `offline` → `consent` → `not_resumed` → `busy` → load timeout `8000ms` (`ad_failed timeout`) → show; event `ad_requested`, `ad_loaded(latency_ms)`, `ad_impression`, `ad_clicked`, `ad_paid`, `ad_reward_earned(reward_type, reward_amount)`, `ad_dismissed(shown_duration_ms)`, `ad_failed(stage,error_code)`, `ad_skipped(reason)`; trả `RewardedAdOutcome.Rewarded/Dismissed/Unavailable(reason)`.
- **Rewarded slot + dialog (Home):** `domain/repository/RewardSlotRepository.kt` (`bonusSlotsFor(localDate)`, `grantBonusSlot(localDate)`, `MAX_BONUS_SLOTS_PER_DAY=1`), `data/repository/DataStoreRewardSlotRepository.kt` (DataStore `REWARD_BONUS_DATE`/`REWARD_BONUS_SLOTS`); `CreateHabitUseCase`/`HomeViewModel` cho phép vượt free limit khi còn bonus slot hôm nay (hoặc Pro/`paywall_enabled=false`); `HomeViewModel` nhánh giới hạn: nếu `rewardedEnabled` còn slot → dialog `Free slots full` (`limitDialogVisible`, nút `Watch video · +1 slot`, `Go Pro`, `Not now`) → `confirmWatchRewarded(activity)` → `Rewarded` → `grantBonusSlot(today)` + log `reward_granted {placement=extra_habit_slot, source, bonus_slots, granted}` + tạo habit đang chờ + message `Bonus slot unlocked — <name> added!`; `Dismissed` → giữ dialog + message "Watch the full video to unlock today's bonus slot."; `Unavailable` → giữ dialog + "No video available right now. Try again or go Pro."; nếu `rewardedEnabled=false` hoặc đã dùng bonus slot → mở paywall `habit_limit` như cũ.
- **Remote Config bật/tắt theo từng vị trí (30 key tại thời điểm 2026-12-24; tổng hiện 38 key sau placement mở rộng 2026-12-25 — §19):** thêm `interstitial_inapp_enabled=true`, `app_open_enabled=true`, `rewarded_enabled=true`, `inter_ad_gap_sec=30`, `open_ad_gap_sec=7`, `open_ad_inter_ad_gap_sec=7`, `admob_app_open_unit_id=""`, `admob_rewarded_unit_id=""`; `AdUnitCatalog` thêm `TEST_APP_OPEN`/`TEST_REWARDED` + `appOpenUnitId(flags)`/`rewardedUnitId(flags)`; `AppFlags` thêm `interstitialInAppEnabled`, `appOpenEnabled`, `rewardedEnabled`, `interAdGapSec`, `openAdGapSec`, `openAdInterAdGapSec`, `admobAppOpenUnitId`, `admobRewardedUnitId`; `RemoteConfigFlags`, `remote_config_defaults.xml`, `DebugAdOverrides` (7 toggle: `Ads enabled`, `Launch interstitial`, `In-app interstitial`, `App open ad`, `Rewarded ad`, `Native ad on Home` + `Use Remote Config values`; vẫn chỉ ghi local ở debug), `SettingsViewModel`/`SettingsScreen` (row debug: Consent, Launch interstitial, In-app interstitial, App open ad, Rewarded ad, `Ad gaps: inter 30s · open 7s · cross 7s`, Native Home, Ad units test).
- **Analytics mới:** format `app_open` (placement `app_open`), `rewarded` (placement `extra_habit_slot`), `interstitial` thêm placement `in_app`; skip reason mới `gap`, `onboarding`, `busy`, `not_ready`, `after_ad_click`, `after_rewarded`, `consent`, `offline`, `disabled`, `premium`, `not_resumed`, `timeout`/`load_failed` (rewarded); event mới `ad_reward_earned`, `reward_granted`.
- **Không đổi:** schema Room (không thêm bảng/cột), domain streak/timezone, onboarding, Home native collapse (`home_collapse`), paywall logic, UMP gate.

### 16.3 Quyết định (trade-off)

- **Splash gate bằng Compose thay vì Activity splash riêng:** giữ single-Activity (AGENTS.md §9), không thêm theme/launch window phức tạp; đổi lại cold launch không có ad (offline/flag tắt) vẫn thấy splash ~1 frame rồi Onboarding/Home (trước đây vào thẳng). Trade-off: `launchGateDone` có thể trễ hơn 1 chút do chạy trong `lifecycleScope` sau `setContent`, nhưng ad load đã bắt đầu từ `MainActivity.onCreate` song song.
- **Gap mặc định 30s/7s/7s thay vì Mixora nguyên bản:** đủ để chặn 2 ad liền nhau khi user đóng ad/quay lại app (trải nghiệm khó chịu), nhưng không chặn test manual lâu; tất cả chỉnh được qua RC không cần build lại.
- **App Open chỉ ở warm resume, không ở cold start:** cold start đã có launch interstitial (bắt buộc theo đề); GMA cũng khuyến nghị không show app open ở lần mở đầu tiên. Tránh 2 full-screen ad liên tiếp khi mở app.
- **In-app interstitial chỉ sau paywall không mua:** đây là "điểm dừng tự nhiên" duy nhất đủ rõ trong flow hiện tại mà không cắt ngang core loop; đổi lại tần suất hiện thấp hơn nếu đặt sau mỗi check-in — chấp nhận vì ưu tiên giữ chân/không phá streak UX.
- **Rewarded dùng single-load thay vì `RewardedAdPreloader`:** rewarded chỉ show khi user chủ động bấm `Watch video`, tần suất thấp; single-load đơn giản, tránh giữ ad trong cache khi user không dùng, và chưa cần buffer/preload callback như interstitial. Nếu PO muốn latency thấp hơn có thể chuyển sang `RewardedAdPreloader` (API đã có trong SDK, xem doc §16).
- **Reward = +1 habit slot/ngày, không phải streak freeze/revive:** HabitFlow chưa có tính năng freeze/revive (ngoài scope MVP); slot thưởng ăn khớp trực tiếp với paywall `habit_limit` và tạo value exchange rõ ràng ("xem video để thêm habit hôm nay").
- **`after_rewarded` skip app open:** rewarded ad tự đóng và trả về Activity → hệ thống resume `MainActivity`; nếu không chặn, app open sẽ hiện ngay sau rewarded (lỗi đã thấy trên logcat trong lúc test). Tương tự `after_ad_click` cho click ad.

### 16.4 Kết quả kiểm chứng

Xem `docs/PROGRESS.md` §24 (build sạch, số test, logcat manual từng placement/gap/flag/offline). Tóm tắt: build sạch `./gradlew --stop; rm -rf app/build build; ./gradlew testDebugUnitTest connectedDebugAndroidTest lintDebug assembleDebug` → **BUILD SUCCESSFUL in 2m 25s**; `testDebugUnitTest` **209 pass**, `connectedDebugAndroidTest` **11 pass** trên Pixel_4, `lintDebug` **0 error, 32 warning**; APK `dist/habitflow-debug.apk` 20,092,675 bytes, SHA-256 `d68f07161f094e166f13793182f2e2ffa8c4b13585d1aa0cedc21f3b10e0fb1d`, `sha256sum -c` OK.

### 16.5 Chưa kiểm chứng / giới hạn

- App open thật với ad production, in-app interstitial thật (không phải test ad), fill Unity/mediation ngoài Google, Firebase Remote Config/Analytics thật (`google-services.json`), UMP form thật: chưa kiểm chứng (cùng giới hạn §13–§15).
- Xoay màn hình/process death đúng lúc app open/in-app interstitial/rewarded đang load hoặc show; font 200%/TalkBack cho dialog `Free slots full` và splash mới; tablet: chưa kiểm tra.
- Nhánh `purchaseCompleted=true` (mua xong không hiện in-app interstitial) mới xác nhận bằng code (`HabitFlowRoot.kt`), chưa thao tác manual riêng.
- P5.4 cập nhật: **đã push GitHub public** 2026-12-24 (`https://github.com/hoangxuantien0511-dot/midas-habitflow`, `docs/PROGRESS.md` §29); còn **chưa cấp quyền Firebase Viewer, chưa gửi email**.

## 17. Kiểm tra lại launch interstitial + đối chiếu Habit Diary (2026-12-24)

### 17.1 Vì sao PO "không thấy inter ad khi qua màn splash"

Kiểm tra lại trên build hiện tại (fresh data `pm clear`) xác nhận launch interstitial **có** chạy: `consent_info_updated success=true, can_request_ads=true` → `consent_form_result status=obtained` → `ad_requested interstitial launch network=admob` → `ad_loaded latency_ms=1795–2514` → `ad_impression interstitial launch` → `ad_paid` (AdMob test interstitial hiện trên splash). Các lý do hợp lệ khiến lần mở app **không** thấy ad (đều là thiết kế, không phải ad "mất"):

1. **Gap 30s (`inter_ad_gap_sec=30`):** mở lại app trong vòng 30s sau lần show interstitial gần nhất → `ad_skipped {ad_format=interstitial, placement=launch, reason=gap}`. Đây là cùng mặc định với Mixora (`KEY_INTER_AD_GAP = 30_000L`, `KEY_OPEN_AD_GAP = 7_000L`). Khi test cần đóng hẳn app (hoặc đợi >30s) rồi mở lại.
2. **Consent + GMA init vượt ngân sách cũ 4000ms:** phát hiện trong lúc kiểm tra lại — sau khi cài mới, `consent_info_updated` ~1.4s + `MobileAds.initialize` callback ~2.7s > `CONSENT_BUDGET_MS = 4000ms` → `ad_skipped reason=consent` dù consent đã obtained. Đã nâng `CONSENT_BUDGET_MS = 7000L` (gồm cả thời gian GMA init callback, vẫn phải chờ init xong mới load theo tài liệu GMA). Sau khi sửa: fresh launch → `ad_requested` → `ad_loaded latency_ms=2514` → `ad_impression` + `ad_paid`, ad hiện trên splash.
3. Các skip hợp lệ khác: `offline`, `premium`, `disabled` (RC/debug toggle tắt `interstitial_launch_enabled`), `first_launch` (chỉ khi `interstitial_on_first_launch=false`), `frequency_cap`, `busy`, `not_resumed`, hoặc load quá `LOAD_BUDGET_MS=8000`.
4. `App open` chỉ dành cho warm resume sau khi đã onboarding xong; cold start dùng launch interstitial (xem §16.3).

### 17.2 Đối chiếu Habit Diary (Leap Fitness) — `habittracker.todolist.tickit.daily.planner`

**Giới hạn:** chưa cài được app trên emulator để quay màn hình đối chiếu trực tiếp — emulator không có tài khoản Google nên Play Store không cài được (`dumpsys account`: 0 account), các nguồn APK mirror (APKPure/APKFab/APKCombo/APKMirror/Aptoide) bị chặn/timeout/CAPTCHA và không có APK local. Đối chiếu dưới đây dựa trên research listing/review đã ghi ở §16.1 (chưa phải quan sát trực tiếp trên máy):

| Hạng mục | Habit Diary (theo research §16.1) | HabitFlow hiện tại |
|---|---|---|
| Ads format | Full-screen video ad trước habit list khi mở app + rewarded để mở thêm habit | Launch interstitial (AdMob test, splash gate) + app open (warm resume) + in-app interstitial (đóng paywall không mua) + rewarded +1 slot/ngày + native Home collapse + banner |
| Free limit | Giới hạn habit, xem video để mở thêm | 3 habit free, rewarded +1 slot/ngày, Pro unlimited |
| Paywall | Premium sub năm + trial 7 ngày, $7.99–$29.99 | Mock paywall (annual $39.99 / weekly $4.99, `Best value · Save 88%`), không Play Billing thật |
| Điểm yếu bị review chê | Ad chặn launch gây phàn nàn (69/1.416 review, 11,6%), chờ 30–40s/ad treo | Giảm đau bằng splash loading + `LOAD_BUDGET_MS=8000` + gap 30s/7s/7s + cờ RC tắt từng vị trí; rewarded opt-in |
| Quy mô | 10M+ installs, 4.7★/136k review | MVP cho UA test |

Đề xuất (chờ PO): giữ launch interstitial theo đề bài, không thêm video full-screen 30–40s kiểu Habit Diary; nếu PO muốn cài thử Habit Diary để so trực tiếp, cần thêm tài khoản Google vào emulator hoặc PO cung cấp APK.

## 18. Giữ native Home ad khi chuyển tab Today ↔ Insights ↔ Settings (2026-12-24)

PO phản hồi: "lúc chuyển tab qua lại giữa page home, insights, settings thì vẫn phải giữ lại native ads chứ sao lại ẩn đi vậy".

- **Nguyên nhân:** `HabitFlowRoot.MainScaffold` chỉ compose `HomeCollapseAdStrip` khi `currentRoute == ROUTE_HOME`. Chuyển sang Insights/Settings → strip rời composition → `DisposableEffect.onDispose` gọi `onHomeHidden()` → `teardown()` destroy `NativeAd` và ẩn slot; quay lại Home → load ad mới (shimmer rồi mở thẻ lớn lại). Trái với Mixora: `NativeCollapseAd` sống trong `BaseActivity` (container dưới bottom nav của Activity), nên đổi trang không destroy ad.
- **Sửa:** bỏ điều kiện `currentRoute == ROUTE_HOME` — `HomeCollapseAdStrip` nằm trong `bottomBar` của `Scaffold` và hiển thị dưới bottom nav ở **cả 3 tab** (Today, Insights, Settings); `HomeCollapseAdViewModel` sống ở `MainScaffold` nên đổi tab không còn dispose/reload. Cùng một `NativeAd` được giữ nguyên: đang `Small` (strip) thì vẫn là strip ở tab mới và khi quay lại Home; đang `Large` (thẻ lớn overlay) thì thẻ lớn vẫn nổi trên tab mới cho tới khi người dùng bấm thu nhỏ (giống overlay gắn root của Mixora). Trở thành Premium / tắt cờ `native_home_enabled` / offline / hết fill → vẫn teardown + ẩn như cũ (`NativeAdPolicy`).
- **Không đổi:** rời khỏi nhóm tab (Habit detail, Paywall, Language — bottom bar ẩn) hoặc app vào background (`ON_PAUSE`) vẫn teardown như trước; quay lại tab sẽ load ad mới. Phạm vi thay đổi chỉ là chuyển tab giữa 3 tab cấp cao nhất.
- **Code:** `navigation/HabitFlowRoot.kt` (bỏ `if (currentRoute == ROUTE_HOME)`), comment `ads/HomeCollapseAdSlot.kt` + `ads/HomeCollapseAdViewModel.kt`; test mới `HomeCollapseAdViewModelTest.staying visible across tab switches keeps the same ad without reloading`.
- **Kiểm chứng:** xem `docs/PROGRESS.md` §26.

## 19. Placement mở rộng — Language native, Onboarding full-screen, Habit Detail banner + fix validator (2026-12-25)

PO yêu cầu làm tiếp các placement theo hướng Mixora, làm lại UI Settings, rồi commit + push. Chi tiết bằng chứng build/manual: `docs/PROGRESS.md` §31.

### 19.1 Placement mới

| Placement | Format | Thời điểm hiện | Waterfall (RC) | Mặc định local | Event chính |
|---|---|---|---|---|---|
| `language_native_1` | Native card trong Language screen (slot 1) | Ngay khi Language screen (first run) hiển thị, sau consent + online | `admob_native_language_1_unit_ids`; trống → test native `ca-app-pub-3940256099942544/2247696110` | `native_language_1_enabled=true`; floor `high` | `ad_requested`/`ad_loaded`/`ad_impression`/`ad_paid`/`ad_failed`/`ad_skipped` + `floor_tier` |
| `language_native_2` | Native card slot 2 (preload sẵn) | Chạm chọn ngôn ngữ lần đầu → crossfade từ slot 1 sang slot 2 (unit khác) | `admob_native_language_2_unit_ids`; trống → test native | `native_language_2_enabled=true`; floor `normal` | như trên, `floor_tier` |
| `onboarding_native_full` | Native full-screen overlay (badge `Ad`, media, headline/body, CTA `INSTALL`, nút `Close`) | Giữa bước 2 (`habits`) và bước 3 (`ready`) của onboarding; preload từ Language screen | `admob_native_onboarding_unit_ids`; trống → test native | `native_onboarding_full_enabled=true` | như trên + `ad_dismissed` (`shown_duration_ms`, `floor_tier`) |
| `habit_detail_banner` | Anchored adaptive banner gắn `Scaffold.bottomBar` của Habit detail | Khi mở Habit detail (sau consent + online, chưa Premium) | `admob_banner_habit_detail_unit_ids`; trống → `AdUnitCatalog.TEST_BANNER = ca-app-pub-3940256099942544/6300978111` | `banner_habit_detail_enabled=true` | `ad_requested`/`ad_loaded`/`ad_impression`/`ad_paid`/`ad_failed`/`ad_skipped` |

- **Code:** `ads/LanguageNativeAdViewModel.kt` (dual slot `language_native_1`/`language_native_2`, preload slot 2, swap khi tap đầu, `floor_tier`), `ads/NativeAdTemplates.kt` (`LanguageNativeAdSlot`, `OnboardingFullNativeAdOverlay`, `rememberAdPalette`), `ads/OnboardingFullNativeAdViewModel.kt` (preload + `tryShowBetweenSteps()` ở step index 1, bỏ qua im lặng nếu chưa ready/disabled/premium/offline/consent chưa ALLOWED), `ads/HabitDetailBannerAd.kt` (`HabitDetailBannerSlot`, `WeakReference<Activity>`, shimmer, teardown khi rời màn), `feature/language/LanguageScreen.kt` (`onPreloadOnboardingAd`, `LanguageNativeAdSlot`, `onLanguageTapped()`), `feature/onboarding/OnboardingScreen.kt` + `navigation/HabitFlowRoot.kt` (ViewModel `onboarding_full_native_ad`), `feature/habitdetail/HabitDetailScreen.kt` (`bottomBar = { HabitDetailBannerSlot() }`).
- **`NativeAdPolicy.decide(flags, premium, placementEnabled, consent, online)`:** thêm tham số `placementEnabled` để mỗi placement có switch riêng; `AdUnitCatalog.floorTier(csv, index, total)` trả `test` (CSV rỗng → test ID) / `high` (index 0 trong CSV) / `normal` (các index sau) và được gắn vào event ad để phân biệt unit test/CAO/thường.
- **Home collapse palette-aware:** `HomeCollapseAdSlot` dùng `rememberAdPalette()` (light/dark) cho surface/border/shimmer/media backing/badge thay vì màu tối hard-code; `MediaView` scale `FIT_CENTER` để không cắt ảnh ad.
- **Remote Config 38 key:** thêm `native_language_1_enabled`, `admob_native_language_1_unit_ids`, `native_language_2_enabled`, `admob_native_language_2_unit_ids`, `native_onboarding_full_enabled`, `admob_native_onboarding_unit_ids`, `banner_habit_detail_enabled`, `admob_banner_habit_detail_unit_ids`; `remote_config_defaults.xml` + `tools/firebase/remote_config_template.json` khớp 1-1 38 key. **Lưu ý:** Firebase Console project `habitflow-4c968` mới publish 30 key cũ — 8 key mới đang dùng default local, cần PO publish lại template 38 key để điều khiển từ xa.
- **Debug overrides 10 toggle:** thêm `Native Language 1`, `Native Language 2 (click)`, `Native Full (Onb 2→3)`, `Banner Habit Detail` vào dialog `Ads debug` (cùng `Ads enabled`, `Launch interstitial`, `In-app interstitial`, `App open ad`, `Rewarded ad`, `Native ad on Home`, `Use Remote Config values`); InfoRows trong Settings debug hiển thị thêm 4 unit tương ứng.

### 19.2 Fix popup AdMob Native Validator che nút `Start now`

- **Triệu chứng:** trên Language screen (first run), popup **AdMob Native Validator** của test native ad nằm đè vùng CTA `Start now`, tap không ăn; chỉ có 1 window HabitFlow nhưng cửa sổ validator chặn touch.
- **Nguyên nhân:** GMA Next-Gen hiển thị validator overlay cho test native ad để kiểm tra implementation; trước đó validator đã báo "No implementation issues found" nên không cần giữ popup.
- **Sửa:** gọi `.setNativeValidatorDisabled()` trên `InitializationConfig.Builder(appId)` trong `ads/AdsInitializer.kt`.
- **Nguồn API:** https://developers.google.com/admob/android/next-gen/native/validator (kiểm tra 2026-12-25).
- **Kiểm chứng:** fresh launch → Language screen có native ad, không còn popup validator, tap `English` → `Start now` vào onboarding bình thường (`language_code` lưu, `validatorOpen=False`); xem `docs/PROGRESS.md` §31.2.

### 19.3 Trade-off & giới hạn

- **Đánh đổi:** thêm 3 placement mới (4 slot) tăng số ad request và độ phủ ad ở first-run; bù lại mỗi placement có cờ RC riêng + 10 debug toggle để tắt nhanh nếu ảnh hưởng retention/UX; Language/Onboarding tuân thủ consent gate + chỉ hiện khi online/không Premium; overlay onboarding có nút `Close` rõ ràng và bỏ qua im lặng nếu chưa load xong. Không đặt ad cạnh check-in/New habit; banner Habit Detail nằm trong bottomBar, không đè nội dung.
- **Chưa kiểm chứng:** dark mode/font 200%/rotation/TalkBack cho 3 slot mới; crossfade Language slot 1→2 trên UI (mới có code + unit test policy); nhánh disabled/offline/premium/fail trên UI (có unit test); ad native/banner thật không validator; 8 RC key mới chưa publish Console; Home collapse giữ strip khi đổi tab trên APK mới.

## 20. Language screen compact — ad placement không đổi logic (code/APK 2026-12-25, docs 2026-12-29)

- **Bối cảnh:** PO yêu cầu màn Language gọn giống Mixora — nhiều ngôn ngữ hiện ngay trên màn hình đầu, CTA gọn — nhưng vẫn giữ native ad.
- **Thay đổi layout (`LanguageScreen.kt`, commit `c3c0b2e`):** first-run header co lại (`Spacer(10.dp)`, tiêu đề 26sp/30sp Black, subtitle 13sp/17sp Medium); danh sách từ 18 dòng card → `LazyVerticalGrid` **2 cột** (`Default language` full-span + 17 tile 2 cột, tile bo 16dp, `heightIn(min=48.dp)`, tên tiếng Anh 13sp/17sp + tên bản ngữ 11sp/14sp ellipsis); CTA `Start now`/`Apply` `minHeight=48.dp`, padding 16/10dp, chữ 15sp/18sp ExtraBold; Settings variant giữ Back 48dp + `headlineSmall` + `Apply` luôn hiện.
- **Ad không đổi logic:** `LanguageNativeAdSlot` vẫn nằm dưới grid + CTA (`padding(top = 6.dp)` thay vì 8dp); slot 1 `language_native_1` (floor `high`) hiển thị ngay khi màn mở; chạm chọn ngôn ngữ lần đầu → crossfade sang slot 2 `language_native_2` (preload sẵn từ trước, floor `normal`); vẫn tuân thủ consent gate, RC per-placement, ẩn khi Premium/offline/disabled; `OnboardingFullNativeAdViewModel` preload từ Language screen không đổi. Không thêm/xoá RC key nào (giữ 38 key, 10 debug toggle).
- **Kiểm chứng:** clean build 2026-12-25 **BUILD SUCCESSFUL in 3m 48s** (99 tasks), 231 unit pass, 13 connected pass, lint 0 error/7 warning/2 hint; APK `dist/habitflow-debug.apk` 27,837,317 bytes, SHA-256 `2d338aa6ad7a2f4fdc8fbbf9432adb0aa3e04ce91490ccca08311bdf590bb230` (commit `c4ebd49`); manual `dist` APK: Language light (title 1 dòng, grid 2 cột thấy 10+ ngôn ngữ phía trên ad, native ad hiển thị) → dark → `English` → `Start now` → onboarding → Settings → Language → `العربية` + `Apply` → RTL Arabic. Chi tiết `docs/PROGRESS.md` §32.
- **Chưa kiểm chứng:** font 200%/rotation/TalkBack cho grid 2 cột; Language slot 2 crossfade trên UI; nhánh disabled/offline/premium/fail trên UI (có unit test); các luồng ad cũ trên APK mới này (launch interstitial, onboarding full-screen, Home collapse, Habit Detail banner).
