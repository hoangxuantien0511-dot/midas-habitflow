# Test Plan — HabitFlow

Mục tiêu: chứng minh các yêu cầu trong `docs/REQUIREMENTS.md` hoạt động thực tế, đặc biệt streak theo timezone, launch interstitial, mock paywall và Remote Config. **Không đánh dấu pass nếu chưa chạy.**

## 1. Test pyramid & phạm vi

| Tầng | Công cụ | Phạm vi | Chạy ở đâu |
|---|---|---|---|
| Unit (pure JVM) | JUnit4, kotlinx-coroutines-test | `StreakCalculator`, `TravelReconciler`, use case, ViewModel, mapping, flag defaults | `./gradlew testDebugUnitTest` |
| Integration (Android) | Room in-memory, DataStore, Hilt test | DAO + repository, unique index, cascade, observation/reconcile | Instrumented test trên emulator (`connectedDebugAndroidTest`) hoặc Robolectric nếu bổ sung |
| UI (Compose) | `createAndroidComposeRule`, `createComposeRule` | Onboarding, Home, tạo habit, check-in/undo, paywall, Settings | Instrumented trên emulator |
| Manual/Device | Emulator `Pixel_4` (API 37), thiết bị thật nếu có | Timezone/bay, ads, offline, dark mode, font scale, cold launch | Thủ công, ghi evidence |
| Static/Review | Android Lint, code review, secret scan | Chất lượng, bảo mật, dependency | `./gradlew lintDebug`, `git diff` |

## 2. Unit tests bắt buộc

### 2.1 Timezone/streak (chi tiết ở `docs/TIMEZONE_STRATEGY.md` §7)
Tối thiểu phải có test cho: TZ-01 đêm muộn UTC khác ngày, TZ-02/03/04/05 cơ bản, TZ-06 undo, TZ-07 idempotent, TZ-08/09 bay đông + bridge, TZ-10/11 bay tây/lặp ngày, TZ-12 offline lâu + bay, TZ-13/14 DST, TZ-15 đổi zone, TZ-16 lùi ngày, TZ-17 best streak có bridge, TZ-18 nhiều habit. Dùng `FakeTimeProvider`; test phải deterministic, không dùng `LocalDate.now()` thật.

### 2.2 Domain/use case
- `CreateHabit`: trim tên, từ chối rỗng, từ chối trùng (case-insensitive, bỏ khoảng trắng đầu/cuối), giới hạn 40 ký tự, giới hạn free (`free_habit_limit`) → trả `FreeLimitReached` khi chưa premium; premium tạo được; `paywall_enabled=false` coi như premium.
- `ToggleCheckIn`: chưa check-in → tạo; đã check-in → undo; cập nhật observation; gọi analytics đúng event.
- `ReconcileClock`: chưa có observation → lưu, không bridge; bay đông 1 ngày → tạo bridge đúng; bay tây → không bridge; offline lâu chỉ bridge phần bị nhảy; `MAX_BRIDGE_DAYS`; không tạo bridge trùng.
- `PurchaseMock`: lưu plan, premium=true; `ResetDemo` xóa đúng; `paywall_enabled=false` → premium ảo.
- `ObserveTodayHabits`: kết hợp habit + check-in + bridge + today; habit archive bị loại khỏi Home; `last7Days` đúng.

### 2.3 ViewModel
- `HomeViewModel`: initial Loading → Content; toggle cập nhật state; lỗi repository → Error state thông báo thân thiện; sự kiện paywall khi vượt limit.
- `PaywallViewModel`: chọn plan, simulate purchase cập nhật state, dismiss.
- `OnboardingViewModel`: chọn goal/habit, hoàn tất tạo habit, skip.
- `SettingsViewModel`: trạng thái premium, reset demo.

### 2.4 Flags/analytics
- `LocalFeatureFlagRepository`: defaults đúng bảng `docs/ANALYTICS.md`; override debug hoạt động.
- `LogcatAnalyticsTracker`/fake tracker: event name + params đúng taxonomy (không có PII).
- `AdNetworkRouter`: thứ tự ưu tiên, fallback khi source đầu fail, source không cấu hình bị bỏ qua, `ad_network_priority` rỗng → default admob.

## 3. Integration tests

