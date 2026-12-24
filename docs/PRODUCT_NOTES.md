# Product Notes — HabitFlow

Ngày: 2026-12-24 (cập nhật sau kiểm chứng Firebase thật) · Bài test: MIDAS Studio Android Engineer Test · Package: `com.midas.habitflow` · APK: `dist/habitflow-debug.apk`

## 1. Ý tưởng & định vị

**HabitFlow** là habit tracker cho người dùng Mỹ **18–30 tuổi**, traffic từ **TikTok Ads**, theo hướng "tiny wins, low-guilt":

- **Vấn đề:** người trẻ muốn xây thói quen nhưng bị ngợp bởi app nhiều tính năng, streak gây áp lực/"shaming" và đặc biệt là **streak bị sai khi bay sang timezone khác** — một lỗi phổ biến của các habit tracker hiện nay.
- **Giải pháp:** flow 30 giây (onboarding 3 bước → tạo habit → check-in), streak **đúng theo timezone người dùng kể cả khi bay** (có bridge cho ngày bị nhảy khi bay về phía đông, không cộng trùng ngày khi bay về phía tây), copy tích cực không shaming, hoạt động offline-first.
- **Monetization:** hybrid **IAA + IAP** — interstitial test ad ngay khi mở app (GMA Next-Gen + Preloading, có router đa mạng) và **mock paywall** `HabitFlow Pro` (không dùng Play Billing thật theo yêu cầu đề).
- **Điểm khác biệt để thử trong UA test:** timezone-aware streak (tin cậy khi du lịch), onboarding ngắn, paywall mềm theo hành vi (soft prompt sau N check-in), experiment annual-first vs weekly-first.

Định vị đầy đủ: `docs/PRODUCT_STRATEGY.md`, `docs/MARKET_RESEARCH.md`; PRD: `docs/PRD.md`.

## 2. Cách tôi làm sản phẩm — từ ý tưởng đến bản nộp

1. **Đọc đề & chốt bài toán sản phẩm:** chuyển PDF đề bài thành acceptance criteria `R1–R16` trong `docs/REQUIREMENTS.md`; xác định thị trường Mỹ 18–30 tuổi, traffic TikTok Ads, monetize hybrid IAA + IAP, core bắt buộc (tạo habit, check-in ngày, streak đúng timezone) và các phần được phép tự quyết (onboarding, ad placement, gói giá, event).
2. **Nghiên cứu & định vị:** rà soát nhóm habit tracker phổ biến (Streaks, Habitify, Finch, Habitica, Fabulous, HabitKit, Onrise, Atoms) về onboarding, streak, ads/paywall; chọn khoảng trống **"tiny wins, low-guilt" + timezone-safe streak** cho người trẻ hay đi du lịch (`docs/MARKET_RESEARCH.md`, `docs/PRODUCT_STRATEGY.md`).
3. **Biến định vị thành PRD, flow & thuật toán:** viết `docs/PRD.md` (persona, user stories), `docs/UI_UX.md` (onboarding 3 bước có Skip, Home, tạo habit, Habit detail, Insights, Settings, Paywall), `docs/TIMEZONE_STRATEGY.md` (check-in lưu `Instant` + `localDate` + `zoneId` + `utcOffsetSeconds`; bridge ngày bị nhảy khi bay về phía đông; không cộng trùng ngày khi bay về phía tây; ngày bỏ lỡ thật phá streak).
4. **Chốt kiến trúc trước khi code:** một module `app` với Kotlin + Jetpack Compose + Material 3, MVVM + Clean Architecture, Hilt, Room, DataStore, Coroutines/Flow/StateFlow; domain thuần Kotlin để test timezone; offline-first, Room là source of truth; trade-off ghi trong `docs/ARCHITECTURE.md`.
5. **Chia phase và làm theo gate:** Phase 0 (tài liệu, môi trường, AI workflow) → Phase 1 (domain + streak + test) → Phase 2 (onboarding, Home, check-in/undo, Habit detail, Insights, Settings, mock paywall) → Phase 3 (GMA Next-Gen, multi-network router, Remote Config + Analytics, dev fallback) → Phase 4 (unit/instrumented/UI tests, manual matrix, accessibility, security) → Phase 5 (đóng gói APK, README, product notes, checklist nộp). Mỗi phase có bằng chứng kiểm chứng và chỉ sang phase sau khi PO duyệt.
6. **Thiết kế & lặp UI theo phản hồi:** bản đầu → UI Polish Pass (icon/màu habit 12×8, celebration khi check-in, minh họa onboarding/empty state, badge "Save X%" tính từ giá) → thử Neo-brutalist → chốt **Playful bento editorial** (nền off-white ấm, card pastel phẳng, số poster cỡ lớn, sticker/stamp xoay nhẹ, CTA pill đen, dark mode riêng) sau khi so sánh với app thị trường; giữ nguyên flow, copy tích cực, semantics cho test và analytics trong mọi lần đổi.
7. **Làm monetization theo lớp:** dựng mock paywall `HabitFlow Pro` trước (Weekly $4.99, Annual $29.99; không gọi Google Play Billing; ghi rõ "Demo only. No payment or subscription.") → interstitial test AdMob ngay khi mở app bằng GMA Next-Gen Preloading → thêm UMP consent làm cổng cho mọi ad request → router đa mạng AdMob/Unity (Unity bỏ qua an toàn nếu chưa có game ID) → mở rộng thành 5 vị trí (launch interstitial trên splash, in-app interstitial khi đóng paywall không mua, app open, rewarded +1 habit slot/ngày, native collapsible ở Home) với gap gate 3 chiều và cờ Remote Config riêng cho từng vị trí.
8. **Đo lường & A/B test:** định nghĩa taxonomy 41 event + funnel/KPI trong `docs/ANALYTICS.md`; mỗi biến số sản phẩm (giá, variant annual-first/weekly-first, soft prompt sau N check-in, onboarding rút gọn, launch interstitial) đi qua Remote Config để đổi variant không cần build lại; thiết kế thí nghiệm E1–E4 + ngưỡng cảnh báo trong `docs/AB_TESTING.md`; khi chưa có Firebase app chạy local/default flags + logcat (không giả lập Firebase).
9. **Kiểm chứng liên tục & sửa lỗi:** unit test (227 pass), instrumented test Room/migration/DataStore/Compose UI (13 pass), lint (0 error), manual matrix trên emulator (Honolulu ↔ Kiritimati, airplane mode, dark/light, font 200%, cold launch ×10, process death, rotation, reboot, 20 habit, touch target ≥48dp); bug phát hiện được ghi và sửa trong `docs/PROGRESS.md` (ví dụ BF-01 message onboarding còn treo, BF-02 thiếu launcher icon).
10. **Firebase thật & đóng gói nộp bài:** PO tạo project `habitflow-4c968`, publish 30 key Remote Config từ `tools/firebase/remote_config_template.json`; file `app/google-services.json` thật đặt local (gitignored, không commit); build sạch APK kèm Firebase thật; verify `remote_config_fetched success=true source=firebase`, Settings `Firebase: Configured`, Refresh snackbar + Analytics SDK khởi tạo; đóng gói README, product notes, APK + SHA-256, checklist cấp Firebase Viewer & email nộp trong `docs/SUBMISSION.md`.

