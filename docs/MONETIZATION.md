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
- **Banner/native (P1, tùy chọn):** có thể đặt banner thích ứng ở Home phía trên bottom CTA hoặc màn Insights; chỉ khi `ads_enabled && !premium`; không che nút New habit/check-in. Banner không dùng Preloading API (theo tài liệu GMA: preload dành cho full-screen formats).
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
    - **Pangle:** cần thêm repo `https://artifact.bytedance.com/repository/pangle/` trong `settings.gradle.kts`; `com.google.ads.mediation:pangle:8.5.0.2.0`; hỗ trợ bidding + waterfall.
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
| `interstitial_open_enabled` | bool | `true` | Bật/tắt interstitial khi mở app |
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

Defaults phải nằm trong code/resource để app hoạt động offline ngay lần đầu; Remote Config chỉ override khi fetch thành công. Chi tiết Firebase: `docs/ANALYTICS.md`.

## 5. Consent & policy (mức MVP)

- Không có CMP/UMP đầy đủ trong phạm vi bài test; dùng test ads và không bật personalized ads production. Trước khi release thật cần consent (GDPR/CCPA) và data safety declaration.
- Không dùng ad SDK để thu thập dữ liệu ngoài mục đích quảng cáo; ghi rõ trong privacy note (placeholder).
- Không hiển thị ads cho trẻ em dưới 13 tuổi (app hướng tới 18–30; cần age gate nếu phát hành thật — ngoài phạm vi).
- Tuân thủ chính sách AdMob: không tự click ad, không đặt ad che nút, không khuyến khích click.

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
- **Paywall entry points & A/B:** `habit_limit`, `home_banner`, `settings`, `soft_prompt` (sau khi tổng check-in đạt `paywall_soft_prompt_after_checkins` > 0, một lần duy nhất — lưu `paywall_soft_prompt_shown`), `onboarding_offer` (khi `paywall_show_onboarding_offer=true`, một lần khi hoàn tất onboarding). `paywall_experiment_variant=weekly_first` → chọn Weekly mặc định, ngược lại dùng `paywall_default_plan`. Đóng paywall lúc đang xử lý purchase → log `purchase_mock_cancelled`. `paywall_enabled=false` → ẩn Try Pro/Go Pro, không giới hạn free habit, bỏ qua ads (coi như Pro demo).
- **Chưa kiểm chứng thật:** fill quảng cáo ngoài Google/Unity cần game ID + tài khoản thật; Remote Config/Analytics trên Firebase Console cần `google-services.json` (không có trong repo). Trên emulator `Pixel_4` (mạng chậm): sau khi tăng ngân sách lên 8000ms, fresh data → Skip onboarding → AdMob test interstitial hiện sau ~4.2s (`ad_loaded latency_ms=4171`), cold launch lại load 4246ms và hiện; trước đó với 4500ms có lần bị timeout ngay lúc GMA vừa gửi request. Trước đây (mặc định `interstitial_on_first_launch=false`) lần mở đầu sau cài luôn skip `first_launch`.