- Room: insert habit → observe; insert check-in; insert trùng `(habitId, localDate)` bị chặn (unique index) hoặc `upsert` idempotent; xóa habit cascade xóa check-in; bridge unique `(localDate, reason)`; observation singleton.
- Repository: map entity ↔ domain đúng (localDate ISO, zoneId, offset); Flow phát khi dữ liệu đổi.
- DataStore: onboarding/premium/clock state đọc ghi bền vững; reset đúng key.
- Reconcile + Room: set observation cũ + zone mới → tạo bridge trong DB → StreakCalculator nhận bridge → current streak đúng.

## 4. UI tests (Compose)

| ID | Luồng | Kiểm tra |
|---|---|---|
| UI-01 | Onboarding lần đầu | Hiện welcome → chọn goal → chọn habit → Start → Home có habit, không còn onboarding sau restart |
| UI-02 | Tạo habit | Mở dialog, nhập tên, tạo → xuất hiện trên Home; tên rỗng/trùng bị chặn; quick pick điền tên |
| UI-03 | Check-in/undo | Tap toggle → checked + progress tăng + streak cập nhật; tap lần nữa → undo |
| UI-04 | Empty state | Chưa có habit → hiện "What's one small win?" + CTA |
| UI-05 | Free limit → paywall | Với limit 3, tạo habit thứ 4 → paywall hiện; Simulate purchase → Pro → tạo được habit; Settings hiện Pro |
| UI-06 | Paywall mở/dismiss | Settings → Go Pro → paywall; Not now đóng; không thay đổi gói |
| UI-07 | Settings reset demo | Pro demo → Reset → về Free; nút Try Pro hiện lại (nếu paywall bật) |
| UI-08 | Insights | Sau check-in, Insights hiển thị dữ liệu (không rỗng) |
| UI-09 | Habit detail | Mở từ menu → thấy streak/lịch sử; archive ẩn khỏi Home; delete có confirm |
| UI-10 | Accessibility cơ bản | contentDescription cho toggle/menu; touch target đủ; dark mode hiển thị đúng |

UI tests chạy với `addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK)`/rule riêng để tránh phụ thuộc trạng thái; hoặc dựng `HabitFlowApp` với fake flags/ads tắt để không bị interstitial chặn (test ads không nên xuất hiện trong UI test; dùng `ads_enabled=false` qua test override/Hilt binding).

## 5. Ads test plan

Dùng test IDs:
- App ID `ca-app-pub-3940256099942544~3347511713`; Interstitial `ca-app-pub-3940256099942544/1033173712`; Banner `ca-app-pub-3940256099942544/6300978111` (native Giai đoạn B `.../2247696110`).
- Emulator là test device tự động.

| ID | Kịch bản | Kỳ vọng |
|---|---|---|
| AD-01 | Cold launch online, flags bật, free | Splash/launch → preload → interstitial hiện trong ngân sách (≤ 8s) → đóng → Home |
| AD-02 | Cold launch lần đầu (chưa onboarding) | Không chen interstitial giữa onboarding; sau khi hoàn tất onboarding (mặc định `interstitial_on_first_launch=true`) thì ad load và hiện trên Home; nếu đặt flag `false` thì log `ad_skipped(reason=first_launch)` |
| AD-03 | Cold launch sau onboarding (flags bật, free) | Interstitial hiện ngay khi mở app (sau khi load xong, trong ngân sách 8s) |
| AD-04 | Premium mock | Không có interstitial dù flags bật |
| AD-05 | `ads_enabled=false` | Không init/show ad; không log ad_requested (hoặc log `ad_skipped` reason disabled) |
| AD-06 | `interstitial_open_enabled=false` | Không show dù `ads_enabled=true` |
| AD-07 | Offline/airplane mode | Không treo; vào app trong timeout; log `ad_skipped(offline)`/`ad_failed` |
| AD-08 | No-fill/timeout giả lập (debug override) | Vào app bình thường; log timeout/failed; không crash |
| AD-09 | Resume từ background | Không show lại interstitial (chỉ cold launch) |
| AD-10 | Xoay màn hình/back khi ad đang load | Không leak Activity, không crash; coordinator dọn đúng |
| AD-11 | Multi-network | `ad_network_priority="admob,unity"`: nếu Unity ID trống → bỏ qua an toàn, dùng AdMob; nếu có ID test → kiểm tra fallback/ghi network đúng |
| AD-12 | Analytics sequence | `ad_requested` → `ad_loaded` → `ad_impression` → `ad_dismissed` (hoặc `ad_failed`) khớp thực tế |

**Lưu ý:** không thể kiểm chứng fill quảng cáo từ mạng thứ ba thật nếu không có tài khoản/placement/mediation group; ghi rõ trong báo cáo. Không click ad khi test (tránh vi phạm chính sách).

