# Progress — HabitFlow

Cập nhật lần cuối: 2026-12-23 (Phase 1) · Người cập nhật: Lead Orchestrator (Qoder)

## 1. Trạng thái tổng quan

| Phase | Trạng thái | Ghi chú |
|---|---|---|
| Phase 0 — Initialization | **DONE — PO đã duyệt** | Đã tạo tài liệu, AI workflow/skills, kiểm tra môi trường, commit docs; xem §2–§4 |
| Phase 1 — Foundation & Domain | **DONE — chờ PO phê duyệt** | Build/test/lint xanh; 55 unit test + 6 androidTest pass; APK debug + smoke launch trên emulator; xem §9–§14 |
| Phase 2 — Core UX | NOT_STARTED | Chờ PO duyệt Phase 1 |
| Phase 3 — Monetization & Firebase | NOT_STARTED | Blocker: Firebase config, ad accounts (một phần) |
| Phase 4 — QA & Hardening | NOT_STARTED | |
| Phase 5 — Release & Submission | NOT_STARTED | Chờ PO duyệt push/nộp |

**Gate hiện tại:** chờ Product Owner phê duyệt báo cáo Phase 1 trước khi bắt đầu Phase 2. Phase 2 có thể gộp gate với Phase 3 nếu PO đồng ý (theo `IMPLEMENTATION_PLAN.md`).

## 2. Kết quả kiểm tra môi trường (2026-12-23, thực tế đã chạy)

| Hạng mục | Kết quả | Ghi chú |
|---|---|---|
| OS | Windows 10.0.26300 x64, Git Bash | |
| Workspace | `D:\MIDAS-HabitFlow` | Có PDF đề bài, `.tools/` (pypdf), `Android-AI-App-Factory-v2.0/` |
| Git | `2.40.0.windows.1`; repo đã có, branch `main` | Ban đầu chưa init; hiện có commit `3fc86c2` (bootstrap) và file chưa track (xem §5) |
| Git identity | `tienhx <tienhx@wavez.vn>` (global) | Không sửa config |
| GitHub CLI | `gh` đã đăng nhập `hoangxuantien0511-dot` (scopes: gist, read:org, repo, workflow) | **Chưa** tạo/push repo nào |
| Java trên PATH | Java 11.0.2 | **Không dùng** để build Android |
| JDK 17 (`JAVA_HOME`) | Temurin 17.0.21.1 (`C:\Users\tienh\scoop\apps\temurin17-jdk\current`) | Hoạt động; dùng cho Gradle |
| Gradle | Không có trên PATH | Repo đã có wrapper `gradle-8.11.1-bin` (`./gradlew`) |
| Android SDK | `ANDROID_HOME=C:\Users\tienh\AppData\Local\Android\Sdk` | Platforms 28,31,33–37.1; build-tools 30–36; cmdline-tools latest |
| adb | 37.0.1 (`$ANDROID_HOME/platform-tools/adb.exe`) | Emulator `emulator-5554` đang online (Pixel_4, API 37 Play Store, AEHD usable) |
| Android Studio | JBR lỗi (`jvm.cfg`); không phụ thuộc | Dùng CLI |
| Python / Node / npm | 3.15.2 / v26.14.0 / 11.21.3 | Chỉ dùng phụ trợ |
| `firebase` / `gcloud` CLI | Không có | Không thể tự tạo Firebase project |
| `jq`, `kotlinc`, `scrcpy` | Không có | Không ảnh hưởng critical path |
| Dung lượng D: | ~117 GB trống | Đủ |

## 3. Bằng chứng Phase 0 đã thực hiện

- **Đọc đề bài:** đọc PDF trực quan + trích xuất text bằng pypdf; yêu cầu được map trong `docs/REQUIREMENTS.md`.
- **Nghiên cứu tài liệu chính thức (2026-12-23):**
  - GMA Next-Gen: quick start, ad-preloading, interstitial, test-ads, mediation, adapter Meta/Pangle/Unity/AppLovin — đã xác nhận `ads-mobile-sdk:1.7.0`, API `InterstitialAdPreloader.start/pollAd`, test IDs, điều kiện mediation (exclude legacy SDK, chờ init).
  - Firebase: BoM `35.3.0`, Analytics `24.0.0`, Remote Config `24.0.2`, plugin `4.6.0`; API `Firebase.remoteConfig`, `Firebase.analytics`, `setDefaultsAsync`, `fetchAndActivate`, `logEvent`.
  - Link nguồn ghi trong `README.md`, `docs/ARCHITECTURE.md`, `docs/MONETIZATION.md`, `docs/ANALYTICS.md`.
- **AI agent capability:**
  - Qoder Desktop hiện có subagent built-in: `Explore`, `Plan`, `general-purpose`; **không có custom subagent theo role**.
  - Đã tạo 10 project skills tại `.qoder/skills/<role>/SKILL.md`; Qoder đã nhận diện cả 10 skill ngay trong phiên (hiển thị trong danh sách skill khả dụng). Không tuyên bố đã tạo subagent riêng.
- **Git:**
  - `git init -b main` (re-init trên repo đã tồn tại, không đổi lịch sử); commit `3fc86c2` "Bootstrap Kotlin Compose app with optional Firebase configuration" đã có sẵn trong workspace.
  - Các file Phase 0 được commit ở bước tiếp theo (xem `git log`); không chứa secret.
