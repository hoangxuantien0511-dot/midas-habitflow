# Architecture — HabitFlow

Ngày: 2026-12-23 · Trạng thái: Phase 0 (thiết kế), triển khai từ Phase 1.

## 1. Mục tiêu kiến trúc

- Đáp ứng đủ: Kotlin, Jetpack Compose, Material 3, MVVM, Clean Architecture, Hilt, Room, Coroutines, Flow, StateFlow.
- Đủ đơn giản để hoàn thành và kiểm chứng trong 3 ngày; không over-engineer.
- Cô lập logic streak theo timezone để test được 100% không cần thiết bị.
- Cô lập SDK bên thứ ba (ads, Firebase) sau interface để có fallback dev và dễ thay đổi.

## 2. Quyết định tổng thể

| Quyết định | Lựa chọn | Lý do / phương án thay thế |
|---|---|---|
| Module | **Single `:app` module**, phân tách package theo layer/feature | 3 ngày, 1 team; multi-module tăng thời gian cấu hình Gradle, không thêm giá trị cho bài test. Có thể tách sau nếu cần |
| UI | **Jetpack Compose + Material 3**, một `MainActivity` | Yêu cầu đề bài; ít boilerplate hơn View/XML |
| Presentation | **MVVM**: ViewModel + immutable `UiState` qua `StateFlow`; one-off event qua `Channel`/`SharedFlow` | Đơn giản, test được, tránh giữ state trong Composable |
| Domain | Use case nhỏ, pure Kotlin; không phụ thuộc Android | Dễ unit test, đặc biệt `StreakCalculator`, `TravelReconciler` |
| DI | **Hilt** | Yêu cầu; hỗ trợ ViewModel/Repository/Worker sẵn |
| Persistence | **Room** (nguồn sự thật cho habit/check-in/bridge) + **DataStore Preferences** (onboarding, mock entitlement, clock state, dev overrides) | Room phù hợp dữ liệu quan hệ + Flow; DataStore cho cờ nhỏ |
| Async | Coroutines + Flow; inject dispatchers/Clock/ZoneId | Test deterministic |
| Navigation | Navigation Compose (routes dạng string có type-safe wrapper nếu hợp lý) | Đủ dùng, ít dependency |
| Feature flags | `FeatureFlagRepository` (interface) → `FirebaseFeatureFlagRepository` hoặc `LocalFeatureFlagRepository` | Không có `google-services.json` vẫn build/chạy; không giả lập Firebase trong production |
| Analytics | `AnalyticsTracker` (interface) → `FirebaseAnalyticsTracker` / `LogcatAnalyticsTracker` | Tách SDK, test dễ, event contract thống nhất |
| Ads | `AdsManager`/`AdNetworkRouter` + GMA Next-Gen Preloading; network thứ hai (Unity Ads direct hoặc adapter) cùng interface `InterstitialAdSource` | Đáp ứng multi-network + preload; fallback an toàn |
| JSON/Serialization | Không cần ở P0 (Room + DataStore); thêm kotlinx.serialization chỉ khi thực sự cần | Tránh dependency thừa |
| Image loading | Không cần ở P0 (icon vector/Canvas) | Giảm APK và rủi ro |

## 3. Sơ đồ layer

