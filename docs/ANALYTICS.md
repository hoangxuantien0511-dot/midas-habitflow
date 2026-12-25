# Analytics & Remote Config — HabitFlow

Mục tiêu: đo funnel người dùng từ TikTok → onboarding → check-in → streak → paywall/ads, và điều khiển ads/paywall/thí nghiệm không cần build lại. Mọi event đi qua `AnalyticsTracker`; mọi flag đi qua `FeatureFlagRepository` (xem `docs/ARCHITECTURE.md`).

## 1. Cấu hình Firebase (đã xác minh 2026-12-23)

Nguồn chính thức:
- Remote Config Android: https://firebase.google.com/docs/remote-config/android/get-started
- Analytics Android: https://firebase.google.com/docs/analytics/android/get-started
- Release notes: https://firebase.google.com/support/release-notes/android

**Phiên bản hiện hành (cập nhật 2026-12-24):** Firebase BoM `35.3.0` (Analytics `24.0.0`, Remote Config `24.0.2`) + google-services plugin `4.6.0`, khai báo qua Gradle version catalog (`libs.firebase.bom`, `libs.firebase.config`, `libs.firebase.analytics`). BoM `35.3.0` trước đây fail với Kotlin `2.1.0` vì `play-services-measurement-api/impl-24.0.0` compile bằng Kotlin metadata `2.4.0`; sau khi nâng Kotlin lên `2.5.0` (2026-12-24) đã build xanh và kiểm chứng lại với project thật (`remote_config_fetched success=true source=firebase`, `FA: App measurement initialized`). API dùng trong code (`Firebase.remoteConfig`, `Firebase.analytics`, `setDefaultsAsync`, `fetchAndActivate`, `logEvent`, `setUserProperty`) không đổi. `minSdk` cho Analytics/Remote Config là 24+ (app dùng 26). Lịch sử: Phase 3–Phase 4 dùng BoM `34.5.0` (Remote Config `23.x`) để tránh blocker metadata trên.

```kotlin
// app/build.gradle (khi bật Firebase) — version lấy từ gradle/libs.versions.toml
implementation(platform(libs.firebase.bom)) // firebase-bom 35.3.0
implementation(libs.firebase.config)
implementation(libs.firebase.analytics)
```

```kotlin
// Remote Config — API chính thức
val remoteConfig: FirebaseRemoteConfig = Firebase.remoteConfig
val configSettings = remoteConfigSettings {
    minimumFetchIntervalInSeconds = if (BuildConfig.DEBUG) 60 else 3600
}
remoteConfig.setConfigSettingsAsync(configSettings)
remoteConfig.setDefaultsAsync(R.xml.remote_config_defaults) // hoặc map defaults
remoteConfig.fetchAndActivate()
    .addOnCompleteListener { task ->
        // log remote_config_fetched (task.isSuccessful, task.result)
    }
```

```kotlin
// Analytics — API chính thức
private lateinit var firebaseAnalytics: FirebaseAnalytics
firebaseAnalytics = Firebase.analytics
firebaseAnalytics.logEvent("habit_checked_in") {
    param("habit_id", habitId.toString())
    param("streak_count", streak.toLong())
    param("local_date", today.toString())
}
```

**Lưu ý:**
- KTX modules (`firebase-config-ktx`, `firebase-analytics-ktx`) không còn được hỗ trợ; dùng module chính.
- Analytics tự động log một số event (first_open, session_start, user_engagement, app_open... tùy phiên bản); event tùy chỉnh của ta bổ sung cho funnel chi tiết.
- Không bật minimum fetch interval thấp ở production (dễ bị throttle); dùng thấp ở debug.
- Không lưu thông tin bí mật trong Remote Config (client đọc được). Ad unit ID/test ID không phải secret; không đưa server key/token vào.

## 2. Hai chế độ: Firebase thật và dev fallback