- **Trạng thái hiện tại của repo:**
  - Có sẵn từ trước/tiến trình khác: `.gitignore`, `app/build.gradle`, `AndroidManifest.xml`, wrapper, `gradle.properties`, `settings.gradle`, `app/src/main/java/com/midas/habitflow/Home.kt`, `LaunchAds.kt`, thư mục `factory/`, log emulator.
  - `build.log` (có sẵn) ghi `BUILD SUCCESSFUL` cho task `:wrapper`, `:preBuild`, `:checkDebugAarMetadata` — **chưa phải full app build** (chưa compile Kotlin/assemble APK).
  - `Home.kt`/`LaunchAds.kt` đang untracked tại thời điểm kiểm tra; không bị sửa/xóa bởi Phase 0 này. Cần PO/lập trình viên xác nhận đây là code đang phát triển tiếp hay bản nháp cần rà soát.
- **Kiểm chứng chưa chạy (trung thực):**
  - Chưa chạy `./gradlew assembleDebug` full app trong Phase 0 (sẽ chạy ở Phase 1).
  - Chưa chạy unit/integration/UI test sản phẩm (chưa có code Phase 1).
  - Chưa có `google-services.json`, chưa kiểm chứng Firebase thật/Remote Config/Analytics trên project thật.
  - Chưa kiểm chứng interstitial thực tế trên thiết bị trong Phase 0 (mới xác nhận API/tài liệu; code bootstrap `LaunchAds.kt` có sẵn nhưng chưa có bằng chứng chạy).

## 4. File đã tạo trong Phase 0

**Gốc repo:**
- `AGENTS.md` — hướng dẫn AI agent, roles, phase gates, quy tắc bất biến, build.
- `README.md` — tổng quan, tài liệu, yêu cầu môi trường, build instructions, bảo mật, nguồn.
- `.qoder/skills/` — 10 skill:
  `lead-orchestrator`, `market-product`, `ui-ux-design`, `android-architecture`, `android-developer`, `monetization`, `firebase-analytics`, `qa-testing`, `security-review`, `release`.

**Tài liệu (`docs/`):**
- `REQUIREMENTS.md`, `PRODUCT_STRATEGY.md`, `MARKET_RESEARCH.md`, `PRD.md`, `UI_UX.md`, `ARCHITECTURE.md`, `TIMEZONE_STRATEGY.md`, `MONETIZATION.md`, `ANALYTICS.md`, `AB_TESTING.md`, `TEST_PLAN.md`, `IMPLEMENTATION_PLAN.md`, `PROGRESS.md` (file này).

**Có sẵn (không tạo bởi Phase 0):** `.gitignore`, `app/`, `gradle/`, `gradlew*`, `settings.gradle`, `gradle.properties`, `factory/`, PDF, `.tools/`, `Android-AI-App-Factory-v2.0/`. `.gitignore` đã cover `.tools/`, `Android-AI-App-Factory-v2.0/`, `*.pdf`, build, `.gradle`, `google-services.json`, keystore, log.

## 5. Điểm bất thường phát hiện trong workspace

- Khi bắt đầu ghi Phase 0, workspace đã có repo Git với commit bootstrap và các file đang phát triển (`Home.kt`, `LaunchAds.kt`, `factory/`, emulator đang chạy). Các file này **không được tạo bởi phiên hiện tại** (có thể từ phiên/tiến trình song song). Đã kiểm tra và **không ghi đè, không xóa**.
- `factory/` chứa payload của Android-AI-App-Factory v2.0 (Codex workflow) và trạng thái `M0 NOT_STARTED`; không được dùng làm nguồn yêu cầu cho repo này (nguồn là PDF + brief PO). Cần PO quyết định giữ/loại bỏ khỏi repo trước khi nộp.
- `app/build.gradle` hiện dùng Firebase BoM `34.5.0`, Unity Ads `4.16.2`, minSdk 26; cần rà soát/nâng khi triển khai Phase 3 (xem `docs/ARCHITECTURE.md` §10).

## 6. Rủi ro & blocker

| Mức | Vấn đề | Ảnh hưởng | Đề xuất / cần PO |
|---|---|---|---|
| Cao | Không có Firebase project/`google-services.json` | Không kiểm chứng được Remote Config/Analytics thật; không thể bật/tắt từ xa thực tế; không thể cấp quyền View cho evaluator | PO tạo project (hoặc cho phép dùng tài khoản ứng viên), gửi `google-services.json` an toàn; xác nhận ai cấp quyền View |
| Cao | Không có tài khoản/ad unit cho mạng quảng cáo thứ hai | Không chứng minh được fill đa mạng thật; chỉ chứng minh kiến trúc + fallback + test ads Google | PO cung cấp account/ID (AdMob mediation hoặc Unity) hoặc chấp nhận test IDs + ghi rõ giới hạn |
| Trung bình | JDK 11 trên PATH, Android Studio JBR lỗi | Build dễ fail nếu không set `JAVA_HOME` | Luôn set `JAVA_HOME` JDK 17; build script/README đã ghi; không commit `local.properties` |
| Trung bình | Deadline 3 ngày, nhiều hạng mục | Nguy cơ thiếu test/hoàn thiện UI | Bám critical path; cắt P1 trước; báo cáo trung thực phần chưa làm |
| Trung bình | File/hạng mục có sẵn từ tiến trình khác | Có thể xung đột code/thiết kế | PO xác nhận; review code hiện có trước khi tiếp tục; không xóa mù |
| Thấp | Emulator có thể chậm/no-fill ad | Test ads không hiện ngay | Dùng timeout + retry, ghi log; thử lại/thiết bị thật |
| Thấp | Chưa có `gh` push/repo đích | Không nộp được link GitHub nếu chờ sát deadline | PO chốt repo + quyền trước cuối ngày 25/12 |

