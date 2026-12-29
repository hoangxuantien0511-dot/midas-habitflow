# Progress — HabitFlow

Cập nhật lần cuối: 2026-12-29 (Language screen compact + APK mới + tài liệu phỏng vấn Round 3; build/APK 2026-12-25) · Người cập nhật: Lead Orchestrator (Qoder)

## 1. Trạng thái tổng quan

| Phase | Trạng thái | Ghi chú |
|---|---|---|
| Phase 0 — Initialization | **DONE — PO đã duyệt** | Đã tạo tài liệu, AI workflow/skills, kiểm tra môi trường, commit docs; xem §2–§4 |
| Phase 1 — Foundation & Domain | **DONE — PO đã duyệt** | Domain model, streak engine timezone-safe, unit tests; xem §9–§14 |
| Phase 2 — Core UX | **DONE — PO đã duyệt** | Onboarding, Home, create/edit/archive, check-in, habit detail, Insights, Settings, mock paywall UI; xem §12 |
| Phase 3 — Monetization & Firebase | **DONE — PO đã duyệt** | GMA Next-Gen Preloading interstitial, multi-network router, mock paywall, Remote Config + Analytics + dev fallback; **Firebase thật kiểm chứng 2026-12-24** (§28) |
| Phase 4 — QA & Hardening | **DONE — PO đã duyệt** | Unit/UI/manual matrix, timezone/offline/dark/font 200%/accessibility; xem §14 |
| Phase 5 — Release & Submission | **GitHub public DONE — còn Firebase Viewer + email** | Repo public https://github.com/hoangxuantien0511-dot/midas-habitflow (nhánh `main`; commit code/APK mới nhất `c4ebd49`, §32; lịch sử push bắt đầu §29); APK + checksum + README + product notes + secret scan + Firebase thật xong; **chưa cấp Firebase Viewer cho evaluator, chưa gửi email nộp bài** |

**Gate hiện tại:** P5.4 mới xong phần push GitHub public; còn chờ PO cung cấp email Google của evaluator để cấp quyền Firebase Viewer và duyệt nội dung email + gửi email nộp bài tới `hr@midasstudio.app`. Deadline nộp: **12h00 ngày 26/12/2026**.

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

## 14. Phase 4 — QA & Hardening (DONE 2026-12-23, chờ PO phê duyệt trước Phase 5)

### 14.1 Đã làm

- **Unit tests ViewModel + hạ tầng test:** thêm `MainDispatcherRule`; `HomeViewModelTest` (9 test: initial state/today, tạo habit, trùng tên, free limit → paywall `habit_limit` + consume, paywall disabled, toggle check-in/undo, toggle lỗi message thân thiện, soft prompt threshold, archive/delete); `OnboardingViewModelTest` (7 test: init flags/maxHabit, goal + quick-pick limit, addCustom validation, next/back, skip, finish tạo habit + event, restartIfFinished); `PaywallViewModelTest` (5 test: init event + placement, `weekly_first`, chọn plan + purchase delay 350ms + event, dismiss khi processing → cancelled, premium/restore); `SettingsViewModelTest` (4 test: state, resetDemo, resetOnboarding, refreshFlags dev fallback).
- **Compose UI test (`HabitFlowUiTest`):** dùng `createEmptyComposeRule` + `ActivityScenario` trên `MainActivity` thật (tận dụng `ui-test-junit4:1.7.6` có sẵn trong Gradle cache; không cần Hilt test runner); reset DB `habitflow.db` + DataStore `datastore/` trước test; flow: Skip onboarding → empty state → tạo habit "Read 10 pages" → check-in → undo → check-in → Try Pro → Simulate purchase → "Pro demo" → `scenario.recreate()` → habit/Pro còn nguyên.
- **Bug fixes:** BF-01 `OnboardingViewModel.toggleQuickPick` không xoá message giới hạn khi bỏ chọn → đã sửa (commit `ae65bbb`) + test; BF-02 thiếu launcher icon (lint `MissingApplicationIcon`) → thêm adaptive icon (`mipmap-anydpi-v26/ic_launcher.xml`, foreground vector, monochrome) + `android:icon`/`roundIcon` (commit `3cad673`).
- **Manual matrix trên `emulator-5554` (Pixel_4 API 37, headless, GPU phần mềm swiftshader):** timezone/bay, offline/airplane, dark/light, font scale 200%, cold launch ×10, process death, xoay màn hình, 20 habit, accessibility, reset demo.
- **Static/security:** lint, assembleDebug, secret scan, rà Manifest/code/dependency.

### 14.2 Bằng chứng kiểm chứng (2026-12-23, chạy trong phiên)

| Lệnh / kiểm tra | Kết quả |
|---|---|
| `./gradlew testDebugUnitTest` | 113 tests, 0 failed (88 cũ + 25 mới: `HomeViewModelTest` 9, `OnboardingViewModelTest` 7, `PaywallViewModelTest` 5, `SettingsViewModelTest` 4) |
| `./gradlew connectedDebugAndroidTest` | 9 tests on Pixel_4 (API 37), 0 failed (8 cũ + `HabitFlowUiTest`) |
| `./gradlew lintDebug` | 0 errors, 32 warnings: 29 gợi ý version (`GradleDependency`, `NewerVersionAvailable`, `AndroidGradlePluginVersion`), 1 `UnusedResources` (`remote_config_defaults.xml` giữ làm reference), 1 `DataExtractionRules`, 1 `ObsoleteSdkInt` (`mipmap-anydpi-v26` với minSdk 26 — AAPT không nhận `mipmap-anydpi` không hậu tố) |
| `./gradlew assembleDebug` | BUILD SUCCESSFUL — `app/build/outputs/apk/debug/app-debug.apk` (20,271,224 bytes (~19.3 MiB)) |

| Hạng mục manual | Kết quả |
|---|---|
| Timezone/bay (Honolulu ↔ Kiritimati, cách 24h) | Cài sạch, tz `Pacific/Honolulu` (Tue Dec 22): check-in → log `habit_checked_in(habit_id=1, streak_count=1, local_date=2026-12-22, zone_id=Pacific/Honolulu)`; UI "1-day streak". Đổi `adb shell cmd alarm set-timezone Pacific/Kiritimati` (Wed Dec 23 22:56) → UI tự cập nhật "Wednesday, Dec 23" + 7-day strip không cần relaunch; check-in → log `timezone_changed(from=Pacific/Honolulu,to=Pacific/Kiritimati)` + `habit_checked_in(streak_count=2, local_date=2026-12-23, zone_id=Pacific/Kiritimati)`. Đổi lại Honolulu (Tue Dec 22) → UI "Tuesday, Dec 22", trạng thái "Checked in ... Tap to undo", 7-day strip "Tuesday, Dec 22, 1 check-ins, today", streak "2-day streak" (không mất, không cộng trùng). Ghi chú: kịch bản mất hẳn 1 ngày (bridge) không tái hiện thủ công được vì emulator Play Store từ chối đổi clock (`date -s` → Operation not permitted, `su` không có) → đã chứng minh bằng unit test TZ-08/09/12/17 + `HabitFlowDatabaseTest.TZ06_TZ07_TZ08_room_repository_with_use_cases`. |
| Offline/airplane | `cmd connectivity airplane-mode enable` → cold launch TotalTime 1759ms, log `ad_skipped(reason=offline)` + `app_open`; Home đủ dữ liệu (habit, checked-in, streak), không treo/crash; tắt airplane mode. |
| Cold launch ×10 | 10 lần `am force-stop` + `am start -W`: TotalTime 1689–1886ms; không có `FATAL EXCEPTION`/ANR của app; mỗi cold launch log `ad_requested(network=admob)`. Ở cold launch online khác (free): `ad_requested` → `ad_loaded(latency_ms=3372–3591)` → `ad_impression` → hiện AdMob test interstitial → đóng → `ad_dismissed`; bấm Home lúc ad đang load → `ad_skipped(reason=not_resumed)` đúng thiết kế. |
| Process death | Cold launch → Home → `am kill` (PID 7959 mất) → mở lại: PID mới 8185, `app_open(cold_start=true)`, còn nguyên habit "Read 10 pages", checked-in, "2-day streak"; ad test hiện và đóng bình thường. |
| Dark/Light | `cmd uimode night yes/no` + screenshot: chữ/tương phản đọc rõ cả hai chế độ, trạng thái checked khác biệt rõ. |
| Font scale 200% | `settings put system font_scale 2.0`: Home (cuộn được), Settings, Paywall hiển thị đủ, không tràn/cắt chữ nghiêm trọng; nội dung cuộn bị clip đúng tại biên viewport dưới status bar (node "Today" sau cuộn có y1=66px = 24dp status bar) — không đè lên status bar; trả lại 1.0. |
| Xoay màn hình | `user_rotation 1` (ngang) rồi `0` (dọc): không crash, PID không đổi, state UI giữ nguyên. |
| 20 habits / performance smoke | Mua Pro demo (mock) + tạo 19 habit qua UI (tổng 20); cuộn liên tục: `dumpsys gfxinfo` 269 frames, janky 15.24%, 90th percentile 38ms, 95th 44ms, 4 missed vsync trên emulator software GPU (swiftshader); không crash/ANR; check-in Habit 01 OK; Insights: "1% Completion (7 days)", "3 Total check-ins", top habit "Read 10 pages" 2-day streak. Số đo chỉ mang tính smoke, không đại diện thiết bị thật. |
| Accessibility | Dump UI Home: node clickable chính đều ≥48dp (toggle 48×48dp, options 48×48dp, Try Pro 90.5×48dp, New habit 352.7×56dp, bottom nav 125.5×80dp); content-desc có "Check in/Checked in ... Tap to undo", "Options for ...", 7-day strip mô tả đủ. TalkBack đọc thực tế chưa kiểm chứng (emulator headless không chạy TalkBack). |
| Reset demo & Settings | Settings → "Reset demo entitlement": log `demo_reset`, Home trở lại "Try Pro" (Free); Settings debug hiển thị "Dev fallback (local flags)". |

### 14.3 Security & code review

- **Secret scan:** `git ls-files` không có `google-services.json`, keystore, `.env`, `local.properties`; `git grep` các pattern `AIza…`, `PRIVATE KEY`, `password=`, `api_key=`, `Bearer …` không khớp code/tài liệu (chỉ khớp chính pattern trong skill `security-review`). Chỉ có AdMob **test** ID công khai `ca-app-pub-3940256099942544~3347511713` / `.../1033173712`. `.gitignore` bao phủ `google-services.json`, `*.jks`, `*.keystore`, `local.properties`, `.env` (không có), build outputs.
- **Manifest:** chỉ xin `INTERNET` + `ACCESS_NETWORK_STATE` (cho ads/Firebase); `allowBackup=false`; chỉ `MainActivity` exported (launcher); không bật cleartext (mặc định tắt với targetSdk 37); đã thêm `android:icon`/`roundIcon`.
- **Logging & PII:** chỉ `LogcatAnalyticsTracker` ghi log event name + params; không có habit name/PII (habit_created: source/is_custom/count; onboarding_completed: template names); không log secret.
- **Paywall:** mock hoàn toàn bằng DataStore, không có Play Billing/không charge thật; disclaimer "Demo only. No payment or subscription.".
- **Ads:** GMA Next-Gen test ID + Unity Ads (chỉ `isConfigured` khi có `unity_game_id`/Gradle property; mặc định trống); không click ad khi test.
- **Dependencies:** ngoài version mới hơn, không thêm dependency runtime nào ở Phase 4; chỉ thêm `ui-test-junit4` (androidTest, lấy từ Compose BOM 2024.12.01).
- **File untracked có sẵn:** `Home.kt`, `LaunchAds.kt` (bản nháp cũ, không được `MainActivity` tham chiếu) vẫn nằm trong `app/src/main` nên được compile vào debug APK dù không dùng; `factory/` là tài liệu nháp. Giữ nguyên theo yêu cầu PO; khuyến nghị PO quyết định loại khỏi release (hoặc giữ) trước Phase 5.
- **Lưu ý phát hành:** App ID trong manifest đang là AdMob **test** App ID (phù hợp bản demo/test; cần ID thật khi phát hành). `res/xml/remote_config_defaults.xml` hiện là reference defaults (code dùng `RemoteConfigFlags.defaultsMap()`), có thể xoá nếu không nhập tay lên Firebase Console.

### 14.4 Bug log

| ID | Mô tả | Bước tái hiện | Kỳ vọng / Thực tế | Mức độ | Trạng thái |
|---|---|---|---|---|---|
| BF-01 | Message giới hạn habit onboarding còn treo | Ở bước Habits, chọn đủ `maxHabits` → bỏ chọn 1 habit | Kỳ vọng message biến mất; thực tế vẫn hiện "You can pick up to N habits for now." | Minor | Đã sửa (`ae65bbb`) + test `OnboardingViewModelTest` |
| BF-02 | Thiếu launcher icon (lint `MissingApplicationIcon`) | Cài app | Kỳ vọng có icon riêng; thực tế Android dùng icon mặc định | Minor | Đã sửa (`3cad673`), lint xác nhận hết warning |
| — | `uiautomator` crash `Bad file descriptor` khi dump trong automation | Dump liên tục khi UI đang chuyển | Lỗi tiến trình `uiautomator` của Android (PID khác app), không phải app; kiểm tra logcat không có `Process: com.midas.habitflow`/ANR | — | Ghi nhận để không hiểu nhầm là crash app |

### 14.5 Chưa kiểm chứng / giới hạn còn lại

- **Firebase thật** (Remote Config fetch/activate + Analytics trên GA4/Firebase Console) với `google-services.json` — repo chưa có file.
- **Unity Ads fill thật** với game ID; mediation adapter/chuyển mạng ngoài Google (cần tài khoản/ad unit/mediation group thật).
- **Manual skipped-day bridge trên emulator** — không đổi được system clock trên image Play Store; đã có unit test TZ-08/09/12/17 + Room integration test TZ-06..08.
- **TalkBack phát âm thực tế** và đo contrast bằng công cụ — mới kiểm tra content-desc/kích thước touch target qua dump và tương phản trực quan qua ảnh light/dark.
- **Thiết bị thật** — chỉ kiểm chứng trên emulator Pixel_4 API 37 (software GPU).
- **Release build/R8/minify** và xoay màn hình đúng lúc interstitial đang load (AD-10 một phần) — để Phase 5/backlog.
- Các flag mặc định tắt (`paywall_soft_prompt_after_checkins=0`, `paywall_show_onboarding_offer=false`, `paywall_experiment_variant=control`, `interstitial_open_min_interval_sec=0`) và các kịch bản flag AD-05/06/11/12, PW-06/07, RC-01/02/03: đã có unit test; chưa bật end-to-end trên UI/RC thật.

## 15. Phase 5 — Release & Submission (2026-12-23, đã xong phần local; chờ PO phê duyệt push GitHub/cấp quyền Firebase/gửi email)

### 15.1 Đã làm

- **Loại draft khỏi bản nộp:** chuyển `Home.kt`, `LaunchAds.kt` khỏi `app/src/main/java/com/midas/habitflow/` sang `archive/phase0-drafts/` (bản gốc còn nguyên, `archive/` đã gitignore, không nằm trong APK); xoá `HabitCompatibility.kt` (tracked, chỉ là alias `typealias Habit` cho draft Home.kt, không còn tham chiếu sau khi bỏ draft); thêm `archive/` vào `.gitignore`.
- **Clean build từ đầu:** `./gradlew clean` fail lần đầu do Gradle daemon giữ lock file trong `app/build/intermediates/lint-cache` (Windows) → `./gradlew --stop` rồi `./gradlew clean` OK → chạy lại `assembleDebug testDebugUnitTest lintDebug connectedDebugAndroidTest` BUILD SUCCESSFUL (1m33s).
- **APK bản nộp:** `dist/habitflow-debug.apk` — 19,562,993 bytes (~18.7 MiB), SHA-256 `cbf19cb1f5ab39eef45284071c1e528f6a09720fb7e16be1f262378c1663f94c`, checksum lưu tại `dist/habitflow-debug.apk.sha256` (APK nhỏ hơn ~0.7 MB so với trước khi loại draft: 20,271,224 → 19,562,993 bytes).
- **Smoke APK bản nộp:** `adb install -r dist/habitflow-debug.apk` → Success; cold launch đầu tiên sau cài (data sạch, sau connected test đã gỡ app) TotalTime 2304ms; onboarding hiển thị đúng ("Small habits, big momentum.", các bước/Continue/Skip); crash buffer trống, không ANR.
- **README hoàn chỉnh:** trạng thái, tính năng, kiến trúc, timezone streak, monetization/ads/Firebase, build & test, kết quả kiểm chứng, demo walkthrough, cấu trúc repo, tài liệu, giới hạn, bảo mật, nguồn chính thức (bỏ các ghi chú "Phase 0", cập nhật SDK 37).
- **`docs/PRODUCT_NOTES.md`:** ý tưởng & định vị, tính năng, kiến trúc, monetization (IAA + mock IAP), A/B testing & monitoring (bảng 18 Remote Config keys, E1–E4, KPI/alert thresholds), kiểm chứng chất lượng, giới hạn + việc cần làm cho production, demo script.
- **`docs/SUBMISSION.md`:** chuẩn bị sẵn checklist trước push (secret scan, checksum, `git status`), lệnh `gh repo create`/attest clone sạch, các bước PO cấp quyền Firebase Viewer + Remote Config params, email draft (VN + EN) tới `hr@midasstudio.app` subject `[Android Engineer Test - Họ và tên]` với placeholder cho họ tên/số điện thoại/repo URL, và checklist sau khi gửi. Chưa thực hiện push/cấp quyền/gửi email.
- **Secret scan lần cuối** (xem 15.2).

### 15.2 Bằng chứng kiểm chứng (2026-12-23, build sạch từ `clean` trên cây code cuối)

| Lệnh / kiểm tra | Kết quả |
|---|---|
| `./gradlew --stop && ./gradlew clean` | BUILD SUCCESSFUL (8s) |
| `./gradlew assembleDebug testDebugUnitTest lintDebug connectedDebugAndroidTest` | BUILD SUCCESSFUL in 1m 33s — unit **113 pass, 0 failed**; connected **9 pass, 0 failed** trên Pixel_4 (API 37); lint **0 error, 32 warning**; APK `app/build/outputs/apk/debug/app-debug.apk` 19,562,993 bytes |
| `sha256sum app/build/outputs/apk/debug/app-debug.apk` vs `dist/habitflow-debug.apk` | `cbf19cb1f5ab39eef45284071c1e528f6a09720fb7e16be1f262378c1663f94c` (khớp) |
| `adb install -r dist/habitflow-debug.apk` + `am start -W` | Install Success; LaunchState COLD, TotalTime 2304ms, WaitTime 2311ms; dump UI hiển thị onboarding ("Small habits, big momentum.", "Feel healthier", "Continue", "Skip"); `logcat -b crash` trống |
| Secret scan cuối | `git ls-files` không có `google-services.json`, `*.jks`, `*.keystore`, `.env`, `local.properties`, `*.pdf`; `git grep` các pattern `AIza`, `PRIVATE KEY`, `api_key=`, `password=`, `Bearer ` chỉ khớp các dòng mô tả pattern trong chính `docs/PROGRESS.md` (không phải secret thật); chỉ có AdMob **test** ID công khai; `dist/` chỉ gồm APK + file `.sha256` |

### 15.3 Chưa làm / chờ PO duyệt

- **Chưa push GitHub, chưa tạo repo** (P5.4) — chờ PO duyệt. **Chưa gửi email nộp bài.**
- Chưa cấp quyền View Firebase cho evaluator (cần Firebase project thật + `google-services.json`, PO là người cấp).
- Giới hạn kỹ thuật chưa kiểm chứng: giữ nguyên như §14.5 (Firebase thật, Unity fill/mediation, skipped-day bridge thủ công, TalkBack, thiết bị thật, release build/R8).
- `factory/` vẫn untracked (tài liệu nháp có sẵn từ trước, không thuộc app và không vào APK); giữ nguyên, không commit.
- APK nộp là bản **debug** (chưa ký release) — đúng kế hoạch P5.2; nếu PO muốn bản release ký keystore riêng thì cần PO cung cấp keystore (không commit).

## 16. UI Polish Pass (Option A) — 2026-12-23

PO đánh giá UI/UX bản Phase 5 "phèn phèn" sau khi so sánh với app thị trường; chọn **Option A — Visual Polish Pass** (giữ nguyên kiến trúc, không thêm thư viện, không đổi schema Room). Thực hiện xong trong ngày 2026-12-23; **chưa push GitHub, chưa gửi email** (P5.4 vẫn chờ PO).

### 16.1 Đã làm

- **Design system (`core/designsystem`)**:
  - `BrandScenes.kt`: `drawBrandLandscape(...)` (mặt trời, đồi nhiều lớp, sparkles) dùng chung cho hero Home/Paywall; `OnboardingScene(step)` minh họa Canvas riêng cho 3 bước onboarding; `EmptyStateScene()` minh họa empty state; `GlobeGlyph()` cho badge timezone.
  - `HabitVisuals.kt`: `habitColor(colorKey)` (8 màu), `HabitIconBadge(iconKey, colorKey, size, filled)` + `HabitGlyph` (12 icon vẽ bằng Canvas — **không thêm `material-icons-extended`** để tránh tăng size APK), `HabitAppearancePicker(iconKey, colorKey, onIconSelected, onColorSelected)`.
  - `Celebration.kt`: `ConfettiBurst(trigger)` vẽ 32 mảnh confetti bằng Canvas (Animatable 1100ms, parabol + gravity, alpha giảm dần); check bounce (spring scale 1.18→1) và haptic (`HapticFeedbackType.LongPress`) nằm trong `HabitRow` của `HomeScreen` khi check-in.
  - `Theme.kt`: tinh chỉnh `Typography` (letterSpacing âm cho headline, thêm `titleSmall`/`bodySmall`/`labelSmall`) và thêm `Shapes` (8/12/18/24/28dp) truyền vào `MaterialTheme`.