```text
┌────────────────────────────────────────────────────────────┐
│ app/ (MainActivity, HabitFlowApp, navigation)              │
│   feature/onboarding  feature/home  feature/habitdetail    │
│   feature/insights    feature/paywall  feature/settings    │
│        ViewModel (StateFlow<UiState>) + Composable screens │
└───────────────▲────────────────────────────▲───────────────┘
                │ gọi use case               │ quan sát state
┌───────────────┴────────────────────────────┴───────────────┐
│ domain/                                                     │
│   model/       Habit, CheckIn, BridgeDay, Streak, Plan     │
│   repository/  HabitRepository, StreakRepository (nếu cần) │
│                FeatureFlagRepository, AnalyticsTracker,    │
│                PaywallRepository, ClockStateRepository     │
│   usecase/     ObserveTodayHabits, CreateHabit, Toggle…    │
│                CheckInHabit, UndoCheckIn, ObserveHabit…    │
│                CalculateStreak, ReconcileClock, Purchase…  │
│   streak/      StreakCalculator, TravelReconciler (pure)   │
└───────────────▲────────────────────────────▲───────────────┘
                │ implement                  │ dùng
┌───────────────┴────────────────────────────┴───────────────┐
│ data/                                                       │
│   local/       Room: HabitEntity/CheckInEntity/BridgeDay…  │
│                DAO, HabitFlowDatabase, mappers             │
│   prefs/       DataStore: onboarding, premium, clock state │
│   repository/  HabitRepositoryImpl, PaywallRepositoryImpl… │
│   ads/         GmaAdsInitializer, InterstitialPreloadManager│
│                AdNetworkRouter, UnityInterstitialSource    │
│                (chỉ dùng khi được cấu hình)                │
│   firebase/    FirebaseFeatureFlagRepository,              │
│                LocalFeatureFlagRepository,                 │
│                FirebaseAnalyticsTracker, LogcatTracker     │
└───────────────▲────────────────────────────────────────────┘
                │ SDK
    Room · DataStore · GMA Next-Gen 1.7.0 · Unity Ads · Firebase
```

**Quy tắc phụ thuộc:** `presentation → domain ← data`; domain không import `android.*`, không import Firebase/ads. `core/` chứa design system, time utilities, common.

## 4. Cấu trúc package dự kiến

```text
com.midas.habitflow
├── HabitFlowApp.kt              # @HiltAndroidApp
├── MainActivity.kt              # @AndroidEntryPoint, edge-to-edge, setContent
├── navigation/                  # HabitFlowNavHost, routes
├── core/
│   ├── designsystem/            # Theme, Color, Type, shared components
│   ├── time/                    # AppClock, TimeProvider, zone observers
│   └── common/                  # Result wrappers, dispatchers qualifiers
├── domain/
│   ├── model/
│   ├── repository/
│   ├── usecase/
│   ├── reminder/                 # ReminderSchedule (pure), ReminderScheduler
│   └── streak/                   # StreakCalculator, TravelReconciler (pure)
├── data/
│   ├── local/                   # HabitFlowDatabase, entities, DAOs, converters
│   ├── prefs/                   # UserPreferencesDataStore
│   ├── repository/
│   ├── ads/
│   └── firebase/
├── reminder/                    # AlarmReminderScheduler, ReminderReceiver,
│                                # ReminderRescheduleReceiver, ReminderNotifier
├── di/                          # AppModule, DatabaseModule, TimeModule, AdsModule…
└── feature/
    ├── onboarding/
    ├── home/
    ├── habitdetail/
    ├── insights/
    ├── paywall/
    └── settings/
```

## 5. Data model

### 5.1 Room entities

**`habits`**
| Cột | Kiểu | Ghi chú |
|---|---|---|
| `id` | Long PK autoGenerate | |
| `name` | String | 1–40 ký tự, trim |
| `iconKey` | String? | P1 (icon/emoji chọn) |
| `colorKey` | String? | P1 |
| `createdAt` | Long (epoch millis) | thời điểm tạo |
| `createdLocalDate` | String (ISO `yyyy-MM-dd`) | ngày địa phương lúc tạo |
| `archivedAt` | Long? | null = đang active |
| `sortOrder` | Int | thứ tự hiển thị |
| `reminderMinuteOfDay` | Int? | P1 (2026-12-24): phút kể từ 00:00 giờ địa phương, 0..1439; null = không nhắc; thêm bằng `MIGRATION_1_2` |

**`check_ins`**
| Cột | Kiểu | Ghi chú |
|---|---|---|
| `id` | Long PK autoGenerate | |
| `habitId` | Long FK → habits(id) ON DELETE CASCADE | index |
| `localDate` | String (ISO `yyyy-MM-dd`) | ngày địa phương tại thời điểm check-in |
| `checkedInAt` | Long (epoch millis) | Instant |
| `zoneId` | String | IANA, ví dụ `America/New_York` |
| `utcOffsetSeconds` | Int | offset tại thời điểm check-in |