## 3. Tính năng

| Tính năng | Mô tả | Kiểm chứng |
|---|---|---|
| Onboarding | 3 bước: chọn goal → chọn nhanh habit từ template (giới hạn theo free limit) → ready; có Skip; lưu `onboarding_completed`; minh họa riêng từng bước, chuyển bước slide/fade, progress dots động | Unit test + manual + UI test |
| Home | Hero card "Daily goal" nền lime + starburst `GO`/`YAY!` + progress bar viền ink, pill "Longest active", 7-day strip, danh sách habit (nền lime khi đã check-in), toggle check-in/undo có celebration (confetti + check bounce + haptic), empty state minh họa, CTA `New habit`; bottom bar dạng thanh sticker nổi | Unit test + UI test + manual |
| Tạo habit | Dialog validate tên trống/trùng; preview + chọn icon (12) & màu (8) kèm gợi ý theo tên habit; chạm giới hạn miễn phí (3) → mở paywall placement `habit_limit` | Unit test + UI test + manual |
| Check-in & undo | Check-in theo ngày local (timezone thiết bị), undo trong ngày, message lỗi thân thiện khi ghi thất bại | Unit test + UI test + manual |
| Streak | `StreakCalculator` + `TravelReconciler`: check-in lưu `Instant` + `localDate` + `zoneId` + `utcOffsetSeconds`; bridge ngày bị nhảy khi bay đông; không trùng ngày khi bay tây; ngày bỏ lỡ thật sự phá streak | Unit test TZ-01…TZ-18, Room integration TZ-06…08, manual Honolulu ↔ Kiritimati |
| Habit detail | Hero theo màu habit, stats, lịch sử/calendar tô theo màu habit, pill "Timezone-safe" + ghi chú timezone, đổi icon & màu, rename, archive, delete | Manual + use case unit test |
| Insights | Completion 7 ngày (bar animate), tổng check-in, top habit có icon/màu, empty state minh họa | Manual |
| Settings | Plan hiện tại, `Go Pro`, `Refresh remote config`, `Reset onboarding`, `Reset demo entitlement`, debug status (Firebase dev fallback/real, flags) | Unit test + manual |
| Mock paywall | `HabitFlow Pro`: hero gradient, Annual `$29.99/year` (badge "Best value · Save 88%" tính động từ giá) & Weekly `$4.99/week`, gói đang chọn được highlight; `Simulate purchase` có processing 350ms, cancel, restore; disclaimer "Demo only. No payment or subscription." | Unit test (ViewModel/use case/pricing) + manual + UI test |
| Launch interstitial | GMA Next-Gen preloading, AdMob test ID, hiện khi cold launch kể cả lần đầu (sau khi hoàn tất onboarding); skip có lý do: `premium`, `offline`, `not_resumed`, `frequency_cap`, `disabled`, `first_launch` (nếu tắt flag); ngân sách load 8000ms | Unit test router/coordinator + manual trên emulator |
| Remote Config & Analytics | Bật/tắt ads/paywall/limit/experiment qua 30 flag Remote Config; event taxonomy đầy đủ; Firebase thật đã kiểm chứng fetch/activate (`habitflow-4c968`), dev fallback khi thiếu `google-services.json` | Unit test + manual (logcat, 2026-12-24) |
| Accessibility & theme | Material 3 light/dark, touch target ≥48dp, content-desc cho toggle/options/7-day strip, chịu font scale 200% | Manual (dump UI + ảnh) |
| Ngôn ngữ thị giác | **Playful bento editorial**: nền off-white ấm `#FAF7F0`, card pastel phẳng (butter/lilac/peach/mint/sky/rose) không viền/shadow, số poster cỡ lớn, sticker/stamp xoay nhẹ, CTA pill đen; dark mode `#141310`; minh họa phẳng Canvas; giữ nguyên flow/copy/analytics (`docs/UI_UX.md` §13) | Manual light/dark + UI test + 227 unit + lint |