- **Cá nhân hóa habit (`domain/model/HabitAppearance.kt`, `CreateHabitUseCase`, `ManageHabitUseCases`)**:
  - 8 `COLOR_KEYS` × 12 `ICON_KEYS`; `suggestIconKey/suggestColorKey` theo từ khóa tên habit (water, read, walk, no_phone, meditate, run…) và fallback hash **deterministic** cho tên lạ; `isValidIconKey/isValidColorKey`; `resolveIconKey/resolveColorKey` giữ key hợp lệ, fallback theo tên.
  - Lưu vào 2 cột nullable `iconKey`/`colorKey` đã có trong Room từ Phase 1 → **không cần migration**.
  - `CreateHabitUseCase` nhận `iconKey/colorKey` (tùy chọn), validate và lưu; `UpdateHabitAppearanceUseCase` mới: chỉ cập nhật khi cả icon + color hợp lệ, trả `Boolean`, không đổi tên habit.
- **Onboarding**: `AnimatedContent` chuyển bước slide + fade; `ProgressDots` animate width (28dp active / 8dp inactive) + màu; mỗi bước có `OnboardingScene`; bước Ready dùng `HabitIconBadge` gợi ý theo tên habit.
- **Home**: hero card "Daily goal" gradient + `drawBrandLandscape` (số `done / total` pop spring, thanh tiến độ animate 550ms), pill "Longest active" (`HeroPill`), 7-day strip mới, check-in có `ConfettiBurst` + check bounce + haptic; dialog tạo habit có preview icon/màu cập nhật trực tiếp + `HabitAppearancePicker`; empty state có `EmptyStateScene`.
- **Habit detail**: hero theo màu habit (`habitColor`, alpha .14), badge icon filled khi đã check-in, pill `Timezone-safe` + `GlobeGlyph`, ghi chú "Streaks follow your local timezone — even when you travel."; menu mới **"Change icon & color"** → `AppearanceDialog` (preview + picker, Save/Cancel, lỗi lưu hiện message); calendar tô theo màu habit, tự chọn màu chữ tương phản (luminance > 0.45 → BrandPine, còn lại trắng).
- **Insights**: weekly bars animate (`animateFloatAsState` + `tween(550)`) dạng gradient, Top habit có `HabitIconBadge`, card shadow 1dp, empty state minh họa.
- **Paywall (`PaywallPricing.kt`, `PaywallScreen.kt`)**: `ProHeroCard` gradient + landscape + scrim đậm phía dưới để tagline đọc rõ trên nền sáng/tối; `annualSavingsPercent(annual, weekly)` parse giá (hỗ trợ `$`, `,`, `.`, €) → badge "Best value · Save 88%" tính động (null/không tiết kiệm → "Best value"); card Annual/Weekly highlight gói đang chọn, subtitle "Billed yearly/weekly"; nút "Simulate purchase" giữ nguyên hành vi mock.
- **Tài liệu**: README cập nhật tính năng, số test (127), APK size/hash, bảng kiểm chứng; mục này và `AGENTS.md` §10; `docs/PRODUCT_NOTES.md` ghi nhận visual polish.

### 16.2 Quyết định kỹ thuật & trade-off

- **Icon custom bằng Canvas thay vì `material-icons-extended`**: tránh thêm dependency (~vài MB, tăng thời gian build), đổi lại phải tự vẽ 12 glyph; đã kiểm chứng hiển thị đúng trên emulator ở cả light/dark/font 200%.
- **Dùng lại cột `iconKey`/`colorKey` nullable**: không migration, không rủi ro mất dữ liệu bản cài cũ; habit cũ chưa có key sẽ được gợi ý màu/icon theo tên ở tầng UI/usecase.
- **Suggest theo keyword + hash deterministic**: không cần lưu thêm gì, kết quả ổn định giữa các lần mở; test `HabitAppearanceTest` khóa hành vi.
- **Badge "Save X%" tính từ giá hiển thị** thay vì hardcode: đổi giá qua Remote Config sẽ tự đúng; có test rounding/invalid/euro.
- **Scrim tối ở đáy hero paywall**: bản đầu tagline mint bị chìm trên đồi mint; thêm scrim + bỏ padding cuối, đã chụp lại light/dark để kiểm tra.
- **Không đổi API/analytics/schema**: toàn bộ thay đổi là UI + domain appearance; các test cũ (streak, ads, paywall flow, UI test) vẫn pass không cần sửa assertion.

### 16.3 Bằng chứng kiểm chứng (2026-12-23, build sạch từ `clean` trên cây code cuối)

| Lệnh / kiểm tra | Kết quả |
|---|---|
| `./gradlew --stop && ./gradlew clean testDebugUnitTest assembleDebug` | BUILD SUCCESSFUL in 1m 8s — unit **127 pass, 0 failed** (thêm `HabitAppearanceTest` 4, `PaywallPricingTest` 5, `CreateHabitUseCaseTest` +2, `ManageHabitUseCasesTest` +3 so với 113 của Phase 5); APK debug build OK |
| `./gradlew lintDebug connectedDebugAndroidTest` | BUILD SUCCESSFUL in 1m 6s — lint **0 error, 32 warning** (chỉ warning cũ); connected **9 pass, 0 failed** trên Pixel_4 (AVD API 37, "Finished 9 tests on Pixel_4(AVD) - 17") |
| APK & checksum | `dist/habitflow-debug.apk` 19,644,913 bytes (~18.7 MiB), SHA-256 `12d899a0928f73e79c16090579721225a9bba97e111e601f32bf20c8bf0868e6`; `dist/habitflow-debug.apk.sha256` (`12d899a0… *habitflow-debug.apk`) kiểm tra bằng `cd dist && sha256sum -c` → OK |
| Manual UI trên emulator (sau build cuối) | `adb install -r` → Success; onboarding 3 bước (minh họa riêng + progress dots động) → Home hero gradient; check-in "Drink water": confetti + check bounce + "1-day streak" + pill "Longest active: 1d"; tạo "Practice guitar" với icon heart + màu violet, preview cập nhật trong dialog; Habit detail: hero theo màu, pill "Timezone-safe", ghi chú timezone, đổi icon leaf + màu teal và lưu đúng; paywall: hero gradient đọc rõ, badge "Best value · Save 88%", card Annual được highlight; Insights (bar animate, Top habit badge, empty state minh họa); Settings bình thường; dark mode (Home/Paywall); font 200%; empty state Home; cold relaunch hiện AdMob test interstitial rồi đóng bình thường |
| Secret scan | Chỉ AdMob test ID công khai; không thêm file nhạy cảm nào; `factory/` không bị đụng tới |

Ảnh chụp màn hình kiểm chứng được lưu tạm ngoài repo (`C:\Users\tienh\AppData\Local\Temp\hf_*.png`), không commit vào repo.

### 16.4 Chưa kiểm chứng / giới hạn

- Không có thay đổi về Firebase thật, Unity fill/mediation, TalkBack, thiết bị thật, release/R8 — các giới hạn như §14.5 giữ nguyên.
- Chưa đo lại cold launch time sau UI Polish (trước đó 1689–1886ms ở Phase 4, 2304ms lần đầu sau cài ở §15).
- Confetti/check bounce chưa quay video so sánh từng frame; chỉ kiểm tra bằng ảnh chụp ngay sau check-in và quan sát trên emulator.
- Ảnh chụp màn hình không lưu trong repo (PO có thể yêu cầu bổ sung vào `docs/` nếu muốn).

## 17. Sửa lỗi không thấy quảng cáo (2026-12-23)

PO báo mở app nhưng không thấy quảng cáo nào. Điều tra trên emulator `emulator-5554` (`com.midas.habitflow`, bản build UI Polish Pass) bằng `adb logcat`:

- **Hiện tượng 1 — skip `first_launch`:** session mở app lúc 17:20 (sau khi data bị xóa/reset) log `ad_skipped {reason=first_launch}` vì `interstitial_on_first_launch=false` và chưa onboard. PO hoàn tất onboarding lúc 17:23 trong **cùng process**; `LaunchAdCoordinator` chỉ chạy một lần mỗi process (`triggerOnce`) nên không có ad nào cho tới khi cold launch lại.
- **Hiện tượng 2 — timeout 4500ms quá sát:** cold launch lúc 17:24 (đã onboard, online, free) log `ad_requested` 17:24:01.315 → GMA chỉ bắt đầu request tới `googleads.g.doubleclick.net` lúc 17:24:05.392 → hết ngân sách 4500ms lúc 17:24:05.817 → `ad_failed {stage=timeout}` + `ad_skipped {reason=timeout}`. Trước đó lần 17:11 chỉ vừa kịp: `ad_loaded latency_ms=4036`. Nguyên nhân: GMA Next-Gen init + preload lần đầu trên emulator mạng chậm mất 4–6s.

### 17.1 Thay đổi

- `LaunchAdCoordinator.LOAD_BUDGET_MS`: `4500L` → `8000L` (đủ chỗ cho GMA init + request trên mạng chậm, vẫn có trần để không treo trải nghiệm; không chặn UI).
- `AppFlags.interstitialOnFirstLaunch`: `false` → `true` (và `remote_config_defaults.xml` tương ứng): lần mở đầu tiên không chen ad giữa onboarding; coordinator chờ tối đa 120s cho onboarding hoàn tất rồi load và hiện interstitial ngay khi vào Home. Đặt lại `false` để bỏ qua lần đầu như cũ.
- Test cập nhật: `LaunchAdCoordinatorTest` (`skips first launch when flag disabled...`, `shows after onboarding completes on first launch by default`), `LocalFeatureFlagRepositoryTest` (default `true`). Số lượng test giữ nguyên 127.
- Tài liệu cập nhật: `README.md`, `docs/MONETIZATION.md`, `docs/ANALYTICS.md`, `docs/PRODUCT_NOTES.md`, `docs/TEST_PLAN.md`, `docs/AB_TESTING.md`.

### 17.2 Bằng chứng kiểm chứng (2026-12-23)

| Lệnh / kiểm tra | Kết quả |
|---|---|
| `./gradlew testDebugUnitTest assembleDebug` | BUILD SUCCESSFUL — **127 pass, 0 failed** |
| `./gradlew lintDebug connectedDebugAndroidTest` | BUILD SUCCESSFUL — lint **0 error, 32 warning**; connected **9 pass, 0 failed** trên Pixel_4 |
| Cold launch (đã onboard, free, online) sau khi cài bản mới | `network_selected`→`ad_requested` 17:25:49.316 → `ad_loaded latency_ms=4246` 17:25:53.563 → `ad_impression` 17:25:53.834; `topResumedActivity=...AdActivity`; ảnh chụp hiện "This is an interstitial test ad." (AdMob) |
| Fresh data (`pm clear`) → mở lần đầu → `Skip` onboarding | `ad_requested` 17:26:13.615 (ngay sau onboarding) → `ad_loaded latency_ms=4171` 17:26:17.786 → `ad_impression` 17:26:18.003; ảnh chụp hiện AdMob test interstitial |
| APK & checksum | `dist/habitflow-debug.apk` 19,644,913 bytes, SHA-256 `9e18adf54c878ed90d6fd638a5416f5f8d7e9200bcf4233588e6584169f57f46`; `cd dist && sha256sum -c` → OK (thay cho hash ở §16.3) |

### 17.3 Giới hạn

- Ad hiển thị là **AdMob test ad** trên emulator; fill thật/mediation ngoài Google vẫn chưa kiểm chứng (như §14.5).
- Trên thiết bị/mạng nhanh, thời gian load sẽ ngắn hơn; nếu mạng chậm > 8s thì vẫn skip `timeout` theo thiết kế.
- Nút đóng ad test trên emulator không đóng bằng phím Back trong lần kiểm tra (Android 17/AdActivity); ad tự đóng/hết session khi connected test gỡ app — không ảnh hưởng luồng show.

## 18. Thiết kế lại launcher icon (2026-12-23)

PO yêu cầu thiết kế lại icon cho đẹp hơn, tham khảo icon đối thủ.

### 18.1 Tham khảo & định hướng

- Đã xem artwork chính thức trên App Store (iTunes Search API) của **Streaks, Habitify, Finch, Habitica, Fabulous, HabitKit, Onrise, Atoms** (ảnh lưu tạm `/tmp/icons/`, không đưa vào repo). Điểm chung: một biểu tượng tiêu điểm lớn, nền đậm/chuyển sắc, ít chi tiết, có điểm nhấn ấm (amber/coral) để nổi bật ở 48dp.
- Không copy asset của đối thủ; toàn bộ hình được tự vẽ bằng `tools/icon/IconGen.java` theo bảng màu brand HabitFlow.
- Hướng chọn: giữ ý tưởng "sunrise over hills + streak ring + check" đã dùng trong UI Polish Pass để app icon đồng nhất với illustration trong app; nâng cấp từ vector phẳng sang nhiều lớp có chiều sâu (gradient, glow, bóng mềm).

### 18.2 Thay đổi

- `mipmap-anydpi-v26/ic_launcher.xml`: `<background>`/`<foreground>` trỏ tới PNG mipmap mới; giữ `<monochrome>` trỏ `drawable/ic_launcher_monochrome.xml`.
- Thêm 10 PNG adaptive layer: `mipmap-{mdpi,hdpi,xhdpi,xxhdpi,xxxhdpi}/ic_launcher_{background,foreground}.png` (108/162/216/324/432 px, tổng ~268 KB).
- Thêm `drawable/ic_launcher_monochrome.xml` (vector silhouette: cung 270°, check, chấm tròn) cho themed icons.
- Thêm `tools/icon/IconGen.java` — generator Java2D tất định để render lại toàn bộ PNG (`java tools/icon/IconGen.java app/src/main/res`).
- Xoá `drawable/ic_launcher_foreground.xml` và `values/colors.xml` (không còn dùng).
- Chi tiết hình học/màu: `docs/UI_UX.md` §11.

Quyết định kỹ thuật: **PNG layers thay vì vector drawable** vì vector Android không hỗ trợ drop shadow/soft glow nhiều lớp như thiết kế; PNG đảm bảo render giống nhau trên mọi launcher/OEM. Trade-off: tăng ~268 KB APK và cần chạy lại `IconGen.java` khi đổi thiết kế. Phương án thay thế đã cân nhắc: vector + `aapt:attr` gradient (đã thử, hoạt động, nhưng không có shadow/glow mềm nên kém nổi khối hơn). Lớp monochrome giữ vector vì chỉ là silhouette 1 màu.

### 18.3 Điều tra vòng sáng quanh icon trên dock

Khi kiểm tra trên Pixel_4 (Pixel Launcher API 37) thấy icon có vòng mint `#92E4CF` bao quanh. Kết quả thử nghiệm có kiểm soát:

- Vòng xuất hiện giống nhau với vector gradient, vector solid, PNG, icon tối giản chỉ có 1 chấm trắng, và cả icon cũ — tức **không phụ thuộc resource của HabitFlow**.
- Icon HabitFlow hiển thị **sạch** trên home grid và app drawer; trong dock, app khác (DJ Mixer, icon nền navy) cũng bị vòng lavender.
- Sau khi kéo icon ra khỏi dock rồi thêm lại vào dock, vòng biến mất (đôi khi xuất hiện thoáng qua ngay sau khi cài mới).
- Kết luận: **backplate của hotseat do Pixel Launcher vẽ cho icon nền tối**, không phải lỗi icon/app; không cần workaround.

### 18.4 Bằng chứng kiểm chứng (2026-12-23)

| Lệnh / kiểm tra | Kết quả |
|---|---|
| Build sạch từ `clean` (`./gradlew --stop`, xoá `app/build` + `build`, `./gradlew assembleDebug testDebugUnitTest lintDebug connectedDebugAndroidTest`) | BUILD SUCCESSFUL (2m 34s) |
| `./gradlew testDebugUnitTest` | **127 pass, 0 failed** |
| `./gradlew connectedDebugAndroidTest` | **9 pass, 0 failed** trên Pixel_4 API 37 |
| `./gradlew lintDebug` | **0 error, 32 warning** (không phát sinh warning mới; `UnusedResources` không báo cho PNG mới) |
| `./gradlew assembleDebug` | BUILD SUCCESSFUL |
| APK & checksum | `dist/habitflow-debug.apk` 19,895,671 bytes, SHA-256 `5c88ea31b1704c1367dbedd79caf027d6ccdc9d74f4488f1d43a1a24ff31e589`; `cd dist && sha256sum -c` → OK (thay cho hash ở §17.2) |
| Manual visual trên `emulator-5554` | Icon hiển thị đúng nền gradient pine, vòng cung mint, check trắng, chấm amber — kiểm tra trên home grid, app drawer, dock, sau khi cài lại `dist/habitflow-debug.apk`; không bị cắt/xén trong mặt nạ 72dp; không crash launcher |

### 18.5 Chưa kiểm chứng / giới hạn

- Chưa bật thử **Themed icons** trên launcher để xem lớp `monochrome` thực tế (chỉ xác nhận file tồn tại và build/lint chấp nhận).
- Vòng backplate trên dock là hành vi riêng của Pixel Launcher API 37; launcher OEM khác chưa kiểm chứng (không có thiết bị thật).
- Ảnh chụp kiểm chứng lưu tạm ngoài repo (`C:\Users\tienh\AppData\Local\Temp\hf_*.png`), không commit.
- Trạng thái P5.4 không đổi: chưa push GitHub, chưa cấp quyền Firebase, chưa gửi email.

## 19. Neo-brutalist sticker redesign (2026-12-23)

PO nhận xét UI "hơi đơn điệu" và muốn "genz phá cách"; sau khi đưa 3 hướng (Neo-brutalist sticker, Y2K/retro-digital, Colorful playful gradient) PO chọn **Neo-brutalist sticker**. Phạm vi: restyle toàn bộ design system + các màn hình chính; **giữ nguyên** flow, copy, test-critical string/contentDescription, analytics event, ViewModel/domain/Room/ads/Firebase.

### 19.1 Định hướng & thay đổi theo file

- `core/designsystem/Theme.kt`: light cream `#FFF4DC` / surface `#FFFDF6` / outline `#17150F` / primary violet `#6D3BF5`; dark `#0F0E0B` / surface `#221F19` / outline `#060605` / primary lime `#D4FF66`; typography Black/ExtraBold; shapes 10/14/20/26/30dp.
- `core/designsystem/Brutal.kt` (mới): token `BrutalInk/Lime/Violet/Coral/Sun/Sky/Pink` + component `BrutalCard`, `BrutalButton`, `BrutalOutlineButton`, `Sticker`, `StarburstBadge`, `Sparkle`, `BrutalChoiceChip`. Shadow cứng lệch 3–5dp, viền ink 2–2.5dp, không blur.
- `core/designsystem/BrandScenes.kt`, `HabitVisuals.kt`, `Celebration.kt`: minh họa onboarding/empty state/landscape vẽ lại theo ngôn ngữ sticker (gradient violet, mặt trời cười, đồi mint, sparkle viền ink), giữ 12 icon × 8 màu; sửa `BrandLime` → `BrutalLime`.
- `feature/home/HomeScreen.kt`: header sticker ngày amber + Today + pill `Try Pro`/`Pro demo`; ProgressScene nền lime + starburst `GO`/`YAY!` + progress bar viền ink; Last7Days card + sticker `This week`; sticker `1 habit`/`N habits`; HabitRow đổi nền lime khi check-in, checkbox tròn violet, pill streak amber, 7 mini-bar; CreateHabitDialog preview amber + Quick picks `BrutalChoiceChip` + `Create habit` button.
- `feature/onboarding/OnboardingScreen.kt`: header HABITFLOW + Skip, progress dots pill, goal/habit chips (`BrutalChoiceChip`), ReadyStep cards, `Back` + `Continue`/`Start my streak` buttons.
- `feature/paywall/PaywallScreen.kt`: `ProHeroCard` gradient violet + `drawBrandLandscape` + scrim gradient tối `#24105A` (94%) ở đáy; starburst `PRO`; benefits card; `PlanOption` (chọn nền lime, radio violet, badge `Best value · Save 88%` amber); CTA `Simulate purchase`; close button tròn viền ink.
- `feature/habitdetail/HabitDetailScreen.kt`: hero nền màu habit, pill streak trắng, pill `Checked in today`/`Timezone-safe`; 3 stat card lime/amber/pink; calendar + legend (done màu habit, travel day amber, today trắng viền ink; chữ trắng khi accent tối); CTA check-in; dialog Delete/Rename/Appearance đồng bộ.
- `feature/insights/InsightsScreen.kt`: sticker `Wins only`; stat card lime/pink; Top habit card + streak pill; bar chart viền ink (hôm nay violet, ngày khác amber).
- `feature/settings/SettingsScreen.kt`: sticker `Tune up`; PlanCard (Pro lime/Free surface); About; Developer card + 3 `BrutalOutlineButton`.
- `navigation/HabitFlowRoot.kt`: bottom bar thành thanh sticker nổi (viền ink + shadow lệch), tab đang chọn nền lime; giữ nguyên route/navigation.
- Chi tiết design system/screen: `docs/UI_UX.md` §12.

### 19.2 Quyết định kỹ thuật & trade-off

- **Giữ Material 3 nền tảng (Scaffold, typography, AlertDialog, TextButton, color roles)** và chỉ thay lớp trình bày bằng component brutalist; không thêm thư viện UI/thứ ba. Lý do: đề yêu cầu Material 3, giữ được accessibility/dialog/insets sẵn có; trade-off là một số widget (TextButton, OutlinedTextField) vẫn trông Material, được cân bằng bởi viền ink/shadow xung quanh.
- **`BrutalButton` dùng `propagateMinConstraints = true` và bỏ `.fillMaxWidth()` bên trong**: để cùng một component vừa wrap content trong header (cạnh weighted title) vừa fill đúng width khi caller truyền `fillMaxWidth()`; đã kiểm chứng visual cả hai trường hợp.
- **Shadow cứng bằng Box offset** thay vì `graphicsLayer/elevation`: đơn giản, deterministic, không blur, dễ đồng bộ light/dark; trade-off là mỗi card thêm 1 node Box.
- **Tương phản chữ trên accent**: dùng `Color.luminance() > 0.36f` để chọn ink/white cho calendar và các pill; scrim tối ở hero paywall để chữ trắng đạt tương phản trên nền gradient + đồi.
- **Không đổi copy/analytics/domain**: tránh regression; toàn bộ 127 unit + 9 instrumented tests cũ pass mà không sửa test.

### 19.3 Bug phát hiện & sửa trong quá trình