- Repo **không** chứa `google-services.json` (gitignore + quy tắc bảo mật). Build dev không có file dùng `LocalFeatureFlagRepository` (defaults dưới đây, có thể override trong debug) và `LogcatAnalyticsTracker` (log event dạng `ANALYTICS_EVENT name=... params={...}`).
- **Đã kiểm chứng Firebase thật (2026-12-24):** project `habitflow-4c968`, file thật đặt tại `app/google-services.json` (local, không commit), plugin Google Services tự bật (bootstrap đã cấu hình conditional apply), bind `FirebaseFeatureFlagRepository`/`FirebaseAnalyticsTracker` + `CompositeAnalyticsTracker`; kết quả: `remote_config_fetched params={success=true, updated=true, source=firebase}`, `FA: App measurement initialized, version: 199009`; chi tiết `docs/PROGRESS.md` §28.
- Cùng một event contract và flag keys cho cả hai implementation; khác biệt duy nhất là nơi ghi/đọc.
- **Cách cấu hình chi tiết + kiểm chứng:** xem [`docs/FIREBASE_SETUP.md`](FIREBASE_SETUP.md); file mẫu Remote Config **38 key** để import trên Console: `tools/firebase/remote_config_template.json` (Console project `habitflow-4c968` mới publish 30 key cũ; 8 key mới từ 2026-12-25 đang dùng default local — cần PO publish lại template 38 key). Chưa kiểm chứng: xem event trên Console DebugView, đổi flag trên Console → Refresh áp dụng giá trị mới.
- Không giả lập Firebase trong bản production; nếu thiếu config, ghi rõ trong báo cáo/build notes.
- Không có `firebase`/`gcloud` CLI trong môi trường hiện tại → không thể tự thay đổi Firebase Console; cần PO thao tác.

## 3. Remote Config — danh mục đầy đủ

Defaults phải có trong code (`AppFlags.defaults`) và `res/xml/remote_config_defaults.xml` (để đồng bộ với Firebase Console).