## 4. Kiến trúc & kỹ thuật

- **Stack:** Kotlin 2.5.0, Jetpack Compose (BOM 2026.12.00) + Material 3, MVVM + Clean Architecture, Hilt 2.61, Room 2.8.5, DataStore 1.3.0, Coroutines/Flow/StateFlow 1.11.0; AGP 9.5.3 (built-in Kotlin), Gradle 9.9.4, `minSdk 26`, `compileSdk 37` (minor 1 = API 37.1), `targetSdk 37`; toàn bộ version quản lý trong `gradle/libs.versions.toml` (Gradle version catalog).
- **Module đơn** `app`, package: `core/` (theme, time), `domain/` (model, repository interface, use case, streak engine thuần Kotlin), `data/` (Room, DataStore, Firebase adapters, dev fallbacks), `ads/` (coordinator, router, GMA + Unity sources), `feature/` (onboarding, home, habit detail, insights, settings, paywall), `navigation/`.
- **UI:** một `MainActivity`, Compose Navigation, bottom nav Today/Insights/Settings; ViewModel expose `StateFlow<UiState>`; repository trả `Flow` từ Room, `stateIn(WhileSubscribed(5000))`.
- **Offline-first:** Room là source of truth; DataStore cho preferences/paywall; mọi tính năng core chạy không cần mạng.
- **Quyết định kỹ thuật & trade-off:** ghi trong `docs/ARCHITECTURE.md`, `docs/TIMEZONE_STRATEGY.md`, `docs/PROGRESS.md` (ví dụ: không dùng UTC epoch day làm "ngày"; Firebase BoM 35.3.0 chỉ dùng được sau khi nâng Kotlin 2.5.0 do metadata 2.4.0; Room 2.8.5 kéo serialization-json 1.8.1 nên phải align serialization-core/json về 1.13.0; không thêm mediation adapter khi chưa có tài khoản thật).

## 5. Monetization

### 5.1 IAA — Ads