## 7. Việc cần PO quyết định để bắt đầu Phase 1

1. **Phê duyệt Phase 0** và cho phép bắt đầu Phase 1.
2. **Firebase:** ai tạo project, kênh gửi `google-services.json` (không commit), thông tin app package `com.midas.habitflow`; có bật Firebase Analytics ngay không.
3. **Ads:** có tài khoản/ID thật cho mạng thứ hai không, hay chấp nhận test IDs + kiến trúc router.
4. **GitHub:** repo đích/public/private, dùng tài khoản `hoangxuantien0511-dot` hay tài khoản khác.
5. **Xác nhận sản phẩm:** tên `HabitFlow`, package `com.midas.habitflow`, có muốn P1 nào trong 3 ngày không.
6. **Xử lý trạng thái hiện có:** xác nhận `Home.kt`/`LaunchAds.kt`/`factory/` là công việc cần tiếp tục hay bản nháp; có muốn giữ `factory/` trong repo nộp bài không.

## 8. Bước tiếp theo (sau khi PO duyệt)

- Phase 1: thêm dependency, skeleton, theme, Room/DataStore/Hilt, `StreakCalculator` + tests; build + test có bằng chứng.
- Phase 2: hoàn thiện UI flow; chạy emulator.
- Báo cáo tại gate Phase 2 để xin duyệt Phase 3.

---

## 9. Phase 1 — Foundation & Domain (2026-12-23)

**Trạng thái:** DONE — chờ PO phê duyệt. Không sửa/xóa `Home.kt`, `LaunchAds.kt`, `factory/` (vẫn untracked, không commit).

### 9.1 Đã làm

- **Build config (`app/build.gradle`):** AGP `8.13.2` + Gradle `8.14`, compileSdk/targetSdk `37` (yêu cầu của PO, 2026-12-23; cần AGP ≥ 8.9 vì API 37 chỉ có platform minor `android-37.0`); thêm Compose plugin `2.1.0`, KSP `2.1.0-1.0.29`, Hilt `2.54` (+ `hilt-navigation-compose:1.2.0`), Room `2.6.1` + KSP + export schema, DataStore `1.1.1`, Lifecycle `2.8.7`, Navigation `2.8.5`, Activity Compose `1.9.3`, Coroutines Android `1.9.0`; giữ GMA Next-Gen `1.7.0`, Unity Ads `4.16.2`, Firebase BoM `34.5.0` (xem xét nâng ở Phase 3), google-services plugin `4.4.4` chỉ apply khi có `app/google-services.json`; androidTest: ext:junit `1.3.0`, runner `1.7.0`, core `1.7.0`, espresso `3.7.0`, room-ktx, coroutines-android, datastore-preferences. Sau khi nâng: `assembleDebug`, `testDebugUnitTest` (55 pass), `lintDebug` (0 error/30 warning), `connectedDebugAndroidTest` (6 pass) đều xanh; merged manifest `targetSdkVersion="37"`.
- **Skeleton & DI:** `HabitFlowApp` (`@HiltAndroidApp`, khai báo trong `AndroidManifest.xml`), `MainActivity` (`@AndroidEntryPoint`, edge-to-edge, placeholder hiển thị ngày theo `TimeProvider.observeToday()`), `di/AppModule` + `di/DatabaseModule` (bind singleton interface → implementation; DataStore `user_prefs`).
- **Theme (`core/designsystem/Theme.kt`):** light/dark colors + typography theo `docs/UI_UX.md`.
- **Time (`core/time`):** `TimeProvider`/`TodaySnapshot`; `AndroidTimeProvider` với `callbackFlow`: broadcast `ACTION_TIMEZONE_CHANGED`/`ACTION_DATE_CHANGED`/`ACTION_TIME_CHANGED` (API 33+ dùng `RECEIVER_NOT_EXPORTED`), `ProcessLifecycleOwner` ON_START, midnight ticker theo `ZonedDateTime`, emit snapshot ban đầu; `FakeTimeProvider` cho test.
- **Domain model & repository interface:** `Habit`, `CheckIn`, `BridgeDay`, `ZoneObservation`, `StreakSummary`, `DayStatus`, `DayState`, `HabitWithProgress`, `AppFlags` (đủ 18 key/default theo `docs/ANALYTICS.md`); `HabitRepository`, `CheckInRepository`, `BridgeRepository`, `ClockStateRepository`, `PaywallRepository`, `FeatureFlagRepository`, `AnalyticsTracker`.
- **Streak engine:** `StreakCalculator` (current/best/summary/last7Days), `TravelReconciler` (bridge theo `projectedPrevDate`, `MAX_BRIDGE_DAYS=2`, westbound không bridge).
- **Data:** Room v1 (`habits`, `check_ins` unique `(habitId, localDate)` + FK CASCADE, `calendar_bridges` unique `(localDate, reason)`, `zone_observations` singleton id=1) + DAO + mappers + Room repositories; `DataStorePaywallRepository`; `LocalFeatureFlagRepository`; `LogcatAnalyticsTracker`; schema export `app/schemas/com.midas.habitflow.data.local.HabitFlowDatabase/1.json`.
- **Use cases:** `ReconcileClockUseCase`, `ObserveTodayHabitsUseCase`, `CreateHabitUseCase` (validate trim/blank/40 ký tự/trùng không phân biệt hoa thường/bỏ qua habit archived; free limit theo `AppFlags` + premium/paywall disabled; analytics `habit_created`/`habit_create_failed`), `ToggleCheckInUseCase` (`toggle`, `checkIn` idempotent, `undo` idempotent; reconcile trước khi ghi; analytics `habit_checked_in`/`check_in_undone`), `PurchaseMockUseCase`, `ResetDemoUseCase`; Mutex cho create/toggle để tuần tự hóa.
- **Compatibility:** `HabitCompatibility.kt` (`typealias Habit`) để `Home.kt` có sẵn compile mà không sửa; sẽ refactor/xóa ở Phase 2.
- **Tests:** 55 unit test pure JUnit (fake repos + `runBlocking`), 6 androidTest (Room 5 + DataStore 1) trên emulator.