### 5.1 Ads Giai đoạn A — UMP + banner + RC cache (2026-12-23)

Chi tiết kế hoạch/ma trận manual: `docs/ADS_PLAN.md` §10; kết quả: `docs/PROGRESS.md` §21. Tóm tắt tự động hóa:

| ID | Test | Nội dung |
|---|---|---|
| AD-13..15 | `LaunchAdCoordinatorTest` | Consent `Denied` → skip reason `consent`, không chạm network; consent `UPDATING` quá budget → skip; chờ consent rồi mới chọn network (không load khi chưa ALLOWED) |
| AD-15 | `BannerPolicyTest` (6) | Show mặc định; Hide premium/paywall tắt/ads tắt/flag placement tắt; consent `DENIED`/`FAILED` → `consent`; `NOT_STARTED`/`UPDATING` → `consent_pending`; offline → `offline` (chỉ khi đã ALLOWED) |
| AD-16 | `AdWaterfallTest` (6) | CSV trim/dedupe; rỗng → test ID; có cấu hình → `rc`; waterfall dừng ở success đầu tiên (`unit-1@0`, `unit-2@1`); fail hết → lỗi cuối (`load`/`error-unit-2`); danh sách rỗng → `no_units` |
| AD-17 | `RemoteConfigFlagsTest` | 25 key; clamp 30..600 / 1000..15000; `mergeDefaults` ưu tiên cache hợp lệ hơn defaults, bỏ key lạ/giá trị sai |
| AD-18 | `RemoteConfigCacheTest` (4) | Round-trip codec base64url (gồm `$29.99/year`, `a:b\nc`); sorted keys; bỏ dòng lỗi (`not-a-line`, `:empty-key`, `bad:%%%`); blank → empty |
| AD-19 | `DebugOverriddenFeatureFlagRepositoryTest` (3) | Partial override; combine live với `FakeDebugAdOverrides`; delegate `initialize`/`refresh` |
| A5 | `SettingsViewModelTest` (+2) | State lộ consent/privacyRequired/banner flags/adUnitSource/debug overrides; override toggle + clear; `adUnitSource=rc` khi có unit ID |
| UI | `HabitFlowUiTest` | Launch qua intent `EXTRA_DISABLE_ADS` (debug-only) để tắt ads qua `DebugAdOverrides` trước khi `LaunchAdCoordinator` chạy — flow Compose không bị interstitial che |

**Kết quả (2026-12-23, build sạch):** `testDebugUnitTest` **150 pass, 0 failed** (19 suite cũ + 4 file test mới); `connectedDebugAndroidTest` **9 pass** trên Pixel_4; `lintDebug` 0 error/32 warning. Banner slot lifecycle (load khi RESUMED/auto-reload/retry/destroy) không có unit test JVM trực tiếp vì phụ thuộc `AdView`/Android lifecycle — được phủ bằng manual emulator (log reload sau interval, xoay ngang reload 915ms, rời màn destroy, đổi Pro/override ẩn). `onAdPaid`/`onAdClicked` chỉ mới thấy `onAdPaid` trên emulator (`ad_paid` event); click ad **không** test theo chính sách AdMob.

### 5.2 Ads Giai đoạn B — Native Insights (2026-12-23)

Chi tiết kế hoạch/ma trận manual: `docs/ADS_PLAN.md` §10, §14; kết quả: `docs/PROGRESS.md` §22. Tóm tắt tự động hóa:

| ID | Test | Nội dung |
|---|---|---|
| AD-20 | `NativeAdPolicyTest` (5) | Show mặc định; Hide `premium`/`paywall_enabled=false`; Hide `disabled` (`ads_enabled=false` hoặc `native_insights_enabled=false`); consent `DENIED`/`FAILED` → `consent`, `NOT_STARTED`/`UPDATING` → `consent_pending`; offline → `offline` khi đã ALLOWED |
| AD-21 | `NativeInsightsViewModelTest` (10) | Resume → load → `Ready` + `ad_requested`/`ad_loaded(latency_ms)`; `ad_impression`/`ad_clicked`/`ad_paid(value_micros, currency)`; waterfall `unit_index=1`, `unit_source=rc` khi unit đầu fail; fail → `Failed` + `ad_failed(load, code)` không retry; timeout → `ad_failed(timeout, timeout)`; flag tắt → `ad_skipped(disabled)`; consent pending không log skip, ALLOWED → load; premium → `ad_skipped(premium)`; offline → `ad_skipped(offline)`; pause giữ `Ready`, resume trước TTL không load lại, quá TTL load lại; dispose hủy load đang chạy, không log `ad_failed`, reset `decided=false` |
| UI | Manual emulator | Xem `docs/PROGRESS.md` §22.2: card có badge "Ad"/headline/body/media/CTA, validator "No implementation issues found"; tắt `Native on Insights` → `ad_skipped(native, disabled)` + banner Insights thay thế; bật lại → native thay banner; Pro → không ad; xoay ngang/dọc + dark mode → load lại đúng; tap CTA → `ad_clicked` (vô tình khi xoay, mở Google Play) |