- **SDK:** GMA Next-Gen `com.google.android.libraries.ads.mobile.sdk:ads-mobile-sdk:1.7.0` + Preloading API (`InterstitialAdPreloader.start`/`pollAd` → gán `adEventCallback` → `show`); **UMP** `com.google.android.ump:user-messaging-platform:4.0.0` làm cổng consent cho mọi ad request (Giai đoạn A).
- **Init + consent:** `AdsInitializer` xử lý `requestConsentInfoUpdate` → `loadAndShowConsentFormIfRequired` → `MobileAds.initialize` trên background thread; chỉ load ad khi `canRequestAds()` (trạng thái `ALLOWED`). Từ chối consent → app vẫn đủ tính năng, không ads (`ad_skipped reason=consent/consent_pending`). Settings có `Privacy options` khi UMP yêu cầu; debug build có dialog `Ads debug` (override trên máy) và `-PumpDebugEea=true` để test form EEA (không dùng cho bản nộp).
- **Placement (cập nhật 2026-12-24 — 5 vị trí, chi tiết `docs/ADS_PLAN.md` §16):** (1) **launch interstitial** trên `LaunchSplashScreen` khi cold launch (GMA Next-Gen Preloading, kể cả lần đầu sau onboarding); (2) **in-app interstitial** khi đóng paywall không mua; (3) **app open** khi warm resume (bỏ qua foreground đầu, TTL 4h); (4) **rewarded** opt-in "Watch video · +1 slot" trong dialog `Free slots full` (tối đa 1 bonus habit slot/ngày); (5) **native collapsible `home_collapse`**: thẻ lớn overlay mở ở Home theo template `NativeCollapseAd` của Mixora (media 16:9, icon, badge "Ad", headline/body, CTA, nút thu nhỏ) → bấm thu nhỏ thành strip nằm **dưới bottom nav** ở cả 3 tab Today/Insights/Settings, giữ nguyên cùng ad khi đổi tab; rời nhóm tab hoặc xuống background → destroy, quay lại → load mới. Gap 3 chiều (`inter_ad_gap_sec=30`, `open_ad_gap_sec=7`, `open_ad_inter_ad_gap_sec=7`), `FullScreenGate` chống 2 ad toàn màn hình cùng lúc, cờ RC riêng cho từng vị trí (`ads_enabled`, `interstitial_open_enabled`, `interstitial_inapp_enabled`, `app_open_enabled`, `rewarded_enabled`, `native_home_enabled`). **Không có ad** ở Insights, Settings, Habit detail, Onboarding, Create dialog, Paywall. Banner và native Insights của Giai đoạn A/B đã bị xoá.
- **Skip rules (đều log `ad_skipped` kèm `reason`):** `consent` (UMP chưa/không ALLOWED), `first_launch` (chỉ khi `interstitial_on_first_launch=false`), `premium` (Pro hoặc `paywall_enabled=false`), `offline`, `not_resumed` (user rời app trước khi ad load xong), `disabled` (`ads_enabled=false` hoặc cờ vị trí tắt), `frequency_cap` (`interstitial_open_min_interval_sec`), `gap` (chưa đủ gap 3 chiều), `not_ready` (preload chưa xong), `after_ad_click`/`after_rewarded` (chặn chuỗi app open). Native Home `consent_pending` không log skip.
- **Ngân sách load 8000ms** (interstitial; consent chờ tối đa 4000ms) + `ad_load_timeout_ms=5000` (native Home): hết hạn thì bỏ qua để không treo trải nghiệm; ad preload có thể hoàn tất nền cho lần sau. Trên emulator mạng chậm, GMA init+load mất 4–6s nên ngân sách 8s giúp test ad hiện ổn định.
- **Đa mạng:** `AdNetworkRouter` chọn network theo `ad_network_priority` (ví dụ `admob,unity`), fallback network kế tiếp khi lỗi/no-fill; `GmaInterstitialSource` + `UnityInterstitialSource` (direct, chỉ bật khi có `unity_game_id`/`unity_interstitial_placement_id`; mặc định trống → bỏ qua an toàn). Native Home đi AdMob waterfall theo `admob_native_unit_ids` (`AdWaterfall`). Không thêm mediation adapter vì cần tài khoản/mediation group thật; kiến trúc cho phép bổ sung sau qua Remote Config.
- **Test IDs:** app `ca-app-pub-3940256099942544~3347511713`, interstitial `ca-app-pub-3940256099942544/1033173712`, native `ca-app-pub-3940256099942544/2247696110`, app open `ca-app-pub-3940256099942544/9257395921`, rewarded `ca-app-pub-3940256099942544/5224354917`. Đây là ID công khai của Google, không phải secret.

### 5.2 IAP — Mock paywall

- **Gói:** Weekly `$4.99/week`, Annual `$29.99/year` (Best value); mặc định annual-first, có variant `weekly_first`.
- **Không dùng Google Play Billing thật:** entitlement lưu bằng DataStore (`premium_status = free | pro_mock`); `Simulate purchase` mô phỏng processing 350ms rồi cấp Pro; có cancel giữa processing, restore ("already active"), reset demo. UI ghi rõ "Demo only. No payment or subscription."
- **Placements:** `habit_limit` (tạo quá 3 habit khi Free), `home_header` (nút `Try Pro`/`Pro demo` ở header Home), `settings` (`Go Pro`), `soft_prompt` (sau N check-in, cấu hình `paywall_soft_prompt_after_checkins`), `onboarding_offer` (cuối onboarding, cấu hình `paywall_show_onboarding_offer`).
- **Free limit:** 3 habit (`free_habit_limit`); đổi qua Remote Config.
- **Nguyên tắc UX:** không chặn core loop (check-in luôn miễn phí), không shaming, paywall có `Not now`/`Close`.

## 6. A/B testing & monitoring

### 6.1 Hạ tầng thí nghiệm