Unique index: **`(habitId, localDate)`** → đảm bảo idempotent tuyệt đối.

**`calendar_bridges`**
| Cột | Kiểu | Ghi chú |
|---|---|---|
| `id` | Long PK autoGenerate | |
| `localDate` | String (ISO) | ngày không tồn tại với user do đổi timezone |
| `reason` | String | `travel_skip` |
| `createdAt` | Long | |

Unique index: `(localDate, reason)`.

**`zone_observations`** (hoặc lưu trong DataStore; chọn 1)
| Cột | Kiểu | Ghi chú |
|---|---|---|
| `id` | Int PK = 1 | singleton |
| `observedAt` | Long | Instant lần quan sát gần nhất |
| `observedLocalDate` | String | ngày địa phương lúc quan sát |
| `observedZoneId` | String | zone lúc quan sát |

> Lý do lưu `observedLocalDate` tách khỏi `check_ins`: cần biết user đã "ở" ngày nào trước khi bay để phát hiện ngày bị nhảy, kể cả khi họ không check-in.

> **Room schema hiện tại: version 2** (`app/schemas/com.midas.habitflow.data.local.HabitFlowDatabase/2.json`). `MIGRATION_1_2` chạy `ALTER TABLE habits ADD COLUMN reminderMinuteOfDay INTEGER` (nullable, không mất dữ liệu); đã có `HabitFlowMigrationTest` (androidTest) kiểm tra migration 1→2.

### 5.2 DataStore keys
- `onboarding_completed: Boolean`
- `premium_mock: Boolean` (entitlement giả lập)
- `premium_plan_id: String?`
- `premium_activated_at: Long?`
- `local_override_<flag>` (chỉ debug)
- Clock observation nếu không dùng Room (`last_observed_at`, `last_observed_local_date`, `last_observed_zone_id`).

### 5.3 Domain models
```kotlin
data class Habit(val id: Long, val name: String, val createdAt: Long,
                 val createdLocalDate: LocalDate, val archivedAt: Long?, val sortOrder: Int)

data class CheckIn(val id: Long, val habitId: Long, val localDate: LocalDate,
                   val checkedInAt: Instant, val zoneId: ZoneId, val utcOffsetSeconds: Int)

data class StreakSummary(val current: Int, val best: Int, val checkedToday: Boolean,
                         val totalCheckIns: Int)

data class HabitWithProgress(val habit: Habit, val streak: StreakSummary,
                             val last7Days: List<DayState>)
```

## 6. Luồng dữ liệu chính

### 6.1 Quan sát Home
1. `HomeViewModel` gọi `ObserveTodayHabitsUseCase`.
2. Use case kết hợp:
   - `habitRepository.observeActiveHabits()` (Room Flow),
   - `checkInRepository.observeAllCheckIns()` (Room Flow),
   - `bridgeRepository.observeAll()` (Room Flow),
   - `timeProvider.observeToday()` (Flow phát `LocalDate` + `ZoneId` hiện tại; cập nhật khi resume, khi hệ thống đổi ngày/timezone, và ticker tới nửa đêm).
3. Với mỗi habit, `StreakCalculator.calculate(checkInDates, bridgeDates, today)` → `StreakSummary` + `last7Days`.
4. ViewModel `stateIn(viewModelScope, WhileSubscribed(5000), initial = Loading)`.
5. UI collect `collectAsStateWithLifecycle()`.

### 6.2 Check-in
```
UI tap → HomeViewModel.toggle(habitId)
 → CheckInHabitUseCase (hoặc UndoCheckIn nếu hôm nay đã có):
     now = clock.instant(); zone = timeProvider.currentZone(); today = now.atZone(zone).toLocalDate()
     reconcileClockIfNeeded(now, zone)          // ghi bridge nếu bay đông
     upsert check-in (habitId, today) nếu chưa có; nếu có thì xóa (undo)
     update clock observation (observedAt=now, observedLocalDate=today, zoneId=zone)
     log analytics
 → Room Flow phát → UI cập nhật
```
- Check-in và undo là idempotent theo `(habitId, localDate)`.
- Click nhanh nhiều lần: xử lý tuần tự trong use case (Mutex) hoặc dựa vào DB unique constraint; UI disable nhẹ trong lúc ghi nếu cần.