| Key | Kiểu | Default | Mô tả |
|---|---|---|---|
| `ads_enabled` | Boolean | `true` | Bật/tắt toàn bộ ads |
| `interstitial_open_enabled` | Boolean | `true` | Bật/tắt interstitial khi cold launch (hiện trên splash) |
| `interstitial_inapp_enabled` | Boolean | `true` | Bật/tắt in-app interstitial sau khi đóng paywall không mua (thêm 2026-12-24) |
| `app_open_enabled` | Boolean | `true` | Bật/tắt app open ad khi app trở lại foreground (thêm 2026-12-24) |
| `rewarded_enabled` | Boolean | `true` | Bật/tắt rewarded ad trong dialog giới hạn habit (thêm 2026-12-24) |
| `inter_ad_gap_sec` | Long | `30` | Gap tối thiểu inter→inter (launch + in-app); 0 = tắt (thêm 2026-12-24) |
| `open_ad_gap_sec` | Long | `7` | Gap tối thiểu app open→app open (thêm 2026-12-24) |
| `open_ad_inter_ad_gap_sec` | Long | `7` | Gap chéo inter↔app open (thêm 2026-12-24) |
| `admob_app_open_unit_id` | String | `""` | Ad unit app open; trống → test ID ở debug (thêm 2026-12-24) |
| `admob_rewarded_unit_id` | String | `""` | Ad unit rewarded; trống → test ID ở debug (thêm 2026-12-24) |
| `interstitial_on_first_launch` | Boolean | `true` | Cho phép interstitial ở lần mở đầu tiên: chờ onboarding hoàn tất rồi hiện trên Home; `false` để skip lần đầu |
| `interstitial_open_min_interval_sec` | Long | `0` | Khoảng cách tối thiểu giữa 2 lần show launch ad (giây) |
| `interstitial_preload_buffer_size` | Long | `2` | Buffer preload GMA Next-Gen (khuyến nghị 2) |
| `ad_network_priority` | String | `"admob"` | Thứ tự network, ví dụ `"admob,unity"` |
| `admob_interstitial_unit_id` | String | `""` | Để trống → dùng test unit ID ở debug; production điền ID thật (không phải secret nhưng cấu hình qua RC) |
| `unity_game_id` | String | `""` | Unity Game ID (nếu dùng direct Unity); có thể cấp qua gradle property, không commit giá trị thật |
| `unity_interstitial_placement_id` | String | `""` | Unity placement ID |
| `paywall_enabled` | Boolean | `true` | Bật/tắt paywall; false = mở khóa Pro demo |
| `free_habit_limit` | Long | `3` | Giới hạn habit miễn phí |
| `paywall_show_onboarding_offer` | Boolean | `false` | Offer ở cuối onboarding |
| `paywall_soft_prompt_after_checkins` | Long | `0` | Mốc check-in để hiện soft paywall (0 = tắt) |
| `paywall_experiment_variant` | String | `"control"` | `control` (annual-first) / `weekly_first` / `onboarding_short`... |
| `paywall_default_plan` | String | `"annual"` | `annual` hoặc `weekly` |
| `paywall_annual_price` | String | `"$29.99/year"` | Giá hiển thị (mock) |
| `paywall_weekly_price` | String | `"$4.99/week"` | Giá hiển thị (mock) |
| `onboarding_steps_enabled` | String | `"goal,habits,ready"` | (Tùy chọn) cấu hình bước onboarding cho experiment; mặc định đủ 3 bước |
| `admob_native_unit_ids` | String (CSV) | `""` | Danh sách native unit ID theo thứ tự waterfall cho Home collapse ad; trống → test native ID |
| `native_home_enabled` | Boolean | `true` | Bật/tắt native collapsible ad dưới bottom nav ở Home |
| `native_home_reload_gap_sec` | Long | `0` | Chu kỳ tự reload ad Home khi vẫn đang ở Home (0 = chỉ load khi quay lại Home); clamp 0..600 |
| `ad_load_timeout_ms` | Long | `5000` | Timeout load native ad Home; clamp 1000..15000 |
| `native_language_1_enabled` | Boolean | `true` | Bật/tắt native ad slot 1 ở Language screen (thêm 2026-12-25) |
| `admob_native_language_1_unit_ids` | String (CSV) | `""` | Waterfall native unit ID cho Language slot 1; trống → test native ID (thêm 2026-12-25) |
| `native_language_2_enabled` | Boolean | `true` | Bật/tắt native ad slot 2 ở Language screen (preload, crossfade khi chạm ngôn ngữ) (thêm 2026-12-25) |
| `admob_native_language_2_unit_ids` | String (CSV) | `""` | Waterfall native unit ID cho Language slot 2; trống → test native ID (thêm 2026-12-25) |
| `native_onboarding_full_enabled` | Boolean | `true` | Bật/tắt native full-screen giữa bước onboarding 2→3 (thêm 2026-12-25) |
| `admob_native_onboarding_unit_ids` | String (CSV) | `""` | Waterfall native unit ID cho onboarding full-screen; trống → test native ID (thêm 2026-12-25) |
| `banner_habit_detail_enabled` | Boolean | `true` | Bật/tắt anchored adaptive banner ở Habit detail (thêm 2026-12-25) |
| `admob_banner_habit_detail_unit_ids` | String (CSV) | `""` | Waterfall banner unit ID cho Habit detail; trống → `TEST_BANNER` `ca-app-pub-3940256099942544/6300978111` (thêm 2026-12-25) |

**Quy ước đặt tên:** snake_case, tiền tố nhóm (`ads_`, `interstitial_`, `paywall_`, `ad_`, `native_`, `banner_`). Không đổi nghĩa key đã phát hành; thêm key mới nếu cần. Tổng cộng **38 key** (2026-12-25; 22 key sau khi bỏ 6 key banner/Insights-native khi chuyển sang Home collapse ad — xem `docs/ADS_PLAN.md` §15 — cộng 8 key Giai đoạn C `interstitial_inapp_enabled`, `app_open_enabled`, `rewarded_enabled`, `inter_ad_gap_sec`, `open_ad_gap_sec`, `open_ad_inter_ad_gap_sec`, `admob_app_open_unit_id`, `admob_rewarded_unit_id`, cộng 8 key placement mở rộng `native_language_1_enabled`, `admob_native_language_1_unit_ids`, `native_language_2_enabled`, `admob_native_language_2_unit_ids`, `native_onboarding_full_enabled`, `admob_native_onboarding_unit_ids`, `banner_habit_detail_enabled`, `admob_banner_habit_detail_unit_ids` — xem `docs/ADS_PLAN.md` §19).