- `BrutalButton` chiếm full width trong header Home → title "Today" co lại còn 1 ký tự/dòng, đẩy nội dung ra ngoài màn hình; sửa bằng bỏ `fillMaxWidth()` + `propagateMinConstraints = true` (đã kiểm tra lại header + button full-width + bottom bar).
- `Sparkle` coral ở góc phải ProgressScene lộ ra như vết tam giác đỏ cuối progress bar → bỏ sparkle đó (giữ sparkle trắng phía trên).
- Hero paywall: chữ trắng chồng lên đồi mint/amber khó đọc → thêm scrim gradient tối `#24105A` 94% ở 62% dưới.
- Sticker đếm habit bị uppercase thành "1 HABITS" → đổi logic `"1 habit"` / `"${n} habits"`.
- Ghi chú môi trường: trên emulator còn package cũ `com.midas.habitflow.debug` (từ lần thử trước) khiến lần mở đầu hiển thị UI cũ; đã `adb uninstall com.midas.habitflow.debug`, xoá data và cài lại đúng package `com.midas.habitflow`.

### 19.4 Bằng chứng kiểm chứng (2026-12-23)

| Lệnh / kiểm tra | Kết quả |
|---|---|
| Build sạch (`./gradlew --stop`; xoá `app/build` + `build` do Windows lock lint-cache; `./gradlew testDebugUnitTest connectedDebugAndroidTest lintDebug assembleDebug`) | **BUILD SUCCESSFUL in 2m 21s** |
| `./gradlew testDebugUnitTest` | **127 pass, 0 failed** |
| `./gradlew connectedDebugAndroidTest` | **9 pass, 0 failed** trên Pixel_4 API 37 (`emulator-5554`) |
| `./gradlew lintDebug` | **0 error, 32 warning** (không phát sinh lỗi mới) |
| `./gradlew assembleDebug` | BUILD SUCCESSFUL; APK 19,944,823 bytes |
| APK & checksum | `dist/habitflow-debug.apk` 19,944,823 bytes, SHA-256 `11181a4ff93ae6bfe7ff99e1a4ce3696035e15264aa0f1f38ee25c10e0b56c18`; `sha256sum -c` → OK |
| Smoke `dist/habitflow-debug.apk` | `adb install -r` → Success; `am start -W` → Status ok, TotalTime 3166ms (lần đầu sau cài); hiển thị Onboarding step 1 |
| Manual visual trên `emulator-5554` (fresh data) | Onboarding step 1–3 (goal/habit chips, ReadyStep card, Back/Continue); hoàn tất onboarding → AdMob test interstitial hiện → đóng → Home 0/1; scroll → habit row; check-in → confetti + "1/1 All done!" + "YAY!" + "1-day streak" + nền lime; `Try Pro` → paywall (scrim rõ chữ, `Save 88%`) → `Simulate purchase` → `Pro demo`; Insights (`14%`, `1`, Top habit, bar chart); Settings (Pro demo active, Developer info); dark mode Home + Habit detail (hero sky, calendar, legend); Create habit dialog (preview amber, icon/màu, Quick picks) |
| Secret scan | `git ls-files` không có file nhạy cảm; grep key/private key/ca-app-pub lạ → chỉ còn AdMob test ID công khai `3940256099942544` |

Ảnh chụp kiểm chứng lưu tạm ngoài repo (`C:\Users\tienh\AppData\Local\Temp\shot_*.png`), không commit.

### 19.5 Chưa kiểm chứng / giới hạn

- Chưa chụp lại **font scale 200%** và **xoay màn hình** sau redesign (đã kiểm tra ở Phase 4/UI Polish Pass với layout cũ; layout mới dùng cùng cấu trúc Column/scroll + `heightIn` min nên rủi ro thấp nhưng chưa chụp bằng chứng mới).
- Chưa kiểm tra **TalkBack** thực tế; contentDescription/semantics giữ nguyên như trước.
- Màn hình **rename/delete/appearance dialog** và **Archive/Delete qua menu** chưa chụp lại sau redesign (code dialog đã đổi sang AlertDialog surface/28dp + BrutalButton; UI test `HabitFlowUiTest` chỉ cover flow chính).
- AdMob test interstitial vẫn hiện bình thường sau redesign (đã thấy trong manual fresh-data); chưa đo lại latency sau thay đổi (không đụng code ads).
- Trạng thái P5.4 không đổi: **chưa push GitHub, chưa cấp quyền Firebase, chưa gửi email**.

## 20. Playful bento editorial redesign (2026-12-23)

PO phản hồi hướng Neo-brutalist "trông phèn ỉa", yêu cầu xem lại 3 mẫu ban đầu và chọn **"cái thứ 3"** — **Playful bento editorial** (`vibe_images/habitflow_sample_bento_*.png`: nền off-white ấm, mảng pastel phẳng, số poster cực lớn, sticker xoay nhẹ, stamp răng cưa, CTA pill đen, tab bar tối giản). Phạm vi: thay toàn bộ design system + 7 màn hình; **giữ nguyên** flow, copy, test-critical string/contentDescription, analytics, ViewModel/domain/Room/ads/Firebase. `Brutal.kt` bị xoá, thay bằng `Bento.kt`.

### 20.1 Định hướng & thay đổi theo file

- `core/designsystem/Bento.kt` (mới, thay `Brutal.kt` đã xoá):
  - Token: `BentoInk #17150F`, `BentoPaper #FAF7F0`, `BentoButter #FBE08B`, `BentoLilac #CFC4F7`, `BentoPeach #F9C6B0`, `BentoMint #BFE8C6`, `BentoSky #C4E1F7`, `BentoRose #F6B8C8`.
  - Component: `BentoCard` (phẳng, bo 24–30dp, không viền/không shadow, `contentPadding` tuỳ biến), `BentoButton` (pill `CircleShape`, min-height 52dp, disabled alpha 0.38), `BentoSoftButton` (pill `surfaceVariant`/`onSurface`), `BentoBadge` (nhãn pill uppercase xoay nhẹ), `BentoStamp` (stamp răng cưa 18 múi vẽ Canvas, chữ Black uppercase), `BentoSparkle`, `BentoChoiceChip` (pill 48dp, accent pastel khi chọn).
- `core/designsystem/Theme.kt`: light `background #FAF7F0`, `surface #FFFFFF`, `onSurface #17150F`, `surfaceVariant #F1ECE2`, `primary #17150F` (CTA pill đen), `primaryContainer Butter`, `secondary Lilac`, `tertiary Mint`, `outline #B9B1A3`; dark `background #141310`, `surface #201E1A`, `onBackground #F5F0E6`, `surfaceVariant #2C2924`, `primary #FBE08B` (pill vàng, chữ ink), `onSurfaceVariant #B8B0A2`, `outlineVariant #3A362F`; typography giữ Black/ExtraBold editorial (headlineLarge 40/42 −1.5sp, headlineMedium 32/36 −1sp), shapes 12/16/22/28/32dp.
- `core/designsystem/BrandScenes.kt`: `drawBrandLandscape` đổi chữ ký `(sunCenter, sunRadius, showSparkles, outline = BentoInk)` — mặt trời phẳng có mặt cười, sparkle nét ink, đồi mint 2 lớp viền ink mảnh (bỏ gradient/scrim); `OnboardingScene` nền pastel phẳng theo bước (Butter → Mint → Lilac) + minh họa phẳng (cờ, 3 tile check, huy chương); `EmptyStateScene` phẳng (mặt trời, đồi oval, mầm cây viền ink).
- `core/designsystem/Celebration.kt`: chỉ đổi palette confetti sang 6 màu bento (Butter/Lilac/Peach/Mint/Sky/Rose); logic 32 mảnh/1100ms giữ nguyên.
- `core/designsystem/HabitVisuals.kt`: bỏ token `Brand*`; `habitColor` giữ nguyên 8 màu; thêm `bentoHabitPastel(colorKey)` (map màu habit → pastel bento) và `habitCategoryLabel(iconKey)` (Hydration/Movement/Learning/Mobility/Mindset/Focus/Morning/Wellbeing/Energy/Growth/Sleep/Habit); `HabitIconBadge` phẳng (không shadow/viền, glyph ink nếu nền sáng); `HabitAppearancePicker` không viền, ô chọn nền Butter, swatch 34dp viền 2.5dp khi chọn; giữ nguyên 12 glyph Canvas + semantics `Icon $key`/`Color $key`.
- `feature/home/HomeScreen.kt`: header ngày uppercase + `Today` headline lớn + pill đen `Try Pro`/`Pro demo`; 2 card bento cao bằng nhau (`Row.height(IntrinsicSize.Min)`): **DAILY GOAL** nền Butter với số poster `done/total` 58sp Black + pop animation + caption "HABITS DONE" (câu động "Start small."/"You've got this."/"Keep going!"/"All done! You're doing great."), **STREAK** nền Lilac với `${bestStreak}d` + stamp `KEEP GOING` (Mint, xoay 8°); chip `Timezone-safe streak` (Mint) và `Longest active: Nd` (Peach); card `Last 7 days` trắng + badge `this week` (Rose), 7 ô bo 16dp (hôm nay Lilac); header `My habits` + badge `1 habit`/`N habits` (Mint); empty state card + `EmptyStateScene` + "What's one small win?"; grid 2 cột card cao bằng nhau (`height(IntrinsicSize.Min)` + `fillMaxHeight`), nhãn category uppercase + `IconToggleButton` (vòng tròn ink, check bounce, haptic, contentDescription cũ), tên habit 21sp Black, streak/7-day dots/DONE TODAY/NOT DONE YET, menu `Options for <habit>`; CTA `+ New habit` pill đen full-width trong bottomBar; Create dialog bento (preview Butter, picker, Quick picks `BentoChoiceChip`, `Create habit`).
- `feature/onboarding/OnboardingScreen.kt`: header HABITFLOW + Skip; progress dots capsule không viền (bước hiện tại `primary`, đã qua Lilac); `OnboardingScene` pastel theo bước; goal chips (`BentoChoiceChip` accent Lilac/Mint/Butter), habit chips (Butter, custom Peach), OutlinedTextField `Write my own`; ReadyStep card pastel + `HabitIconBadge`; `Back` (surfaceVariant) + `Continue`/`Start my streak` (pill đen/Butter tối).
- `feature/habitdetail/HabitDetailScreen.kt`: hero `bentoHabitPastel` bo 30dp, tên Black, pill streak trắng, chip `Checked in today`/`Timezone-safe` trắng phẳng, ghi chú timezone; 3 stat card cao bằng nhau Butter/Peach/Sky (số 30sp Black, tiêu đề uppercase); notice `Travel day — your streak is safe.` nền Mint; calendar card trắng (done = màu habit, travel day = Butter, today = trắng viền ink 2dp) + legend (Today có viền outline); CTA `Check in today` pill `primary` / `Undo today's check-in` pill `surfaceVariant`; Delete/Rename/Appearance dialog shape 30dp + `BentoButton` Save.
- `feature/insights/InsightsScreen.kt`: badge `Wins only` (Butter); empty card; 2 stat card cao bằng nhau Butter/Peach (số 38sp Black); Top habit card trắng + pill streak Butter; card `Last 7 days` + badge `this week` (Rose); bar chart phẳng không viền (hôm nay Lilac, ngày khác Butter, bo trên 12dp).
- `feature/paywall/PaywallScreen.kt`: `ProHeroCard` nền Lilac bo 30dp + `drawBrandLandscape` (mặt trời góc trên phải, đồi mint góc dưới phải), stamp `PRO` (Butter) góc dưới phải, badge `Upgrade` (Mint), tiêu đề Black ink; banner Pro demo nền Mint; benefits card trắng (check circle Butter); `PlanOption` Annual/Weekly phẳng (chọn nền Butter, radio ink, badge `Best value · Save 88%` Peach); CTA `Simulate purchase` pill đen; close button tròn trắng; disclaimer + Restore/Not now giữ nguyên.
- `feature/settings/SettingsScreen.kt`: badge `Tune up` (Peach); `PlanCard` (Pro Lilac ink / Free surface) + `Go Pro` pill; About card + rows; Developer card + 3 `BentoSoftButton`; `InfoDialog` shape 30dp.
- `navigation/HabitFlowRoot.kt`: bottom bar tối giản — `HorizontalDivider(outlineVariant)` + Row trên nền `background`, mỗi tab là Column icon 22dp trên label 11sp (selected `onSurface`/Black, inactive `onSurfaceVariant`/SemiBold), `selectable(Role.Tab)` + min-height 52dp; giữ nguyên route/popUpTo/saveState.

### 20.2 Quyết định kỹ thuật & trade-off

- **Phẳng hoàn toàn, bỏ viền/shadow cứng**: đúng ngôn ngữ bento editorial (mockup option 3) và khắc phục cảm giác "nặng, phèn" của bản neo-brutalist; phân cấp bằng màu pastel + cỡ chữ poster thay vì viền đậm. Trade-off: trong dark mode các card pastel vẫn giữ màu pastel sáng (không đổi theo theme) để giữ bản sắc bento và tương phản với nền `#141310`; chữ trên card luôn dùng `BentoInk`.
- **Card 2 cột cao bằng nhau** dùng `Row(Modifier.height(IntrinsicSize.Min))` + `Modifier.weight(1f).fillMaxHeight()` (Home Summary, Habit card grid, Detail/Insights stats): không cần đo thủ công, không dùng `SubcomposeLayout`; đã kiểm chứng trên emulator không crash và các card thẳng hàng.
- **Giữ nguyên Material 3 nền tảng** (Scaffold, AlertDialog, OutlinedTextField, TextButton, color roles) và chỉ thay lớp trình bày; không thêm thư viện. Trade-off: một số widget phụ (TextButton, OutlinedTextField) vẫn mang dáng Material; chấp nhận được vì giữ accessibility/insets/dialog hành vi sẵn có.
- **`BentoStamp` vẽ 18 múi bằng polygon Canvas** thay vì ảnh/vector nhiều path: nhẹ, scale mọi mật độ, không thêm asset; chữ bên trong dùng `Text` căn giữa nên vẫn scale theo font system.
- **Không đổi copy/analytics/domain/test**: 127 unit + 9 instrumented test cũ pass không sửa test; giữ nguyên `contentDescription` test-critical (`Check in <habit>`, `Checked in <habit>. Tap to undo`, `Options for <habit>`, `Try Pro`, `Pro demo`, `Simulate purchase`, `Close`, `Back`, `Previous month`, `Next month`, calendar `${date} , $status`, week day, insights day).
- **Sửa 2 lỗi visual trong quá trình**: (1) `HomeScreen` dùng `FlowRow` thiếu `@OptIn(ExperimentalLayoutApi::class)` → thêm vào `HomeScreen`; (2) Paywall hero bị trùng chữ "HabitFlow Pro" ở badge + tiêu đề và stamp `PRO` đè mặt trời → đổi badge thành `Upgrade`, chuyển stamp `PRO` xuống góc dưới phải trên đồi mint, giữ mặt trời góc trên phải.

### 20.3 Bằng chứng kiểm chứng (2026-12-23)

| Lệnh / kiểm tra | Kết quả |
|---|---|
| Build sạch (`./gradlew --stop`; `rm -rf app/build build` — 6 jar lint-cache cũ báo busy nhưng task `lintAnalyze*` vẫn chạy lại; `./gradlew testDebugUnitTest connectedDebugAndroidTest lintDebug assembleDebug --console=plain`) | **BUILD SUCCESSFUL in 2m 30s** (95 tasks executed) |
| `./gradlew testDebugUnitTest` | **127 pass, 0 failed** (19 XML suites) |
| `./gradlew connectedDebugAndroidTest` | **9 pass, 0 failed** trên Pixel_4 API 37 (`emulator-5554`) |
| `./gradlew lintDebug` | **0 error, 32 warning** |
| `./gradlew assembleDebug` | BUILD SUCCESSFUL; APK 19,944,823 bytes |
| APK & checksum | `dist/habitflow-debug.apk` 19,944,823 bytes, SHA-256 `9940d0dc9caa1fc99cdbeeec236758a22e32b99f05033000611c9505a9e7ebac`; `sha256sum -c` → OK (kích thước trùng bản cũ nhưng hash khác; đã xác nhận `BentoStamp` có trong `classes4/8/9.dex` và UI mới hiển thị trên emulator) |
| Smoke `dist/habitflow-debug.apk` | `adb install -r` → Success; `pm clear`; `am start -W` → Status ok, TotalTime **2747ms**; hiển thị Onboarding step 1 mới |
| Manual visual trên `emulator-5554` (fresh data `pm clear`) | Onboarding 3 bước (nền Butter/Mint/Lilac, minh họa phẳng, chips, `Back`/`Continue`) → `Start my streak` → **AdMob test interstitial hiện** → đóng → Home (`Today`, pill `Try Pro`, card `0/2` Butter + `0d` Lilac + stamp `KEEP GOING`, chip `Timezone-safe streak`, `Last 7 days`, grid 2 cột `Drink water`/`Read 10 pages`) → check-in `Drink water` → check tròn ink + "1-day streak" + `DONE TODAY` + dot hôm nay ink + summary `1/2 Keep going!` + chip `Longest active: 1d` → Habit detail (hero Sky, chip `Checked in today`/`Timezone-safe`, 3 stat Butter/Peach/Sky, calendar 23 tô màu habit, legend, CTA `Undo today's check-in`) → Insights (`7%`, `1`, Top habit + `1-day streak`, chart bar Lilac/Butter) → Settings (`Tune up`, Free plan + `Go Pro`, About, Developer) → Paywall (`Upgrade`, `HabitFlow Pro`, stamp `PRO`, benefits, Annual `Best value · Save 88%`, `Simulate purchase`) → `Pro demo` → Settings Pro card Lilac; mở lại paywall thấy banner `Pro demo is active on this device.` + nút `Pro demo active`; dark mode Home (nền `#141310`, card pastel giữ màu, CTA Butter) + Habit detail + quay lại light mode OK |
| Secret scan | `git grep` key/private key/google-services → chỉ có tham chiếu `.gitignore`/`build.gradle` cho `google-services.json`; không có secret; chỉ AdMob test ID công khai |

Ảnh chụp kiểm chứng lưu tạm ngoài repo (`C:\Users\tienh\AppData\Local\Temp\bento_*.png`), không commit.

### 20.4 Chưa kiểm chứng / giới hạn

- Chưa chụp lại **font scale 200%**, **xoay màn hình**, **TalkBack**, **Create/Rename/Appearance/Delete dialog** sau lần bento này (UI test `HabitFlowUiTest` cover flow chính + mở dialog paywall; dialog dùng AlertDialog surface + shape 30dp như trước).
- Chưa kiểm tra lại **timezone travel**, **offline airplane** sau redesign (không đổi domain/ads; đã có unit + Room test + manual Phase 4).
- Dark mode đã kiểm tra Home + Habit detail + quay lại light; chưa chụp riêng Onboarding/Insights/Settings/Paywall ở dark.
- Trạng thái P5.4 không đổi: **chưa push GitHub, chưa cấp quyền Firebase, chưa gửi email**.

## 21. Ads Giai đoạn A — UMP consent + banner Home/Insights + RC cache + debug override (2026-12-23)

PO phê duyệt kế hoạch Giai đoạn A trong `docs/ADS_PLAN.md` ("ok làm đi"). Triển khai đúng phạm vi A1–A6, không đổi schema Room/domain, không thêm mediation adapter, không làm native/app open/rewarded (Giai đoạn B/C).

### 21.1 Đã làm