- Tất cả biến số nằm trong **Firebase Remote Config** (fallback local/defaults khi chưa có `google-services.json`), không cần phát hành build mới để đổi variant.
- Khi user thấy variant lần đầu → log `experiment_exposure { experiment, variant, placement }` để phân tích; event funnel có `experiment_variant` để so sánh.

| Key Remote Config | Mặc định | Tác dụng |
|---|---|---|
| `ads_enabled` | `true` | Bật/tắt toàn bộ ads |
| `interstitial_open_enabled` | `true` | Bật/tắt interstitial khi cold launch (hiện trên splash) |
| `interstitial_inapp_enabled` | `true` | Bật/tắt in-app interstitial (sau khi đóng paywall không mua) |
| `app_open_enabled` | `true` | Bật/tắt app open ad khi app trở lại foreground |
| `rewarded_enabled` | `true` | Bật/tắt rewarded ad ("Watch video · +1 slot" khi hết free slot) |
| `inter_ad_gap_sec`, `open_ad_gap_sec`, `open_ad_inter_ad_gap_sec` | `30`, `7`, `7` | Gap tối thiểu inter→inter, open→open, inter↔open |
| `admob_app_open_unit_id`, `admob_rewarded_unit_id` | `""` | Rỗng → dùng test unit ID |
| `interstitial_on_first_launch` | `true` | Cho phép interstitial ở lần mở đầu tiên (chờ onboarding hoàn tất rồi hiện trên Home); `false` để skip lần đầu |
| `interstitial_open_min_interval_sec` | `0` | Khoảng cách tối thiểu giữa 2 launch ad (frequency cap) |
| `interstitial_preload_buffer_size` | `2` | Buffer preload (1–5) |
| `ad_network_priority` | `admob` | Thứ tự network, ví dụ `admob,unity` |
| `admob_interstitial_unit_id` | `""` | Rỗng → dùng test unit ID |
| `unity_game_id`, `unity_interstitial_placement_id` | `""` | Cấu hình Unity direct (không commit giá trị thật) |
| `paywall_enabled` | `true` | `false` = mở khoá Pro demo (tắt paywall) |
| `free_habit_limit` | `3` | Giới hạn habit miễn phí |
| `paywall_show_onboarding_offer` | `false` | Offer cuối onboarding |
| `paywall_soft_prompt_after_checkins` | `0` | Mốc check-in hiện soft paywall (0 = tắt) |
| `paywall_experiment_variant` | `control` | `control` (annual-first) / `weekly_first` |
| `paywall_default_plan` | `annual` | `annual` / `weekly` |
| `paywall_annual_price`, `paywall_weekly_price` | `$29.99/year`, `$4.99/week` | Giá hiển thị (mock) |
| `onboarding_steps_enabled` | `goal,habits,ready` | Cấu hình bước onboarding cho experiment |
| `admob_native_unit_ids` | `""` | CSV native unit ID waterfall cho Home collapse ad (rỗng → test native ID) |
| `native_home_enabled` | `true` | Bật/tắt native collapsible ad dưới bottom nav ở Home |
| `native_home_reload_gap_sec` | `0` | Chu kỳ tự reload ad Home khi vẫn ở Home (0 = chỉ load khi quay lại Home; 0–600) |
| `ad_load_timeout_ms` | `5000` | Timeout load native Home (1000–15000 ms) |

Danh mục đầy đủ + quy ước: `docs/ANALYTICS.md`; thiết kế thí nghiệm: `docs/AB_TESTING.md`.

### 6.2 Thí nghiệm ưu tiên

| ID | Giả thuyết | Variant | Metric chính |
|---|---|---|---|
| E1 | Weekly-first dễ chuyển đổi hơn với user 18–30 (giá vào thấp) | `paywall_experiment_variant`: `control` (annual-first) vs `weekly_first` | Mock conversion = `purchase_mock_completed` / `paywall_viewed`; plan mix |
| E2 | Soft prompt sau vài check-in hiệu quả hơn không có | `paywall_soft_prompt_after_checkins`: `0` vs `3` vs `5` | Paywall view rate, mock conversion, D1/D7 retention |
| E3 | Onboarding ngắn hơn tăng completion | `onboarding_steps_enabled` | `onboarding_completed` / `onboarding_started` |
| E4 | Launch interstitial ảnh hưởng activation/retention thế nào | `interstitial_open_enabled`, `interstitial_open_min_interval_sec` | Activation rate (`habit_created` + `habit_checked_in` session đầu), D1 retention, ad latency |

### 6.3 Monitoring