**Kết quả (2026-12-23, build sạch):** `testDebugUnitTest` **165 pass, 0 failed** (+15: `NativeAdPolicyTest` 5, `NativeInsightsViewModelTest` 10); `connectedDebugAndroidTest` **9 pass** trên Pixel_4; `lintDebug` 0 error/32 warning. Native UI (`NativeAdView`/`MediaView` trong `AndroidView`, `registerNativeAd`, destroy) không có unit test JVM trực tiếp vì phụ thuộc Android view + SDK — được phủ bằng manual emulator + AdMob native validator. Native **fail → banner fallback trên UI thật** chưa tái hiện được (đã có unit test `Failed`; UI fallback cùng nhánh `Idle/Failed → AdBannerSlot` đã thấy qua nhánh `disabled`). Không click ad thật; lần tap CTA là vô tình khi xoay màn hình (test ad) và đã xác nhận `ad_clicked`.

### 5.3 Ads thay đổi theo hướng Mixora — Home collapse ad (2026-12-23) *(thay thế AD-15..AD-21 cũ)*

Chi tiết: `docs/ADS_PLAN.md` §15; kết quả: `docs/PROGRESS.md` §23. Banner Home/Insights và native Insights cũ đã bị xoá cùng test của chúng (`BannerPolicyTest`, `NativeInsightsViewModelTest`); `NativeAdPolicyTest` được giữ và cập nhật theo `native_home_enabled` (5 test).

| ID | Test | Nội dung |
|---|---|---|
| AD-22 | `HomeCollapseAdViewModelTest` (14) | Home visible → `Large` + `ad_requested`/`ad_loaded(latency_ms)` (`placement=home_collapse`, `unit_index`, `unit_source`) + `ad_impression`/`ad_clicked`/`ad_paid(value_micros, currency)`; `collapse()` → `Small` cùng `ad` (không reload, không request thêm) và gọi lại lần 2 vẫn idempotent; rời Home → destroy ad + `Hidden`, quay lại → load mới ad khác; waterfall `n1` fail → `n2` (`unit_index=1`, `unit_source=rc`); fail → `Hidden` + `ad_failed(load, code)` không retry; timeout → `Hidden` + `ad_failed(timeout, timeout)` (double `onHomeVisible` không load trùng); `native_home_enabled=false` → `ad_skipped(disabled)`; consent `NOT_STARTED` → ẩn không log skip, `ALLOWED` → tự load; premium → `ad_skipped(premium)`; mua Pro giữa phiên → destroy ad + ẩn; offline → `ad_skipped(offline)`; reload gap 15s → `Loading` + destroy ad cũ + shimmer tối thiểu `1200ms` rồi `Large` ad mới; gap 0 → không timer sau 60s; `onHomeHidden` huỷ load đang chạy, không log `ad_failed`/`ad_loaded` |
| AD-23 | `NativeAdPolicyTest` (5), `AdWaterfallTest` (6) | Policy theo `native_home_enabled`; waterfall CSV/test ID/`rc`/`no_units` giữ nguyên |
| AD-17 | `RemoteConfigFlagsTest` (5) | 22 key; defaults `native_home_enabled=true`, `native_home_reload_gap_sec=0`, `ad_load_timeout_ms=5000`; parse + clamp (gap 0..600, timeout 1000..15000); `mergeDefaults` ưu tiên cache hợp lệ |
| AD-19 | `DebugOverriddenFeatureFlagRepositoryTest` (3), `SettingsViewModelTest` (6) | Override `adsEnabled` + `nativeHomeEnabled`; state lộ `nativeHomeEnabled`, `consentStatus`, `privacyOptionsRequired`, `adUnitSource` (`rc` khi có interstitial hoặc native unit ID) |
| UI | Manual emulator | Xem `docs/PROGRESS.md` §23.2: thẻ lớn overlay template Mixora → `Minimize ad` → strip dưới bottom nav → Insights không ad → về Home thẻ lớn mới → `Ads debug` tắt/bật → Pro ẩn → `Reset demo entitlement` → xoay ngang strip thu gọn → dark mode |