### 9.2 Bằng chứng kiểm chứng thực tế (2026-12-23, chạy trong phiên)

| Lệnh | Kết quả | Thời điểm/Ghi chú |
|---|---|---|
| `./gradlew compileDebugKotlin` | BUILD SUCCESSFUL | 1m 27s |
| `./gradlew testDebugUnitTest` | BUILD SUCCESSFUL — 55 tests, 0 failed | Sau khi sửa lỗi test/anchor (xem §10) |
| `./gradlew assembleDebug` | BUILD SUCCESSFUL — `app/build/outputs/apk/debug/app-debug.apk` 19,232,862 bytes | 1m 42s |
| `./gradlew connectedDebugAndroidTest` | BUILD SUCCESSFUL — 6 tests on Pixel_4(AVD) API 37 | Room 5 test + DataStore 1 test |
| `./gradlew lintDebug` | BUILD SUCCESSFUL — 0 error, 27 warning | Chủ yếu newer-version, thiếu app icon; report `app/build/reports/lint-results-debug.html` |
| `adb install -r` + `am start -W com.midas.habitflow/.MainActivity` | Status ok, COLD, TotalTime ~2405ms, topResumedActivity=MainActivity, không AndroidRuntime error | Ảnh `app/build/outputs/screenshots/phase1-main.png`: "HabitFlow", "Tiny wins, low guilt.", "Wednesday, Dec 23" |

**Phạm vi test đã cover:** `StreakCalculator` (TZ-02..05, TZ-10, TZ-11, TZ-12, TZ-17, bridge/today/7-day states), `TravelReconciler` (TZ-08, TZ-10, TZ-12, TZ-15, TZ-16, cap 2 ngày), `ReconcileClockUseCase` (idempotent, analytics), `ToggleCheckInUseCase` (TZ-01, TZ-06, TZ-07, TZ-08, TZ-09, TZ-10, TZ-11, lỗi repo), `CreateHabitUseCase` (11 case), `ObserveTodayHabitsUseCase` (TZ-18), `PaywallUseCases`, `LocalFeatureFlagRepositoryTest` (18 defaults + Logcat format), androidTest TZ-06/07/08/19/20 + cascade/unique/singleton + DataStore persistence/reset.

### 9.3 Chưa kiểm chứng / giới hạn (trung thực)

- Chưa tích hợp và chưa kiểm chứng Firebase thật (`google-services.json` chưa có); hiện bind `LocalFeatureFlagRepository` + `LogcatAnalyticsTracker`.
- Chưa kiểm chứng ads/interstitial/paywall UI (Phase 3); `LaunchAds.kt` có sẵn chưa được gọi từ `MainActivity` và chưa chạy thật.
- Chưa có UI flow thật (onboarding/home/create/check-in) — Phase 2; smoke hiện tại chỉ là placeholder Compose đọc ngày.
- TZ-13/14 (DST) mới đảm bảo ở logic `LocalDate` + TimeProvider, chưa có manual test đổi timezone/DST trên emulator (Phase 4).
- Chưa chạy `connectedDebugAndroidTest` với cấu hình Firebase thật; chưa test process death/manual matrix.
- Lint còn 27 warning không chặn build (newer-version, thiếu app icon).

### 9.4 Quyết định kỹ thuật & trade-off trong Phase 1