### 6.3 Cold launch
```
MainActivity.onCreate
 → Application (Hilt graph)
 → Splash/LaunchScreen:
     1. ReconcileClockUseCase (nếu có observation cũ)
     2. FeatureFlagRepository.initialize()  // setDefaults + fetchAndActivate (không chặn UI quá lâu)
     3. Đọc onboarding/premium từ DataStore
     4. Nếu ads bật & chưa premium & đủ điều kiện: LaunchAdCoordinator.showIfEligible(timeout=4.5s)
     5. Điều hướng Onboarding hoặc Home
```
- Ads không được chặn quá timeout; mọi callback đến sau khi đã điều hướng thì bỏ qua/destroy preloader.
- `observeToday` và reconcile cũng chạy khi `ProcessLifecycleOwner` ON_START, khi `ACTION_TIMEZONE_CHANGED`, `ACTION_DATE_CHANGED`, `ACTION_TIME_CHANGED`, và ticker tới nửa đêm gần nhất.

## 7. Timezone/Clock architecture

- `TimeProvider` (interface trong `core/time`):
  - `fun currentZone(): ZoneId`
  - `fun today(): LocalDate`
  - `fun now(): Instant`
  - `fun observeToday(): Flow<TodaySnapshot>` — phát lại khi đổi ngày/zone/giờ hoặc resume; dùng `callbackFlow` đăng ký BroadcastReceiver (`ACTION_TIMEZONE_CHANGED`, `ACTION_DATE_CHANGED`, `ACTION_TIME_CHANGED`) + `ProcessLifecycleOwner` + delay tới nửa đêm kế tiếp; trên Android 13+ cần `RECEIVER_NOT_EXPORTED` cho receiver đăng ký động.
- Trong test: `FakeTimeProvider(clock, zone)` cho phép set thời gian/zone và emit snapshot thủ công.
- Chi tiết thuật toán: xem `docs/TIMEZONE_STRATEGY.md`.

## 8. Ads architecture (tóm tắt; chi tiết ở `docs/MONETIZATION.md`)

- `AdsInitializer`: gọi `MobileAds.initialize(app, InitializationConfig.Builder(TEST_APP_ID).build()) { ... }` trên `Dispatchers.IO`/thread nền; expose `StateFlow<AdsInitState>`; chờ callback trước khi load/preload (bắt buộc với mediation).
- `AdNetworkRouter`: đọc `ad_network_priority` từ `FeatureFlagRepository` (ví dụ `"admob,unity"`); chọn source khả dụng đầu tiên theo thứ tự; ghi lại network đã fill.
- `InterstitialAdSource` (interface): `suspend fun preload(...)`, `fun pollAndShow(activity, callbacks): Boolean`, `fun destroy()`.
- `GmaInterstitialSource`: dùng `InterstitialAdPreloader.start(preloadId, PreloadConfiguration(adRequest, bufferSize=2))`; `pollAd(preloadId)`; gán `InterstitialAdEventCallback`; `show(activity)`.
- `UnityInterstitialSource`: dùng Unity Ads SDK trực tiếp (`UnityAds.initialize/load/show`) làm network dự phòng khi có Game ID/Placement ID; nếu không cấu hình, bỏ qua an toàn.
  - Phương án thay thế: dùng AdMob Mediation adapter Unity (`com.unity3d.ads:unity-ads:4.22.0` + `com.google.ads.mediation:unity:4.22.0.0`) — cần tài khoản AdMob + Unity và mediation group thật; xem `docs/MONETIZATION.md`.