**Kết quả (2026-12-23, build sạch):** `testDebugUnitTest` **164 pass, 0 failed**; `connectedDebugAndroidTest` **9 pass** trên Pixel_4; `lintDebug` 0 error/32 warning. `HomeCollapseAdSlot` (Android view + `AndroidView`, `registerNativeAd`, shimmer, overlay, landscape) không có unit test JVM trực tiếp vì phụ thuộc Android view + SDK — phủ bằng manual emulator + AdMob native validator (chỉ test ad).

## 6. Paywall & Remote Config test

| ID | Kịch bản | Kỳ vọng |
|---|---|---|
| PW-01 | Settings → Go Pro | Paywall mở, disclaimer "Demo only", plan annual mặc định |
| PW-02 | Simulate purchase | Delay ngắn → Pro; ẩn Try Pro; giới hạn habit bỏ; ads launch tắt; log purchase_mock_completed |
| PW-03 | Restart sau purchase | Vẫn Pro (DataStore) |
| PW-04 | Reset demo | Về Free; onboarding/entitlement đúng như mô tả dialog |
| PW-05 | Chọn Weekly rồi mua | `plan_id=weekly` được lưu và log |
| PW-06 | `paywall_enabled=false` | Không entry point paywall; tạo habit không giới hạn; không ads; Settings nói Pro unlocked demo |
| PW-07 | `free_habit_limit=1` | Tạo habit thứ 2 bị chặn → paywall placement habit_limit |
| RC-01 | Dev không Firebase | App dùng defaults; đổi local override (nếu có) thay đổi hành vi |
| RC-02 | Firebase thật (khi có config) | Fetch/activate thành công; đổi `ads_enabled`/`paywall_enabled` trên Console → hành vi đổi sau fetch; log `remote_config_fetched` |
| RC-03 | Firebase fetch lỗi (offline) | Dùng defaults/cache; không crash; log fail |

## 7. Timezone manual test trên emulator

- Đổi timezone: `adb shell cmd alarm set-timezone Asia/Tokyo` (hoặc Settings → Date & time); đổi lại `America/New_York`. Có thể dùng `adb shell service call alarm ...` nếu lệnh trên khác phiên bản; kiểm tra `adb shell getprop persist.sys.timezone`.
- Kịch bản: tạo habit, check-in (ngày A theo NY) → đổi sang Tokyo (ngày A+1) → mở lại app → kiểm tra bridge/streak không mất oan → check-in → đổi lại NY → kiểm tra không cộng trùng/mất streak.
- Không cần chờ nửa đêm thật: unit test bao phủ logic; manual test xác nhận broadcast/receiver + UI cập nhật "Today". Có thể đổi ngày/giờ emulator (tắt auto time) để kiểm tra ticker/broadcast.
- Ghi lại screenshot/log/timezone trước-sau làm bằng chứng.

## 8. Manual/device matrix

| Hạng mục | Biến thể cần kiểm tra |
|---|---|
| Màn hình | Pixel 4 emulator (mặc định), font scale 100%/200%, xoay dọc (P0 chỉ dọc), dark/light |
| Mạng | Online, offline/airplane, mạng chậm (giả lập nếu được) |
| Trạng thái | First install, restart, process death (kill app), upgrade cài đè (cùng version) |
| Dữ liệu | 0 habit, 1 habit, 3 habit, >3 habit (Pro), nhiều check-in lịch sử |
| Flags | ads on/off, paywall on/off, free limit thay đổi, variant paywall |
| Accessibility | TalkBack đọc toggle/streak, contrast dark/light, touch target |
| Hiệu năng | Cold start, cuộn danh sách 20 habit, check-in liên tục |

## 9. Exit criteria cho Phase 4 / Release

- [x] Toàn bộ unit test streak/timezone bắt buộc pass (TZ-01…TZ-20 hoặc tương đương).
- [x] Unit test domain/ViewModel/use case/flag/router pass.
- [x] Integration test Room/DataStore chính pass.
- [x] UI test flow chính pass trên emulator (hoặc ghi rõ test nào chưa chạy được + lý do).
- [x] Manual smoke: onboarding → tạo habit → check-in → undo → paywall mock → reset → cold launch ad (test ID) → offline → timezone change.
- [x] Không có crash/ANR trong smoke; launch ad không treo quá timeout.
- [x] `./gradlew assembleDebug` thành công; APK cài và chạy được trên emulator.
- [x] Lint không có lỗi nghiêm trọng (ghi lại warning còn lại).
- [x] Không có secret trong repo/diff; `git status` sạch sau commit.
- [x] Mọi mục chưa kiểm chứng được ghi rõ trong `docs/PROGRESS.md` (không che giấu).