**Khi thay đổi flag:** log `remote_config_fetched` (active, updated_keys nếu có, `source` = `firebase`/`cache`/`defaults`) và `feature_flag_evaluated` chỉ ở debug hoặc khi cần điều tra; không log mọi lần đọc flag để tránh nhiễu.

**Last-known-good cache & debug override (2026-12-23):** khi Firebase bật, `FirebaseFeatureFlagRepository` đọc `RemoteConfigCache` (DataStore, codec `key:base64url(value)`, không padding) để merge với defaults trước khi có fetch mới; sau fetch thành công ghi lại cache. Giá trị sai định dạng/key lạ bị bỏ qua. Ở dev fallback (`LocalFeatureFlagRepository`) và cả Firebase, `DebugOverriddenFeatureFlagRepository` combine flags với `DebugAdOverrides` (DataStore riêng, chỉ ghi từ dialog `Ads debug` ở debug build) — không ảnh hưởng giá trị RC/cache thật.

## 4. Analytics — event taxonomy

### 4.1 Quy ước chung
- Tên event: snake_case, ≤ 40 ký tự, bắt đầu bằng chữ cái; param snake_case, ≤ 100 ký tự giá trị; tối đa 25 param/event (giới hạn Firebase).
- Không gửi PII: không tên habit, không email, không tên người dùng, không nội dung ghi chú. `habit_id` là ID nội bộ ẩn danh (số) — chấp nhận được; nếu muốn tránh hoàn toàn, có thể dùng `template_id`/`category` cho habit từ template và `"custom"` cho habit tự nhập.
- Giá trị enum cố định (lowercase snake_case) để tránh cardinality cao.
- User properties (tối đa 25): `premium_status` (`free`/`pro_mock`), `onboarding_completed` (`true`/`false`), `experiment_variant` (nếu có), `first_habit_template` (tùy chọn). Không dùng user property chứa dữ liệu nhạy cảm.

### 4.2 Danh sách event