- `LaunchAdCoordinator`: đảm bảo chỉ show một lần mỗi cold launch, chỉ khi Activity RESUMED, có timeout; không gọi preload API trong `PreloadCallback` (post về main handler).
- Không giữ tham chiếu ad đã preload; luôn `pollAd` tại thời điểm show; destroy preloader khi không cần.
- **Bổ sung 2026-12-23 → 2026-12-25:** `AdGapGate` (gap 3 chiều inter/open lưu DataStore + mirror), `FullScreenGate` (1 ad full-screen/lúc), `AppOpenAdCoordinator`/`GmaAppOpenSource`, `InAppInterstitialCoordinator` (`@InAppAdRouter`), `RewardedAdCoordinator`/`GmaRewardedSource`, `HomeCollapseAdViewModel`/`HomeCollapseAdSlot` (native Home thẻ lớn → strip dưới bottom nav, palette-aware light/dark), `LanguageNativeAdViewModel`/`NativeAdTemplates` (native Language 1/2 dual slot, floor `high`/`normal`), `OnboardingFullNativeAdViewModel` (native full-screen 2→3), `HabitDetailBannerAd` (anchored adaptive banner), `AdUnitCatalog.floorTier(csv,index,total)` (`test`/`high`/`normal`), `NativeAdPolicy.decide(..., placementEnabled)` cho từng placement. Tổng **38 RC key**, **10 debug toggle**. `AdsInitializer` gọi `.setNativeValidatorDisabled()` trên `InitializationConfig` để tắt popup AdMob Native Validator (test ad) từng che nút `Start now` — nguồn https://developers.google.com/admob/android/next-gen/native/validator (kiểm tra 2026-12-25). Chi tiết `docs/ADS_PLAN.md` §16, §19, `docs/MONETIZATION.md` §12, §13.

## 9. Firebase architecture

- Gradle: plugin `com.google.gms.google-services` chỉ apply khi `app/google-services.json` tồn tại (cấu hình hiện tại của bootstrap) → build dev không cần file thật; khi có file, Firebase thật hoạt động.
- `FeatureFlagRepository`:
  ```kotlin
  interface FeatureFlagRepository {
      val flags: Flow<AppFlags>
      suspend fun initialize()
      suspend fun refresh(): Result<Unit>
  }
  ```
  `AppFlags` là data class typed (boolean/long/string), map từ Remote Config keys; `LocalFeatureFlagRepository` dùng defaults + override debug; `FirebaseFeatureFlagRepository` thêm fetch/activate.
- `AnalyticsTracker`:
  ```kotlin
  interface AnalyticsTracker {
      fun track(event: AnalyticsEvent)
      fun setUserProperty(name: String, value: String)
  }
  ```
  `AnalyticsEvent` sealed/typed với `name` + `params`; implementation Firebase chỉ gọi `logEvent(name, bundle)`; implementation Logcat in ra định dạng chuẩn để QA kiểm tra.
- Không gọi Firebase trực tiếp từ ViewModel/Composable.
- Khi build có Firebase nhưng project chưa cấu hình đúng, mọi lỗi fetch/activate được bắt và fallback default; log `remote_config_fetch_failed` (không crash).

## 10. Dependency versions

### Cập nhật 2026-12-24 — Gradle version catalog & nâng toàn bộ thư viện (hiện hành)

Toàn bộ version khai báo tập trung tại [`gradle/libs.versions.toml`](../gradle/libs.versions.toml) (Gradle version catalog, alias `libs.*` trong `app/build.gradle` Groovy DSL). Tổ hợp đã build/test thực tế:

- **Build:** Gradle wrapper `9.9.4`, AGP `9.5.3` (built-in Kotlin: bỏ plugin `org.jetbrains.kotlin.android`, bỏ `kotlinOptions`), Kotlin/Compose plugin `2.5.0`, KSP `2.3.16`, google-services plugin `4.6.0` (vẫn chỉ apply khi có `app/google-services.json`). AGP `9.5.3` yêu cầu Gradle ≥ `9.6.0`, JDK `17`.
- **SDK:** `compileSdk = 37` + `compileSdkMinor = 1` (Compose `1.13.1` yêu cầu API ≥ 37.1), `targetSdk = 37`, `minSdk = 26`, Java/JVM `17`; đã bỏ `android.suppressUnsupportedCompileSdk=37` vì AGP 9.5.3 hỗ trợ SDK 37.
- **UI:** Compose BOM `2026.12.00` (`material3` → `1.5.0`, `ui` → `1.13.1`, `material-icons-core`), `activity-compose:1.13.1`, Lifecycle `2.11.1` (`runtime-ktx`, `runtime-compose`, `viewmodel-ktx`, `viewmodel-compose`, `process`), `navigation-compose:2.10.2`.
- **DI:** Hilt `2.61` (`hilt-android`, `hilt-compiler`), `hilt-navigation-compose:1.4.0`; thêm `ksp kotlin-metadata-jvm:2.5.0` vì compiler Hilt `2.61` cần bản metadata mới. `hiltViewModel` chuyển sang import `androidx.hilt.lifecycle.viewmodel.compose` (import cũ `androidx.hilt.navigation.compose` bị deprecated).
- **Lưu trữ:** Room `2.8.5` (`room-runtime`, `room-ktx`, KSP `room-compiler`, `room-testing`), DataStore Preferences `1.3.0`. Constraint `kotlinx-serialization-core:1.13.0` (catalog `libs.kotlinx.serialization.core`) + `androidTestImplementation libs.kotlinx.serialization.json` (`1.13.0`) để đồng bộ serialization: Room `2.8.5`'s `room-migration` kéo `kotlinx-serialization-json:1.8.1` trong khi Lifecycle consistent resolution pin `kotlinx-serialization-core:1.7.3`, gây `AbstractMethodError` trong `HabitFlowMigrationTest`; align cùng `1.13.0` thì test migration 1→2 pass. Lint cũng gợi ý `1.13.0` là bản mới nhất.
- **Coroutines:** `kotlinx-coroutines-android:1.11.0`, `kotlinx-coroutines-test:1.11.0`.
- **Ads:** GMA Next-Gen `com.google.android.libraries.ads.mobile.sdk:ads-mobile-sdk:1.7.0`; UMP `com.google.android.ump:user-messaging-platform:4.0.0`; Unity Ads `com.unity3d.ads:unity-ads:4.22.0` (legacy `UnityAds` listener/init/show API trong `UnityInterstitialSource.kt` nay bị deprecated nhưng còn compile; chưa kiểm chứng runtime vì chưa có game ID).
- **Firebase:** BoM `35.3.0` (`firebase-config` → Remote Config `24.0.2`, `firebase-analytics` → Analytics `24.0.0`) + plugin `4.6.0`. Trước đây BoM `35.3.0` fail với Kotlin `2.1.0` do metadata `2.4.0`; sau khi nâng Kotlin `2.5.0` đã build xanh và kiểm chứng lại Firebase thật (`remote_config_fetched success=true source=firebase`, `FA: App measurement initialized`). App chỉ dùng Firebase khi `app/google-services.json` tồn tại (`BuildConfig.FIREBASE_ENABLED`); thiếu file → `LocalFeatureFlagRepository` + `LogcatAnalyticsTracker` (dev fallback, không giả lập Firebase).
- **Test:** JUnit `4.13.2`; `androidx.test.ext:junit:1.3.0`, `runner:1.7.0`, `core:1.7.0`, `espresso-core:3.7.0`; Compose BOM `2026.12.00` cho `ui-test-junit4`; Room `2.8.5`, DataStore `1.3.0`, Coroutines `1.11.0`, serialization-json `1.13.0` cho androidTest.

Bằng chứng kiểm chứng (clean build 2026-12-25, Language compact, **231 unit pass**, 13 androidTest pass, lint 0 error/7 warning/2 hint, APK `27,837,317 bytes` / SHA-256 `2d338aa6ad7a2f4fdc8fbbf9432adb0aa3e04ce91490ccca08311bdf590bb230`, manual emulator): `docs/PROGRESS.md` §32; trước đó placement mở rộng 2026-12-25 11:47 (`ac55186b…`, build 2m 48s) — §31; nâng cấp toolchain 2026-12-24 (227 unit pass, lint 0 error/6 warning/2 hint) — §30. Ghi chú: danh sách dưới đây là snapshot lịch sử Phase 1 (2026-12-23), không còn là version hiện hành.