**Kết quả Phase 4 (2026-12-23, chạy trên final tree):** `./gradlew testDebugUnitTest` → 113 pass, 0 failed; `./gradlew connectedDebugAndroidTest` → 9 pass trên Pixel_4 API 37, 0 failed (`HabitFlowDatabaseTest` 5, `DataStorePaywallRepositoryTest` 1, `DataStoreTest` 2, `HabitFlowUiTest` 1 flow chính: Skip onboarding → tạo habit → check-in → undo → check-in → Try Pro → Simulate purchase → Pro demo → recreate giữ state); `./gradlew lintDebug` → 0 error, 32 warning (29 version gợi ý, `UnusedResources` cho `remote_config_defaults.xml`, `DataExtractionRules`, `ObsoleteSdkInt` cho `mipmap-anydpi-v26` do minSdk 26); `./gradlew assembleDebug` → BUILD SUCCESSFUL (20,271,224 bytes (~19.3 MiB)). Manual matrix chi tiết + giới hạn (Firebase thật, Unity fill, skipped-day bridge manual, TalkBack, thiết bị thật) ở `docs/PROGRESS.md` §14. Ghi chú: skipped-day bridge không tái hiện thủ công được trên emulator Play Store (không đổi được system clock) nên được chứng minh bằng unit test TZ-08/09/12/17 + Room integration test TZ-06..08; UI test tự động mới phủ flow chính, các nhánh flag/placement/analytics khác dựa trên unit test + manual.

## 10. Quản lý bug

- **Blocker:** crash, mất dữ liệu, streak sai trong kịch bản bắt buộc, launch treo do ads, paywall giả giao dịch thật. Phải sửa trước release.
- **Major:** sai UX rõ ràng, event analytics sai, flag không tác dụng. Sửa nếu còn thời gian, nếu không ghi rõ giới hạn.
- **Minor/Nit:** polish, copy, spacing. Ghi backlog, không chặn nếu core tốt.
- Mọi bug ghi: mô tả, bước tái hiện, kỳ vọng/thực tế, mức độ, trạng thái, bằng chứng (log/screenshot).

## 11. Lệnh tham khảo

```bash
export JAVA_HOME="/c/Users/tienh/scoop/apps/temurin17-jdk/current"
export PATH="$JAVA_HOME/bin:$PATH"
cd /d/MIDAS-HabitFlow

./gradlew testDebugUnitTest
./gradlew connectedDebugAndroidTest        # cần emulator/device đang chạy
./gradlew lintDebug
./gradlew assembleDebug

# Emulator
"$ANDROID_HOME/platform-tools/adb.exe" devices
"$ANDROID_HOME/platform-tools/adb.exe" shell cmd alarm set-timezone Asia/Tokyo
"$ANDROID_HOME/platform-tools/adb.exe" logcat -s HabitFlowAnalytics
```

## 12. Bổ sung test — Ads Giai đoạn C (2026-12-24)

- **Unit mới/cập nhật:** `AdGapGateTest` (6: no history, inter→inter/inter→open, open→open/open→inter, record persist, mirror chặn ngay khi DataStore write chậm, gap 0 tắt luật), `AppOpenAdCoordinatorTest` (10: preload 1 lần, skip theo cờ/premium/offline/consent/gap/not_resumed/busy/onboarding/after_ad_click/after_rewarded, fail/timeout, happy path + gap record + skip lần sau, TTL 4h, ad_paid), `InAppInterstitialCoordinatorTest`, `RewardedAdCoordinatorTest` (6: happy path + reward + after_rewarded, dismissed không reward, paid/failed, load fail, timeout, skip theo điều kiện), `DataStoreRewardSlotRepositoryTest` (androidTest, bonus slot theo ngày), `LaunchAdCoordinatorTest`/`HomeViewModelTest`/`CreateHabitUseCaseTest`/`RemoteConfigFlagsTest`/`SettingsViewModelTest`/`DebugOverriddenFeatureFlagRepositoryTest` cập nhật cho 30 RC key, 6 toggle debug, gap gate, rewarded slot.
- **Manual matrix Giai đoạn C (đã chạy trên Pixel_4, chi tiết `docs/PROGRESS.md` §24.2):** splash + launch interstitial trên splash; rewarded opt-in → bonus slot → habit 4 tạo được → `after_rewarded` chặn app open; app open warm resume; in-app interstitial sau đóng paywall; gap inter↔open, open↔open (7s) và inter→inter (30s) skip `gap`; `Ads debug` tắt/bật `App open ad` (`disabled` → `ad_impression`); airplane `offline`; `not_ready` im lặng + preload.
- **Chưa kiểm chứng:** mua xong không show in-app interstitial (code-verified), xoay/process-death giữa lúc ad đang show, font 200%/TalkBack cho splash/dialog mới, Firebase/UMP/fill thật, ad production.