- **Event funnel chính:** `onboarding_started → onboarding_step_viewed → onboarding_completed/skipped → habit_created → habit_checked_in → (streak) → paywall_viewed → experiment_exposure → purchase_mock_started → purchase_mock_completed/cancelled`; nhánh ads: `network_selected → ad_requested → ad_loaded → ad_impression → ad_dismissed` (hoặc `ad_failed`/`ad_skipped`); nhánh timezone: `timezone_changed`, `travel_bridge_created`.
- **KPI theo dõi:** activation rate, onboarding completion, check-in rate ngày, D1/D7 retention, paywall view rate, mock conversion, launch ad latency, ad failure rate theo network (`docs/ANALYTICS.md` §KPIs).
- **Ngưỡng cảnh báo (giả thuyết, `docs/AB_TESTING.md` §4.2):** crash-free sessions < 99%; launch ad timeout > 15%; onboarding completion giảm > 10% tương đối; D1 giảm > 10%; mock conversion giảm > 30%; ad failure > 20%/network → tắt/đổi priority qua Remote Config.
- **Chất lượng dữ liệu & riêng tư:** không gửi tên habit/email/tên người dùng; `habit_id` là ID nội bộ; logcat chỉ bật cho dev; mọi thay đổi flag có thể rollback tức thời qua Remote Config.
- **Trạng thái hiện tại (2026-12-24):** đã kiểm chứng **Firebase thật** với project `habitflow-4c968`: `google-services.json` thật đặt local (gitignored, không commit), 30 key Remote Config đã publish, app log `remote_config_fetched params={success=true, updated=true, source=firebase}`, Settings hiện `Firebase: Configured` + nút `Refresh remote config` → snackbar `Remote config refreshed from Firebase.` + log `updated=false, source=firebase`, Analytics SDK khởi tạo (`FA: App measurement initialized`), event vừa ghi logcat vừa gửi qua `Firebase.analytics.logEvent`. **Chưa kiểm chứng:** xem event trên Console DebugView (cần đăng nhập Console), đổi flag trên Console → Refresh để thấy giá trị mới, báo cáo Realtime/Events tổng hợp. Chi tiết `docs/PROGRESS.md` §28.

## 7. Kiểm chứng chất lượng (2026-12-24, build sạch từ `clean`)