| Event | Khi nào | Params | Ghi chú |
|---|---|---|---|
| `app_open` | App vào foreground (hoặc để Firebase auto `app_open`; nếu cần kiểm soát, log riêng `app_launched` với `cold_start`) | `cold_start` (bool), `premium_status`, `experiment_variant` | Tránh trùng với auto event nếu gây nhiễu; session_start của Firebase vẫn dùng |
| `onboarding_started` | Mở onboarding lần đầu | — | |
| `onboarding_step_viewed` | Mỗi bước onboarding hiển thị | `step` (`goal`/`habits`/`ready`/`offer`), `experiment_variant` | |
| `onboarding_goal_selected` | Chọn mục tiêu | `goal` (`health`/`focus`/`routine`/`explore`) | |
| `onboarding_completed` | Bấm Start my streak / hoàn tất | `habit_count`, `duration_sec`, `selected_templates` (chuỗi comma, giới hạn độ dài), `experiment_variant` | Không gửi tên habit tự nhập |
| `onboarding_skipped` | Bỏ qua onboarding | `step` | |
| `habit_created` | Tạo habit thành công | `source` (`onboarding`/`quick_pick`/`custom`), `is_custom` (bool), `habit_count_total` | Không gửi tên habit |
| `habit_create_failed` | Validate fail / vượt giới hạn | `reason` (`empty_name`/`duplicate`/`free_limit`/`error`) | |
| `habit_archived` | Archive habit | `habit_id` | |
| `habit_deleted` | Xóa habit | `habit_id` | |
| `habit_detail_viewed` | Mở chi tiết habit | `habit_id` | |
| `habit_reminder_set` | Bật/tắt/đổi giờ nhắc nhở trong Habit detail (lưu thành công) | `habit_id`, `enabled` (bool) | Thêm 2026-12-24 (local reminder); không log giờ nhắc cụ thể |
| `habit_checked_in` | Check-in thành công | `habit_id`, `streak_count` (sau check-in), `local_date`, `zone_id`, `is_after_travel` (bool) | Event quan trọng nhất của core |
| `check_in_undone` | Undo check-in hôm nay | `habit_id`, `local_date` | |
| `streak_updated` | Sau mỗi check-in/undo (có thể gộp với habit_checked_in; tách nếu muốn phân tích riêng) | `habit_id`, `current_streak`, `best_streak` | Cân nhắc không log trùng quá nhiều; ưu tiên `habit_checked_in` + `streak_milestone` |
| `streak_milestone` | Đạt mốc 3/7/14/30/100 ngày (chỉ 1 lần/habit/mốc) | `habit_id`, `milestone` (3/7/14/30/100), `current_streak` | |
| `streak_broken` | Streak chuyển từ >0 về 0 khi quan sát (tùy chọn) | `habit_id`, `previous_streak`, `local_date` | Cần lưu previous để so sánh; có thể bỏ nếu phức tạp |
| `travel_bridge_created` | Reconcile tạo bridge day | `days` (1/2), `from_zone`, `to_zone` | Không log tọa độ/vị trí chính xác; zone ID đủ |
| `timezone_changed` | Phát hiện zone đổi khi foreground | `from_zone`, `to_zone` | |
| `paywall_viewed` | Paywall hiển thị | `placement` (`settings`/`habit_limit`/`home_header`/`soft_prompt`/`onboarding_offer`), `experiment_variant` | `home_header` = nút `Try Pro`/`Pro demo` ở header Home |
| `paywall_plan_selected` | Chọn plan | `plan_id` (`annual`/`weekly`/`lifetime`), `experiment_variant` | |
| `purchase_mock_started` | Bấm Simulate purchase | `plan_id`, `price`, `experiment_variant`, `placement` | |
| `purchase_mock_completed` | Mock purchase thành công | `plan_id`, `price`, `experiment_variant`, `placement` | |
| `purchase_mock_cancelled` | Đóng paywall sau khi bắt đầu | `plan_id`, `placement` | |
| `paywall_dismissed` | Đóng paywall (Not now/back) | `placement`, `dismiss_method` | |
| `demo_reset` | Reset demo entitlement | — | Debug/demo |
| `ad_requested` | Bắt đầu request/preload ad (waterfall thử từng unit) | `ad_format` (`interstitial`/`app_open`/`rewarded`/`native`/`banner`), `placement` (`launch`/`in_app`/`app_open`/`extra_habit_slot`/`home_collapse`/`language_native_1`/`language_native_2`/`onboarding_native_full`/`habit_detail_banner`), `network` (`admob`/`unity`), `unit_index` (native/banner, 0-based), `unit_source` (`test`/`rc`), `floor_tier` (`test`/`high`/`normal` — thêm 2026-12-25, từ `AdUnitCatalog.floorTier`) | |
| `ad_loaded` | Preload/load thành công | `ad_format`, `placement`, `network`, `latency_ms`, `unit_index`, `unit_source`, `floor_tier` | Không log ad unit ID đầy đủ nếu không cần |
| `ad_impression` | Ad hiển thị (onAdImpression/onUnityAdsShowStart/native `NativeAdEventCallback.onAdImpression`) | `ad_format`, `placement`, `network`, `mediation_adapter` (nếu có), `unit_index`, `unit_source`, `floor_tier` | |
| `ad_clicked` | Click ad | `ad_format`, `placement`, `network` (+ `unit_index`, `unit_source`, `floor_tier`) | |
| `ad_paid` | SDK báo revenue (native `NativeAdEventCallback.onAdPaid(AdValue)`, app open/rewarded `onAdPaid`) | `ad_format`, `placement`, `network`, `value_micros` (long), `currency` (+ `floor_tier` cho placement native/banner mới) | Thêm 2026-12-23; áp dụng cho mọi format từ 2026-12-24/25; hiện chỉ log nội bộ, không tích hợp Adjust |
| `ad_reward_earned` | Rewarded `onUserEarnedReward(RewardItem)` | `ad_format=rewarded`, `placement=extra_habit_slot`, `network`, `reward_type`, `reward_amount` | Thêm 2026-12-24 (Giai đoạn C) |
| `reward_granted` | App thực sự cộng bonus slot sau khi xem rewarded xong | `placement=extra_habit_slot`, `source` (`custom`/`quick_pick`/... nguồn tạo habit), `bonus_slots` (tổng slot thưởng hôm nay), `granted` (bool) | Thêm 2026-12-24; `bonus_slots` tối đa 1/ngày |
| `ad_failed` | Load/show fail | `ad_format`, `placement`, `network`, `stage` (`init`/`load`/`show`/`timeout`/`no_units`), `error_code` (nếu có), `unit_index`, `unit_source` (native) | Không log thông điệp lỗi dài. Native Home không retry: fail → ẩn slot (`Hidden`), lần vào Home sau mới load lại; rewarded load fail/timeout → dialog giữ nguyên + message fallback |
| `ad_dismissed` | Đóng ad | `ad_format`, `placement`, `network`, `shown_duration_ms` (nếu đo được), `floor_tier` (native/banner mới) | Có cho `app_open`, `in_app`, `rewarded`, `launch`, `home_collapse`, `native`, `onboarding_native_full` (thêm 2026-12-25; đo `shown_duration_ms`) |
| `ad_skipped` | Không show vì premium/offline/timeout/flag tắt/first launch/frequency cap/consent/gap/đang bận | `ad_format`, `placement`, `reason` (`premium`/`offline`/`timeout`/`disabled`/`not_resumed`/`first_launch`/`frequency_cap`/`consent`/`gap`/`onboarding`/`busy`/`not_ready`/`after_ad_click`/`after_rewarded`/`load_failed`), `network`, `unit_index`, `unit_source`, `floor_tier` (native/banner) | `paywall_enabled=false` cũng log `premium`. Native Home `consent_pending` **không** log để tránh nhiễu. Thêm 2026-12-24: `gap`, `onboarding`, `busy`, `not_ready`, `after_ad_click`/`after_rewarded`, `load_failed`/`timeout` cho rewarded. Thêm 2026-12-25: `ad_skipped` cho `language_native_1/2`, `onboarding_native_full`, `habit_detail_banner` (cùng bộ reason) |
| `consent_info_updated` | UMP `requestConsentInfoUpdate` hoàn tất | `success` (bool); khi thành công: `can_request_ads` (bool), `privacy_options_required` (bool); khi fail: `error_code` | Thêm 2026-12-23 (Giai đoạn A) |
| `consent_form_result` | Form UMP `loadAndShowConsentFormIfRequired` đóng | `status` (`obtained`/`failed`), `error_code` (mã lỗi hoặc `none`) | Không log lựa chọn consent chi tiết/PII |
| `privacy_options_opened` | User bấm hàng `Privacy options` trong Settings | — | Chỉ khi `privacyOptionsRequirementStatus` yêu cầu |
| `privacy_options_result` | Form Privacy options đóng | `status` (`obtained`/`failed`), `error_code` (mã lỗi hoặc `none`) | |
| `network_selected` | Router chọn network | `network`, `priority_list`, `fallback_attempt` (int) | |
| `remote_config_fetched` | `fetchAndActivate` hoàn tất | `success` (bool), `updated` (bool), `source` (`firebase`/`cache`/`defaults`), `error_code` (khi fail) | |
| `remote_config_fetch_failed` | Fetch/activate lỗi (có thể gộp vào trên) | `error_code` | |
| `experiment_exposure` | User lần đầu thấy variant của experiment | `experiment`, `variant`, `placement` | Dùng cho phân tích A/B |
| `screen_viewed` | (Tùy chọn) chuyển màn hình chính | `screen_name` (`home`/`insights`/`settings`/`habit_detail`/`paywall`) | Firebase auto screen_view có thể đủ nếu dùng screen names; nếu tự log, tránh trùng |
| `error_shown` | Lỗi thân thiện hiển thị cho user | `screen`, `error_type` | Không log stack trace/PII |