## 13. Bổ sung test — Nhắc nhở hằng ngày theo habit (2026-12-24)

- **Unit mới:** `ReminderScheduleTest` (6: giờ còn trong ngày hôm nay, đã qua giờ → ngày mai, đúng phút hiện tại, DST spring-forward/fall-back, cuối năm/đầu năm, giờ 00:00), `SetHabitReminderUseCaseTest` (5: đặt giờ lưu vào repo + sync alarm + log `habit_reminder_set` enabled=true, xoá nhắc lưu null + cancel alarm + log enabled=false, giá trị ngoài 0..1439 bị chặn, habit không tồn tại, đổi giờ sync lại).
- **Unit cập nhật:** `ManageHabitUseCasesTest` (archive/delete gọi `reminderScheduler.sync`), `HomeViewModelTest`/`Fakes.FakeReminderScheduler`.
- **Instrumented mới:** `HabitFlowMigrationTest` (1: tạo DB v1 bằng SQL, insert habit + check-in, chạy `MIGRATION_1_2`, đọc bằng Room v2 thấy habit cũ còn nguyên với `reminderMinuteOfDay = null`).
- **Manual matrix (đã chạy trên Pixel_4 API 37, chi tiết `docs/PROGRESS.md` §27.2):** bật reminder → notification tới giờ; đổi giờ; đã check-in hôm nay → không nhắc; Settings → Notifications; tiếng Việt; archive → alarm bị huỷ; kill process → notification vẫn nổ + tap mở thẳng Habit detail (cold start); đổi timezone Bangkok ↔ Los Angeles → reschedule đúng.
- **Bổ sung 2026-12-24 (đã chạy trên `dist` APK cài mới):** từ chối quyền thông báo → dialog `Don’t allow` → snackbar "Notifications are off…", switch vẫn OFF, không lưu reminder/không tạo alarm; body có streak > 0 ("Keep your 1-day streak going — tap to check in.") với streak 1 ngày tạo qua timezone Honolulu 23/12 → Bangkok 24/12; reboot (`BOOT_COMPLETED` → `ReminderRescheduleReceiver` đặt lại alarm, notification nổ sau reboot khi app không mở).
- **Chưa kiểm chứng:** `MY_PACKAGE_REPLACED`, `TIME_SET`, cửa sổ inexact alarm/Doze trên thiết bị thật, nhánh đã cấp quyền nhưng tắt thông báo ở system settings, TalkBack/rotation khi dialog mở.

## 14. Bổ sung test — Ads placement mở rộng (Language, Onboarding full-screen, Habit Detail banner) + fix validator (2026-12-25)