- **TZ-11 anchor fix:** pseudocode cũ ưu tiên `today in S` trước `today+1 in S` → trả 1 cho kịch bản check-in 12/03 Tokyo rồi về NY 11/03 và check-in 11/03, trái bảng §4.1 (kỳ vọng 2). Đã đảo ưu tiên `today+1` lên trước; TZ-10 vẫn 1; đã cập nhật `docs/TIMEZONE_STRATEGY.md` + test `StreakCalculatorTest.TZ-11`.
- **`checkIn`/`undo` idempotent:** `toggle` bấm lần 2 là undo (theo §6), nhưng use case tách thêm `checkIn` (đảm bảo đã check-in) / `undo` để đáp ứng TZ-07 và tránh tạo trùng; analytics chỉ log khi có thay đổi thực.
- **Không dùng `kotlinx-coroutines-test`/Mockito:** unit test dùng `runBlocking` + fake repo + `Flow.first()`; đơn giản, đủ kiểm chứng logic, tránh tải thêm dependency.
- **Dev fallback flags/analytics:** default là `LocalFeatureFlagRepository` (defaults/override) và `LogcatAnalyticsTracker`; Phase 3 sẽ thêm implementation Firebase chọn theo điều kiện có `google-services.json`, không giả lập Firebase thật.
- **Compatibility shim `HabitCompatibility.kt`:** giữ code `Home.kt` có sẵn compile mà không sửa; nợ kỹ thuật có chủ đích, xử lý ở Phase 2.
- **Không edit Home.kt/LaunchAds.kt/factory/:** tôn trọng kế hoạch, không xóa/ghi đè công việc có sẵn; chờ PO xác nhận hướng sử dụng.
- **Version selection:** chọn tổ hợp Hilt `2.54`, Room `2.6.1`, KSP `2.1.0-1.0.29`, DataStore `1.1.1`, Lifecycle `2.8.7` tương thích AGP `8.7.3`/Kotlin `2.1.0`, đã build/test xanh; chưa nâng Firebase BoM/Unity Ads cho đến Phase 3.

### 9.5 Rủi ro & đề xuất cho PO

- **Cần PO xác nhận `Home.kt`/`LaunchAds.kt`:** có tiếp tục phát triển/refactor vào Phase 2 (đề xuất: dùng domain model/use case mới, bỏ typealias) hay giữ nguyên bản nháp? Nếu PO muốn dùng `LaunchAds.kt` làm nền cho Phase 3, cần review API/version trước khi tích hợp.
- **Cần PO xác nhận `factory/`:** giữ trong repo hay loại trước khi nộp (hiện không commit, không ảnh hưởng build).
- **Firebase/ad accounts** vẫn là blocker Phase 3 (như §6); nên chốt sớm trong ngày 23–24/12.
- Đề xuất: **duyệt Phase 1 và cho phép bắt đầu Phase 2**, có thể gộp báo cáo gate Phase 2 với Phase 3 nếu thời gian gấp.

## 10. Lịch sử sửa lỗi đáng chú ý trong Phase 1

- `ObserveTodayHabitsUseCaseTest` thiếu `val` cho tham số constructor fixture → compile error; đã sửa.
- 4 unit test fail lần đầu: TZ-10/TZ-11 dùng `day(2)` thay vì `day(1)`; TZ-11 lộ lỗi thứ tự anchor (sửa implementation + docs); test `archived habit...` kỳ vọng `sortOrder=1` trong khi implementation tính theo active habits (kết quả đúng là 0, đã sửa test).

## 11. File Phase 1 chính

- Sửa: `app/build.gradle`, `app/src/main/AndroidManifest.xml`, `docs/TIMEZONE_STRATEGY.md`, `docs/ARCHITECTURE.md`, `docs/IMPLEMENTATION_PLAN.md`, `docs/PROGRESS.md`, `AGENTS.md`.
- Thêm: `app/src/main/java/com/midas/habitflow/{HabitFlowApp,MainActivity,HabitCompatibility}.kt`, `core/{designsystem,time}`, `domain/{model,repository,streak,usecase}`, `data/{local,prefs,repository,firebase}`, `di/`; `app/schemas/.../1.json`; `app/src/test/...` (11 file); `app/src/androidTest/...` (2 file).
- Không commit: `Home.kt`, `LaunchAds.kt`, `factory/`, build output, screenshot (trong `app/build/` đã gitignore).

## 12. Phase 2 — Core UX (DONE 2026-12-23, chờ PO phê duyệt trước Phase 3)

### 12.1 Đã làm