| Hạng mục | Kết quả |
|---|---|
| Unit tests (`./gradlew testDebugUnitTest`) | **227 pass, 0 failed** |
| Instrumented tests (`./gradlew connectedDebugAndroidTest`) | **13 pass, 0 failed** trên emulator Pixel_4 API 37 (Room 5, DataStore 6, `HabitFlowMigrationTest` 1 cho migration 1→2, Compose UI flow chính 1) |
| Lint (`./gradlew lintDebug`) | **0 error, 6 warning, 2 hint** (8 issue; không còn gợi ý version mới) |
| Build (`./gradlew assembleDebug`) | BUILD SUCCESSFUL (có `google-services.json` thật của project `habitflow-4c968`); APK bản nộp 27,738,761 bytes, SHA-256 `4ec43b83592b104f89670177dc0a1370a281b4eaa77024ab4953ea1b3fd90168` khớp `dist/habitflow-debug.apk.sha256` |
| Nâng cấp toolchain + version catalog (2026-12-24) | `gradle/libs.versions.toml`; Gradle `9.9.4`, AGP `9.5.3` (built-in Kotlin), Kotlin `2.5.0`, KSP `2.3.16`, Hilt `2.61`, Compose BOM `2026.12.00`, Room `2.8.5`, DataStore `1.3.0`, Coroutines `1.11.0`, Firebase BoM `35.3.0`, Unity Ads `4.22.0`; clean build **BUILD SUCCESSFUL in 1m 42s**, 227 unit pass, 13 connected pass trên Pixel_4 API 37, lint 0 error/6 warning/2 hint; clone sạch commit `fe86ccd` (không `google-services.json`) `testDebugUnitTest assembleDebug` **BUILD SUCCESSFUL in 1m 21s**, 227 pass; manual emulator với APK mới + Firebase thật: launch 3962ms, `remote_config_fetched success=true source=firebase`, launch interstitial, Home native ad, strip giữ nguyên sang Insights, tạo habit + check-in `1-day streak` (chi tiết `docs/PROGRESS.md` §30) |
| Manual trên emulator | Timezone bay Honolulu ↔ Kiritimati (streak "2-day" giữ nguyên, không cộng trùng), offline/airplane (`ad_skipped offline`), dark/light, font 200%, cold launch ×10 (1689–1886ms, không crash/ANR), process death, rotation, 20 habit (perf smoke), accessibility ≥48dp, reset demo; sau UI Polish Pass: onboarding có minh họa, confetti/bounce khi check-in, tạo habit chọn icon/màu, đổi icon/màu ở detail, paywall "Save 88%", dark mode, font 200%, empty state, interstitial vẫn hiện khi cold relaunch; sau thiết kế lại icon: launcher icon mới hiển thị đúng trên home grid, app drawer, dock (Pixel_4 launcher API 37); sau **Neo-brutalist redesign** (fresh data): onboarding 3 bước, AdMob test interstitial, Home 0/1 → check-in confetti + "1/1 All done!" + "1-day streak", paywall scrim rõ chữ → `Simulate purchase` → `Pro demo`, Insights, Settings, Create habit dialog, dark mode Home + Habit detail, cài `dist/habitflow-debug.apk` cold launch 3166ms OK; sau **Playful bento editorial redesign** (fresh data, thay thế Neo-brutalist): onboarding nền pastel phẳng → AdMob test interstitial → Home 2 card `DAILY GOAL`/`STREAK` số poster + stamp `KEEP GOING` + chip `Timezone-safe streak` → check-in `Drink water` → "1-day streak" + `Longest active: 1d` → Habit detail hero Sky/3 stat/calendar → Insights → Settings → Paywall hero Lilac + stamp `PRO` + `Best value · Save 88%` → `Simulate purchase` → `Pro demo`; dark mode Home + Habit detail; cài `dist/habitflow-debug.apk` cold launch 2747ms OK; sau **Ads Giai đoạn A** (UMP consent gate + banner): launch interstitial, Home banner `ad_loaded` ~1s + `ad_impression` + `ad_paid`, Insights banner 772ms, `Ads debug` toggle/reset, Pro ẩn banner, airplane `offline`, xoay ngang reload 915ms, dark mode, EEA build `-PumpDebugEea=true` form consent + Settings `Privacy options`; sau **Ads Giai đoạn B** (native Insights): 1 request `insights_native` (không tốn request banner trước đó) → card native + validator AdMob test "No implementation issues found" → `ad_loaded` → `ad_impression` → `ad_paid`; tắt `Native on Insights` → `ad_skipped disabled` + fallback `insights_banner`; bật lại → native thay banner; Pro → ẩn toàn bộ; reset demo khôi phục; xoay ngang reload OK; dark mode CTA tương phản đúng; bấm CTA → `ad_clicked`; rời màn dừng load, vào lại giữ ad cũ (TTL 30 phút); cài `dist/habitflow-debug.apk` fresh cold launch OK; sau **Home collapse ad (hướng Mixora)**: fresh data → onboarding → Skip → interstitial → thẻ native lớn overlay (template `NativeCollapseAd`, validator test báo "No implementation issues found") → `Minimize ad` → trượt xuống strip nằm dưới bottom nav (Today/Insights/Settings dịch lên) → Insights không còn ad → quay lại Home load thẻ lớn mới → `Ads debug` (2 toggle + `Use Remote Config values`), tắt `Native on Home` ẩn strip, Pro ẩn ad → xoay ngang hiện strip cùng ad, xoay dọc lại mở thẻ lớn không reload → dark mode reload OK; cài `dist/habitflow-debug.apk`: cold launch 3049ms, interstitial, thẻ lớn Home → thu nhỏ strip dưới nav; sau **Ads Giai đoạn C** (fresh data): cold start hiện interstitial **trên splash** (load ~2.1–3.1s) → đóng → `ad_skipped app_open gap`; onboarding Skip → Home + native `home_collapse`; tạo 3 habit → habit 4 mở dialog `Free slots full` → `Watch video · +1 slot` → AdMob test rewarded → `ad_reward_earned` + `reward_granted` + habit thứ 4 được tạo → `ad_skipped app_open after_rewarded`; background 9s → resume hiện app open test ad → đóng → `gap` + reload 1302ms; paywall đóng không mua → in-app interstitial hiện → đóng → `gap`; gap open→inter (7s), inter→open (7s), inter→inter (30s: `not_ready` → preload 1351ms → `gap`); Settings debug 6 toggle theo vị trí; tắt `App open ad` → `ad_skipped disabled`, bật lại → `ad_impression app_open`; airplane → `ad_skipped offline`; sau **nhắc nhở hằng ngày** (local reminder): bật/đổi giờ reminder, notification đúng giờ kèm tên habit + body, bỏ qua khi đã check-in hôm nay, tap mở Habit detail, archive huỷ alarm, kill process vẫn nổ notification, đổi timezone reschedule đúng, tiếng Việt localize notification, từ chối quyền → snackbar và không lưu reminder, streak 1 ngày → body "Keep your 1-day streak going…", reboot (`BOOT_COMPLETED`) → đặt lại alarm và nổ notification; sau **Firebase thật** (project `habitflow-4c968`, `app/google-services.json` thật local): build sinh `google_app_id`/`project_id`/`google_api_key`, cold launch 4340ms → `app_open` → `consent_info_updated` → `remote_config_fetched params={success=true, updated=true, source=firebase}` → launch interstitial `ad_impression`; log `FA: App measurement initialized, version: 199009`; DataStore `FirebaseHeartBeat…` xuất hiện; Settings hiện `Firebase: Configured`, bấm `Refresh remote config` → snackbar `Remote config refreshed from Firebase.` + log `remote_config_fetched params={success=true, updated=false, source=firebase}` |
| Secret scan | Không có secret/keystore/`google-services.json` trong repo; chỉ AdMob test ID công khai |