- **Unit mới:** `AdUnitCatalogTest` (3: `floorTier(csv, index, total)` trả `test` khi CSV trống → test ID, `high` cho index 0, `normal` cho index > 0; unit waterfall mới cho Language 1/2, Onboarding full, Habit Detail banner fallback `TEST_BANNER`), `NativeAdPolicyTest` (+1 cho tham số `placementEnabled` theo từng placement → tổng 6), `RemoteConfigFlagsTest` cập nhật cho **38 RC key** (5), `Fakes.FakeDebugAdOverrides` mở rộng **10 toggle**.
- **Unit giữ nguyên/xanh:** `SettingsViewModelTest` (7, thêm 4 toggle override mới), `HomeCollapseAdViewModelTest` (15), `LaunchAdCoordinatorTest`, `AdGapGateTest`, `AppOpenAdCoordinatorTest`, `InAppInterstitialCoordinatorTest`, `RewardedAdCoordinatorTest`… Tổng **231 pass / 0 failed** (32 XML suite).
- **Clean build 2026-12-25** (`clean testDebugUnitTest connectedDebugAndroidTest lintDebug assembleDebug --console=plain`, JDK 17, có `app/google-services.json` thật): **BUILD SUCCESSFUL in 2m 48s**; `connectedDebugAndroidTest` **13 pass** trên Pixel_4 API 37; `lintDebug` **0 error, 7 warning, 2 hint** (`ConfigurationScreenWidthHeight` ×4, `DataExtractionRules`, `ObsoleteSdkInt`, `UnusedResources`; hint `AutoboxingStateCreation` ×2).
- **Manual matrix mới (Pixel_4, `emulator-5554`, APK có fix validator — chi tiết `docs/PROGRESS.md` §31.2):** fresh launch → splash interstitial → Close → Language screen có native ad, **không còn popup Native Validator**, chỉ 1 window HabitFlow; tap `English` → `Start now` mở onboarding (`language_code` lưu, `validatorOpen=False`); onboarding bước 2 → Continue → overlay `onboarding_native_full` (Flood-It!, badge `Ad`, `Close`) → đóng → bước `ready` (`ad_dismissed placement=onboarding_native_full floor_tier=test shown_duration_ms=24086`); Home native `home_collapse` load 813ms → `ad_impression`/`ad_paid`, thẻ lớn palette light → `Minimize ad` → strip dưới bottom nav; Habit detail `Drink water` → banner `habit_detail_banner` `ad_requested` → `ad_loaded` 1976ms → `ad_impression`/`ad_paid`.
- **Chưa kiểm chứng:** dark mode/font 200%/rotation/TalkBack cho 3 slot mới; Language slot 2 crossfade khi tap ngôn ngữ trên UI; nhánh disabled/offline/premium/fail của placement mới trên UI (có unit test policy); Home collapse giữ strip khi đổi tab trên APK mới; ad native/banner thật không validator; 8 key RC mới chưa publish lên Firebase Console; clone sạch trên commit mới.

## 15. Bổ sung test — Language screen compact (code/APK 2026-12-25, docs 2026-12-29)

- **Thay đổi code:** `feature/language/LanguageScreen.kt` (commit `c3c0b2e`, +131/−41): first-run header gọn (`Spacer(10.dp)`, title 26sp/30sp Black, subtitle 13sp/17sp), `LazyVerticalGrid` 2 cột (`Default language` full-span + 17 tile 2 cột, bo 16dp, `heightIn(min=48.dp)`, chữ 13sp/11sp ellipsis, `SelectedCheck()` 18dp), CTA `Start now`/`Apply` 48dp (`minHeight=48.dp`, padding 16/10dp, chữ 15sp/18sp ExtraBold), ad padding top 6dp; Settings variant giữ Back 48dp + `headlineSmall` + `Apply` luôn hiện. Không đổi flow/i18n 212 key/native dual slot/test semantics (`Back`, `Start now`, `Apply`, `Role.RadioButton`, `semantics { selected }`).
- **Không thêm unit/instrumented test mới** (logic không đổi, chỉ layout); test hiện có giữ nguyên: **231 unit pass** (32 XML suite), `connectedDebugAndroidTest` **13 pass** trên Pixel_4 API 37.
- **Clean build 2026-12-25** (`.\gradlew.bat --stop`; `.\gradlew.bat clean testDebugUnitTest connectedDebugAndroidTest lintDebug assembleDebug --console=plain`, JDK 17, có `app/google-services.json` thật): **BUILD SUCCESSFUL in 3m 48s** (99 tasks); `lintDebug` **0 error, 7 warning, 2 hint** (không đổi); APK `dist/habitflow-debug.apk` **27,837,317 bytes**, SHA-256 `2d338aa6ad7a2f4fdc8fbbf9432adb0aa3e04ce91490ccca08311bdf590bb230` (`sha256sum -c` OK).
- **Manual matrix mới (Pixel_4, `emulator-5554`, cài `dist` APK — chi tiết `docs/PROGRESS.md` §32.2):** Language light mode: tiêu đề 1 dòng, grid 2 cột thấy 10+ ngôn ngữ phía trên native ad, native ad hiển thị; dark mode render đúng; tap `English` → `Start now` vào onboarding; Settings → Language → `العربية` + `Apply` → RTL Arabic; reset emulator (light mode + clear app data).
- **Chưa kiểm chứng:** font 200%, rotation, TalkBack cho grid 2 cột; Language slot 2 crossfade khi tap ngôn ngữ trên UI (code + unit test policy); các luồng cũ (timezone bay Honolulu ↔ Kiritimati, reminder, EEA UMP, process death, 20 habit) trên APK Language compact mới; clone sạch commit `c4ebd49`.