- **A1 — UMP + init dùng chung:** thêm `com.google.android.ump:user-messaging-platform:4.0.0`; `ads/AdConsent.kt` (`AdConsentStatus`: NOT_STARTED/UPDATING/ALLOWED/DENIED/FAILED, `AdConsentGate`, `AdConsentRepository`); `ads/AdsInitializer.kt` (luồng `requestConsentInfoUpdate` → `loadAndShowConsentFormIfRequired` → `onConsentGathered` → `MobileAds.initialize` trên thread `gma-init`, sau đó ALLOWED nếu `canRequestAds()`); `showPrivacyOptions(activity)`; `ConsentDebugSettings` EEA chỉ khi `BuildConfig.DEBUG && BuildConfig.UMP_DEBUG_EEA` (`-PumpDebugEea=true`); `GmaInterstitialSource` không tự init nữa; `LaunchAdCoordinator` chờ consent (`consentGate.awaitAllowed(CONSENT_BUDGET_MS=4000L)`), log `ad_skipped(reason=consent)` khi bị từ chối.
- **A2 — Flags/RC:** `AppFlags` +7 key (`admob_banner_unit_ids`, `admob_native_unit_ids`, `banner_home_enabled=true`, `banner_insights_enabled=true`, `native_insights_enabled=true` *(đính chính 2026-12-23: code đã để `true` ngay từ Giai đoạn A — đúng kế hoạch "ON khi làm xong"; bản ghi §21 trước ghi nhầm `false`)*, `banner_refresh_interval_sec=60` clamp 30..600, `banner_fail_timeout_ms=5000` clamp 1000..15000); `RemoteConfigFlags` 25 key + `mergeDefaults`; `remote_config_defaults.xml` đồng bộ; `data/firebase/RemoteConfigCache.kt` (codec base64url không padding, lưu DataStore `RemoteConfigCache`); `FirebaseFeatureFlagRepository` đọc cache last-known-good trước khi merge flags mới; `data/prefs/DebugAdOverrides.kt` (DataStore override chỉ dùng ở debug); `DebugOverriddenFeatureFlagRepository` combine flags + override.
- **A3 — Ad units/waterfall:** `ads/AdUnitCatalog.kt` (CSV parse trim/dedupe; rỗng → test ID; `unitSource` `test`/`rc`), `ads/AdWaterfall.kt` (thử lần lượt từng unit, dừng ở success đầu tiên, fail → trả `AdAttemptFailure` cuối).
- **A4 — Banner:** `ads/GmaBannerSource.kt` (adaptive anchored banner `AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize`, `AdLoadCallback<BannerAd>`, `BannerAdEventCallback` → `BannerAdEvents`, destroy khi cancel/fail), `ads/BannerPolicy.kt` (thuần: premium / paywall tắt / ads tắt / flag placement / consent DENIED/FAILED → `consent`, NOT_STARTED/UPDATING → `consent_pending` / offline → `offline`; còn lại Show), `ads/BannerAdViewModel.kt` (combine flags/premium/consent/placement → reconcile, load trong `withTimeoutOrNull(bannerFailTimeoutMs)` qua waterfall, reload theo `bannerRefreshIntervalSec`, retry 3 lần 5s/15s/30s, pause/resume, destroy, analytics `ad_impression`/`ad_clicked`/`ad_paid`), `ads/AdBannerSlot.kt` (`hiltViewModel(key="banner_<placement>")`, widthDp = `(min(screenWidthDp,620)-40).coerceAtLeast(320)`, `AndroidView(factory={view})` theo `key(view)`, lifecycle observer ON_RESUME/ON_PAUSE, `onScreenDisposed`), gắn `AdBannerSlot` cuối `LazyColumn` Home (`home_banner`) và Insights (`insights_banner`) — banner là item cuối nên chỉ compose khi cuộn tới (đúng thiết kế "end-of-scroll", không che CTA/habit card).
- **A5 — Settings/Analytics:** hàng `Privacy options` khi `privacyOptionsRequirementStatus` yêu cầu → `showPrivacyOptions`; card debug hiển thị `Consent`, `Banner Home`, `Banner Insights`, `Native Insights`, `Ad units` (`test`/`rc`); nút `Ads debug` mở dialog (debug build) với 4 toggle override + `Use Remote Config values`; cập nhật copy Privacy dialog (AdMob test ads, Firebase Analytics ẩn danh, Privacy options). Event mới: `consent_info_updated`, `consent_form_result`, `privacy_options_opened`, `privacy_options_result`, `ad_paid` (`value_micros`, `currency`), `remote_config_fetched` thêm `source`; banner params `ad_format=banner`, `placement`, `network`, `unit_index`, `unit_source`. `ad_skipped(reason=consent_pending)` không log để tránh nhiễu.
- **A6 — Test/UI:** `core/ActivityExt.kt` (`findActivity()`); `MainActivity` inject `AdConsentGate` + `DebugAdOverrides`, gọi `adConsentGate.ensureStarted(this)`; hook debug-only `EXTRA_DISABLE_ADS` (chỉ khi `BuildConfig.DEBUG`) cho UI test. Test mới: `BannerPolicyTest` (6), `AdWaterfallTest` (6), `RemoteConfigCacheTest` (4), `DebugOverriddenFeatureFlagRepositoryTest` (3); mở rộng `LaunchAdCoordinatorTest` (+3: consent denied, consent not allowed sau khi chờ, chờ consent rồi mới chọn network), `SettingsViewModelTest` (+2), `RemoteConfigFlagsTest` (25 key + merge cache). Tổng unit 127 → **150**.
- **Quyết định/không làm:** không dùng shimmer/placeholder phức tạp cho banner (collapse khi không đủ điều kiện/fail để giữ layout sạch, tránh nhấp nháy); không thêm `AdLoadingOverlay`/`FullScreenGate` (thuộc Giai đoạn C); không thêm mediation adapter. (`native_insights_enabled=true` trong code từ Giai đoạn A nhưng chưa có slot native nên không có tác dụng cho tới Giai đoạn B — xem §22.)

### 21.2 Bằng chứng kiểm chứng (2026-12-23, build sạch từ `clean`)

| Lệnh / kiểm tra | Kết quả |
|---|---|
| Build sạch (`./gradlew --stop`; `rm -rf app/build build`; `./gradlew testDebugUnitTest connectedDebugAndroidTest lintDebug assembleDebug`) | **BUILD SUCCESSFUL in 3m 4s** |
| `./gradlew testDebugUnitTest` | **150 pass, 0 failed/error/skipped** (trước 127, +23) |
| `./gradlew connectedDebugAndroidTest` | **9 pass, 0 failed/error/skipped** trên Pixel_4 API 37 (`emulator-5554`) |
| `./gradlew lintDebug` | **0 error, 32 warning** |
| `./gradlew assembleDebug` | BUILD SUCCESSFUL; APK 19,994,227 bytes |
| APK & checksum | `dist/habitflow-debug.apk` 19,994,227 bytes, SHA-256 `4e2ae8ffcf700a7607c3addbe27b193fba8b4fd0909f48d45b7f8faccba0a6e7`; `sha256sum -c dist/habitflow-debug.apk.sha256` → OK |
| Manual emulator (dev fallback, không `google-services.json`) | Fresh data: UMP `consent_info_updated` + `consent_form_result` log; Skip onboarding → launch interstitial load 1947/1263ms → `ad_impression` → `ad_dismissed`; cuộn cuối Home → banner `ad_requested`→`ad_loaded` 1007/890/1065ms→`ad_impression`→`ad_paid`; Insights banner load 772ms; `Ads debug` tắt banner Home → `ad_skipped home_banner disabled`; `Use Remote Config values` → banner load lại; `Simulate purchase` → Pro → `ad_skipped home_banner premium` + `ad_skipped insights_banner premium`, banner ẩn không để khoảng trống; airplane mode cold launch → `ad_skipped launch offline`, `consent_info_updated success=false error_code=2`, `ad_skipped home_banner offline`; xoay ngang → banner reload kích thước mới (915ms); dark mode hiển thị ổn |
| Manual EEA (`./gradlew assembleDebug -PumpDebugEea=true`, chỉ debug) | Form consent hiện lần đầu; sau khi chọn → `consent_info_updated success=true can_request_ads=false privacy_options_required=true`; mở lại → `can_request_ads=true privacy_options_required=true`; Settings có hàng `Privacy options` → form mở → `privacy_options_opened` → `consent_form_result` → banner load lại bình thường. Lưu ý: ở chế độ test của UMP, chọn "Do not consent" vẫn có thể trả `canRequestAds()=true` (hành vi đã biết của UMP testing phase — code vẫn gate đúng theo `canRequestAds()`; xem link nguồn trong `docs/MONETIZATION.md` §5). |
| Secret scan | Không có secret/API key; chỉ AdMob **test** IDs công khai (`ca-app-pub-3940256099942544/...`) |

### 21.3 Chưa kiểm chứng / giới hạn

- **Firebase thật** (Remote Config fetch/activate, Analytics Console, last-known-good cache từ fetch thật) vẫn chưa kiểm chứng vì không có `google-services.json`; cache/merge đã có unit test và dev fallback dùng local flags.
- **UMP consent form thật** với AdMob account/Privacy & messaging thật chưa kiểm chứng; chỉ kiểm chứng form test qua `ConsentDebugSettings` EEA (`-PumpDebugEea=true`, không dùng cho bản nộp).
- **Fill quảng cáo ngoài Google/Unity**, mediation adapter: chưa có tài khoản/ad unit thật → chưa kiểm chứng.
- **Giai đoạn B (native Insights)** — đã làm xong ở §22 (2026-12-23); **Giai đoạn C** (app open/in-app interstitial/rewarded) chưa làm theo kế hoạch.
- Chưa chụp lại font 200%/TalkBack riêng cho banner.
- Trạng thái P5.4 không đổi: **chưa push GitHub, chưa cấp quyền Firebase, chưa gửi email**.

## 22. Ads Giai đoạn B — Native Insights (2026-12-23)

PO yêu cầu "làm tiếp Giai đoạn B đi" sau khi Giai đoạn A xong. Phạm vi: native card thay banner Insights khi `native_insights_enabled && native loaded`; fail → quay về `insights_banner`. Không đổi schema Room/domain/paywall/Settings, không thêm mediation adapter, không làm Giai đoạn C.

### 22.1 Đã làm

- **`ads/GmaNativeSource.kt`:** `NativeAdEvents` (`onImpression`/`onClicked`/`onPaid(AdValue)`), `NativeAdSource.load(unitId, events): Result<NativeAd>`; `GmaNativeSource` guard `MobileAds.isInitialized` (fail `init`/`sdk_not_initialized`), `NativeAdRequest.Builder(unitId, listOf(NativeAd.NativeAdType.NATIVE)).build()`, `NativeAdLoader.load(request, NativeAdLoaderCallback)`, gán `NativeAdEventCallback`, resume kết quả trên main handler, fail `AdAttemptFailure("load", adError.code.value)`, destroy ad khi coroutine bị cancel hoặc không còn active.
- **`ads/NativeAdPolicy.kt`:** `decide(flags, premium, consent, online)` → Hide `premium` (`premium || !paywall_enabled`), `disabled` (`!ads_enabled || !native_insights_enabled`), `consent` (DENIED/FAILED), `consent_pending` (NOT_STARTED/UPDATING), `offline`; còn lại Show.
- **`ads/NativeInsightsViewModel.kt`:** `NativeInsightsState` (`Idle`/`Loading`/`Ready(ad)`/`Failed`) + `decided: StateFlow<Boolean>`; combine flags/premium/consent; `onResume`/`onPause`/`onScreenDisposed`; load qua `AdWaterfall` + `withTimeoutOrNull(banner_fail_timeout_ms)` (không retry), TTL `30 phút`, 1 ad/lần vào màn; events `ad_requested`/`ad_loaded(latency_ms)`/`ad_failed(stage, error_code)`/`ad_impression`/`ad_clicked`/`ad_paid(value_micros, currency)`/`ad_skipped(reason)` (`ad_format=native`, `placement=insights_native`, `network=admob`, `unit_index`, `unit_source`); không log skip `consent_pending`.
- **`ads/AdInsightsSlot.kt`:** thay `AdBannerSlot(INSIGHTS)` trong `InsightsScreen`; lifecycle observer (`ON_RESUME`/`ON_PAUSE`, dispose → `onScreenDisposed`); `Ready` → `NativeAdCard`, `Loading` → không compose gì, `Idle`/`Failed` + `decided` → `AdBannerSlot(INSIGHTS)`, `decided=false` → không compose gì (không bắn request banner thừa khi vừa vào màn).
- **`feature/insights/NativeAdCard.kt`:** `NativeAdView` bo góc 28dp/padding 16dp khớp bento, badge "Ad" (lilac), advertiser, headline, body, `MediaView` 168dp `CENTER_CROP` (khi có `mediaContent`), icon 40dp + CTA pill; set `headlineView`/`bodyView`/`callToActionView`/`iconView`/`advertiserView` + `registerNativeAd(ad, media)`; màu theo `MaterialTheme` + `BentoLilac`/`BentoInk` (CTA `onSurface`/`surface` để tương phản light/dark); dispose → `view.destroy()` + `ad.destroy()`.
- **`di/AppModule.kt`:** `@Binds bindNativeAdSource(GmaNativeSource): NativeAdSource`.
- **Test mới:** `NativeAdPolicyTest` (5), `NativeInsightsViewModelTest` (10 — fake `NativeAdSource` + `NativeAd` qua `java.lang.reflect.Proxy`, fake clock/network/consent). Tổng unit 150 → **165**.
- **Không đổi:** `AppFlags`/`RemoteConfigFlags`/`remote_config_defaults.xml` (đã có `native_insights_enabled=true`, `admob_native_unit_ids`), Settings `Ads debug` (đã có toggle `Native on Insights`), banner Home, interstitial launch, paywall, domain.

### 22.2 Bằng chứng kiểm chứng (2026-12-23, build sạch từ `clean`)

| Lệnh / kiểm tra | Kết quả |
|---|---|
| Build sạch (`./gradlew --stop`; `rm -rf app/build build`; `./gradlew testDebugUnitTest connectedDebugAndroidTest lintDebug assembleDebug`) | **BUILD SUCCESSFUL in 2m 55s** |
| `./gradlew testDebugUnitTest` | **165 pass, 0 failed/error/skipped** (trước 150, +15) |
| `./gradlew connectedDebugAndroidTest` | **9 pass, 0 failed/error/skipped** trên Pixel_4 API 37 (`emulator-5554`) |
| `./gradlew lintDebug` | **0 error, 32 warning** |
| `./gradlew assembleDebug` | BUILD SUCCESSFUL; APK 20,026,995 bytes |
| APK & checksum | `dist/habitflow-debug.apk` 20,026,995 bytes, SHA-256 `6cbf213d3c69c1c569f3aad6d984142877c5ba0da07c714a2c78b23257b2f20e`; `sha256sum -c dist/habitflow-debug.apk.sha256` → OK |
| Manual emulator — native hiển thị | Vào Insights: `ad_requested(native, insights_native, unit_index=0, unit_source=test)` → `ad_loaded` 1054ms (lần khác 905/643/666/754/1330ms) → `ad_impression` → `ad_paid(value_micros=0, currency=USD)`; không có `ad_requested(banner, insights_banner)` thừa. Card hiện đủ badge "Ad", headline "Test Ad: Google Ads"/"Test Ad: Flood-It!", body, ảnh media, icon + CTA `INSTALL`; overlay "AdMob native ad validator — No implementation issues found" (chỉ test ad) |
| Manual — cờ tắt & fallback banner | `Ads debug` tắt `Native on Insights` → Settings hiện `Native Insights: Disabled`; về Insights: `ad_skipped(native, insights_native, reason=disabled)` → `ad_requested(banner, insights_banner)` → `ad_loaded` 926ms → `ad_impression` + `ad_paid`, banner "Test Ad" hiện ở cuối Insights |
| Manual — bật lại | `Ads debug` bật lại → Insights: native `ad_requested` → `ad_loaded` 643ms → `ad_impression` + `ad_paid`, card native thay banner |
| Manual — Pro | `Try Pro` → `Simulate purchase` → Pro → Insights: không ad nào hiện, không request; `ad_skipped(banner, insights_banner, reason=premium)` (native `ad_skipped(native, insights_native, reason=premium)` log lúc premium đổi khi đang ở màn khác). `Reset demo entitlement` → free, native load lại 666ms |
| Manual — xoay màn hình | Xoay ngang khi native đang hiện: activity tạo lại → native `ad_requested` → `ad_loaded` 666ms + validator OK; xoay dọc lại → load mới 754ms; không crash/leak |
| Manual — dark mode | `cmd uimode night yes`: card tối, chữ sáng, CTA pill sáng chữ tối; đổi mode → native load lại 674ms + validator OK |
| Manual — CTA click (vô tình khi xoay) | Tap trúng CTA mở Google Play, log `ad_clicked(native, insights_native, unit_index=0, unit_source=test)`; back về app |
| Manual — APK `dist` cài mới | Cold launch `am start -W` TotalTime 5586ms (lần đầu sau cài); onboarding → Skip → interstitial launch load 2716ms → Insights native `ad_loaded` 1330ms → `ad_impression` + `ad_paid` |
| Secret scan | Không có secret/API key; chỉ AdMob **test** IDs công khai; không log ad unit ID đầy đủ trong analytics |

### 22.3 Chưa kiểm chứng / giới hạn

- Native **fail → banner fallback trên UI thật** chưa tái hiện được (unit test `ad_failed` → `Failed` đã pass; nhánh UI `Idle/Failed → AdBannerSlot` đã thấy qua nhánh `disabled`).
- Native với **ad thật** (không overlay validator), fill ngoài Google/mediation, Firebase thật (`google-services.json`), UMP form thật: chưa kiểm chứng (cùng giới hạn Giai đoạn A).
- Airplane mode riêng cho native: policy offline đã unit test; banner offline đã manual ở Giai đoạn A.
- Font 200%/TalkBack riêng cho native card chưa kiểm tra lại sau khi thêm native.
- **Giai đoạn C** (app open/in-app interstitial/rewarded) chưa làm theo kế hoạch.
- Trạng thái P5.4 không đổi: **chưa push GitHub, chưa cấp quyền Firebase, chưa gửi email**.

## 23. Ads placement refactor — Home collapse ad theo hướng Mixora (2026-12-23)

PO phản hồi: template ads xấu, không giống Mixora (`D:\wavez\Mixora`), banner phải nằm dưới bottom nav ở màn Home, bỏ native ad ở Insights, "động não và chắt lọc tí đi". Phạm vi: lấy template `NativeCollapseAd` của Mixora (thẻ native collapsible), chỉ để 2 placement (launch interstitial + Home native collapse), bỏ banner Home/Insights và native Insights. Không đổi schema Room/domain/paywall/onboarding; không làm Giai đoạn C.

### 23.1 Đã làm

- **Xoá (banner + native Insights của Giai đoạn A/B):** `ads/AdBannerSlot.kt`, `ads/BannerAdViewModel.kt`, `ads/BannerPolicy.kt`, `ads/GmaBannerSource.kt`, `ads/AdInsightsSlot.kt`, `ads/NativeInsightsViewModel.kt`, `feature/insights/NativeAdCard.kt`, `test/.../BannerPolicyTest.kt`, `test/.../NativeInsightsViewModelTest.kt`.
- **`ads/HomeCollapseAdViewModel.kt` (mới):** `HomeCollapseAdState { Hidden; Loading; Large(ad); Small(ad) }`; combine flags/premium/consent (`AdConsentStatus`); `onHomeVisible`/`onHomeHidden`/`collapse`/`onCleared`; load qua `AdWaterfall` + `withTimeoutOrNull(flags.adLoadTimeoutMs)`, chặn shimmer nhấp nháy (`MIN_RELOAD_SHIMMER_MS=1200L`), `scheduleReload` theo `nativeHomeReloadGapSec`; analytics `ad_format=native`, `placement=home_collapse`, `network=admob`, `unit_index`, `unit_source`; skip `premium`/`disabled`/`consent`/`consent_pending` (không log)/`offline`/`timeout`/`error`; `runCatching { ad.destroy() }` khi bỏ ad.
- **`ads/HomeCollapseAdSlot.kt` (mới):** `HomeCollapseAdStrip(viewModel)` — strip nằm trong `Scaffold.bottomBar` **dưới bottom nav**, chỉ compose khi `currentRoute == ROUTE_HOME` (bottom nav tự dịch lên); lifecycle observer `ON_RESUME`/`ON_PAUSE` + `DisposableEffect` cleanup. `HomeCollapseAdOverlay(state, onCollapse)` — thẻ lớn overlay bám đáy root `Box` (`widthIn(max=620.dp)`, `navigationBarsPadding()`, trượt xuống 300ms khi thu nhỏ). View builders dựng `NativeAdView`: media 16:9 `MediaView` (`CENTER_CROP`), icon, badge "Ad" vàng (`#FFC700`/đen), headline `#FBFBFB`, body `#8C929C`, CTA pill lilac `BentoLilac`/`BentoInk` (giống template Mixora), nút chevron tròn thu nhỏ phía trên trái, nền `#2C2C2C`, shimmer `#3D3D3D`/`#565656`. Thẻ lớn và strip nhỏ đăng ký cùng `NativeAd` (Mixora behavior: thu nhỏ không reload). **Landscape** (`screenWidthDp > screenHeightDp`): bỏ overlay, strip hiển thị view nhỏ với cùng ad (sửa lỗi cắt CTA/validator báo thiếu implementation ban đầu); xoay dọc lại mở thẻ lớn không load lại.
- **`feature/home/HomeScreen.kt`:** nút `Try Pro` → `onOpenPaywall("home_header")` (đổi từ `home_banner`).
- **`ads/AdUnitCatalog.kt`, `ads/NativeAdPolicy.kt`, `ads/DebugOverriddenFeatureFlagRepository.kt`, `data/firebase/RemoteConfigFlags.kt`, `data/preferences/DebugAdOverrides.kt`, `UserPreferencesDataStore.kt`, `AppFlags.kt`:** RC còn 22 key — `admob_native_unit_ids`, `native_home_enabled=true`, `native_home_reload_gap_sec=0` (clamp 0..600), `ad_load_timeout_ms=5000` (clamp 1000..15000); bỏ 6 key banner/Insights-native; `DebugAdOverrides` còn 2 toggle (`Ads enabled`, `Native on Home`); dialog `Ads debug` + `Use Remote Config values`.
- **UI:** `InsightsScreen.kt`, `SettingsScreen.kt`, `SettingsViewModel.kt` (debug rows: `Native Home: Enabled/Disabled`, `Ad units: test`), `HabitFlowRoot.kt` (strip trong `bottomBar` + overlay trong root `Box` khi ở Home), `remote_config_defaults.xml`.
- **Test:** `HomeCollapseAdViewModelTest` (14 test mới); cập nhật `AdWaterfallTest`, `NativeAdPolicyTest`, `DebugOverriddenFeatureFlagRepositoryTest`, `RemoteConfigFlagsTest`, `RemoteConfigCacheTest`, `SettingsViewModelTest`, `PaywallViewModelTest`, `Fakes.kt`. Tổng unit 165 → **164**.
- **Tài liệu:** `docs/ADS_PLAN.md` §15, `docs/MONETIZATION.md` §11, `docs/ANALYTICS.md` (RC 22 key, placement `home_collapse`, paywall `home_header`), `docs/TEST_PLAN.md` §5.3, `docs/PRODUCT_NOTES.md`, `README.md`, `docs/IMPLEMENTATION_PLAN.md`, `AGENTS.md` §10.

### 23.2 Bằng chứng kiểm chứng (2026-12-23, build sạch từ `clean`)