### Đã chốt và build/test thực tế (2026-12-23, Phase 1 — lịch sử)
- Build: Android Gradle Plugin `8.13.2` + Gradle `8.14` (nâng từ AGP `8.7.3`/Gradle `8.11.1` để hỗ trợ SDK 37 dạng minor platform `android-37.0`); Kotlin `2.1.0`; Compose plugin `2.1.0`; KSP `2.1.0-1.0.29`; google-services plugin `4.6.0` (luôn apply; Firebase chỉ bật khi có `app/google-services.json` qua `BuildConfig.FIREBASE_ENABLED`); compileSdk/targetSdk `37`; minSdk `26`; Java/JVM target `17`. Lint `lintDebug` 0 error, 31 warning (chủ yếu newer-version/thiếu app icon) — cập nhật Phase 3.
- UI: Compose BOM `2024.12.01` (`material3`, `material-icons-core`), `activity-compose:1.9.3`, `lifecycle-runtime-ktx/runtime-compose/viewmodel-ktx/viewmodel-compose/process:2.8.7`, `navigation-compose:2.8.5`.
- Coroutines: `kotlinx-coroutines-android:1.9.0`.
- DI: `hilt-android:2.54`, KSP `hilt-compiler:2.54`, `hilt-navigation-compose:1.2.0`.
- Lưu trữ: Room `2.6.1` (`room-runtime`, `room-ktx`, KSP `room-compiler`, export schema tại `app/schemas/`); DataStore Preferences `1.1.1`.
- Ads: GMA Next-Gen `com.google.android.libraries.ads.mobile.sdk:ads-mobile-sdk:1.7.0`; Unity Ads `com.unity3d.ads:unity-ads:4.16.2` (giữ từ bootstrap, thực tế tích hợp/kiểm chứng ở Phase 3).
- Firebase (chốt Phase 3): BoM `34.5.0` (`firebase-config`, `firebase-analytics`) + plugin `4.6.0`; đã thử `35.3.0` nhưng không tương thích Kotlin `2.1.0` (xem `docs/ANALYTICS.md`). App chỉ dùng Firebase khi `app/google-services.json` tồn tại (`BuildConfig.FIREBASE_ENABLED`); thiếu file → `LocalFeatureFlagRepository` + `LogcatAnalyticsTracker` (dev fallback, không giả lập Firebase).
- Test: JUnit `4.13.2`; androidTest `androidx.test.ext:junit:1.3.0`, `runner:1.7.0`, `core:1.7.0`, `espresso-core:3.7.0`, `room-ktx:2.6.1`, `coroutines-android:1.9.0`, `datastore-preferences:1.1.1`; Phase 3 thêm `kotlinx-coroutines-test:1.9.0` (testImplementation) cho `LaunchAdCoordinatorTest` (virtual time, timeout 4.5s) — không thêm Mockito, vẫn dùng fake repository.

> Không đưa version cụ thể chưa kiểm tra vào code. Khi thêm, ghi lại version + lý do vào commit và tài liệu này. Lint `lintDebug` báo 27 warning dạng "newer version available" và thiếu app icon (0 error); không nâng version chỉ vì lint gợi ý trong Phase 1 để giữ tổ hợp đã build xanh, sẽ rà soát khi cần ở Phase 3/5.

## 11. Error handling & resilience

- Domain trả `Result<T>` hoặc exception có kiểu; repository map lỗi Room/IO thành lỗi domain; ViewModel hiển thị thông báo thân thiện, không lộ stack trace.
- Firebase/Ads lỗi: fallback default, không crash, không chặn UI.
- Process death: state quan trọng nằm trong Room/DataStore; `rememberSaveable` cho state UI tạm (dialog, tab).
- Database: export schema (`room.schemaLocation`) để chuẩn bị migration; hiện tại schema version 2 (`MIGRATION_1_2` thêm cột nullable `reminderMinuteOfDay`, có test migration 1→2).