Bằng chứng chi tiết (command, log, số liệu): `docs/PROGRESS.md` §12–§28 và `docs/TEST_PLAN.md` §9/§12.

## 8. Giới hạn & việc cần làm cho production

- **Đã kiểm chứng Firebase thật (2026-12-24):** Remote Config fetch/activate (`success=true, source=firebase`), Settings `Firebase: Configured` + Refresh snackbar `Remote config refreshed from Firebase.` (`updated=false`) + Analytics SDK init trên Pixel_4 với project `habitflow-4c968`; **chưa kiểm chứng:** event realtime trên Console DebugView, đổi flag trên Console → Refresh áp dụng giá trị mới, báo cáo tổng hợp, fetch-fail khi airplane với project thật.
- **Chưa kiểm chứng (khác):** UMP consent form thật với AdMob account (chỉ test form qua `ConsentDebugSettings` EEA ở debug build; lưu ý UMP testing phase có thể trả `canRequestAds()=true` dù chọn "Do not consent"), Unity Ads fill thật/mediation đa mạng (thiếu game ID/tài khoản), ad native thật (mới chạy AdMob **test** native kèm validator overlay; nhánh native fail → ẩn strip mới có unit test), ad production cho launch/in-app interstitial/app open/rewarded (mới chạy **test ads**), airplane-specific cho native Home, font 200%/TalkBack cho thẻ ad mới/splash/dialog `Free slots full`, kịch bản skipped-day bridge thủ công (đã có unit + Room test), TalkBack phát âm, thiết bị thật/tablet (thẻ lớn dùng `widthIn(max=620.dp)`; landscape đã chuyển sang strip), release build/R8, xoay màn hình/process death đúng lúc ad đang load hoặc show, nhánh mua xong không show in-app interstitial (code-verified); reminder: `MY_PACKAGE_REPLACED`/`TIME_SET`, Doze trên máy thật. Chi tiết `docs/ADS_PLAN.md` §16.5 và `docs/PROGRESS.md` §27.3, §28.3.
- **Trước khi phát hành thật:** thay AdMob test ID bằng ID production; tạo UMP Privacy & messaging form trên AdMob account; thay mock paywall bằng Play Billing thật (hoặc backend entitlement) nếu muốn thu tiền; giữ `app/google-services.json` là file local không commit + publish thay đổi Remote Config trên Firebase Console; tài khoản Unity/mediation; ký release keystore (không commit); kiểm tra trên thiết bị thật.
- **File nháp:** `Home.kt`/`LaunchAds.kt` (draft Phase 0) đã được loại khỏi source set và APK, lưu ở `archive/phase0-drafts/` (gitignored); `HabitCompatibility.kt` đã xoá.

## 9. Demo script ngắn

1. Cài `dist/habitflow-debug.apk` → mở lần đầu → onboarding → `Start my streak`.
2. `New habit` → tạo habit → check-in → undo → check-in → thấy streak.
3. Tạo habit thứ 4 khi Free → paywall `HabitFlow Pro` → `Simulate purchase` → `Pro demo`.
4. Habit detail (đổi icon/màu, rename/archive/delete), Insights, Settings (`Reset demo entitlement`, `Refresh remote config`).
5. Force-stop rồi mở lại (online, Free, không phải first launch) → splash → AdMob test interstitial → đóng → Home: thẻ native lớn ở đáy → `Minimize ad` → strip nằm dưới bottom nav; chuyển Insights/Settings → strip vẫn còn nguyên (cùng ad, không reload).
6. Tạo habit thứ 4 khi Free → dialog `Free slots full` → `Watch video · +1 slot` → AdMob test rewarded → `Reward granted` → habit được tạo (tối đa 1 slot/ngày).
7. Đóng paywall không mua (từ `Try Pro`) → in-app interstitial; đưa app ra background ~10s rồi mở lại → app open ad (nếu đủ gap 7s); mở `Ads debug` trong Settings để tắt/bật từng vị trí không cần build lại.
8. Settings → `Reset demo entitlement` để quay lại Free; `Refresh remote config` để fetch lại Remote Config từ Firebase (hoặc xem trạng thái dev fallback nếu build không có `google-services.json`).
9. (Tùy chọn) đổi timezone thiết bị sang `Pacific/Kiritimati` rồi quay lại → "Today" và streak cập nhật theo timezone mới.