| Lệnh / kiểm tra | Kết quả |
|---|---|
| Build sạch (`./gradlew --stop`; `rm -rf app/build build`; `./gradlew testDebugUnitTest connectedDebugAndroidTest lintDebug assembleDebug`) | 95 actionable tasks: 95 executed; **BUILD SUCCESSFUL in 2m 1s** |
| `./gradlew testDebugUnitTest` | **164 pass, 0 failed/error/skipped** |
| `./gradlew connectedDebugAndroidTest` | **9 pass, 0 failed/error/skipped** trên Pixel_4 API 37 (`emulator-5554`) |
| `./gradlew lintDebug` | **0 error, 32 warning** (thêm `@SuppressLint("SetTextI18n")` cho badge "Ad" hardcoded do project không có `strings.xml`) |
| `./gradlew assembleDebug` | BUILD SUCCESSFUL; APK 20,026,895 bytes |
| APK & checksum | `dist/habitflow-debug.apk` 20,026,895 bytes, SHA-256 `bcf6fe347d0ce045b7224f70cac555a548bb24bfeec33cefaf808d94b7039d1c`; `sha256sum -c dist/habitflow-debug.apk.sha256` → OK |
| Manual emulator — thẻ lớn & thu nhỏ | Fresh data → onboarding → Skip → interstitial launch → Home mở thẻ native lớn overlay (template `NativeCollapseAd`: media 16:9, badge "Ad", headline/body, CTA `INSTALL`, nút thu nhỏ) + validator AdMob test "No implementation issues found" → tap `Minimize ad` → thẻ trượt xuống thành strip nằm **dưới bottom nav** (Today/Insights/Settings dịch lên; bounds Today `[157,1928][239,1994]`, strip Ad/Test Ad/INSTALL `[727,2060][1058,2181]`) |
| Manual — Insights không ad | Chuyển tab Insights: không có native card, không banner, không `ad_requested` cho Insights |
| Manual — quay lại Home | Quay lại Home: load thẻ lớn mới; `ad_requested`→`ad_loaded`→`ad_impression`→`ad_paid` (format `native`, placement `home_collapse`, network `admob`) |
| Manual — `Ads debug` & Pro | Dialog `Ads debug` còn 2 toggle (`Ads enabled`, `Native on Home`) + `Use Remote Config values`; tắt `Native on Home` → `ad_skipped disabled`, strip ẩn, bottom nav về đáy; `Use Remote Config values` → ad load lại; `Simulate purchase` → Pro → không ad, `ad_skipped premium`, bottom nav về đáy; `Reset demo entitlement` → ad quay lại |
| Manual — landscape & dark mode | Xoay ngang: overlay bỏ qua, strip hiển thị view nhỏ với badge/headline/body/CTA + validator OK (không tràn/cắt); xoay dọc lại: thẻ lớn mở lại với cùng ad (không reload); `cmd uimode night yes`: activity tạo lại, ad load lại, màu tối đúng |
| Manual — APK `dist` cài mới | `adb install -r dist/habitflow-debug.apk` Success; `am start -W` TotalTime 3049ms; Skip onboarding → interstitial → thẻ lớn Home → thu nhỏ → strip dưới bottom nav đúng bounds |
| Secret scan | Không có secret/API key; chỉ AdMob **test** IDs công khai (app/interstitial/native; đã bỏ banner ID) |

### 23.3 Chưa kiểm chứng / giới hạn

- **Ad native thật** (không có overlay validator): mới chạy AdMob test native; luồng fail/timeout → ẩn strip có unit test, chưa tái hiện trên UI thật.
- Airplane-specific cho native Home, font 200%/TalkBack cho thẻ lớn/strip mới, tablet (thẻ lớn `widthIn(max=620.dp)`), xoay ngang đúng lúc đang load: chưa kiểm tra.
- **Firebase thật** (`google-services.json`), **UMP form thật**, **fill ngoài Google/mediation**: chưa kiểm chứng (cùng giới hạn §21–§22).
- **Giai đoạn C** (app open/in-app interstitial/rewarded) chưa làm.
- Trạng thái P5.4 không đổi: **chưa push GitHub, chưa cấp quyền Firebase, chưa gửi email**.

## 24. Ads Giai đoạn C — App Open, in-app interstitial, rewarded, gap gate, cờ theo vị trí, splash interstitial (2026-12-24)

PO yêu cầu: "Giai đoạn C ads: app open ad, in-app interstitial, rewarded — chưa làm. Tham khảo Mixora nhé: có gap giữa các inter vs open, inter vs inter, open vs open; phần Remote Config ads bật tắt cho từng vị trí nữa; phần splash mở app sao không thấy inter; nghiên cứu xem app đối thủ đặt ads như thế nào nữa và làm theo cho tôi". Kế hoạch/quyết định/trade-off/nghiên cứu đối thủ + nguồn: `docs/ADS_PLAN.md` §16. Không đổi schema Room/domain/streak/onboarding/paywall/native Home; không đụng `factory/`.

### 24.1 Đã làm

- **AdGapGate (`ads/AdGapGate.kt`, `@Singleton`, mới):** `canShowInterstitial(interOpenGapMs, interInterGapMs)`, `canShowAppOpen(openOpenGapMs, interOpenGapMs)`, `recordInterstitialShown()`, `recordAppOpenShown()`; đọc `lastInterstitialShownAt`/`lastAppOpenShownAt` từ `UserPreferencesRepository` (DataStore) + mirror `@Volatile` (`latest(inMemory, persisted)`) để record vừa ghi chặn check kế tiếp ngay cả khi DataStore chưa flush; gap 0 tắt luật. `DataStoreUserPreferencesRepository` thêm `setLastInterstitialShownAt`/`setLastAppOpenShownAt` (+ test `DataStoreUserPreferencesRepositoryTest`).
- **FullScreenGate (`ads/FullScreenGate.kt`, mới):** `AtomicReference` owner — chỉ 1 ad toàn màn hình một lúc; ai khác skip `busy`.
- **App Open (`ads/AppOpenAdCoordinator.kt`, `ads/GmaAppOpenSource.kt`, mới):** `GmaAppOpenSource` dùng `AppOpenAd.load` (single-load; `AppOpenAdEventCallback` impression/click/paid/failed; destroy khi cancel/lỗi); `AppOpenAdCoordinator` preload khi consent `ALLOWED` + `ProcessLifecycleOwner.onStop` (`HabitFlowApp`), show ở `HabitFlowApp.onActivityResumed` cho `MainActivity` (bỏ qua foreground đầu tiên qua `firstForeground`), TTL 4h, ngân sách load 8000ms; skip reason `premium`/`disabled`/`onboarding`/`after_ad_click`/`after_rewarded`/`offline`/`consent`/`gap`/`not_resumed`/`busy`/`not_ready`; sau show `recordAppOpenShown()` + reload nền. `skipNextResume(reason)` thay boolean; click → `after_ad_click`; `RewardedAdCoordinator` đặt `after_rewarded` trước khi show rewarded.
- **In-app interstitial (`ads/InAppInterstitialCoordinator.kt`, `@InAppAdRouter`, mới):** preload khi `MainActivity.onResume` sau `launchGateDone`; show từ `HabitFlowRoot` khi paywall đóng với `purchaseCompleted == false` (`AppViewModel.onPaywallClosedWithoutPurchase`); skip `premium`/`disabled`/`not_ready` (im lặng + preload lại)/`offline`/`consent`/`gap`/`not_resumed`/`busy`; ad đã preload giữ nguyên khi bị skip; sau show `recordInterstitialShown()`.
- **Rewarded (`ads/RewardedAdCoordinator.kt`, `ads/GmaRewardedSource.kt`, mới):** `GmaRewardedSource` dùng `RewardedAd.load` + `RewardedAdEventCallback` + `show(activity) { onUserEarnedReward }`; coordinator check `premium`/`disabled`/`offline`/`consent`/`not_resumed`/`busy`, load on-demand timeout 8000ms, event `ad_requested`/`ad_loaded`/`ad_impression`/`ad_clicked`/`ad_paid`/`ad_reward_earned`/`ad_dismissed`/`ad_failed`/`ad_skipped`; kết quả `Rewarded`/`Dismissed`/`Unavailable(reason)`.
- **Reward slot + UI giới hạn (`RewardSlotRepository`, `DataStoreRewardSlotRepository`, `CreateHabitUseCase`, `HomeViewModel`, `HomeScreen`):** bonus slot +1/ngày lưu theo `localDate` (DataStore); habit thứ 4 khi Free + `rewardedEnabled` còn slot → dialog `Free slots full` ("Watch video · +1 slot", "Go Pro", "Not now"); `Rewarded` → cấp slot + log `reward_granted {placement=extra_habit_slot, source, bonus_slots, granted}` + tạo habit + message `Bonus slot unlocked — Stretch added!`; `Dismissed` → message "Watch the full video to unlock today's bonus slot."; `Unavailable` → "No video available right now. Try again or go Pro."; hết slot/flag tắt → paywall `habit_limit`.
- **Splash interstitial:** `navigation/LaunchSplashScreen.kt` (nền theme, logo bento mint + check, progress, copy "Getting things ready"); `LaunchAdCoordinator.launchGateDone: StateFlow<Boolean>`; `HabitFlowRoot` hiển thị `LaunchSplashScreen` cho tới khi `launchGateDone` (interstitial launch hiện trên splash; `AppViewModel` bắc cầu flow).
- **RC 30 key (8 mới):** `interstitial_inapp_enabled=true`, `app_open_enabled=true`, `rewarded_enabled=true`, `inter_ad_gap_sec=30`, `open_ad_gap_sec=7`, `open_ad_inter_ad_gap_sec=7`, `admob_app_open_unit_id=""`, `admob_rewarded_unit_id=""`; `AppFlags`, `RemoteConfigFlags`, `remote_config_defaults.xml`, `AdUnitCatalog` (`TEST_APP_OPEN`, `TEST_REWARDED`), `DebugAdOverrides`/`DebugOverrideState` 6 toggle theo vị trí, `SettingsViewModel`/`SettingsScreen` rows (Consent, Launch interstitial, In-app interstitial, App open ad, Rewarded ad, `Ad gaps: inter 30s · open 7s · cross 7s`, Native Home) + dialog `Ads debug`.
- **Test:** mới `AdGapGateTest` 6, `AppOpenAdCoordinatorTest` 10, `InAppInterstitialCoordinatorTest`, `RewardedAdCoordinatorTest` 6, `DataStoreRewardSlotRepositoryTest` (androidTest); cập nhật `LaunchAdCoordinatorTest`, `HomeViewModelTest` (rewarded/limit), `CreateHabitUseCaseTest`, `SettingsViewModelTest`, `RemoteConfigFlagsTest`, `DebugOverriddenFeatureFlagRepositoryTest`, `DataStoreUserPreferencesRepositoryTest`, `OnboardingViewModelTest`, `Fakes.kt`. Tổng unit **209**.
- **Tài liệu:** `docs/ADS_PLAN.md` §16, `docs/MONETIZATION.md` §4.4/§5/§12, `docs/ANALYTICS.md` (30 key, event/format/placement/skip reason mới), `docs/TEST_PLAN.md` §12, `docs/PRODUCT_NOTES.md`, `README.md`, `docs/IMPLEMENTATION_PLAN.md`, `AGENTS.md` §10.

### 24.2 Bằng chứng kiểm chứng (2026-12-24, build sạch từ `clean`)

| Lệnh / kiểm tra | Kết quả |
|---|---|
| Build sạch (`./gradlew --stop`; `rm -rf app/build build`; `./gradlew testDebugUnitTest connectedDebugAndroidTest lintDebug assembleDebug --console=plain`) | 95 actionable tasks: 95 executed; **BUILD SUCCESSFUL in 2m 25s** |
| `./gradlew testDebugUnitTest` | **209 pass, 0 failed/error/skipped** |
| `./gradlew connectedDebugAndroidTest` | **11 pass, 0 failed/error/skipped** trên Pixel_4 API 37 (`emulator-5554`) (thêm `DataStoreRewardSlotRepositoryTest` 2) |
| `./gradlew lintDebug` | **0 error, 32 warning** |
| `./gradlew assembleDebug` | BUILD SUCCESSFUL; APK 20,092,675 bytes |
| APK & checksum | `dist/habitflow-debug.apk` 20,092,675 bytes, SHA-256 `d68f07161f094e166f13793182f2e2ffa8c4b13585d1aa0cedc21f3b10e0fb1d`; `sha256sum -c dist/habitflow-debug.apk.sha256` → OK |
| Manual — splash + launch interstitial (fresh data) | `pm clear com.midas.habitflow` → cold start: `ad_requested launch` + `app_open` → `ad_loaded` ~2.1–3.1s → `ad_impression interstitial launch` hiện **trên splash** trước onboarding (s12/s15/s22.png); đóng → `ad_dismissed launch` → `ad_skipped app_open reason=gap` (inter→open) |
| Manual — onboarding/Home/native | Skip onboarding → Home `0/4`; native `home_collapse` `ad_loaded`/`ad_impression` + validator test (không đổi) |
| Manual — rewarded ở giới hạn habit | Tạo 3 habit (`Read`, `Walk`, `Stretch`) → habit 4 `Meditate` → dialog `Free slots full` → `Watch video · +1 slot` → `ad_requested`/`ad_loaded rewarded extra_habit_slot` (~2.9–3.0s) → `ad_impression rewarded` + `ad_paid` → AdMob test rewarded "Flood-It!" → `Reward granted` → `ad_reward_earned {reward_type=coins, reward_amount=10}` → `ad_dismissed rewarded` → `reward_granted {placement=extra_habit_slot, source=custom, bonus_slots=1, granted=true}` + `habit_created {habit_count_total=4}` → `ad_skipped app_open reason=after_rewarded` (không có `ad_impression app_open`) |
| Manual — app open (warm resume) | Background app ~9s → `am start`: app open AdMob test ad hiện (`ad_impression app_open`; "Continue to app") → đóng → `ad_dismissed app_open` → `ad_skipped app_open reason=gap` → reload nền `ad_requested`/`ad_loaded app_open latency 1302ms` |
| Manual — in-app interstitial | `Try Pro` → paywall → đóng paywall (không mua) → `paywall_dismissed placement=home_header` + `ad_impression interstitial in_app` → đóng → `ad_dismissed in_app` + `ad_skipped app_open reason=gap` |
| Manual — Settings / Ads debug | Settings rows: Consent Allowed, Launch interstitial Enabled, In-app interstitial Enabled, App open ad Enabled, Rewarded ad Enabled, Ad gaps `inter 30s · open 7s · cross 7s`, Native Home Enabled, Ad units test; dialog `Ads debug` 6 toggle theo vị trí + `Use Remote Config values`; tắt `App open ad` → Settings `Disabled` → background→resume: `ad_skipped app_open reason=disabled`; `Use Remote Config values` → `Enabled` → resume: `ad_impression app_open` lại |
| Manual — gap 3 chiều | Cold restart trong 7s sau khi đóng app open → `ad_skipped interstitial launch reason=gap` (open→inter); cold restart sau đó → launch interstitial hiện → đóng → `ad_skipped app_open reason=gap` (inter→open); đóng paywall trong 30s sau launch interstitial → `ad_skipped in_app reason=not_ready` rồi preload (1351ms) → lần đóng paywall tiếp → `ad_skipped interstitial placement=in_app reason=gap` (inter→inter, ad preload giữ nguyên) |
| Manual — offline | Airplane mode (`cmd connectivity airplane-mode enable`) → background→resume: `ad_skipped home_collapse reason=offline`, `ad_skipped app_open reason=offline`; tắt airplane mode |
| Secret scan | Không có secret/API key; chỉ AdMob **test** IDs công khai (app/interstitial/native/app open/rewarded) |

### 24.3 Chưa kiểm chứng / giới hạn

- **Ad production/fill ngoài Google/Unity mediation**, **Firebase Remote Config/Analytics thật** (`google-services.json`), **UMP form thật**: chưa kiểm chứng (cùng giới hạn §21–§23).
- Nhánh paywall mua xong **không** show in-app interstitial (`purchaseCompleted=true`): xác nhận bằng code (`HabitFlowRoot.kt`), chưa thao tác manual riêng.
- Xoay màn hình/process death đúng lúc app open/in-app interstitial/rewarded đang load/show; font 200%/TalkBack cho splash, dialog `Free slots full`, App Open; tablet: chưa kiểm tra.
- P5.4 không đổi: **chưa push GitHub, chưa cấp quyền Firebase, chưa gửi email**.

## 25. Language screen (giống Mixora) + runtime i18n 18 ngôn ngữ + FAB "New habit" thu gọn + kiểm tra lại launch interstitial (2026-12-24)

Yêu cầu PO: (a) cài thử Habit Diary & so sánh ads, kiểm tra lại vì sao không thấy interstitial khi qua splash như Mixora; (b) thêm màn Language giống Mixora; (c) nút "New habit" thành floating button góc phải, cuộn thì thu gọn thành nút tròn, đứng yên thì giãn lại như ban đầu.

### 25.1 Đã làm

- **Runtime i18n (`core/i18n/`):** `AppLanguage` 18 entry (`SYSTEM("")` theo ngôn ngữ thiết bị + `en es de pt hi vi ar fr id fil th zh ja ko it nl tr`), `AppStrings` nạp `assets/i18n/<code>.json` (key = chuỗi tiếng Anh → bản dịch, thiếu thì fallback về key), `LocalStrings`, `tr(key, args)` cho Compose, `AppStrings.t(...)` cho code thường, `localizedMessage(...)` cho message từ ViewModel (ViewModel vẫn phát chuỗi tiếng Anh, test không phụ thuộc locale), `rememberDateFormatter(pattern)` theo locale, RTL cho Arabic (`LocalLayoutDirection` + `android:supportsRtl="true"`).
- **Language screen (`feature/language/`):** `LanguageScreen` + `LanguageViewModel`; chế độ first-run (tiêu đề "Choose your language" + nút `Start now`, không có nút Back) chạy **trước Onboarding** khi `language_code == null`; chế độ trong Settings (`Settings → Language`, header + Back + nút `Apply`). Hàng `Default language` (trạng thái SYSTEM, phụ đề `Device language`) + 17 ngôn ngữ (tên tiếng Anh + tên bản ngữ), hàng đang chọn nền Butter + dấu check, lưu `language_code` vào DataStore; đổi ngôn ngữ áp dụng tức thời không cần restart. `AndroidManifest` thêm `supportsRtl="true"`.
- **Bản dịch:** 16 file `app/src/main/assets/i18n/<code>.json` (199 key/ngôn ngữ), sinh bởi pipeline `tools/i18n/`: `extract_keys.py` (quét `tr("...")` + danh sách key lookup-only → `keys.json`) → `translate.mjs` (Google Translate endpoint công khai, batch 20, kiểm tra đủ số đoạn, che placeholder `⟦n⟧`, retry 3, map `zh`→`zh-CN`, merge `tools/i18n/overrides/<code>.json`). Tiếng Việt được rà soát tay (~70 override trong `tools/i18n/overrides/vi.json`: STREAK→CHUỖI NGÀY, Check in→Điểm danh, Go Pro→Nâng cấp Pro, Journal→Viết nhật ký, Free slots full→Hết suất miễn phí, Movement→Vận động, Mobility→Giãn cơ, Tune up→Tinh chỉnh, …). 15 ngôn ngữ còn lại là bản dịch máy (xem 25.3).
- **Thay chuỗi hardcode:** Onboarding, Home, Habit detail, Insights, Settings, Paywall, dialog tạo habit, Home collapse ad slot, LaunchSplashScreen dùng `tr(...)`; date label dùng `rememberDateFormatter`.
- **FAB `+ New habit` (Home):** nổi góc dưới-phải (overlay `Box` trên `LazyColumn`, không nằm trong bottom nav), dạng pill có chữ; khi `listState.isScrollInProgress` (derivedStateOf) thu gọn còn nút tròn `+` (icon có `contentDescription = tr("New habit")`, chữ ẩn bằng `AnimatedVisibility`), đứng yên thì giãn lại pill; `animateContentSize`; bottom padding list 96dp để không che habit cuối; RTL tự lật sang góc dưới-trái.
- **Launch interstitial:** nâng `CONSENT_BUDGET_MS` 4000 → 7000ms trong `LaunchAdCoordinator` (consent update ~1.4s + callback `MobileAds.initialize` ~2.7s từng vượt ngân sách 4s → `ad_skipped reason=consent` dù consent đã có); không đổi gap mặc định 30s (giống Mixora `KEY_INTER_AD_GAP = 30_000L`). Chi tiết điều tra + so sánh Habit Diary: `docs/ADS_PLAN.md` §17.
- **Tài liệu:** `docs/UI_UX.md` §14, `docs/ADS_PLAN.md` §17, README, AGENTS §10.

### 25.2 Bằng chứng kiểm chứng (2026-12-24)

| Lệnh / kiểm tra | Kết quả |
|---|---|
| Build sạch (`./gradlew --stop`; `rm -rf app/build build` — xoá sạch, không lỗi; `./gradlew testDebugUnitTest connectedDebugAndroidTest lintDebug assembleDebug --console=plain`) | **BUILD SUCCESSFUL in 2m 8s**; 95 actionable tasks: 95 executed |
| `./gradlew testDebugUnitTest` | **215 pass, 0 failed/error/skipped** (29 XML; thêm `AppLanguageTest` 6 test) |
| `./gradlew connectedDebugAndroidTest` | **12 pass, 0 failed/error/skipped** trên Pixel_4 API 37 (`emulator-5554`) (thêm `DataStoreUserPreferencesRepositoryTest.language_code_defaults_null_and_persists_round_trip`; `HabitFlowUiTest` cập nhật bước chọn ngôn ngữ first-run) |
| `./gradlew lintDebug` | **0 error, 32 warning** |
| `./gradlew assembleDebug` | BUILD SUCCESSFUL; APK 20,249,220 bytes |
| APK & checksum | `dist/habitflow-debug.apk` 20,249,220 bytes, SHA-256 `f7ce5efa2d8daefeca65bfbc0c853860b8d31659ffe8677476fd9752ec2a0eb7`; `sha256sum -c dist/habitflow-debug.apk.sha256` → OK |
| Smoke bản `dist` — cold launch + launch interstitial (fresh data) | `adb install -r dist/habitflow-debug.apk` → `pm clear` → `am start`: cold launch **2673ms**; `consent_info_updated {success=true, can_request_ads=true}` 12:26:52.511 → `ad_requested interstitial launch` 12:26:56.165 → `ad_loaded latency_ms=3224` → `ad_impression interstitial launch` 12:26:59.720 → `ad_paid`; ảnh chụp "This is an interstitial test ad." hiển thị trên splash trước màn Language |
| Smoke bản `dist` — Language first-run → tiếng Việt | Đóng ad → màn `Choose your language` (Default language / Device language, English…Vietnamese, Arabic…); chọn `Tiếng Việt` → `Start now` → onboarding tiếng Việt (`Bỏ qua`, `Thói quen nhỏ, động lực lớn.`, `Cảm thấy khỏe mạnh hơn`, `Tập trung tốt hơn`, `Xây dựng thói quen`, `Chỉ cần khám phá`, `Tiếp tục`) |
| Smoke bản `dist` — Home tiếng Việt + FAB | `Hôm nay`, `Thử Pro`, `MỤC TIÊU HÀNG NGÀY`, `CHUỖI NGÀY`, `Chuỗi ngày an toàn múi giờ`, `7 ngày qua`, weekday content-desc vi, tab `Hôm nay`/`Thống kê`/`Cài đặt`; native `home_collapse` thẻ lớn + validator AdMob test "No implementation issues found" → thu nhỏ thành strip dưới bottom nav; FAB pill `Thói quen mới`; bấm FAB → dialog vi (`Thói quen mới của bạn`, `Tên thói quen`, `Biểu tượng`, `Màu sắc`, `Chọn nhanh`, `Uống nước`, …, `Hủy`, `Tạo thói quen`) |
| Smoke bản `dist` — Settings → Ngôn ngữ | `Ngôn ngữ` → header `Ngôn ngữ`, hàng SYSTEM `Ngôn ngữ mặc định` / `Ngôn ngữ thiết bị`, `Vietnamese` đang chọn (nền Butter + check), nút `Áp dụng` |
| Manual trước đó — Language (trong phiên) | Đổi `English` ↔ tiếng Việt ↔ `العربية` áp dụng ngay trên Settings/Home; Arabic RTL lật bố cục (Settings, Home), phần debug giữ LTR; `Back` trong màn Language về Settings; first-run chỉ hiện 1 lần sau khi đã lưu ngôn ngữ |
| Manual trước đó — FAB | Đứng yên: pill `+ New habit`; đang cuộn/giữ kéo: thu gọn còn nút tròn `+`; dừng cuộn: giãn lại pill; RTL: sang góc dưới-trái |
| Secret scan | Không có secret/API key; chỉ AdMob **test** IDs công khai; không commit `factory/`, `google-services.json`, keystore, `local.properties` |

