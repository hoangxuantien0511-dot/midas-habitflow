# Progress — HabitFlow

Cập nhật lần cuối: 2026-12-23 (Phase 0) · Người cập nhật: Lead Orchestrator (Qoder)

## 1. Trạng thái tổng quan

| Phase | Trạng thái | Ghi chú |
|---|---|---|
| Phase 0 — Initialization | **DONE — chờ PO phê duyệt** | Đã tạo tài liệu, AI workflow/skills, kiểm tra môi trường, commit docs; xem §2–§4 |
| Phase 1 — Foundation & Domain | NOT_STARTED | Chờ PO duyệt |
| Phase 2 — Core UX | NOT_STARTED | |
| Phase 3 — Monetization & Firebase | NOT_STARTED | Blocker: Firebase config, ad accounts (một phần) |
| Phase 4 — QA & Hardening | NOT_STARTED | |
| Phase 5 — Release & Submission | NOT_STARTED | Chờ PO duyệt push/nộp |

**Gate hiện tại:** chờ Product Owner phê duyệt báo cáo Phase 0 trước khi bắt đầu Phase 1.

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