- **Navigation root (`navigation/HabitFlowRoot.kt`, `AppViewModel.kt`):** đọc `UserPreferencesRepository.onboardingCompleted`; `null` → màn chờ, `false` → `OnboardingScreen`, `true` → `MainScaffold` (NavHost `home`, `insights`, `settings`, `habit/{habitId}`, `paywall/{placement}`; bottom `NavigationBar` Today/Insights/Settings chỉ hiện ở top-level).
- **Preferences:** thêm `UserPreferencesRepository` + `DataStoreUserPreferencesRepository` (key `onboarding_completed`, mặc định `false`), bind singleton trong `di/AppModule`.
- **Use case quản lý habit (`domain/usecase/ManageHabitUseCases.kt`):** `ArchiveHabitUseCase` (set `archivedAt`, log `habit_archived`), `DeleteHabitUseCase` (log `habit_deleted`), `RenameHabitUseCase` (validate trim/blank/40 ký tự/trùng case-insensitive giữa habit active, cho phép giữ nguyên tên của chính nó, bỏ qua habit archived, map lỗi `NOT_FOUND`/`STORAGE_ERROR`, Mutex).
- **Onboarding (`feature/onboarding`):** 3 bước (goal → habits quick pick/custom → ready), Skip mọi bước, Back/Continue, progress dots, preselected "Drink water", giới hạn theo `freeHabitLimit`, lưu `onboardingCompleted`, analytics `onboarding_started`/`onboarding_step_viewed`/`onboarding_goal_selected`/`onboarding_skipped`/`onboarding_completed` (không log tên habit custom). `restartIfFinished()` reset session khi quay lại onboarding sau "Reset onboarding".
- **Home (`feature/home`):** header ngày `EEEE, MMM d` + Today + Try Pro/Pro demo, progress card `DAILY GOAL` (sunrise Canvas), last 7 days strip, danh sách habit với toggle one-tap + "N-day streak" + mini 7-day strip + menu View details/Archive/Delete, empty state "What's one small win?", CTA "New habit" (56dp), dialog tạo habit (≤40 ký tự, quick picks, validate trùng/rỗng, lỗi free limit mở paywall placement `habit_limit`), snackbar phản hồi.
- **Habit detail (`feature/habitdetail`):** stats Current/Best/Total, lịch tháng (điều hướng tháng, ngày đã check-in/bridge/hôm nay, contentDescription), toggle check-in hôm nay/undo, banner travel day, rename dialog (map lỗi), archive, delete có confirm "permanently deleted", xử lý habit không tồn tại.
- **Insights (`feature/insights`):** empty state khi chưa có check-in; completion rate 7 ngày, tổng check-in, top habit, biểu đồ 7 ngày (done/total từng ngày).
- **Settings (`feature/settings`):** plan card Free / Pro demo + Go Pro/Manage plan → paywall placement `settings`; About (Privacy/Terms dialog, Version); Developer (chỉ debug build): flags hiện tại, Refresh remote config, Reset onboarding, Reset demo entitlement.
- **Paywall mock cơ bản (`feature/paywall`):** HabitFlow Pro, benefits, Annual (`$29.99/year`, "Best value")/Weekly (`$4.99/week`) lấy từ flags, chọn plan, Simulate purchase (loader 350ms → `PurchaseMockUseCase`), Restore (mock message), Not now/Close/Back đều log `paywall_dismissed` với `dismiss_method`; note "Demo only. No payment or subscription."; analytics `paywall_viewed`, `paywall_plan_selected`, `purchase_mock_started` (completed nằm trong use case).
- **Theme:** bổ sung `secondaryContainer`/`surfaceContainer*` cho light/dark để chip/nav/dialog đúng bảng màu xanh (không còn tím mặc định M3).

### 12.2 Bằng chứng kiểm chứng (2026-12-23, chạy trong phiên)

| Lệnh / kiểm tra | Kết quả |
|---|---|
| `./gradlew assembleDebug` | BUILD SUCCESSFUL — `app/build/outputs/apk/debug/app-debug.apk` |
| `./gradlew testDebugUnitTest` | 62 tests, 0 failed (55 Phase 1 + 7 `ManageHabitUseCasesTest`) |
| `./gradlew connectedDebugAndroidTest` | 7 tests on Pixel_4 (API 37), 0 failed (6 Phase 1 + `DataStoreUserPreferencesRepositoryTest`) |
| `./gradlew lintDebug` | 0 errors, 30 warnings |
| Manual trên `emulator-5554` (fresh data) | Onboarding 3 bước (goal → quick pick + custom "Meditate" → ready → Start my streak) → Home 3 habit; check-in "Drink water" (1/3, "Keep going!", 1-day streak, dot hôm nay); Habit detail (stats, lịch tháng, check-in/undo, sửa tên "Hydrate", lỗi trùng "Already on your list."); tạo habit thứ 4 khi Free → mở paywall `habit_limit`; chọn Weekly + Restore message + Simulate purchase → về Home "Pro demo"; tạo habit thứ 4 thành công; Insights (3%, 1 total, top habit, biểu đồ 7 ngày; empty state khi chưa có check-in); Settings (Pro/Free plan, Go Pro → paywall → Not now, Reset demo entitlement, Reset onboarding → onboarding bước 0 → Skip về Home); archive từ home/detail; delete có confirm → snackbar "Habit deleted"; empty Home "What's one small win?"; dark mode Home hiển thị đúng. |

### 12.3 Lỗi phát hiện & đã sửa khi test

- **Onboarding bị kẹt sau "Reset onboarding":** `OnboardingViewModel` Activity-scoped bị reuse (còn bước Ready, `submitting=true`, Skip không phản hồi). Đã thêm `restartIfFinished()` gọi từ `LaunchedEffect(Unit)` trong `OnboardingScreen` + reset `submitting=false`; đã test lại: Reset onboarding → bước 0 → Skip về Home OK.
- **Thử nghiệm custom `ViewModelStoreOwner` cho onboarding bị crash** (`Cannot create an instance of OnboardingViewModel` do thiếu Hilt creation extras) → đã revert, dùng cách `restartIfFinished()` đơn giản hơn.
- **Theme mặc định M3 tím** ở chip/nav/dialog → bổ sung token màu trong `Theme.kt`.

### 12.4 Chưa kiểm chứng / giới hạn

- Chưa viết Compose UI test tự động (chỉ test thủ công qua adb + dump UI); sẽ bổ sung ở Phase 4.
- Mock paywall mới ở mức cơ bản; chưa có interstitial/ads, chưa log event Firebase thật (Phase 3), chưa có UI test cho paywall/rotation/process death.
- Chưa test timezone/bay trên UI (Phase 4); streak engine đã có unit tests từ Phase 1.
- Chưa test accessibility (TalkBack/font scale) và tablet layout (Phase 4).