### 4.3 Funnel chính (để dựng trong Firebase/GA4)

```text
first_open → onboarding_started → onboarding_completed → habit_created
→ habit_checked_in (lần 1) → habit_checked_in (D1) → habit_checked_in (D7)
→ paywall_viewed → purchase_mock_completed
```

Kèm nhánh ads: `ad_requested → ad_loaded → ad_impression → ad_dismissed` (hoặc `ad_failed`).

### 4.4 KPI definitions

| KPI | Công thức | Nguồn |
|---|---|---|
| Activation rate | users có `habit_created` + `habit_checked_in` trong session đầu / users `first_open` | Analytics |
| Onboarding completion | `onboarding_completed` / `onboarding_started` | Analytics |
| Check-in rate ngày | users có `habit_checked_in` trong ngày / DAU | Analytics |
| D1/D7 retention | users quay lại (session_start/app_open) vào D1/D7 sau `first_open` / cohort | Analytics |
| Streak ≥3 rate | users có `streak_milestone(3)` / activated users | Analytics |
| Launch ad show rate | `ad_impression(placement=launch)` / `app_open(cold_start=true)` đủ điều kiện | Analytics nội bộ; đối chiếu AdMob |
| Launch ad latency | trung bình `latency_ms` từ `ad_loaded` + thời gian tới `ad_impression` | Analytics/AdMob |
| Paywall view rate | users có `paywall_viewed` / DAU | Analytics |
| Mock conversion | `purchase_mock_completed` / `paywall_viewed` | Analytics |
| Crash-free sessions | Firebase Crashlytics (nếu thêm) hoặc Google Play vitals | Ngoài SDK hiện tại; P1 có thể thêm Crashlytics |

