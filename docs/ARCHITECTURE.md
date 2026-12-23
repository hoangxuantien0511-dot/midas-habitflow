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
│   └── streak/                  # StreakCalculator, TravelReconciler (pure)
├── data/
│   ├── local/                   # HabitFlowDatabase, entities, DAOs, converters
│   ├── prefs/                   # UserPreferencesDataStore
│   ├── repository/
│   ├── ads/
│   └── firebase/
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

### Đã có trong bootstrap repo
- Android Gradle Plugin `8.7.3`; Kotlin `2.1.0`; Compose BOM `2024.12.01`; compileSdk/targetSdk `36`; minSdk `26`; Java 17.
- GMA Next-Gen `com.google.android.libraries.ads.mobile.sdk:ads-mobile-sdk:1.7.0`.
- Unity Ads SDK `com.unity3d.ads:unity-ads:4.16.2` (cần rà soát phiên bản khi tích hợp; tài liệu mediation Next-Gen test với `4.22.0`; nếu dùng direct SDK, xác nhận lại compatibility với targetSdk 36 và API hiện có trước khi nâng).
- Firebase BoM `34.5.0` trong bootstrap — **cần xem xét nâng lên `35.3.0`** (bản mới nhất kiểm tra ngày 2026-12-23, Remote Config `24.0.2` sửa lỗi realtime backoff; Analytics `24.0.0`; plugin `4.6.0`) khi triển khai Phase 3, sau khi xác nhận build/test.
- JUnit `4.13.2`.

### Cần bổ sung ở Phase 1–3 (kiểm tra compatibility trước khi thêm)
- Hilt (`com.google.dagger:hilt-android` + KSP `hilt-compiler`; version khớp Kotlin 2.1.0 — xác minh từ Maven metadata/cache trước khi chốt).
- Room (`androidx.room:room-runtime`, `room-ktx`, KSP `room-compiler`).
- DataStore Preferences (`androidx.datastore:datastore-preferences`).
- Lifecycle ViewModel Compose, Navigation Compose, Activity Compose, Coroutines Android/Test.
- Compose UI Test, Espresso, Hilt testing nếu viết UI/instrumentation tests.

> Không đưa version cụ thể chưa kiểm tra vào code. Khi thêm, ghi lại version + lý do vào commit và tài liệu này. Ưu tiên version ổn định tương thích với AGP 8.7.3/Kotlin 2.1.0 đã có trong cache Gradle local để tránh tải lỗi.

## 11. Error handling & resilience

- Domain trả `Result<T>` hoặc exception có kiểu; repository map lỗi Room/IO thành lỗi domain; ViewModel hiển thị thông báo thân thiện, không lộ stack trace.
- Firebase/Ads lỗi: fallback default, không crash, không chặn UI.
- Process death: state quan trọng nằm trong Room/DataStore; `rememberSaveable` cho state UI tạm (dialog, tab).
- Database: export schema (`room.schemaLocation`) để chuẩn bị migration; ở P0 chỉ có version 1, viết migration khi đổi schema.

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