### 12.5 Quyết định & nợ kỹ thuật

- **Đưa mock paywall UI cơ bản vào Phase 2** thay vì placeholder: cần cho free limit (US-08) và nút Go Pro ở Settings; Phase 3 sẽ hoàn thiện entry points, ads, Remote Config/Analytics thật.
- **Không đụng `Home.kt`, `LaunchAds.kt`, `factory/`:** vẫn giữ nguyên untracked; UI mới nằm trong `feature/home/HomeScreen.kt` (kế thừa tinh thần bản nháp). Cần PO chốt xử lý các file này.
- **`habit_limit`:** khi `CreateHabitUseCase` trả `FREE_LIMIT`, dialog đóng và điều hướng `paywall/habit_limit`; `consumePaywallPlacement()` đảm bảo chỉ mở một lần.

## 13. Phase 3 — Monetization & Firebase (DONE 2026-12-23, chờ PO phê duyệt trước Phase 4)

### 13.1 Đã làm

- **Preferences (`UserPreferencesDataStore`, `UserPreferencesRepository`):** thêm `paywall_soft_prompt_shown` (bool) và `last_interstitial_shown_at` (long epoch ms) + setter tương ứng; fake test cập nhật theo.
- **Remote Config (`data/firebase/RemoteConfigFlags.kt`, `FirebaseFeatureFlagRepository.kt`, `res/xml/remote_config_defaults.xml`):** parse đủ 18 key trong `docs/ANALYTICS.md` với clamp an toàn (`interstitial_open_min_interval_sec >= 0`, `interstitial_preload_buffer_size` 1..5, `free_habit_limit >= 1`, `paywall_soft_prompt_after_checkins >= 0`); giá trị thiếu/sai fallback về `AppFlags.defaults`. `FirebaseFeatureFlagRepository`: `setDefaultsAsync`, `fetchAndActivate`, cập nhật `flags` StateFlow khi thành công, log `remote_config_fetched` / `remote_config_fetch_failed`; fetch interval 60s (debug) / 3600s (release).
- **Analytics (`FirebaseAnalyticsTracker`, `CompositeAnalyticsTracker`, `LogcatAnalyticsTracker`):** khi có Firebase → ghi cả Logcat + Firebase; không có → chỉ Logcat (dev fallback). `di/AppModule` chọn implementation theo `BuildConfig.FIREBASE_ENABLED` + `FirebaseApp.getApps()`; không giả lập Firebase.
- **App lifecycle analytics (`AppViewModel`):** log `app_open(cold_start=true, premium_status, experiment_variant)` và set user properties `premium_status`, `onboarding_completed`, `experiment_variant` (cập nhật theo flow).
- **Onboarding offer + A/B paywall (`AppViewModel`, `HabitFlowRoot`, `PaywallViewModel`):** khi `onboardingCompleted` chuyển false→true và `paywall_enabled && paywall_show_onboarding_offer && !premium` → log `experiment_exposure(experiment=onboarding_offer, variant=enabled, placement=onboarding_offer)` và mở `paywall/onboarding_offer`. Paywall init log `paywall_viewed` + `experiment_exposure(experiment=paywall_plans, variant, placement)`; `paywall_experiment_variant=weekly_first` → chọn Weekly mặc định; đóng paywall lúc đang `processing` → cancel job + log `purchase_mock_cancelled(plan_id, placement)`.
- **Soft prompt (`EvaluateSoftPromptUseCase`, `HomeViewModel`):** sau check-in thành công, nếu `paywall_soft_prompt_after_checkins > 0`, `paywall_enabled`, không premium, chưa từng hiện, tổng check-in ≥ ngưỡng → lưu `paywall_soft_prompt_shown=true`, log `experiment_exposure(experiment=soft_prompt_after_checkins, variant=<ngưỡng>, placement=soft_prompt)`, mở paywall placement `soft_prompt`.
- **Ads (`ads/AdEnvironment.kt`, `InterstitialAdSource.kt`, `GmaInterstitialSource.kt`, `UnityInterstitialSource.kt`, `AdNetworkRouter.kt`, `LaunchAdCoordinator.kt`; `MainActivity`):**
  - `MainActivity.onCreate` gọi `launchAdCoordinator.triggerOnce(this, lifecycleScope)` — một lần mỗi process, không chặn UI.
  - `LaunchAdCoordinator` kiểm tra lần lượt: premium/`paywall_enabled=false`, `ads_enabled`/`interstitial_open_enabled`, first launch, frequency cap, offline, Activity RESUMED; router chọn network theo `ad_network_priority` (bỏ qua network chưa cấu hình); ngân sách 4500ms cho toàn bộ init+preload+fallback; fallback khi load fail/timeout/show fail; lưu `last_interstitial_shown_at` khi `Dismissed`; log đủ `network_selected`, `ad_requested`, `ad_loaded`, `ad_impression`, `ad_clicked`, `ad_failed`, `ad_dismissed`, `ad_skipped`.
  - `GmaInterstitialSource`: `MobileAds.initialize` background thread + chờ callback; `InterstitialAdPreloader.start/pollAd/destroy`; không gọi preloader API trong `PreloadCallback` (post main handler); test ID AdMob; `unitId` lấy từ flag, trống → test ID.
  - `UnityInterstitialSource`: direct Unity Ads 4.16.2, chỉ `isConfigured` khi có `unity_game_id` (hoặc Gradle property `unityGameId`, mặc định trống); placement `Interstitial_Android`; test mode debug.