## 12. Testing architecture

- **Pure unit tests:** `StreakCalculator`, `TravelReconciler`, use case với fake repository, `FakeTimeProvider`; không cần Robolectric.
- **Room tests:** in-memory database (androidTest hoặc Robolectric nếu thêm; ưu tiên instrumented test trên emulator vì đã có AVD).
- **ViewModel tests:** `kotlinx-coroutines-test` (`runTest`, `StandardTestDispatcher`), Turbine nếu cần (hoặc collect thủ công).
- **Compose UI tests:** `createAndroidComposeRule<MainActivity>`/`createComposeRule` cho flow chính; chạy trên emulator.
- **Manual:** timezone/ads/Firebase flags trên emulator (`docs/TEST_PLAN.md`).

## 13. ADR log (quyết định & lý do)

| # | Quyết định | Lý do | Hệ quả |
|---|---|---|---|
| ADR-01 | Single module | Deadline 3 ngày, tránh overhead Gradle | Cần kỷ luật package; có thể tách module sau |
| ADR-02 | Lưu `localDate` dạng ISO string + unique `(habitId, localDate)` | Tránh sai số UTC; idempotent | Query theo ngày dễ; cần parse khi map |
| ADR-03 | Bridge ngày du lịch là global (không theo habit) | Ngày không tồn tại với user thì không tồn tại với mọi habit | Đơn giản, đúng bản chất; bridge không cộng streak |
| ADR-04 | Dùng `LocalDate` cho streak, không dùng epoch millis | DST làm ngày 23h/25h; epoch-day theo UTC sẽ sai | Cần cẩn thận khi convert từ Instant → LocalDate bằng zone hiện tại |
| ADR-05 | GMA Next-Gen Preloading là primary; network thứ hai qua router | Đáp ứng preload + multi-network; fallback khi no-fill | Phức tạp hơn single SDK; cần test kỹ lifecycle/timeout |
| ADR-06 | Mock paywall lưu local bằng DataStore | Không có backend/billing thật; cần demo nhanh, bền vững | Không phải entitlement thật; ghi rõ demo |
| ADR-07 | Firebase plugin bật khi có `google-services.json`; fallback local | Không commit secret; vẫn build/test được khi chưa có project | Cần test cả hai trạng thái; hành vi khác nhau giữa dev và prod phải ghi rõ |
| ADR-08 | Không thêm backend/cloud sync ở P0 | Ngoài phạm vi 3 ngày; local-first đủ cho UA test | Dữ liệu mất khi xóa app — chấp nhận, ghi trong product notes |
| ADR-09 | (Phase 1) Giữ `Home.kt`/`LaunchAds.kt` có sẵn mà không sửa; thêm `HabitCompatibility.kt` (`typealias Habit = domain.model.Habit`) để code cũ compile | Không xóa/ghi đè công việc có sẵn khi chưa có PO xác nhận; domain `Habit` cung cấp đúng `id/name/days/streak(LocalDate)` | Shim tạm thời; refactor `Home.kt` vào Phase 2 và xóa typealias khi không còn dùng |
| ADR-10 | (Phase 1) `ToggleCheckInUseCase` có `toggle`, `checkIn` (idempotent true), `undo` (idempotent false) + `ReconcileClockUseCase` gọi trước mỗi lần đổi trạng thái | TZ-07 yêu cầu check-in 2 lần cùng ngày không tạo trùng; UI toggle vẫn undo khi bấm lại; reconcile trước khi tính streak đúng §3 | Repository `insert` trả `-1` khi trùng nhờ unique index + `@Insert(IGNORE)`; analytics chỉ log khi trạng thái thực sự đổi |
| ADR-11 | (Phase 1) Dev fallback: `LocalFeatureFlagRepository` + `LogcatAnalyticsTracker` được bind mặc định | Chưa có `google-services.json`; cần build/test không phụ thuộc Firebase; không giả lập Firebase thật | Phase 3 thêm implementation Firebase và chọn theo điều kiện có `google-services`; hành vi phải ghi rõ trong báo cáo |