### 25.3 Chưa kiểm chứng / giới hạn

- **15 ngôn ngữ ngoài tiếng Việt là bản dịch máy** (Google Translate endpoint công khai, chưa có native speaker review); tiếng Việt đã rà soát tay. Cần review trước khi dùng cho UA test ngoài tiếng Việt/tiếng Anh.
- **Habit Diary & Daily Planner** (`habittracker.todolist.tickit.daily.planner`) **không cài được trên emulator** (emulator không đăng nhập Google account, Play Store chặn tải; các mirror APK bị chặn) → so sánh trong `docs/ADS_PLAN.md` §17.2 dựa trên nghiên cứu (§16.1) + trang Play, **chưa phải quan sát trực tiếp**; cần PO cung cấp APK hoặc tài khoản Google trên emulator để đối chiếu live.
- Launch interstitial: cơ chế gap 30s giữ nguyên theo Mixora; nếu relaunch trong vòng 30s sau lần hiện trước thì sẽ thấy `ad_skipped reason=gap` (chủ ý, không phải lỗi). Chưa kiểm chứng ad production/fill ngoài Google.
- Chưa chụp lại font 200%/rotation/TalkBack cho màn Language mới; Arabic RTL mới kiểm tra Settings/Home/Language (chưa kiểm tra Habit detail/Insights/Paywall ở RTL).
- `tools/i18n/translate.mjs` hiện chạy full-run (dịch lại toàn bộ key) vì bản patch incremental không áp dụng được; chỉ là công cụ dev, không vào APK.
- P5.4 không đổi: **chưa push GitHub, chưa cấp quyền Firebase, chưa gửi email**.

## 26. Giữ native Home ad khi chuyển tab Today ↔ Insights ↔ Settings (2026-12-24)

PO phản hồi: "lúc chuyển tab qua lại giữa page home, insights, settings thì vẫn phải giữ lại native ads chứ sao lại ẩn đi vậy".

### 26.1 Đã làm

- **Nguyên nhân:** `HabitFlowRoot.MainScaffold` chỉ compose `HomeCollapseAdStrip` khi `currentRoute == ROUTE_HOME`. Đổi sang Insights/Settings → strip rời composition → `DisposableEffect.onDispose` gọi `onHomeHidden()` → `teardown()` destroy `NativeAd` + ẩn slot; quay lại Home → load ad mới (shimmer rồi mở thẻ lớn lại). Khác Mixora: `NativeCollapseAd` sống ở `BaseActivity` (container dưới bottom nav) nên đổi trang không destroy ad.
- **Sửa:** bỏ điều kiện `currentRoute == ROUTE_HOME` trong `navigation/HabitFlowRoot.kt` — `HomeCollapseAdStrip` nằm trong `bottomBar` của `Scaffold`, hiển thị dưới bottom nav ở **cả 3 tab** Today/Insights/Settings; `HomeCollapseAdViewModel` sống ở `MainScaffold` nên đổi tab không dispose/reload. Giữ nguyên cùng một `NativeAd`: đang `Small` (strip) → vẫn là strip ở tab mới và khi về Home (không shimmer, không load lại); đang `Large` (thẻ lớn overlay) → thẻ lớn vẫn nổi trên tab mới tới khi bấm thu nhỏ (giống overlay gắn root của Mixora). Premium / tắt `native_home_enabled` / offline / hết fill → vẫn teardown + ẩn như cũ (`NativeAdPolicy`).
- **Không đổi:** rời nhóm tab (Habit detail, Paywall, Language — bottom bar ẩn) hoặc app vào background (`ON_PAUSE`) vẫn teardown; quay lại tab load ad mới.
- **Test:** thêm `HomeCollapseAdViewModelTest.staying visible across tab switches keeps the same ad without reloading` (15 test trong class).
- **Tài liệu:** `docs/ADS_PLAN.md` §18, `docs/MONETIZATION.md` §4, README, AGENTS §10.

### 26.2 Bằng chứng kiểm chứng (2026-12-24)

| Lệnh / kiểm tra | Kết quả |
|---|---|
| Build sạch (`./gradlew --stop`; `rm -rf app/build build`; `./gradlew testDebugUnitTest connectedDebugAndroidTest lintDebug assembleDebug --console=plain`) | **BUILD SUCCESSFUL in 2m 10s**; 95 actionable tasks: 95 executed |
| `./gradlew testDebugUnitTest` | **216 pass, 0 failed/error/skipped** (thêm 1 test tab-switch) |
| `./gradlew connectedDebugAndroidTest` | **12 pass, 0 failed/error/skipped** trên Pixel_4 API 37 (`emulator-5554`) |
| `./gradlew lintDebug` | **0 error, 32 warning** |
| `./gradlew assembleDebug` | BUILD SUCCESSFUL; APK 20,249,220 bytes |
| APK & checksum | `dist/habitflow-debug.apk` 20,249,220 bytes, SHA-256 `5a7c0c143df5d88ed74e3efe5f3eaf2f5ff4d230291bbddd1f324d27306a7c34`; `sha256sum -c dist/habitflow-debug.apk.sha256` → OK |
| Manual — tab switch (fresh data, `app-debug.apk`) | Cold launch → launch interstitial (đóng) → Language `English` → `Start now` → Onboarding `Skip` → Home: native `home_collapse` `ad_requested` (13:35:26.787) → `ad_loaded` 13:35:28.056 → `ad_impression`/`ad_paid` 13:35:28.437, thẻ lớn + validator AdMob test "No implementation issues found" → bấm `Minimize ad` → strip dưới bottom nav (`Test Ad: Flood-It!` + `INSTALL`) → tab **Insights**: heading `Insights` + strip vẫn còn nguyên dưới bottom nav, không có shimmer → tab **Settings**: heading `Settings` + strip vẫn còn nguyên → tab **Today**: Home + strip vẫn còn nguyên (không mở lại thẻ lớn, không shimmer); tổng event `home_collapse` trong cả phiên: **1** `ad_requested`, **1** `ad_loaded`, **1** `ad_impression`, **1** `ad_paid` (không reload khi đổi tab). Ảnh chụp: `hf_tabs_insights.png` |
| Secret scan | Không có secret/API key; chỉ AdMob **test** IDs công khai; không commit `factory/` |

### 26.3 Chưa kiểm chứng / giới hạn

- Chưa thao tác manual nhánh đang mở **thẻ lớn** rồi đổi tab (navigation từ Home sang tab khác khi overlay che bottom nav chỉ xảy ra qua nút Settings trên header Home); hành vi theo code là overlay giữ nguyên vì cùng state `Large` ở `MainScaffold`.
- Rời tab sang Habit detail/Paywall/Language rồi quay lại vẫn teardown + load ad mới (giữ phạm vi thay đổi ở chuyển tab như PO yêu cầu); nếu PO muốn giữ ad cả khi mở chi tiết habit/paywall thì cần đổi thêm.
- Chưa kiểm chứng RTL Arabic ở strip (layout strip do `NativeAdView`/LinearLayout tự vẽ); chưa kiểm chứng ad native thật (không validator), Firebase thật, fill ngoài Google.
- P5.4 không đổi: **chưa push GitHub, chưa cấp quyền Firebase, chưa gửi email**.

## 27. Nhắc nhở hằng ngày theo habit — local reminders (2026-12-24)

PO yêu cầu: "làm reminder đi" sau khi so sánh core app với app mẫu (Habit Diary).

### 27.1 Đã làm

- **Dữ liệu:** thêm cột nullable `reminderMinuteOfDay INTEGER` (phút kể từ 00:00 giờ địa phương, 0..1439) vào bảng `habits`; Room nâng `version = 2`, `MIGRATION_1_2` (`ALTER TABLE habits ADD COLUMN reminderMinuteOfDay INTEGER`) + export schema `app/schemas/com.midas.habitflow.data.local.HabitFlowDatabase/2.json`; thêm `Habit.reminderMinuteOfDay` + mapper + `HabitEntity`.
- **Tính giờ:** `domain/reminder/ReminderSchedule.nextTriggerAt(minuteOfDay, now, zone)` — pure Kotlin, dùng `java.time` theo giờ tường (wall-clock) của timezone người dùng, tự xử lý DST (spring-forward/fall-back); nếu giờ hôm nay đã qua hoặc đúng bằng hiện tại → hẹn ngày địa phương kế tiếp. Không dùng UTC epoch day.
- **Lên lịch:** `domain/reminder/ReminderScheduler` + `reminder/AlarmReminderScheduler` (`@Singleton`, `Mutex`) dùng `AlarmManager.setAndAllowWhileIdle(RTC_WAKEUP, …)` **inexact** — không cần quyền `SCHEDULE_EXACT_ALARM`; alarm không bắn sớm hơn giờ hẹn, sau khi bắn receiver tự hẹn ngày kế tiếp. PendingIntent riêng từng habit (requestCode `(habitId and 0x7FFFFFFF).toInt()`, data URI `habitflow://reminder/<id>`, `FLAG_UPDATE_CURRENT`/`FLAG_NO_CREATE`, `FLAG_IMMUTABLE`). Tập habit id đã hẹn lưu trong DataStore (`PreferenceKeys.REMINDER_SCHEDULED_IDS`) để huỷ alarm cũ khi habit bị xoá/archive/tắt nhắc. `rescheduleAll()` chạy trong `MainActivity.onCreate` (`lifecycleScope`, không chặn UI — đặt ở đây thay vì `Application.onCreate` để không mở DB trước khi instrumentation test reset file DB); `sync(habitId)` chạy sau khi đổi reminder/archive/delete.
- **Receiver:** `ReminderRescheduleReceiver` (`BOOT_COMPLETED`, `TIME_SET`, `TIMEZONE_CHANGED`, `MY_PACKAGE_REPLACED` → `rescheduleAll()`); `ReminderReceiver` (Hilt `@AndroidEntryPoint`, `goAsync()` + IO): chỉ bắn khi habit còn active + có reminder + **chưa check-in hôm nay** (tính theo timezone hiện tại); body dùng streak hiện tại (`StreakCalculator.currentStreak` + bridge days): có streak → "Keep your {0}-day streak going — tap to check in.", chưa có → "A tiny win is waiting — tap to check in."; chuỗi lấy theo ngôn ngữ user đã chọn (`AppLanguage.resolve` + `AppStrings.load`); sau khi xử lý luôn `sync(habitId)` để hẹn ngày kế tiếp.
- **Notification:** `ReminderNotifier` — channel `habit_reminders` (`IMPORTANCE_HIGH`, tên/mô tả localize), small icon `ic_notification.xml`, màu accent `0xFF176B52`, `BigTextStyle`, `CATEGORY_REMINDER`, `PRIORITY_HIGH`, `autoCancel`; kiểm tra quyền `POST_NOTIFICATIONS` (Android 13+) và `areNotificationsEnabled()` trước khi post. Tap notification → PendingIntent mở `MainActivity` (`singleTop`, `ACTION_OPEN_HABIT` + `EXTRA_HABIT_ID`) → `MainActivity.pendingHabitId` → `HabitFlowRoot` → `MainScaffold` navigate `habit/<id>` (xử lý cả `onCreate` lẫn `onNewIntent` nên hoạt động cả khi app tắt hẳn).
- **Use case/analytics:** `SetHabitReminderUseCase` validate phút hợp lệ, cập nhật habit, `reminderScheduler.sync`, log event mới `habit_reminder_set` (`habit_id`, `enabled`), có `Mutex`; lỗi → trả `false`, UI hiện overlay "Couldn't save the reminder. Try again."; `ArchiveHabitUseCase`/`DeleteHabitUseCase` gọi `reminderScheduler.sync(habitId)` để huỷ alarm.
- **UI:** Habit detail thêm thẻ `ReminderCard` (BentoMint) — Switch `Daily reminder`, nhãn "Every day at {0}" (định dạng giờ theo locale thiết bị) hoặc "Get a gentle nudge to check in.", nút `Change time`; mở Material3 `TimePicker` trong dialog `Reminder time` (mặc định 09:00, lưu theo giờ thiết bị); bật lần đầu trên Android 13+ xin quyền `POST_NOTIFICATIONS` (từ chối hoặc đã tắt thông báo → snackbar "Notifications are off. Turn them on in system settings to get reminders."); habit đã archive ẩn thẻ. Settings thêm hàng `Notifications` (`On`/`Off`) mở thẳng `ACTION_APP_NOTIFICATION_SETTINGS` của HabitFlow, refresh khi quay lại màn (`LifecycleResumeEffect`).
- **i18n:** thêm 13 key mới (199 → 212) + override tiếng Việt (`tools/i18n/overrides/vi.json` 77 mục); regenerate 16 file `assets/i18n/*.json`.
- **Manifest:** thêm `POST_NOTIFICATIONS`, `RECEIVE_BOOT_COMPLETED`; `MainActivity` `launchMode="singleTop"`; 2 receiver `exported="false"`.
- **Quyết định kỹ thuật:** chọn `setAndAllowWhileIdle` (inexact) thay vì exact alarm — không cần `SCHEDULE_EXACT_ALARM`/`USE_EXACT_ALARM` (bị hạn chế trên Android 12+/Play policy), đánh đổi là thông báo có thể trễ trong cửa sổ inexact/Doze (quan sát trên emulator: cửa sổ 1–9 phút, trễ thực tế 0–3 phút). Phương án thay thế: WorkManager periodic (tối thiểu 15 phút, trễ hơn) hoặc exact alarm (cần quyền, không cần thiết cho habit). Không dùng `AlarmManager.setRepeating` vì không tự tính lại DST/đổi timezone/ngày kế tiếp.

### 27.2 Bằng chứng kiểm chứng (2026-12-24)

| Lệnh / kiểm tra | Kết quả |
|---|---|
| Build sạch (`./gradlew --stop`; `rm -rf app/build build`; `./gradlew testDebugUnitTest connectedDebugAndroidTest lintDebug assembleDebug --console=plain`) | **BUILD SUCCESSFUL in 3m 16s**; 95 actionable tasks: 95 executed |
| `./gradlew testDebugUnitTest` | **227 pass, 0 failed/error/skipped** (216 cũ + `ReminderScheduleTest` 6 + `SetHabitReminderUseCaseTest` 5) |
| `./gradlew connectedDebugAndroidTest` | **13 pass, 0 failed/error/skipped** trên Pixel_4 API 37 (`emulator-5554`) (12 cũ + `HabitFlowMigrationTest.migrate1To2_keepsExistingHabits_andAddsNullableReminderColumn`) |
| `./gradlew lintDebug` | **0 error, 33 warning** |
| `./gradlew assembleDebug` | BUILD SUCCESSFUL; APK 20,288,305 bytes |
| APK & checksum | `dist/habitflow-debug.apk` 20,288,305 bytes, SHA-256 `81fa43800aecd60e0357cb4526340df3b1c75f9435ec4a9a5b4e0ecd7b8e2093`; `sha256sum -c dist/habitflow-debug.apk.sha256` → OK; `adb install -r dist/habitflow-debug.apk` → Success (fresh data), cold launch OK |
| Manual — bật nhắc + thông báo (emulator, bản debug cùng source, ads tắt bằng debug hook `EXTRA_DISABLE_ADS`) | Habit "Read 10 pages" → Habit detail → bật `Daily reminder` → dialog `Reminder time` (mặc định 09:00) → chọn 2:05 PM → Save → dialog quyền `Allow HabitFlow to send you notifications?` → Allow → thẻ hiện "Every day at 2:05 PM", switch ON; `dumpsys alarm`: `RTC_WAKEUP ... com.midas.habitflow`, `origWhen=2026-12-24 14:05:00`, window +55s → 14:05:55 thông báo bắn: title "Read 10 pages", text "A tiny win is waiting — tap to check in.", channel `habit_reminders`, importance 4, color `0xff176b52`, category `reminder`, `flags=AUTO_CANCEL`; alarm tự hẹn lại `2026-12-25 14:05:00`; tap notification (app ở background) → mở Habit detail, notification tự xoá |
| Manual — đổi giờ + bỏ qua khi đã check-in | `Change time` → dialog mở sẵn 2:05 PM → chọn 2:10 PM → lưu (không hỏi lại quyền) → thẻ "Every day at 2:10 PM"; check-in habit hôm nay ("1-day streak"); alarm 14:10 bắn trong cửa sổ (14:10–14:12:11) → **không có notification** (`dumpsys notification` = 0), alarm hẹn lại `2026-12-25 14:10:00` |
| Manual — Settings + tiếng Việt | Settings → `Notifications` (`On`) → mở `com.android.settings/.Settings$AppNotificationSettingsActivity` ("All HabitFlow notifications"); Settings → Language → `Tiếng Việt` → Apply → toàn app đổi tiếng Việt ngay; Habit detail "Nhắc nhở hằng ngày / Mỗi ngày lúc 2:10 PM / Đổi giờ"; đổi giờ sang 2:15 PM → alarm 14:15, bắn 14:16:14 → title "Đọc 10 trang", text "Một thắng lợi nhỏ đang chờ — chạm để điểm danh.", alarm hẹn lại `2026-12-25 14:15:00` |
| Manual — archive huỷ alarm | Habit options → `Lưu trữ` → habit biến khỏi Home (0/0); `dumpsys alarm` hiển thị `Reason=alarm_cancelled rtc=2026-12-24 14:16:27` cho `HABIT_REMINDER`, không còn alarm chờ |
| Manual — app tắt hẳn (process chết) | Tạo habit "Uống nước" → bật reminder 2:20 PM → press Home → `run-as com.midas.habitflow kill -9 <pid>` (`pidof` rỗng) → alarm 14:20 (window +1m48s) bắn 14:21:52: receiver khởi động lại process (pid mới), post notification id=2 title "Uống nước", text "Một thắng lợi nhỏ đang chờ — chạm để điểm danh.", alarm hẹn lại `2026-12-25 14:20:00`; tap notification từ launcher → `MainActivity` cold start mở thẳng Habit detail "Uống nước" (thẻ "Mỗi ngày lúc 2:20 PM", switch ON), notification tự xoá |
| Manual — đổi timezone | Settings hệ thống: tắt `Automatic time zone`, chọn United States → Los Angeles (`America/Los_Angeles`, lúc đó 23:23 PST 23/12) → alarm `origWhen` đổi thành `2026-12-24 14:20:00` (hẹn lại theo 14:20 giờ địa phương mới; nếu không reschedule thì epoch cũ sẽ hiện 23:20); bật lại `Automatic time zone` → về `Asia/Bangkok`, alarm `origWhen=2026-12-25 14:20:00` |
| Manual — từ chối quyền thông báo (dist APK fresh install, 2026-12-24) | `adb uninstall` + `adb install dist/habitflow-debug.apk` (`POST_NOTIFICATIONS` ban đầu chưa cấp) → tạo habit "Read 10 pages" → Habit detail → bật `Daily reminder` → Save (mặc định 9:00 AM) → dialog hệ thống `Allow HabitFlow to send you notifications?` → `Don’t allow` → snackbar `Notifications are off. Turn them on in system settings to get reminders.` hiện đúng copy; switch vẫn OFF, dòng phụ vẫn "Get a gentle nudge to check in."; `dumpsys package` → `POST_NOTIFICATIONS: granted=false` (flags `USER_SET`); `dumpsys alarm` → không có `HABIT_REMINDER` (reminder không được lưu khi bị từ chối) |
| Manual — body có streak > 0 (2026-12-24) | `adb shell cmd alarm set-timezone Pacific/Honolulu` (local 23/12 21:35; app đổi thành `WEDNESDAY, DEC 23`) → check-in "Read 10 pages" → `set-timezone Asia/Bangkok` (24/12 14:35) → Home hiện `1d` / `Longest active: 1d` / `1-day streak`, nút vẫn là `Check in Read 10 pages` (hôm nay chưa check-in) → `pm grant POST_NOTIFICATIONS` → Habit detail → bật reminder, chọn 2:45 PM → Save → thẻ "Every day at 2:45 PM", logcat `ANALYTICS_EVENT name=habit_reminder_set params={habit_id=1, enabled=true}`; alarm `origWhen=2026-12-24 14:45:00` (window +6m21s) → notification bắn 14:47:21 (trễ 2m21s trong cửa sổ): title "Read 10 pages", text + bigText "Keep your 1-day streak going — tap to check in.", channel `habit_reminders`, importance 4, color `0xff176b52`, category `reminder`, `AUTO_CANCEL`; alarm tự hẹn lại `2026-12-25 14:45:00` |
| Manual — reboot (`BOOT_COMPLETED`, 2026-12-24) | `Change time` → 3:00 PM → Save (logcat `habit_reminder_set`; alarm `origWhen=2026-12-24 15:00:00`, window +8m58s) → `adb reboot` (14:48:23 → `sys.boot_completed=1` lúc 14:49:12; **không mở lại app**) → `dumpsys activity broadcasts history`: `BroadcastRecord{... android.intent.action.BOOT_COMPLETED}` enqueue 14:49:16.488, `ReminderRescheduleReceiver` delivered +39s216ms, terminal +831ms → alarm bắn, notification lúc 15:03:12 (trong cửa sổ 15:00:00–15:08:58): title "Read 10 pages", text "Keep your 1-day streak going — tap to check in.", channel `habit_reminders`, `AUTO_CANCEL` → alarm hẹn lại `2026-12-25 15:00:00`. Lưu ý: `dumpsys alarm` gọi lúc 14:49:25 (trước khi hệ thống phát xong `BOOT_COMPLETED`) chưa thấy alarm; receiver chạy ~14:49:55 và đặt lại alarm thành công |
| Secret scan | Không có secret/API key mới; chỉ AdMob **test** IDs công khai; không commit `factory/` |

