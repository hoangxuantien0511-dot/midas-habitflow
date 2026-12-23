# HabitFlow — MIDAS Studio Android Engineer Test

HabitFlow là ứng dụng habit tracker cho người dùng Mỹ 18–30 tuổi, được xây dựng cho bài test **MIDAS Studio Android Engineer Test**. Sản phẩm hướng tới trải nghiệm "tiny wins, low-guilt" và sẵn sàng cho UA test qua TikTok Ads với monetization hybrid IAA + IAP.

- **Package:** `com.midas.habitflow`
- **Stack:** Kotlin, Jetpack Compose, Material 3, MVVM + Clean Architecture, Hilt, Room, Coroutines/Flow/StateFlow, GMA Next-Gen SDK, Firebase Remote Config + Analytics.
- **Trạng thái:** Phase 0 — Initialization hoàn tất, đang chờ Product Owner phê duyệt trước Phase 1. Xem [docs/PROGRESS.md](docs/PROGRESS.md).
- **Deadline nộp bài:** 12h00 ngày 26/12/2026.

## Tài liệu

| Tài liệu | Nội dung |
|---|---|
| [AGENTS.md](AGENTS.md) | Hướng dẫn cho AI agent: vai trò, phase gate, quy tắc bất biến, build |
| [docs/REQUIREMENTS.md](docs/REQUIREMENTS.md) | Yêu cầu đề bài, acceptance criteria, quality gates |
| [docs/PRODUCT_STRATEGY.md](docs/PRODUCT_STRATEGY.md) | Định vị, người dùng mục tiêu, chiến lược MVP |
| [docs/MARKET_RESEARCH.md](docs/MARKET_RESEARCH.md) | Phân tích thị trường/đối thủ, giả định cần kiểm chứng |
| [docs/PRD.md](docs/PRD.md) | Persona, user stories, đặc tả tính năng |
| [docs/UI_UX.md](docs/UI_UX.md) | Design system, screen spec, accessibility |
| [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) | Kiến trúc, package, schema, quyết định kỹ thuật |
| [docs/TIMEZONE_STRATEGY.md](docs/TIMEZONE_STRATEGY.md) | Thuật toán streak theo timezone và test cases |
| [docs/MONETIZATION.md](docs/MONETIZATION.md) | Mock paywall, ads placement, GMA Next-Gen, multi-network |
| [docs/ANALYTICS.md](docs/ANALYTICS.md) | Analytics event taxonomy, Remote Config catalog |
| [docs/AB_TESTING.md](docs/AB_TESTING.md) | Kế hoạch A/B test và KPI |
| [docs/TEST_PLAN.md](docs/TEST_PLAN.md) | Test pyramid, matrix, exit criteria |
| [docs/IMPLEMENTATION_PLAN.md](docs/IMPLEMENTATION_PLAN.md) | Kế hoạch triển khai theo phase và milestone |
| [docs/PROGRESS.md](docs/PROGRESS.md) | Trạng thái, bằng chứng kiểm chứng, rủi ro, chờ duyệt |

## Cấu trúc repo (dự kiến)

```text
AGENTS.md
.qoder/skills/<role>/SKILL.md    # 10 project skills cho AI Agent Team
docs/                            # tài liệu sản phẩm & kỹ thuật
app/                             # Android app (single module)
  src/main/java/com/midas/habitflow/
  src/test/                      # unit tests
  src/androidTest/               # UI/instrumentation tests
gradle/, gradlew, gradlew.bat    # Gradle wrapper
dist/                            # APK nộp bài (không bị gitignore)
```

Thư mục `app/` hiện mới ở mức bootstrap; mã nguồn đầy đủ sẽ được triển khai từ Phase 1 sau khi PO phê duyệt.

## Yêu cầu môi trường

- **JDK 17** (không dùng Java 11 đang có trên PATH). Trên máy hiện tại:
  `JAVA_HOME=C:\Users\tienh\scoop\apps\temurin17-jdk\current`.
- **Android SDK** với `compileSdk 36`, build-tools 36.0.0; biến môi trường `ANDROID_HOME`.
- **Gradle:** dùng Gradle wrapper trong repo (không cần cài Gradle toàn cục).
- **Firebase (tùy chọn khi build dev):** không commit `google-services.json`. Khi chưa có file này, app dùng local/default feature flags + analytics logger nội bộ. Khi có file đặt tại `app/google-services.json` (đã gitignore), plugin Google Services được bật và dùng Firebase Remote Config/Analytics thật.

## Build & test

```bash
# Git Bash trên Windows
export JAVA_HOME="/c/Users/tienh/scoop/apps/temurin17-jdk/current"
export PATH="$JAVA_HOME/bin:$PATH"

./gradlew assembleDebug
./gradlew testDebugUnitTest
./gradlew lintDebug
```

- APK debug: `app/build/outputs/apk/debug/app-debug.apk`
- APK nộp bài sẽ được copy vào `dist/habitflow-debug.apk` ở Phase 5 (chưa có ở Phase 0).

> Lưu ý trung thực: ở Phase 0, repo mới có bootstrap Gradle/Compose và một phần source đang được hoàn thiện; **chưa có bằng chứng full app build/test pass**. Kết quả kiểm chứng từng bước được ghi trong `docs/PROGRESS.md`.

## Quy tắc bảo mật

- **Không commit API key hoặc secret**: `google-services.json`, keystore (`*.jks`, `*.keystore`), `local.properties`, `.env`, token, mật khẩu.
- Không commit PDF đề bài, `.tools/`, `Android-AI-App-Factory-v2.0/` (đã nằm trong `.gitignore`).
- Trước khi commit: kiểm tra `git diff --cached` và `git status`.

## Nguồn tham khảo chính thức (kiểm tra 2026-12-23)

- GMA Next-Gen quick start: https://developers.google.com/admob/android/next-gen/quick-start
- GMA Next-Gen preloading: https://developers.google.com/admob/android/next-gen/ad-preloading
- GMA Next-Gen interstitial: https://developers.google.com/admob/android/next-gen/interstitial
- GMA Next-Gen test ads: https://developers.google.com/admob/android/next-gen/test-ads
- GMA Next-Gen mediation: https://developers.google.com/admob/android/next-gen/mediation
- Firebase Remote Config (Android): https://firebase.google.com/docs/remote-config/android/get-started
- Firebase Analytics (Android): https://firebase.google.com/docs/analytics/android/get-started
- Firebase Android release notes: https://firebase.google.com/support/release-notes/android