## 5. Kiểm chứng & debug

- **Dev fallback (không Firebase):** Logcat tag `HabitFlowAnalytics`; mỗi event một dòng `ANALYTICS_EVENT name=... params={...}`. QA đối chiếu với bảng trên.
- **Firebase thật:**
  - Bật verbose: `adb shell setprop log.tag.FA VERBOSE`, `adb shell setprop log.tag.FA-SVC VERBOSE`, `adb logcat -v time -s FA FA-SVC`.
  - DebugView trong Firebase Console (bật Debug mode trên thiết bị nếu cần).
  - Kiểm tra event xuất hiện trong DebugView/Realtime sau khi thao tác.
- **Remote Config:** thay đổi trên Console → publish → mở lại app (fetch interval debug thấp) → xác nhận hành vi (ads tắt, paywall ẩn, limit đổi). Trong debug build có thể có nút "Refresh config" ở Settings (dev section) và override local để test không cần mạng.
- **Không có bằng chứng đã chạy Firebase thật** cho đến khi có `google-services.json` và project hợp lệ; mọi báo cáo phải nói rõ đang kiểm chứng bằng fallback hay Firebase thật.

## 6. Quyền riêng tư & tuân thủ

- App local-first; không có tài khoản/backend. Analytics gửi event ẩn danh do SDK Firebase xử lý (advertising ID tùy phiên bản/cài đặt; cần data safety declaration khi phát hành thật).
- Không log tên habit tự nhập, nội dung nhật ký, vị trí chính xác, danh bạ, email.
- Privacy note trong app (Settings → Privacy) mô tả ngắn gọn dữ liệu thu thập (event sử dụng ẩn danh, Firebase/AdMob test ads, có thể đổi consent ở Privacy options) và mock paywall không giao dịch thật; cập nhật khi tích hợp Firebase thật.
- **Consent UMP là cổng ad:** không request banner/interstitial khi `AdConsentStatus` không phải `ALLOWED` (`canRequestAds()`); event consent chỉ ghi trạng thái kỹ thuật (`success`, `can_request_ads`, `privacy_options_required`, `status`, `error_code`), không ghi nội dung lựa chọn chi tiết hay PII. Chi tiết luồng + giới hạn UMP testing phase: `docs/MONETIZATION.md` §5.

## 7. Blocker cần PO cung cấp

1. Firebase project (bật Google Analytics) + Android app `com.midas.habitflow`.
2. `google-services.json` gửi qua kênh an toàn (không qua repo/chat công khai nếu có thể; hoặc PO chấp nhận đặt cục bộ ngoài git).
3. Quyền **View** cho evaluator trên Firebase project (thực hiện ở Phase 5 sau khi có email evaluator/PO).
4. (Tùy chọn) Remote Config template/parameters tương ứng bảng §3 để PO có thể bật/tắt từ Console.
5. (Tùy chọn) AdMob/Unity/Meta/Pangle accounts + ad unit/placement IDs nếu muốn chứng minh multi-network thật.