- **Settings:** debug section thêm dòng Firebase (`Configured` / `Dev fallback (local flags)`); thông báo refresh phân biệt Firebase/local/fail.
- **Build (`app/build.gradle`):** google-services plugin `4.6.0`; `BuildConfig.FIREBASE_ENABLED = file('google-services.json').exists()`; BoM giữ `34.5.0` (35.3.0 fail do Kotlin metadata 2.4.0 ≠ Kotlin 2.1.0); thêm `kotlinx-coroutines-test:1.9.0` (test).

### 13.2 Bằng chứng kiểm chứng (2026-12-23, chạy trong phiên)

| Lệnh / kiểm tra | Kết quả |
|---|---|
| `./gradlew testDebugUnitTest` | 88 tests, 0 failed (62 cũ + `RemoteConfigFlagsTest` 4, `AdNetworkRouterTest` 4, `LaunchAdCoordinatorTest` 13, `EvaluateSoftPromptUseCaseTest` 5) |
| `./gradlew connectedDebugAndroidTest` | 8 tests on Pixel_4 (API 37), 0 failed (7 cũ + `DataStoreUserPreferencesRepositoryTest` round-trip prefs mới) |
| `./gradlew lintDebug` | 0 errors, 31 warnings |
| `./gradlew assembleDebug` | BUILD SUCCESSFUL — `app/build/outputs/apk/debug/app-debug.apk` |
| Manual `emulator-5554` (fresh data) | Launch đầu: `ad_skipped(reason=first_launch)` + `app_open`, onboarding, Home không có ad. Cold launch lần 2: `network_selected(admob, fallback_attempt=0)` → `ad_requested` → `ad_loaded(latency_ms=3585)` → `ad_impression` → hiển thị AdMob test interstitial ("This is an interstitial test ad.") → đóng → `ad_dismissed(shown_duration_ms=17546)`. Warm resume (Home → về app): không có ad/không log thêm. Paywall từ "Try Pro": `paywall_viewed` + `experiment_exposure(paywall_plans, control)`; Simulate purchase rồi Back ngay: `purchase_mock_started` + `purchase_mock_cancelled` + `paywall_dismissed(back)`; Simulate purchase hoàn tất: `purchase_mock_completed`, Home "Pro demo", cold launch → `ad_skipped(premium)`, `app_open(premium_status=pro_mock)`. Reset demo entitlement → Free; airplane mode → cold launch `ad_skipped(offline)` không crash. Settings debug: Firebase "Dev fallback (local flags)", Refresh remote config → "Config refreshed. Using local defaults (Firebase not configured in this build)." |

### 13.3 Quan sát / lỗi / quyết định

- **BoM 35.3.0 fail build:** `play-services-measurement-api/impl-24.0.0` compiled with Kotlin metadata 2.4.0 vs Kotlin 2.1.0 → giữ BoM 34.5.0 + plugin 4.6.0; ghi rõ trade-off ở `docs/ANALYTICS.md`.
- **First cold launch on slow emulator timed out ở 4500ms:** init GMA + preload mất ~6s nên `ad_failed(timeout)` + `ad_skipped(timeout)`, app vẫn vào bình thường; cold launch kế tiếp load 3585ms và show OK. Giữ ngân sách 4.5s theo `docs/MONETIZATION.md`; đây là hành vi đúng thiết kế (fail-open), không phải crash.
- **Skip reasons mở rộng:** thêm `first_launch`, `frequency_cap` vào `ad_skipped` (đã cập nhật `docs/ANALYTICS.md`); `paywall_enabled=false` log reason `premium` vì Pro mở khóa toàn bộ.
- **Không đụng `Home.kt`, `LaunchAds.kt`, `factory/`** — vẫn untracked, không commit.

### 13.4 Chưa kiểm chứng / giới hạn

- **Firebase thật** (Remote Config fetch/activate, Analytics trên GA4/Firebase Console) chưa chạy được vì repo không có `app/google-services.json`; code compile và fallback được kiểm chứng, nhưng luồng Firebase thật chưa chạy trong phiên.
- **Soft prompt** (`paywall_soft_prompt_after_checkins` mặc định 0), **onboarding offer** (`paywall_show_onboarding_offer` mặc định false), **A/B weekly_first** (`paywall_experiment_variant` mặc định control), **frequency cap** (`interstitial_open_min_interval_sec` mặc định 0) chưa bật trên UI vì local defaults tắt; logic đã có unit test nhưng chưa verify end-to-end qua UI (chưa có dev override flag trên UI).
- **Unity Ads fill** chưa kiểm chứng thật: chưa có game ID; `isConfigured=false` nên router bỏ qua; fallback Admob→Unity chỉ được chứng minh bằng unit test với fake source.
- **Mediation adapter ngoài Google** chưa thêm (cần account/ad unit/mediation group thật).
- **Compose UI test tự động** cho ads/paywall vẫn để Phase 4 (hiện kiểm chứng thủ công qua adb + dump UI + screenshot).