### 27.3 Chưa kiểm chứng / giới hạn

- **Đã kiểm chứng thêm (2026-12-24):** nhánh từ chối quyền thông báo (dialog → `Don’t allow` → snackbar, không lưu reminder/không tạo alarm); body có streak > 0 ("Keep your 1-day streak going — tap to check in."); reboot (`BOOT_COMPLETED` → `ReminderRescheduleReceiver` đặt lại alarm, notification nổ sau reboot khi app không mở). Chi tiết bảng §27.2.
- Chưa thử `MY_PACKAGE_REPLACED` (cập nhật app đè) và `TIME_SET` (đổi giờ thủ công trong system settings; đổi timezone đã kiểm chứng).
- Cửa sổ inexact alarm quan sát trên emulator: thông báo trễ 0–3 phút trong cửa sổ 1–9 phút tùy lần (14:05 → 14:05:55, 14:15 → 14:16:14, 14:20 → 14:21:52, 14:45 → 14:47:21, 15:00 → 15:03:12); trên máy thật ở Doze sâu có thể trễ lâu hơn (bản chất inexact alarm). Chưa kiểm chứng trên thiết bị thật.
- Nhánh đã cấp quyền nhưng thông báo bị tắt trong system settings (`!areNotificationsEnabled()` → snackbar "Notifications are off…") chưa thao tác thủ công; chưa có test tự động cho `ReminderNotifier`/receiver.
- Chỉ có nhắc hằng ngày (daily) như app mẫu; chưa có chọn ngày trong tuần, snooze hay unarchive.
- Chưa kiểm chứng thông báo với Firebase/UMP thật (vẫn dev fallback), TalkBack cho thẻ reminder/TimePicker, xoay màn hình khi dialog TimePicker mở.
- Các kiểm chứng manual mới (từ chối quyền, streak > 0, reboot) chạy trên `dist/habitflow-debug.apk` cài mới (`adb uninstall` + `adb install`), ads tắt bằng debug hook `EXTRA_DISABLE_ADS`; các mục manual trước (bật/đổi giờ, Settings, tiếng Việt, archive, kill process, đổi timezone) chạy trên bản debug build cùng source trước lần clean cuối.
- P5.4 không đổi: **chưa push GitHub, chưa cấp quyền Firebase, chưa gửi email**.

## 28. Firebase thật — Remote Config + Analytics (2026-12-24)

PO tạo Firebase project `habitflow-4c968` (bật Google Analytics), thêm Android app package `com.midas.habitflow`, tải `google-services.json` thật vào `app/google-services.json` (đã gitignore, **không commit**), và publish Remote Config 30 tham số từ `tools/firebase/remote_config_template.json`.

### 28.1 Đã làm

- Thay `app/google-services.json` placeholder giả bằng file thật của project `habitflow-4c968` (local, không track; không in key ra log/tài liệu). Kiểm tra cấu trúc: `project_id=habitflow-4c968`, package `com.midas.habitflow`, đủ `project_info`/`client`/`api_key` thật (không phải placeholder).
- `docs/FIREBASE_SETUP.md` + `tools/firebase/remote_config_template.json` (30 key khớp 1-1 `remote_config_defaults.xml` + `RemoteConfigFlags`) đã tạo ở commit `b09e650`.
- Rebuild + kiểm chứng toàn bộ luồng Firebase thật (không cần sửa code): Gradle bật plugin Google Services, sinh resource, `FirebaseInitProvider` tạo `FirebaseApp`, `AppModule` chọn `FirebaseFeatureFlagRepository` + `CompositeAnalyticsTracker`.
- Cập nhật `dist/habitflow-debug.apk` + `.sha256` sang bản build có Firebase thật.

### 28.2 Bằng chứng kiểm chứng (2026-12-24)

| Lệnh / kiểm tra | Kết quả |
|---|---|
| Build sạch (`./gradlew --stop`; xoá `app/build` + `build`; `./gradlew testDebugUnitTest connectedDebugAndroidTest lintDebug assembleDebug --console=plain`) | **BUILD SUCCESSFUL**; `testDebugUnitTest` **227 pass, 0 failed**; `connectedDebugAndroidTest` **13 pass, 0 failed** trên Pixel_4 API 37 (`emulator-5554`); `lintDebug` **0 error, 33 warning**; `assembleDebug` OK |
| Resource Google Services | `app/build/generated/res/processDebugGoogleServices/values/values.xml` tồn tại, có `google_app_id`, `gcm_defaultSenderId`, `google_api_key`, `project_id`, `google_storage_bucket` (không in giá trị) |
| APK & checksum | `dist/habitflow-debug.apk` 20,307,201 bytes, SHA-256 `dd5024d0ada430f02b24253d4e4d7ec0fe879e0597702277bab4f124e5bfed80`; hash khớp file `.sha256` (kiểm tra bằng .NET `Get-FileHash`; `sha256sum` không có trên PATH PowerShell) |
| Cài + cold launch (`adb install -r app-debug.apk`; `pm clear`; `am start -W`) | Install Success; LaunchState COLD, TotalTime 4340ms; `pid` chạy ổn định |
| Remote Config fetch/activate thật | Logcat `HabitFlowAnalytics`: `ANALYTICS_EVENT name=remote_config_fetched params={success=true, updated=true, source=firebase}` lúc 16:00:53 (sau `app_open` 16:00:49 và `consent_info_updated` 16:00:51) → chứng minh `Firebase.remoteConfig.fetchAndActivate()` thành công và giá trị Firebase đã áp dụng |
| Settings + Refresh remote config (manual, 2026-12-24) | Mở Settings → mục `DEVELOPER (DEBUG BUILD)` hiển thị `Firebase` / `Configured` + flags đọc từ Firebase (`Ads Enabled`, `Consent Allowed`, `Launch interstitial Enabled`, `Native Home Enabled`, `Free habit limit 3`, …); bấm `Refresh remote config` → snackbar `Remote config refreshed from Firebase.`; logcat `ANALYTICS_EVENT name=remote_config_fetched params={success=true, updated=false, source=firebase}` (template không đổi → `updated=false`, fetch vẫn thành công) |
| Analytics SDK khởi tạo | Logcat tag `FA`: `App measurement initialized, version: 199009`; `FirebaseHeartBeat…preferences_pb` xuất hiện trong `run-as com.midas.habitflow ls files/datastore` (tên file chứa app id thật), xác nhận `FirebaseApp`/Analytics dùng project thật |
| Ads + consent vẫn hoạt động cùng Firebase | Cùng phiên: `ad_requested app_open`, `ad_impression interstitial launch` (AdMob test interstitial hiện trên splash), `ad_loaded app_open latency_ms=3513` |
| Secret scan | `git ls-files` không có `google-services.json`, keystore, `.env`, `local.properties`, `*.pdf`; `git grep` pattern secret chỉ khớp mô tả pattern trong docs; `app/google-services.json` nằm ngoài git (gitignored); không commit file thật/không in API key |

### 28.3 Chưa kiểm chứng / giới hạn

- **Chưa xem Firebase Console DebugView** (cần đăng nhập Console): đã xác nhận SDK Analytics khởi tạo + event đi qua `CompositeAnalyticsTracker`/`FirebaseAnalyticsTracker`, nhưng chưa chụp được danh sách event realtime trên Console.
- **Chưa đổi thử 1 flag trên Console → Refresh** để thấy giá trị mới áp dụng (đã kiểm chứng fetch/activate `success=true, updated=true/false, source=firebase`, Settings hiện `Configured`, snackbar `Remote config refreshed from Firebase.`; chưa sửa `free_habit_limit` rồi quan sát paywall). Nên làm trước khi nộp hoặc lúc quay video demo.
- Chưa kiểm chứng lại nhánh fetch-fail khi airplane mode với Firebase project thật (unit test + lần chạy dev fallback trước đây đã cover logic).
- **Chưa cấp quyền Firebase Viewer** cho email evaluator (chưa có email evaluator) và chưa gửi lời mời Viewer vào Firebase project; đây là việc còn lại phía Firebase Console.
- `app/google-services.json` thật chỉ tồn tại local (không commit theo quy tắc repo); APK nộp có resource Firebase đã compile nên app cài lên máy khác vẫn gọi Remote Config/Analytics của project `habitflow-4c968` (client config của Firebase là công khai theo thiết kế).
- P5.4: **đã push GitHub public** (§29); còn **chưa cấp quyền Firebase Viewer, chưa gửi email nộp bài**.

## 29. Push GitHub repo public & kiểm tra clone sạch (2026-12-24)

PO đã push repo lên GitHub từ Android Studio. Đã kiểm tra lại remote, file trên repo và clone sạch thử build.

### 29.1 Thông tin repo

- **URL:** https://github.com/hoangxuantien0511-dot/midas-habitflow — **Public**, default branch `main`.
- **Commit trên remote khớp local:** `fd600389e3ca38c37d032f65860e8a1bdaab32ec` (`fd60038 docs: narrate product-building process in product notes`).
- **226 file tracked**, có `README.md`, `AGENTS.md`, `.qoder/skills/`, `docs/` (gồm `PRODUCT_NOTES.md`, `SUBMISSION.md`), `dist/habitflow-debug.apk` + `.sha256`.
- **Không có file nhạy cảm:** không có `factory/`, `app/google-services.json`, `local.properties`, `*.pdf`, keystore, `.env`; secret scan nội dung chỉ khớp các dòng mô tả pattern trong tài liệu (không phải secret thật).
- **APK & checksum:** `dist/habitflow-debug.apk` 20,307,201 bytes, SHA-256 `dd5024d0ada430f02b24253d4e4d7ec0fe879e0597702277bab4f124e5bfed80` khớp `dist/habitflow-debug.apk.sha256`.
- AI config đã track là `AGENTS.md` + `.qoder/skills/` (Qoder là AI tool dùng cho repo; không có `.claude` vì không dùng Claude Code — đề cho phép "hoặc file cấu hình của AI tool bạn dùng").

### 29.2 Bằng chứng kiểm tra

| Kiểm tra | Kết quả |
|---|---|
| `gh repo view hoangxuantien0511-dot/midas-habitflow` | `visibility=PUBLIC`, `defaultBranchRef=main`, `pushedAt=2026-12-24T09:22:49Z` |
| `git ls-remote https://github.com/hoangxuantien0511-dot/midas-habitflow.git` | `HEAD` và `refs/heads/main` = `fd600389e3ca38c37d032f65860e8a1bdaab32ec` (khớp local) |
| Clone sạch ra thư mục tạm (`git clone --depth 1 ...`) | 226 file tracked; `README.md`, `AGENTS.md`, `dist/habitflow-debug.apk`, `dist/habitflow-debug.apk.sha256`, `docs/PRODUCT_NOTES.md`, `docs/SUBMISSION.md`, `.qoder/skills/release/SKILL.md` đều có; không có `google-services.json`/`local.properties`/`factory/`/PDF; hash APK khớp `.sha256` |
| Build thử từ clone sạch (`.\gradlew.bat testDebugUnitTest assembleDebug`, JDK 17 + `ANDROID_HOME`, không `local.properties`, không `google-services.json`) | **BUILD SUCCESSFUL in 2m 4s**; **227 unit test pass / 0 failed** (31 XML test suite); sinh APK debug **20,288,713 bytes** (bản dev fallback) |
| So sánh APK clone vs APK nộp | Clone APK 20,288,713 bytes = dev fallback (local/default flags + logcat analytics); `dist/habitflow-debug.apk` 20,307,201 bytes = build kèm `google-services.json` thật (Firebase client config đã compile) nên gọi project `habitflow-4c968` |
| `connectedDebugAndroidTest` trên clone | Chưa chạy lại trên bản clone (cần emulator); trước đó đã chạy 13/13 pass trên Pixel_4 |

### 29.3 File không push — vì sao clone vẫn build được

- `local.properties`: không cần nếu máy có `ANDROID_HOME` hoặc mở bằng Android Studio (IDE tự tạo `local.properties`). README yêu cầu JDK 17 + Android SDK `compileSdk 37` + `ANDROID_HOME`.
- `factory/`: thư mục nháp/legacy untracked, không nằm trong source set; clone sạch build thành công chứng minh không cần.
- PDF đề bài: không liên quan build.
- `app/google-services.json`: tùy chọn khi build. Thiếu file → `BuildConfig.FIREBASE_ENABLED=false`, app dùng dev fallback, build/test vẫn pass. Muốn tự build từ source với Firebase thật thì đặt file thật vào `app/google-services.json` (lấy từ Firebase Console, không commit) rồi build lại; hoặc dùng `dist/habitflow-debug.apk` đã nhúng Firebase thật.

### 29.4 Còn lại để hoàn tất nộp bài

- Cấp quyền **Firebase Viewer** cho email Google của evaluator trên project `habitflow-4c968` (Firebase Console → Project settings → Users and permissions → Add user; chưa có email evaluator).
- Gửi email nộp bài tới `hr@midasstudio.app`, subject `[Android Engineer Test - Họ và tên]`, kèm link repo https://github.com/hoangxuantien0511-dot/midas-habitflow + APK + product notes (chờ PO xác nhận họ tên/SĐT + duyệt nội dung).
- Cập nhật tài liệu link repo + trạng thái push (2026-12-24): `README.md`, `AGENTS.md`, `docs/SUBMISSION.md` (thay `<REPO_URL>` bằng URL thật), `docs/IMPLEMENTATION_PLAN.md` (P5.4a), `docs/ADS_PLAN.md`, `docs/PROGRESS.md`; commit docs và push lên `main`.

## 30. Gradle version catalog + nâng toàn bộ thư viện lên bản mới nhất (2026-12-24, đã push GitHub `main`)

PO yêu cầu tạo Gradle version catalog và nâng các thư viện lên bản mới nhất. Đã thực hiện trong commit `fe86ccd41941185b9257b5e7842065ba3c407817` (`chore(build): add Gradle version catalog and upgrade dependencies`) + commit docs `fa2192eedd2d0be4306b2dd3d862972bac1af653` (`docs: record version catalog upgrade, new APK hash and verification`) trên `main`. Sau khi PO duyệt, đã push ngày 2026-12-24: `git push origin main` → `2b0a31b..fa2192e`, `origin/main` = `fa2192e`; kiểm tra remote: không có `factory/`, `app/google-services.json`, `local.properties`, PDF, keystore, log; `gradle/libs.versions.toml` có trên remote; `dist/habitflow-debug.apk.sha256` = hash mới `4ec43b83…`.

### 30.1 Thay đổi

- **`gradle/libs.versions.toml` (mới):** khối `[versions]`, `[libraries]`, `[plugins]`; `app/build.gradle` dùng alias `libs.*` (`libs.plugins.android.application`, `libs.plugins.kotlin.compose`, `libs.plugins.ksp`, `libs.plugins.hilt`, `libs.plugins.google.services`, `libs.compose.bom`, `libs.androidx.room.runtime`, …). Giữ **Groovy DSL** (`settings.gradle`, `app/build.gradle`), không chuyển `.kts`.
- **Gradle wrapper:** `8.14 → 9.9.4` (`gradlew`, `gradlew.bat`, `gradle/wrapper/gradle-wrapper.jar`, `gradle-wrapper.properties`).
- **AGP:** `8.13.2 → 9.5.3` (built-in Kotlin: bỏ plugin `org.jetbrains.kotlin.android`, bỏ `kotlinOptions`); giữ `namespace = 'com.midas.habitflow'`, `applicationId`, `BuildConfig` fields (`UNITY_GAME_ID`, `FIREBASE_ENABLED`, `UMP_DEBUG_EEA`), điều kiện apply google-services như cũ.
- **`gradle.properties`:** bỏ `android.suppressUnsupportedCompileSdk=37` (AGP 9.5.3 hỗ trợ SDK 37).
- **`app/build.gradle`:** `compileSdk = 37` + `compileSdkMinor = 1`; `ksp libs.kotlin.metadata.jvm`; `constraints { implementation(libs.kotlinx.serialization.core) }` + `androidTestImplementation libs.kotlinx.serialization.json`.
- **Compose:** 8 file đổi `import androidx.hilt.navigation.compose.hiltViewModel` → `import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel` (`HabitDetailScreen`, `HomeScreen`, `InsightsScreen`, `LanguageScreen`, `OnboardingScreen`, `PaywallScreen`, `SettingsScreen`, `HabitFlowRoot`).
- **APK:** `dist/habitflow-debug.apk` + `.sha256` cập nhật bản build mới với `app/google-services.json` thật (local, gitignored).

### 30.2 Version sau nâng cấp (toàn bộ trong `gradle/libs.versions.toml`)

| Nhóm | Version |
|---|---|
| Build | Gradle `9.9.4`, AGP `9.5.3`, Kotlin/Compose plugin `2.5.0`, KSP `2.3.16`, google-services `4.6.0` |
| UI | Compose BOM `2026.12.00` (Material3 `1.5.0`, Compose UI `1.13.1`), Activity Compose `1.13.1`, Lifecycle `2.11.1`, Navigation Compose `2.10.2` |
| DI | Hilt `2.61` (`hilt-android`, `hilt-compiler`), hilt-navigation-compose `1.4.0`, kotlin-metadata-jvm `2.5.0` (KSP) |
| Lưu trữ | Room `2.8.5` (`runtime`, `ktx`, `compiler`, `testing`), DataStore `1.3.0` |
| Coroutines/Serialization | kotlinx-coroutines `1.11.0` (`android`, `test`), kotlinx-serialization `1.13.0` (`core`, `json`) |
| Ads | GMA Next-Gen `1.7.0`, UMP `4.0.0`, Unity Ads `4.22.0` |
| Firebase | BoM `35.3.0` (Analytics `24.0.0`, Remote Config `24.0.2`) |
| Test | JUnit `4.13.2`, androidx.test.ext:junit `1.3.0`, runner `1.7.0`, core `1.7.0`, espresso-core `3.7.0` |

### 30.3 Quyết định kỹ thuật & trade-off

- **AGP 9.5.3 built-in Kotlin:** AGP 9 tự compile Kotlin nên bỏ plugin `org.jetbrains.kotlin.android` và block `kotlinOptions`; vẫn giữ plugin Compose `2.5.0`. AGP `9.5.3` yêu cầu Gradle tối thiểu `9.6.0` → nâng wrapper lên `9.9.4`. Tiếp tục dùng Groovy DSL theo cấu trúc repo.
- **`compileSdkMinor = 1`:** Compose BOM `2026.12.00` kéo `foundation-android`/`ui-android` `1.13.1` yêu cầu `compileSdk >= 37.1`; SDK đã có platform `android-37.1`. Cú pháp Groovy cho AGP 9: `compileSdk = 37` + `compileSdkMinor = 1`; `targetSdk = 37` giữ nguyên.
- **KSP + Hilt 2.61:** Hilt compiler `2.61` cần `kotlin-metadata-jvm` mới hơn; thêm `ksp libs.kotlin.metadata.jvm` (`org.jetbrains.kotlin:kotlin-metadata-jvm:2.5.0`).
- **Lệch serialization trong androidTest:** Room `2.8.5` (`room-migration`) kéo `kotlinx-serialization-json:1.8.1` trong khi Lifecycle `2.11.1` consistent resolution pin `kotlinx-serialization-core:1.7.3` → `HabitFlowMigrationTest` fail `java.lang.AbstractMethodError` (`GeneratedSerializer.typeParametersSerializers…`, `FieldBundle$$serializer`). Đã align `kotlinx-serialization` về `1.13.0` (catalog dùng chung cho `core` + `json`; `constraints { implementation(libs.kotlinx.serialization.core) }` trong `app/build.gradle`; `androidTestImplementation libs.kotlinx.serialization.json`). Đây là dependency của test migration (`room-testing`), app runtime không dùng serialization trực tiếp; constraint giữ cả graph đồng nhất. Lint sau đó không còn gợi ý `NewerVersionAvailable`.
- **Firebase BoM 35.3.0:** trước đây fail với Kotlin `2.1.0` vì `play-services-measurement-api/impl-24.0.0` compile bằng metadata `2.4.0`; sau khi nâng Kotlin `2.5.0` đã build xanh, nên nâng luôn BoM `34.5.0 → 35.3.0` và kiểm chứng lại Firebase thật.
- **`hiltViewModel`:** chuyển sang package `androidx.hilt.lifecycle.viewmodel.compose` (package cũ deprecated ở Hilt Navigation Compose `1.4.0`), không đổi hành vi.
- **Cảnh báo compile còn lại (không chặn build, log có 58 dòng `w:`):** `runCatching` unused return value; tên tham số callback GMA lệch supertype; Unity Ads `4.22.0` deprecate API legacy `UnityAds` init/load/show (`UnityInterstitialSource.kt` — chỉ chạy khi có game ID, cần migrate nếu dùng Unity thật); `quadraticBezierTo` → `quadraticTo`; constructor `Locale` trong test; `createEmptyComposeRule` deprecated trong androidTest (v2 dùng `StandardTestDispatcher`, cần rà soát đồng bộ test nếu migrate). Không tắt cảnh báo, không bỏ test.

### 30.4 Bằng chứng kiểm chứng (2026-12-24)

| Hạng mục | Kết quả |
|---|---|
| Clean build (`.\gradlew.bat --stop`; `.\gradlew.bat clean testDebugUnitTest connectedDebugAndroidTest lintDebug assembleDebug --console=plain`, JDK 17, có `app/google-services.json` thật) | **BUILD SUCCESSFUL in 1m 42s**, 99 actionable tasks (98 executed, 1 up-to-date) |
| `testDebugUnitTest` | **31 XML suite, 227 test, 0 failure/0 error/0 skipped** |
| `connectedDebugAndroidTest` | **13 test, 0 failure/0 error/0 skipped** trên `Pixel_4(AVD) - 17` (`emulator-5554`, API 37) |
| `lintDebug` | **0 error, 6 warning, 2 hint** (8 issue): `ConfigurationScreenWidthHeight` ×3, `DataExtractionRules`, `ObsoleteSdkInt` (`mipmap-anydpi-v26` do minSdk 26), `UnusedResources` (`remote_config_defaults.xml`); hint `AutoboxingStateCreation` ×2. Không còn `NewerVersionAvailable` (trước nâng cấp 33 warning, phần lớn là gợi ý version) |
| `assembleDebug` + `dist` | APK **27,738,761 bytes**, SHA-256 `4ec43b83592b104f89670177dc0a1370a281b4eaa77024ab4953ea1b3fd90168`; copy sang `dist/habitflow-debug.apk`, cập nhật `dist/habitflow-debug.apk.sha256`; `sha256sum -c habitflow-debug.apk.sha256` (Git Bash) → `habitflow-debug.apk: OK` |
| Clone sạch commit `fe86ccd` (thư mục tạm, không `google-services.json`, không `local.properties`, không `factory/`) | `git clone . <tmp>`; `.\gradlew.bat testDebugUnitTest assembleDebug --console=plain` → **BUILD SUCCESSFUL in 1m 21s**, 52 tasks, 31 suite/**227 test pass, 0 failure**; APK dev fallback **27,736,657 bytes**, SHA-256 `69e13be85da97a06d6b592e456ff6ac966bb9e64303cacdd9e475d8afc50b0cf` (khác `dist` 27,738,761 bytes vì bản `dist` nhúng cấu hình Firebase thật) |
| Manual emulator (`emulator-5554`, cài sạch APK mới, `app/google-services.json` thật) | Cold launch **3962ms**; logcat `FA: App measurement initialized, version: 199009`; `HabitFlowAnalytics`: `app_open` → `consent_info_updated` → **`remote_config_fetched params={success=true, updated=true, source=firebase}`** → `ad_requested launch` → `ad_loaded` 2936ms → `ad_impression` + `ad_paid` (AdMob test interstitial trên splash); `app_open` `ad_loaded` 2935ms → `ad_skipped onboarding`; Language screen hiển thị 18 ngôn ngữ → English → onboarding 3 bước → Skip → Home; native `home_collapse`: `ad_requested` (`unit_source=test`) → `ad_loaded` **1232ms** → `ad_impression` + `ad_paid`; chuyển sang Insights → strip native vẫn hiển thị dưới bottom nav; tạo habit `Drink water` qua `New habit` → Home `1 HABIT`; check-in → `1/1`, `All done! You're doing great.`, `Checked in Drink water. Tap to undo`, `1-day streak`, calendar hôm nay done |

### 30.5 Chưa kiểm chứng / giới hạn sau nâng cấp

- Chưa chạy lại toàn bộ manual matrix (timezone bay, notification nhắc nhở, EEA UMP form, dark mode, font 200%, rotation, process death, 20 habit perf) trên APK mới; các luồng này đã kiểm chứng trước nâng cấp và code domain/UI/ads không đổi ngoài import `hiltViewModel`. Đã chạy lại 13/13 instrumented test + manual các màn chính (Language, Onboarding, Home, Insights, tạo habit, check-in, native ad, launch interstitial, Firebase thật).
- Chưa kiểm chứng runtime Unity Ads với API mới (legacy API deprecated nhưng còn compile; cần game ID + migrate).
- APK debug tăng ~20.3 MB → ~27.7 MB do các thư viện mới (debug, chưa R8/minify).
- **Đã push GitHub `main`** (PO duyệt 2026-12-24): `2b0a31b..fa2192e` (`fe86ccd` build/catalog/APK + `fa2192e` docs); `origin/main` = `fa2192e`, secret scan + tree check sạch trước/sau push. Hash/size APK mới (27,738,761 bytes / `4ec43b83…`) đã khớp `dist/habitflow-debug.apk.sha256` trên remote nên dùng được cho email nộp bài.
- P5.4 vẫn còn: cấp quyền **Firebase Viewer** cho email evaluator (chưa có email), PO duyệt nội dung email + gửi email tới `hr@midasstudio.app`.

## 31. Ads placement mở rộng (Language, Onboarding full-screen, Habit Detail banner) + Settings redesign + fix validator + push cuối (2026-12-25, đã push GitHub `main`)

PO yêu cầu làm tiếp các placement theo hướng Mixora (native ở Language, native full-screen giữa onboarding, banner ở Habit detail), làm lại UI Settings, rồi **"commit và push cho tôi đi"**. Đã commit và push lên `main` ngày 2026-12-25:
- `00767b0` — `feat(ads): add Language, onboarding full-screen and Habit Detail ad placements` (22 file, +2045/−67)
- `192ef31` — `feat(settings): redesign Settings screen and expose new placement overrides` (`SettingsScreen.kt` +485/−72, `SettingsViewModel.kt` +28)
- `515033a` — `fix(ads): disable GMA native validator overlay on test ads` (`AdsInitializer.kt`)
- `ec71257` — `chore(dist): update debug APK with new placements and validator fix` (`dist/habitflow-debug.apk` + `.sha256`)
- `5d85033` — `docs: record 2026-12-25 ad placements, Settings redesign, validator fix and new APK` (13 file tài liệu).

**Push (2026-12-25, PO duyệt "commit và push cho tôi đi"):** `git push origin main` → `5198508..5d85033  main -> main`; `git ls-remote origin refs/heads/main` = `5d85033b140752dd0039b0cd4d27311b903b1616`; kiểm tra `origin/main`: 232 file tracked, không có `google-services.json`/`factory/`/`local.properties`/PDF/keystore; `origin/main:dist/habitflow-debug.apk` 27,837,317 bytes, `dist/habitflow-debug.apk.sha256` = `ac55186b709b9f33af807eab9c83ae94db5cf3b743ddeeffc282d706a45fe3c9 *habitflow-debug.apk` khớp APK local. Sau đó có thêm commit tài liệu ghi nhận push (hash mới nhất: `git log -1`).

### 31.1 Thay đổi

- **Language screen (first run) — dual native slot:** `LanguageNativeAdViewModel` + `LanguageNativeAdSlot` trong `NativeAdTemplates.kt`. Placement `language_native_1` (slot đầu, floor `high`) và `language_native_2` (preload sẵn, floor `normal`); waterfall `admob_native_language_1_unit_ids` / `admob_native_language_2_unit_ids` (trống → test native ID `ca-app-pub-3940256099942544/2247696110`); chạm chọn ngôn ngữ lần đầu → crossfade sang slot 2 (unit khác) và log `floor_tier` (`test`/`high`/`normal`) từ `AdUnitCatalog.floorTier(csv, index, total)`.
- **Onboarding — native full-screen `onboarding_native_full`:** `OnboardingFullNativeAdViewModel` + overlay `OnboardingFullNativeAdOverlay` (badge `Ad`, media, headline/body, CTA `INSTALL`, nút `Close`); hiện giữa bước 2 (`habits`) và bước 3 (`ready`); preload sẵn từ Language screen (`onPreloadOnboardingAd` trong `HabitFlowRoot`), chỉ show khi ad ready + consent + online + chưa Premium + cờ bật; nếu chưa ready/không đủ điều kiện thì đi tiếp im lặng; đóng → log `ad_dismissed` (kèm `shown_duration_ms`) rồi vào bước 3; waterfall `admob_native_onboarding_unit_ids`.
- **Habit detail — anchored adaptive banner `habit_detail_banner`:** `HabitDetailBannerAd.kt` (`HabitDetailBannerSlot` gắn `Scaffold.bottomBar` của Habit detail, giữ `WeakReference<Activity>` cho anchored adaptive banner, shimmer khi load, teardown khi rời màn); waterfall `admob_banner_habit_detail_unit_ids`, fallback `AdUnitCatalog.TEST_BANNER = "ca-app-pub-3940256099942544/6300978111"`; event `ad_requested/ad_loaded/ad_impression/ad_paid` với `placement=habit_detail_banner`.
- **Home collapse native — palette-aware:** `HomeCollapseAdSlot` dùng `rememberAdPalette()` (light/dark), thay màu tối hard-code bằng token `surface/border/shimmerBase/shimmerHi/mediaBacking/badgeBg/badgeText`, `MediaView` scale `FIT_CENTER`; cùng hành vi collapsible/strip/giữ ad khi chuyển tab như §18, §26.
- **Remote Config 38 key:** thêm 8 key — `native_language_1_enabled`, `admob_native_language_1_unit_ids`, `native_language_2_enabled`, `admob_native_language_2_unit_ids`, `native_onboarding_full_enabled`, `admob_native_onboarding_unit_ids`, `banner_habit_detail_enabled`, `admob_banner_habit_detail_unit_ids`; `AppFlags`, `RemoteConfigFlags`, `remote_config_defaults.xml` và `tools/firebase/remote_config_template.json` khớp 1-1 (38 key); `NativeAdPolicy.decide(flags, premium, placementEnabled, consent, online)` thêm tham số switch theo placement.
- **Debug overrides 10 toggle:** `DebugAdOverrides`/`DebugOverrideState` +4 (`native_language_1`, `native_language_2`, `native_onboarding_full`, `banner_habit_detail`); dialog `Ads debug` trong Settings có 10 toggle (`Ads enabled`, `Launch interstitial`, `In-app interstitial`, `App open ad`, `Rewarded ad`, `Native ad on Home`, `Native Language 1`, `Native Language 2 (click)`, `Native Full (Onb 2→3)`, `Banner Habit Detail`) + `Use Remote Config values`; InfoRows debug bổ sung 4 dòng tương ứng.
- **Settings UI redesign:** `PlanCard` hero (nền lilac cho Free / mint cho Pro, stamp `PRO`), nhóm `Notifications` (StatusPill On/Off) + `Language`, nhóm `About` (Privacy policy, Privacy options khi UMP yêu cầu, Terms, Version), nhóm `Developer` (debug only: Remote Config, Ads debug, Reset onboarding, Reset demo entitlement); row có icon pastel; giữ nguyên test tag/contentDescription/analytics.
- **Fix validator AdMob đè nút `Start now`:** popup **AdMob Native Validator** (test ad) nằm đè vùng CTA của Language screen, chặn tap `Start now`. Validator đã xác nhận "No implementation issues found" trước đó, nên gọi `.setNativeValidatorDisabled()` trên `InitializationConfig.Builder(appId)` trong `AdsInitializer.kt` (API: https://developers.google.com/admob/android/next-gen/native/validator — kiểm tra 2026-12-25). Không còn popup validator; `Start now` tap được ngay.
- **Tests:** thêm `AdUnitCatalogTest` (3: floor tier test/high/normal + unit fallback), `NativeAdPolicyTest` (+1 cho switch placement), `RemoteConfigFlagsTest` cập nhật cho 38 key, `Fakes.FakeDebugAdOverrides` mở rộng 10 toggle → tổng **231 unit test**.

### 31.2 Bằng chứng kiểm chứng (2026-12-25)

| Hạng mục | Kết quả |
|---|---|
| Clean build (`.\gradlew.bat --stop`; `.\gradlew.bat clean testDebugUnitTest connectedDebugAndroidTest lintDebug assembleDebug --console=plain`, JDK 17, có `app/google-services.json` thật) | **BUILD SUCCESSFUL in 2m 48s** (log `C:\Users\tienh\AppData\Local\Temp\habitflow-build-push.log`) |
| `testDebugUnitTest` | **32 XML suite, 231 test, 0 failure/0 error/0 skipped** |
| `connectedDebugAndroidTest` | **13 test, 0 failure/0 error/0 skipped** trên `Pixel_4(AVD) - 17` (`emulator-5554`, API 37) |
| `lintDebug` | **0 error, 7 warning, 2 hint** (9 issue): `ConfigurationScreenWidthHeight` ×4 (`HomeCollapseAdSlot` ×3 + `NativeAdTemplates` ×1), `DataExtractionRules`, `ObsoleteSdkInt`, `UnusedResources` (`remote_config_defaults.xml`); hint `AutoboxingStateCreation` ×2 |
| `assembleDebug` + `dist` | APK **27,837,317 bytes**, SHA-256 `ac55186b709b9f33af807eab9c83ae94db5cf3b743ddeeffc282d706a45fe3c9`; copy sang `dist/habitflow-debug.apk`, cập nhật `dist/habitflow-debug.apk.sha256`; `sha256sum -c habitflow-debug.apk.sha256` (Git Bash) → `habitflow-debug.apk: OK` |
| Manual emulator (`emulator-5554`, APK có fix validator, `app/google-services.json` thật) | Fresh launch → splash interstitial → `Close` → Language screen có native ad, **không còn popup validator**, chỉ 1 window HabitFlow; tap `English` → `Start now` → onboarding mở, `language_code` lưu, `validatorOpen=False`. Onboarding: `Feel healthier` → `Continue` → `Pick your first habits` → `Continue` → overlay `OnboardingFullNativeAdOverlay` (Flood-It!, badge `Ad`, headline/body/`INSTALL`/`Close`) → `Close` → bước `ready`; log `ad_dismissed placement=onboarding_native_full floor_tier=test shown_duration_ms=24086`, `onboarding_step_viewed step=ready`. `Start my streak` → Home: `habit_created`/`onboarding_completed`; native `home_collapse` load 813ms → `ad_impression`/`ad_paid` (thẻ lớn đúng palette light: nền giấy/trắng, CTA lilac, icon Google Ads, có `Minimize ad`). `Minimize ad` → strip dưới bottom nav; cuộn lên → habit `Drink water` → Habit detail (`habit_detail_viewed`) → banner `ad_requested banner placement=habit_detail_banner` → `ad_loaded latency_ms=1976` → `ad_impression`/`ad_paid` (ảnh "Test Ad", đã kiểm tra rồi xoá ảnh tạm). |
| Secret scan | Staged/committed files chỉ có AdMob **test ID** công khai; không có `google-services.json`, `local.properties`, keystore, API key thật; `factory/` vẫn untracked local-only (không commit) |

### 31.3 Chưa kiểm chứng / giới hạn

- **8 RC key mới chưa publish lên Firebase Console** (Console hiện vẫn 30 param từ 2026-12-24): app dùng default local cho 4 placement mới (`*_enabled=true`, CSV trống → test ID). Cần PO publish lại toàn bộ **38 key** từ `tools/firebase/remote_config_template.json` để bật/tắt/chỉnh unit từ xa; các key mới chỉ hoạt động khi Console có chúng.
- Chưa kiểm chứng: dark mode/font 200%/rotation/TalkBack cho native Language, overlay onboarding full-screen và banner Habit Detail; Language slot 2 crossfade khi tap ngôn ngữ (đã có code + test policy, chưa quay lại kiểm tra trên emulator trong phiên này); nhánh fail/disabled/offline/premium của 4 placement mới trên UI (đã có `NativeAdPolicy` + unit test); Home collapse giữ strip khi đổi tab trên APK mới; ad native/banner thật không có validator.
- Các luồng cũ (timezone bay, reminder, EEA UMP, process death, 20 habit perf, clone sạch không `google-services.json` từ commit mới) chưa chạy lại trên APK này; instrumented 13/13 pass trong clean build.
- Firebase Viewer cho evaluator + email nộp bài vẫn chờ PO (xem `docs/SUBMISSION.md`).

## 32. Language screen compact layout + APK mới + interview prep (code/APK 2026-12-25, docs 2026-12-29, đã có trên GitHub `main`)

PO yêu cầu làm gọn màn Language (giống Mixora: nhiều ngôn ngữ hiện ngay trên màn đầu, CTA gọn, vẫn giữ native ad). Code/APK đã commit và có trên `main` từ 2026-12-25; tài liệu + `docs/INTERVIEW_PREP.md` (chuẩn bị Round 3 phỏng vấn 11h00 31/12/2026) cập nhật ngày 2026-12-29.

### 32.1 Thay đổi

- **`LanguageScreen.kt` compact (`c3c0b2e`, +131/−41):**
  - First run: bỏ hero header lớn → `Spacer(10.dp)` + tiêu đề `Choose your language` **26sp/30sp Black**, subtitle **13sp/17sp Medium**, khoảng cách 6dp trước danh sách.
  - Danh sách: `LazyVerticalGrid` **2 cột** (spacing 8dp) — hàng `Default language` full-width (`GridItemSpan(maxLineSpan)`), 17 ngôn ngữ còn lại dạng tile 2 cột (tên tiếng Anh 13sp/17sp SemiBold/Black, tên bản ngữ 11sp/14sp Medium, `maxLines=1`, `TextOverflow.Ellipsis`), tile bo 16dp, `heightIn(min=48.dp)`, padding 12/6dp.
  - Hàng `Default language`: bo 16dp, min cao 48dp, padding 14/8dp; check tròn 18dp gộp trong `SelectedCheck()`.
  - CTA `Start now` / `Apply`: `minHeight=48.dp`, `verticalPadding=10.dp`, `horizontalPadding=16.dp`, chữ 15sp/18sp ExtraBold; vẫn `AnimatedVisibility` khi đã chọn ở first-run.
  - Native ad `LanguageNativeAdSlot` giữ nguyên logic/slot 1→2 crossfade, chỉ giảm padding trên từ 8dp → **6dp**.
  - Settings variant (`firstRun=false`): giữ header Back 48dp + `headlineSmall` `Language`, grid 2 cột, CTA `Apply` luôn hiện; giữ nguyên `Role.RadioButton`, `semantics { selected }`, nội dung `tr(...)`, analytics/native ad/RC.
- **Không đổi:** flow chọn ngôn ngữ/`language_code` DataStore, 18 ngôn ngữ, 212 i18n keys, native dual slot + onboarding full-screen preload, test-critical semantics (`Back`, `Start now`, `Apply`), analytics events.

### 32.2 Bằng chứng kiểm chứng (2026-12-25)

| Hạng mục | Kết quả |
|---|---|
| Clean build (`.\gradlew.bat --stop`; `.\gradlew.bat clean testDebugUnitTest connectedDebugAndroidTest lintDebug assembleDebug --console=plain`, JDK 17, có `app/google-services.json` thật) | **BUILD SUCCESSFUL in 3m 48s**, 99 tasks |
| `testDebugUnitTest` | **32 XML suite, 231 test, 0 failure/0 error/0 skipped** |
| `connectedDebugAndroidTest` | **13 test, 0 failure/0 error/0 skipped** trên `Pixel_4(AVD) - 17` (`emulator-5554`, API 37) |
| `lintDebug` | **0 error, 7 warning, 2 hint** (không đổi so với §31) |
| `assembleDebug` + `dist` | APK **27,837,317 bytes**, SHA-256 `2d338aa6ad7a2f4fdc8fbbf9432adb0aa3e04ce91490ccca08311bdf590bb230`; `dist/habitflow-debug.apk` + `.sha256` cập nhật; `(cd dist && sha256sum -c habitflow-debug.apk.sha256)` → `habitflow-debug.apk: OK`; artifact `app/build/outputs/apk/debug/app-debug.apk` cùng hash |
| Manual emulator (`emulator-5554`, cài `dist` APK) | Language light: tiêu đề 1 dòng, grid 2 cột thấy 10+ ngôn ngữ phía trên ad, native ad vẫn hiển thị; dark mode render đúng; tap `English` → `Start now` vào onboarding; Settings → Language → `العربية` + `Apply` → RTL Arabic; sau đó reset emulator (light mode + clear app data) |

### 32.3 Commit & push (đã push + verify remote 2026-12-29)

- `c3c0b2e` — `feat(language): compact Language screen layout` (`LanguageScreen.kt`)
- `c4ebd49` — `chore(dist): update debug APK for compact Language screen` (`dist/habitflow-debug.apk`, `.sha256`)
- `b1df10a` — `docs: record compact Language screen, APK hash and Round 3 interview prep` (12 file docs: README, AGENTS, PROGRESS, UI_UX, ADS_PLAN, SUBMISSION, FIREBASE_SETUP, ARCHITECTURE, PRODUCT_NOTES, IMPLEMENTATION_PLAN, TEST_PLAN + `docs/INTERVIEW_PREP.md` 514 dòng)
- **Push (2026-12-29, PO duyệt "làm đi" cho cả 2 việc):** `git push origin main` → `c4ebd49..b1df10a  main -> main`; `git ls-remote origin refs/heads/main` = `b1df10a07c51ac816756d328e0530e253acbb805`; `git rev-parse HEAD` = `origin/main` = `b1df10a07c51ac816756d328e0530e253acbb805`.
- **Kiểm tra remote `origin/main`:** 233 file tracked; `docs/INTERVIEW_PREP.md`, `gradle/libs.versions.toml`, `dist/habitflow-debug.apk` + `.sha256`, `docs/PROGRESS.md` đều có mặt; **không có** `google-services.json`, `factory/`, `local.properties`, `*.pdf`, keystore, `.env`; `git show origin/main:dist/habitflow-debug.apk.sha256` = `2d338aa6ad7a2f4fdc8fbbf9432adb0aa3e04ce91490ccca08311bdf590bb230 *habitflow-debug.apk` (khớp APK local). Secret scan các file docs vừa sửa sạch (chỉ còn tham chiếu tên file + AdMob test ID công khai).
- **Follow-up docs (2026-12-29):** commit `eaf054b` (`docs: record verified push b1df10a on main`) ghi nhận push trên và push tiếp lên `main`; remote tối thiểu đã kiểm tra là `eaf054b` (sau commit này remote tiến thêm 1 commit docs, không đổi code/APK/checksum).

### 32.4 Chưa kiểm chứng / giới hạn

- Font 200%, rotation, TalkBack cho Language grid 2 cột mới.
- Language slot 2 crossfade khi tap ngôn ngữ lần đầu trên UI (mới có code + unit test policy).
- Clone sạch từ commit mới (không `google-services.json`) và các luồng cũ (timezone bay, reminder, EEA UMP, process death, 20 habit) trên APK mới; instrumented 13/13 pass trong clean build.
- Firebase Console mới publish 30/38 RC key (8 key placement mới dùng default local); DebugView chưa kiểm chứng; Firebase Viewer + email nộp bài chờ PO.
