# Implementation Plan — HabitFlow

Ngày lập: 2026-12-23 · Deadline nộp bài: **12h00 ngày 26/12/2026** · Nguyên tắc: làm theo chiều dọc, kiểm chứng từng bước, dừng ở milestone để PO phê duyệt.

## 1. Tổng quan phase & milestone

| Phase | Nội dung | Đầu ra kiểm chứng được | Gate |
|---|---|---|---|
| **Phase 0** | Khởi tạo: đọc đề, kiểm tra môi trường, Git, AI workflow, tài liệu nền | Repo + AGENTS.md + 10 skills + 15 docs; báo cáo môi trường/rủi ro | **PO duyệt trước Phase 1** |
| **Phase 1** | Foundation & Domain: Gradle/Hilt/Room/DataStore, theme, domain model, streak engine + test | Build skeleton chạy; `testDebugUnitTest` pass cho TZ-01…TZ-20 và use case | Báo cáo + PO duyệt (có thể gộp với Phase 2 nếu PO đồng ý) |
| **Phase 2** | Core UX: onboarding, home, tạo/xem/xóa/archive habit, check-in/undo, chi tiết habit, insights, settings | App chạy trên emulator: tạo habit → check-in → streak; UI test flow chính | **PO duyệt trước Phase 3** |
| **Phase 3** | Monetization & Firebase: mock paywall, GMA Next-Gen init/preload/interstitial, multi-network router, Remote Config + Analytics + dev fallback | Ads test ID hiện khi cold launch; paywall mock hoạt động; flags bật/tắt; event log đúng | **DONE 2026-12-23 — PO duyệt trước Phase 4** |
| **Phase 4** | QA & Hardening: full unit/integration/UI tests, manual matrix, timezone/bay, offline, accessibility, security review, bug fix | Test evidence; không còn blocker; APK debug ổn định | **DONE 2026-12-23 — chờ PO duyệt trước Phase 5** |
| **Phase 5** | Release & Submission: APK vào `dist/`, README hoàn chỉnh, product notes, secret scan, GitHub, quyền View Firebase, email nộp | Link repo, APK, product notes, xác nhận đã gửi | **Phần local DONE 2026-12-23 — chờ PO duyệt push GitHub/cấp quyền Firebase/gửi email** |

## 2. Lịch trình đề xuất (3 ngày)

### Ngày 1 — 23/12/2026 (sau khi PO duyệt Phase 0)
- **Phase 1 (sáng–chiều):**
  - Chốt dependency versions tương thích (Hilt, Room, DataStore, Lifecycle, Navigation) dựa trên cache/official docs; build xanh.
  - Tạo skeleton package theo `docs/ARCHITECTURE.md`; theme Material 3 (light/dark); Hilt; Room DB v1; DataStore; `TimeProvider`/`FakeTimeProvider`.
  - Cài đặt `StreakCalculator`, `TravelReconciler` pure Kotlin + unit tests TZ-01…TZ-20.
  - Use case: observe today habits, create habit, toggle check-in, reconcile clock, paywall/entitlement.
- **Phase 2 (chiều–tối, có thể sang sáng 24/12):**
  - Onboarding, Home, Create Habit, Habit Detail, Insights, Settings; mock paywall UI (chưa cần ads) với ViewModel + test.
  - Chạy app trên emulator, kiểm tra flow chính; commit nhỏ theo bước.

### Ngày 2 — 24/12/2026
- **Hoàn tất Phase 2 & gate:** UI test flow chính; sửa lỗi; báo cáo PO xin duyệt Phase 3.
- **Phase 3:**
  - Mock paywall persistence + free limit + entry points.
  - GMA Next-Gen: init background, preloader, `LaunchAdCoordinator` với timeout 4.5s, test IDs; xử lý premium/offline/no-fill; Analytics events.
  - Multi-network: `AdNetworkRouter` + AdMob source + Unity direct source (bỏ qua an toàn nếu thiếu ID); (tùy chọn) mediation adapter nếu có account.
  - Firebase: defaults + `FeatureFlagRepository` (Local + Firebase), `AnalyticsTracker` (Logcat + Firebase); conditional google-services; test bật/tắt flags.
- Cuối ngày: build + smoke test ads/paywall; commit; cập nhật PROGRESS.

### Ngày 3 — 25/12/2026
- **Phase 4:**
  - Hoàn thiện integration tests (Room/DataStore), UI tests, test ViewModel/router/flags.
  - Manual test: cold launch ad nhiều lần, offline/airplane, đổi timezone trên emulator, undo, free limit, reset demo, dark mode, font scale.
  - Accessibility pass; lint; performance smoke; security/code review (secret scan, Manifest, logging).
  - Sửa blocker/major; ghi lại minor còn mở.
- **Phase 5 (tối 25/12):**
  - Product notes (tóm tắt từ docs), README build instructions; kiểm tra lại lệnh build từ clean.
  - Tạo APK debug (và release nếu signing an toàn), copy `dist/`, checksum.
  - Secret scan lần cuối; commit sạch; xin PO duyệt push GitHub + cấp quyền Firebase + gửi email.
- **Sáng 26/12 (buffer):** xử lý phát sinh, gửi bài trước 12h00. Không để việc quan trọng đến sát deadline.

> Lịch này là mục tiêu; nếu chậm, cắt P1 (reminder, streak freeze, share card, insights nâng cao) trước khi cắt test hoặc bỏ yêu cầu bắt buộc.

## 3. Task breakdown chi tiết

### Phase 1 — Foundation & Domain (DONE 2026-12-23 — chờ PO phê duyệt)
- [x] P1.1 Chốt & thêm Hilt `2.54`, Room `2.6.1`, DataStore `1.1.1`, Lifecycle `2.8.7`, Navigation `2.8.5`; `assembleDebug` pass (APK 19,232,862 bytes).
- [x] P1.2 `core/designsystem`: Theme (light/dark), typography, màu theo `docs/UI_UX.md`.
- [x] P1.3 `core/time`: `TimeProvider`, `AndroidTimeProvider` (broadcast + lifecycle + midnight ticker), `FakeTimeProvider`.
- [x] P1.4 Domain model + repository interfaces (`HabitRepository`, `CheckInRepository`, `BridgeRepository`, `ClockStateRepository`, `PaywallRepository`, `FeatureFlagRepository`, `AnalyticsTracker`).
- [x] P1.5 `StreakCalculator` + `TravelReconciler` pure Kotlin; unit tests pass cho các kịch bản TZ-01…TZ-18 ở tầng logic; TZ-19/20 kiểm chứng ở androidTest (archive/delete/cascade, persistence/unique index). TZ-11 điều chỉnh anchor `today+1` trước `today` (đã ghi trong `TIMEZONE_STRATEGY.md` + test).
- [x] P1.6 Room schema v1 (`app/schemas/.../1.json`) + DAO + mappers; DataStore keys; Hilt modules.
- [x] P1.7 Use cases + unit tests (fake repositories); `HabitFlowDatabaseTest` (5 test) + `DataStorePaywallRepositoryTest` (1 test) trên emulator `Pixel_4`.
- **Kiểm chứng (2026-12-23):** `./gradlew testDebugUnitTest` → 55 test, 0 failed; `./gradlew connectedDebugAndroidTest` → 6 test trên Pixel_4 (API 37), 0 failed; `./gradlew lintDebug` → 0 error, 27 warning (chủ yếu newer-version, thiếu app icon); `./gradlew assembleDebug` → BUILD SUCCESSFUL; smoke launch `MainActivity` trên emulator OK (ảnh `app/build/outputs/screenshots/phase1-main.png`).

### Phase 2 — Core UX (DONE 2026-12-23 — chờ PO phê duyệt trước Phase 3)
- [x] P2.1 `MainActivity`, `HabitFlowApp`, navigation graph (`HabitFlowRoot`), bottom nav (Today/Insights/Settings).
- [x] P2.2 Onboarding (3 bước + skip) + lưu trạng thái (`onboarding_completed`).
- [x] P2.3 Home: progress card, 7-day strip, habit list, toggle, empty state, New habit CTA.
- [x] P2.4 Create Habit dialog + validation + free limit hook (`paywall/habit_limit`).
- [x] P2.5 Habit detail: stats, calendar/history, rename/archive/delete; Insights; Settings.
- [x] P2.6 ViewModel + UI state (StateFlow/`stateIn`); analytics events onboarding/habit/paywall.
- [x] P2.7 Compose UI tests tự động cho flow chính — hoàn thành ở Phase 4 (`HabitFlowUiTest`, commit `68297cc`).
- **Kiểm chứng (2026-12-23):** `testDebugUnitTest` 62 pass; `connectedDebugAndroidTest` 7 pass trên Pixel_4; `lintDebug` 0 error/30 warning; `assembleDebug` OK; manual flow trên emulator (onboarding, check-in, create, free limit → paywall → mock purchase, detail/rename/archive/delete, insights, settings, reset onboarding/demo, dark mode). Chi tiết `docs/PROGRESS.md` §12.

### Phase 3 — Monetization & Firebase (DONE 2026-12-23 — chờ PO phê duyệt trước Phase 4)
- [x] P3.1 Mock paywall UI + plans + persistence + reset demo + entry points; unit tests (entry points `soft_prompt`/`onboarding_offer`/`weekly_first`/`purchase_mock_cancelled` có unit test tại use case/coordinator; UI test tự động dời Phase 4).
- [x] P3.2 GMA Next-Gen init + `GmaInterstitialSource` + `LaunchAdCoordinator`; test ID; timeout ban đầu 4500ms (tăng lên 8000ms và bật first-launch ở `docs/PROGRESS.md` §17)/fallback; events.
- [x] P3.3 Multi-network router + Unity direct source (optional IDs, bỏ qua nếu chưa cấu hình); không thêm mediation adapter (cần account thật); test fallback.
- [x] P3.4 `FeatureFlagRepository` (Local/Firebase) + defaults XML/code; conditional Firebase binding (`BuildConfig.FIREBASE_ENABLED`); fetch/activate; dev fallback khi thiếu `google-services.json`. Chưa làm dev override flag trên UI (ngoài phạm vi; dùng unit test).
- [x] P3.5 `AnalyticsTracker` (Logcat/Firebase composite) + event taxonomy mới (`app_open`, `ad_*`, `network_selected`, `remote_config_*`, `experiment_exposure`, `purchase_mock_cancelled`) wired vào use case/ViewModel/ads.
- [x] P3.6 Test bật/tắt ads/paywall qua unit test; cold launch ad/offline/premium/refresh dev fallback kiểm chứng trên emulator; event log qua logcat; Firebase thật + Unity fill chưa kiểm chứng (thiếu `google-services.json`/game ID).
- **Kiểm chứng (2026-12-23):** `testDebugUnitTest` 88 pass (62 cũ + 26 mới: `RemoteConfigFlagsTest` 4, `AdNetworkRouterTest` 4, `LaunchAdCoordinatorTest` 13, `EvaluateSoftPromptUseCaseTest` 5); `connectedDebugAndroidTest` 8 pass trên Pixel_4; `lintDebug` 0 error/31 warning; `assembleDebug` OK. Chi tiết `docs/PROGRESS.md` §13.

### Phase 4 — QA & Hardening (DONE 2026-12-23 — chờ PO phê duyệt trước Phase 5)
- [x] P4.1 Hoàn thiện unit/integration/UI tests + chạy thực tế: thêm `MainDispatcherRule`, `HomeViewModelTest` (9), `OnboardingViewModelTest` (7), `PaywallViewModelTest` (5), `SettingsViewModelTest` (4), `HabitFlowUiTest` (Compose end-to-end trên `MainActivity` thật).
- [x] P4.2 Manual matrix trên `emulator-5554` (Pixel_4 API 37): timezone/bay Honolulu ↔ Kiritimati, offline/airplane, dark/light, font scale 200%, cold launch ×10, process death, xoay màn hình, 20 habit/perf smoke, reset demo.
- [x] P4.3 Accessibility (touch target ≥48dp, content-desc, kiểm tra light/dark, font scale 200%) & bug fix: BF-01 message onboarding còn treo (`ae65bbb`), BF-02 thiếu launcher icon (`3cad673`).
- [x] P4.4 Security/code review + secret scan (không có secret; chỉ AdMob test ID), lint, performance smoke (`gfxinfo` — 15.24% janky trên software GPU).
- **Kiểm chứng (2026-12-23):** `testDebugUnitTest` 113 pass (88 cũ + 25 mới); `connectedDebugAndroidTest` 9 pass trên Pixel_4 (8 cũ + `HabitFlowUiTest`); `lintDebug` 0 error/32 warning; `assembleDebug` OK (20,271,224 bytes (~19.3 MiB)). Không còn blocker; giới hạn chưa kiểm chứng: Firebase thật, Unity fill/mediation, skipped-day bridge manual (đã có unit + Room test), TalkBack, thiết bị thật, release/R8. Chi tiết `docs/PROGRESS.md` §14.

### Phase 5 — Release (local + push GitHub public DONE 2026-12-24 — còn cấp Firebase Viewer + gửi email)
- [x] P5.1 Product notes (`docs/PRODUCT_NOTES.md`: ý tưởng, tính năng, monetization, A/B testing & monitoring, giới hạn) + README hoàn chỉnh (trạng thái, tính năng, kiến trúc, build/test, demo walkthrough, bảo mật).
- [x] P5.2 Build sạch từ `clean` (`./gradlew --stop` do lock lint-cache trên Windows → `clean` → `assembleDebug testDebugUnitTest lintDebug connectedDebugAndroidTest` BUILD SUCCESSFUL); APK `dist/habitflow-debug.apk` (19,562,993 bytes, SHA-256 `cbf19cb1f5ab39eef45284071c1e528f6a09720fb7e16be1f262378c1663f94c`) + `dist/habitflow-debug.apk.sha256`; smoke cài đặt + cold launch 2304ms OK; đã loại `Home.kt`/`LaunchAds.kt` khỏi source set (lưu `archive/phase0-drafts/`) và xoá `HabitCompatibility.kt`.
- [x] P5.3 Secret scan cuối (không có secret; chỉ AdMob test ID công khai), `git status` sạch sau commit (trừ `factory/` untracked có sẵn), commit cuối.
- [x] P5.4a Push GitHub public: https://github.com/hoangxuantien0511-dot/midas-habitflow (nhánh `main`, commit tại thời điểm kiểm tra `fd60038`); clone sạch kiểm chứng 226 file tracked, không secret, checksum APK khớp, build sạch + **227 unit test pass** (APK clone dev fallback 20,288,713 bytes); cập nhật link repo thật vào README/AGENTS/docs (bỏ placeholder `<REPO_URL>`). Chi tiết `docs/PROGRESS.md` §29.
- [ ] P5.4b Cấp quyền Firebase Viewer cho email evaluator + PO duyệt nội dung email + gửi email nộp bài tới `hr@midasstudio.app`. **Đã xong phần Firebase local (2026-12-24):** project `habitflow-4c968`, 30 key Remote Config publish, `app/google-services.json` thật local (gitignore), build sạch + verify `remote_config_fetched success=true source=firebase`, APK `dist/habitflow-debug.apk` 20,307,201 bytes SHA-256 `dd5024d0ada430f02b24253d4e4d7ec0fe879e0597702277bab4f124e5bfed80`. Checklist + email draft đã cập nhật tại `docs/SUBMISSION.md` (còn placeholder họ tên/SĐT/email evaluator). **Cập nhật sau nâng cấp toolchain/version catalog (commit `fe86ccd` + docs `fa2192e`, đã push `main` 2026-12-24 sau khi PO duyệt):** APK mới 27,738,761 bytes, SHA-256 `4ec43b83592b104f89670177dc0a1370a281b4eaa77024ab4953ea1b3fd90168`; lint 0 error/6 warning/2 hint; clone sạch 227 unit pass; chi tiết `docs/PROGRESS.md` §30. **Cập nhật 2026-12-25 (placement mở rộng + Settings redesign + fix validator, PO duyệt push):** APK `dist/habitflow-debug.apk` **27,837,317 bytes**, SHA-256 `ac55186b709b9f33af807eab9c83ae94db5cf3b743ddeeffc282d706a45fe3c9`; clean build **231 unit pass / 13 connected pass / lint 0 error, 7 warning, 2 hint**; template Remote Config **38 key** khớp defaults (Console mới có 30 key cũ — **cần PO publish lại 38 key**); chi tiết `docs/PROGRESS.md` §31. **Cập nhật mới nhất (Language compact, code/APK 2026-12-25, docs 2026-12-29, đã có trên `main`):** APK `dist/habitflow-debug.apk` **27,837,317 bytes**, SHA-256 `2d338aa6ad7a2f4fdc8fbbf9432adb0aa3e04ce91490ccca08311bdf590bb230` (commit `c3c0b2e` + `c4ebd49`); clean build 3m 48s, **231 unit pass / 13 connected pass / lint 0 error, 7 warning, 2 hint**; manual Language light/dark, English → onboarding, Settings → Arabic RTL; thêm `docs/INTERVIEW_PREP.md` cho Round 3 (11h00 31/12/2026) — chi tiết `docs/PROGRESS.md` §32. Còn chờ PO: họ tên/SĐT, email evaluator (Firebase Viewer), duyệt & gửi email.
- **Kiểm chứng (2026-12-23):** 113 unit pass, 9 connected pass trên Pixel_4, lint 0 error/32 warning, APK checksum khớp, cài đặt + onboarding OK. Chi tiết `docs/PROGRESS.md` §15. Chờ PO duyệt P5.4.
- **Launcher icon redesign DONE 2026-12-23:** adaptive icon 2 lớp PNG (gradient pine + glow amber + đồi mint; vòng cung mint, check trắng có bóng, chấm sun amber) sinh bởi `tools/icon/IconGen.java`; lớp `monochrome` vector giữ nguyên; xoá vector foreground + `values/colors.xml` cũ. Build sạch từ `clean`: **127 unit pass**, 9 connected pass trên Pixel_4, lint 0 error/32 warning, APK `dist/habitflow-debug.apk` 19,895,671 bytes, SHA-256 `5c88ea31b1704c1367dbedd79caf027d6ccdc9d74f4488f1d43a1a24ff31e589`. Chi tiết `docs/PROGRESS.md` §18. P5.4 vẫn chờ PO duyệt.
- **UI Polish Pass (Option A) DONE 2026-12-23:** thêm habit icon/màu (12×8, Canvas), celebration check-in, minh họa onboarding/empty state, hero Home/Detail/Paywall, badge "Save X%" tính động, pill/ghi chú timezone. Kiểm chứng lại từ `clean`: **127 unit pass**, 9 connected pass trên Pixel_4, lint 0 error/32 warning, APK `dist/habitflow-debug.apk` 19,644,913 bytes, SHA-256 `12d899a0928f73e79c16090579721225a9bba97e111e601f32bf20c8bf0868e6`. Chi tiết `docs/PROGRESS.md` §16. P5.4 vẫn chờ PO duyệt. (APK/hash được cập nhật tiếp ở §17 sau khi sửa ads visibility.)
- **Neo-brutalist sticker redesign DONE 2026-12-23:** restyle toàn bộ design system (`Brutal.kt` + theme cream/ink/lime/violet/pop, dark `#0F0E0B`) và các màn hình Onboarding/Home/Create dialog/Habit detail/Insights/Settings/Paywall/bottom bar; giữ nguyên flow, copy, test-critical contentDescription, analytics, domain. Sửa 4 lỗi visual (BrutalButton width header, coral sparkle, paywall scrim, "1 HABITS"). Build sạch (`--stop` + xoá `app/build`/`build`): **127 unit pass**, 9 connected pass trên Pixel_4, lint 0 error/32 warning, APK `dist/habitflow-debug.apk` 19,944,823 bytes, SHA-256 `11181a4ff93ae6bfe7ff99e1a4ce3696035e15264aa0f1f38ee25c10e0b56c18`, `sha256sum -c` OK; manual fresh data: onboarding 3 bước → interstitial → Home → check-in confetti → paywall/purchase → Pro demo → Insights/Settings/dialog/dark mode. Chi tiết `docs/PROGRESS.md` §19, `docs/UI_UX.md` §12. P5.4 vẫn chờ PO duyệt.
- **Playful bento editorial redesign DONE 2026-12-23:** PO chọn lại mẫu thứ 3 sau khi bản Neo-brutalist bị đánh giá "phèn". Xoá `Brutal.kt`, thêm `Bento.kt` (token ink/paper/butter/lilac/peach/mint/sky/rose + `BentoCard`/`BentoButton`/`BentoSoftButton`/`BentoBadge`/`BentoStamp`/`BentoChoiceChip`), theme off-white `#FAF7F0` + dark `#141310`, minh họa phẳng (`BrandScenes`, `HabitVisuals` thêm `bentoHabitPastel`/`habitCategoryLabel`, `HabitIconBadge` phẳng), restyle Onboarding/Home/Create dialog/Habit detail/Insights/Settings/Paywall/bottom bar tối giản; giữ nguyên flow, copy, test-critical contentDescription, analytics, domain. Kiểm chứng: build sạch (`--stop`, `rm -rf app/build build`, `testDebugUnitTest connectedDebugAndroidTest lintDebug assembleDebug`) **BUILD SUCCESSFUL in 2m 30s**; **127 unit pass**, **9 connected pass** trên Pixel_4, lint 0 error/32 warning; APK `dist/habitflow-debug.apk` 19,944,823 bytes, SHA-256 `9940d0dc9caa1fc99cdbeeec236758a22e32b99f05033000611c9505a9e7ebac`, `sha256sum -c` OK; manual fresh data: onboarding → AdMob interstitial → Home → check-in → detail → Insights → Settings → paywall/purchase → dark mode Home + detail; `dist` APK cold launch 2747ms. Chi tiết `docs/PROGRESS.md` §20, `docs/UI_UX.md` §13. P5.4 vẫn chờ PO duyệt.

## 4. Critical path & rủi ro tiến độ

```text
Streak engine + tests  →  Home/Check-in UI  →  Paywall mock  →  Ads/paywall flags  →  QA  →  Release
        (Phase 1)              (Phase 2)          (Phase 2/3)        (Phase 3)         (Phase 4) (Phase 5)
```

- **Critical path:** streak engine và check-in UI phải xong trước; ads/paywall không được làm chậm core.
- **Rủi ro dependency:** nếu thiếu version Hilt/Room tương thích Kotlin 2.1.0/AGP 8.7.3, ưu tiên version có sẵn trong Gradle cache hoặc giảm phức tạp (ví dụ dùng `ViewModelProvider.Factory` thủ công? — Không: Hilt bắt buộc theo đề, nên phải xử lý version; thử version ổn định gần nhất).
- **Rủi ro Firebase:** không có `google-services.json` → vẫn làm dev fallback + hướng dẫn; khi PO cung cấp, bật và test lại (cần thời gian buffer).
- **Rủi ro ads:** no-fill/test ID trên emulator có thể không hiển thị ngay; kiểm chứng bằng log + retry/timeout; không che giấu nếu không show được.
- **Rủi ro thiết bị:** emulator đang chạy `Pixel_4`/`emulator-5554`; nếu chậm, dùng API thấp hơn hoặc thiết bị thật.

## 5. Những gì sẽ báo cáo PO tại mỗi gate

1. Đã hoàn thành gì (file, tính năng) + commit hash.
2. Bằng chứng kiểm chứng: command + kết quả thực tế (build/test/log/screenshot nếu có).
3. Điều gì chưa kiểm chứng được và vì sao.
4. Quyết định kỹ thuật mới + trade-off.
5. Rủi ro/blocker + cần PO quyết định gì.
6. Đề xuất bước tiếp theo và xin phê duyệt.

## 6. Việc cần PO quyết định trước khi bắt đầu Phase 1

1. Phê duyệt báo cáo Phase 0 và cho phép bắt đầu Phase 1.
2. Firebase: PO tạo project hay ứng viên tạo? Cung cấp `google-services.json` qua kênh nào (không commit)?
3. Ad network: có tài khoản/ID cho AdMob/Unity/Meta/Pangle không, hay dùng test IDs?
4. GitHub: repo đích, public/private, quyền; dùng tài khoản `hoangxuantien0511-dot` hiện có?
5. Xác nhận tên app `HabitFlow`, package `com.midas.habitflow`, và có muốn thêm P1 nào (reminder, streak freeze) trong 3 ngày không.
- **Ads Giai đoạn A DONE 2026-12-23** (sau khi PO duyệt `docs/ADS_PLAN.md`): UMP consent gate + `AdsInitializer`, adaptive banner Home/Insights (`AdUnitCatalog`/`AdWaterfall`/`BannerPolicy`/`GmaBannerSource`/`BannerAdViewModel`/`AdBannerSlot`), 7 RC key mới + `RemoteConfigCache` last-known-good + `DebugAdOverrides` + dialog `Ads debug`, Settings `Privacy options`, event consent/`ad_paid`/`unit_index`/`unit_source`. Kiểm chứng: build sạch `BUILD SUCCESSFUL`; 150 unit pass (+23), 9 connected pass trên Pixel_4, lint 0 error/32 warning; APK `dist/habitflow-debug.apk` 19,994,227 bytes, SHA-256 `4e2ae8ffcf700a7607c3addbe27b193fba8b4fd0909f48d45b7f8faccba0a6e7`. Chi tiết `docs/PROGRESS.md` §21, `docs/ADS_PLAN.md` §13. Giai đoạn B (native Insights) / C (app open/in-app interstitial/rewarded) chưa làm, chờ PO.
- **Ads Giai đoạn B — Native Insights DONE 2026-12-23** (PO yêu cầu "làm tiếp Giai đoạn B đi"): `GmaNativeSource`/`NativeAdSource` (GMA Next-Gen `NativeAdLoader` + `NativeAdView`), `NativeAdPolicy`, `NativeInsightsViewModel` (1 ad/lần vào màn, TTL 30 phút, giữ qua pause, không retry, waterfall `admob_native_unit_ids`, event `insights_native`), `AdInsightsSlot` (3 nhánh: native → banner fallback sau khi đã quyết định → chưa quyết định không compose banner), `NativeAdCard` (nhãn "Ad", advertiser, headline, body, media, icon, CTA; cùng padding/bo góc bento; CTA tự đổi màu theo light/dark), `InsightsScreen` dùng `AdInsightsSlot`, `AppModule` bind `NativeAdSource`. Không đổi schema/flag (đã có `native_insights_enabled=true`, `admob_native_unit_ids`, test native ID `ca-app-pub-3940256099942544/2247696110`). Kiểm chứng: build sạch `BUILD SUCCESSFUL in 2m 55s`; `testDebugUnitTest` **165 pass** (+15: `NativeAdPolicyTest` 5, `NativeInsightsViewModelTest` 10), `connectedDebugAndroidTest` **9 pass** trên Pixel_4, `lintDebug` 0 error/32 warning; APK `dist/habitflow-debug.apk` 20,026,995 bytes, SHA-256 `6cbf213d3c69c1c569f3aad6d984142877c5ba0da07c714a2c78b23257b2f20e`, `sha256sum -c` OK; manual emulator: card native + validator AdMob test "No implementation issues found", `ad_loaded`→`ad_impression`→`ad_paid`, tắt flag → `ad_skipped disabled` + fallback `insights_banner`, Pro ẩn, xoay ngang, dark mode, CTA click → `ad_clicked`. Chi tiết `docs/PROGRESS.md` §22, `docs/ADS_PLAN.md` §14. Giai đoạn C chưa làm; P5.4 vẫn chờ PO duyệt (chưa push GitHub/email/Firebase).
- **Ads placement refactor — Home collapse ad theo hướng Mixora DONE 2026-12-23** (PO yêu cầu "template ads xấu thế sao không lấy của Mixora luôn", strip dưới bottom nav ở Home, bỏ native Insights): bỏ banner Home/Insights + native Insights (xoá `AdBannerSlot`, `BannerAdViewModel`, `BannerPolicy`, `GmaBannerSource`, `AdInsightsSlot`, `NativeInsightsViewModel`, `NativeAdCard`, `BannerPolicyTest`, `NativeInsightsViewModelTest`), thêm `HomeCollapseAdViewModel`/`HomeCollapseAdSlot` (native collapsible: thẻ lớn overlay theo template `NativeCollapseAd` → thu nhỏ thành strip trong `Scaffold.bottomBar` dưới bottom nav, chỉ tab Today; landscape dùng strip), gom cấu hình RC còn 22 key (`admob_native_unit_ids`, `native_home_enabled`, `native_home_reload_gap_sec`, `ad_load_timeout_ms`), paywall placement `home_banner` → `home_header`, `DebugAdOverrides` còn 2 toggle. Kiểm chứng: build sạch từ `clean` **BUILD SUCCESSFUL in 2m 1s**; `testDebugUnitTest` **164 pass**, `connectedDebugAndroidTest` **9 pass** trên Pixel_4, `lintDebug` 0 error/32 warning; APK `dist/habitflow-debug.apk` 20,026,895 bytes, SHA-256 `bcf6fe347d0ce045b7224f70cac555a548bb24bfeec33cefaf808d94b7039d1c`, `sha256sum -c` OK; manual emulator chi tiết `docs/PROGRESS.md` §23, `docs/ADS_PLAN.md` §15, `docs/MONETIZATION.md` §11.
- **Ads Giai đoạn C — App Open, in-app interstitial, rewarded, gap gate, cờ theo vị trí, splash interstitial DONE 2026-12-24** (PO yêu cầu; tham khảo Mixora + nghiên cứu đối thủ): `AdGapGate` (inter↔inter 30s / open↔open 7s / inter↔open 7s, DataStore + mirror in-memory), `FullScreenGate`, `AppOpenAdCoordinator`/`GmaAppOpenSource` (warm resume, TTL 4h, preload consent ALLOWED + onStop, skip `after_ad_click`/`after_rewarded`), `InAppInterstitialCoordinator` (sau đóng paywall không mua, `@InAppAdRouter`), `RewardedAdCoordinator`/`GmaRewardedSource` + `RewardSlotRepository`/`DataStoreRewardSlotRepository` + dialog `Free slots full` (`Watch video · +1 slot`, tối đa 1 slot/ngày, `reward_granted`), `LaunchSplashScreen` giữ splash tới `launchGateDone` nên launch interstitial hiện trên splash; RC mở rộng lên 30 key (per-placement `interstitial_inapp_enabled`, `app_open_enabled`, `rewarded_enabled`, gap keys, `admob_app_open_unit_id`, `admob_rewarded_unit_id`), `Ads debug` 6 toggle. Kiểm chứng: build sạch từ `clean` **BUILD SUCCESSFUL in 2m 25s**; `testDebugUnitTest` **209 pass**, `connectedDebugAndroidTest` **11 pass** trên Pixel_4, `lintDebug` 0 error/32 warning; APK `dist/habitflow-debug.apk` 20,092,675 bytes, SHA-256 `d68f07161f094e166f13793182f2e2ffa8c4b13585d1aa0cedc21f3b10e0fb1d`, `sha256sum -c` OK; manual emulator chi tiết `docs/PROGRESS.md` §24, `docs/ADS_PLAN.md` §16, `docs/MONETIZATION.md` §12. P5.4 vẫn chờ PO duyệt (chưa push GitHub/email/Firebase).
- **Ads placement mở rộng (Language native 1/2, Onboarding full-screen 2→3, Habit Detail banner) + Settings redesign + fix validator DONE 2026-12-25** (PO yêu cầu; commit `00767b0`, `192ef31`, `515033a`, `ec71257` + docs, đã push `main`): thêm `LanguageNativeAdViewModel` + `NativeAdTemplates`, `OnboardingFullNativeAdViewModel`, `HabitDetailBannerAd`; Home collapse palette-aware; RC **38 key** (8 key mới), `Ads debug` **10 toggle**, `AdUnitCatalog.floorTier` (`test`/`high`/`normal`) + `TEST_BANNER`; Settings `PlanCard` + nhóm Notifications/Language/About/Developer; tắt popup Native Validator bằng `.setNativeValidatorDisabled()` (`AdsInitializer.kt`, API https://developers.google.com/admob/android/next-gen/native/validator, kiểm tra 2026-12-25). Kiểm chứng: clean build **BUILD SUCCESSFUL in 2m 48s**; `testDebugUnitTest` **231 pass**, `connectedDebugAndroidTest` **13 pass** trên Pixel_4 API 37, `lintDebug` 0 error/7 warning/2 hint; APK `dist/habitflow-debug.apk` **27,837,317 bytes**, SHA-256 `ac55186b709b9f33af807eab9c83ae94db5cf3b743ddeeffc282d706a45fe3c9`; manual: Language native không còn validator → `Start now` OK; onboarding full-screen → Close → ready (`ad_dismissed`); Home native palette light → strip; Habit detail banner load 1976ms. Xem `docs/PROGRESS.md` §31, `docs/ADS_PLAN.md` §19. Còn lại: PO publish lại Remote Config 38 key, cấp Firebase Viewer, duyệt & gửi email nộp.
- **Language screen compact + tài liệu phỏng vấn Round 3 DONE (code/APK 2026-12-25, docs 2026-12-29)** — PO yêu cầu màn Language gọn giống Mixora (nhiều ngôn ngữ hiện ngay trên màn đầu, CTA gọn, giữ native ad): `LanguageScreen.kt` chuyển sang `LazyVerticalGrid` 2 cột (`Default language` full-span + 17 tile 48dp, tile 16dp, chữ 13sp/11sp ellipsis), header gọn (title 26sp/30sp, subtitle 13sp/17sp), CTA 48dp, ad padding top 6dp; Settings variant giữ Back 48dp + `headlineSmall` + `Apply` luôn hiện. Kiểm chứng: clean build **BUILD SUCCESSFUL in 3m 48s** (99 tasks), 231 unit pass, 13 connected pass trên Pixel_4 API 37, lint 0 error/7 warning/2 hint; APK `dist/habitflow-debug.apk` 27,837,317 bytes, SHA-256 `2d338aa6ad7a2f4fdc8fbbf9432adb0aa3e04ce91490ccca08311bdf590bb230` (`sha256sum -c` OK); manual light/dark, English → `Start now` → onboarding, Settings → `العربية` + `Apply` → RTL Arabic. Commit `c3c0b2e` (code) + `c4ebd49` (APK) + `b1df10a` (docs, push `main` 2026-12-29, verify remote `b1df10a07c51ac816756d328e0530e253acbb805` 233 file sạch) đã có trên `main`; tài liệu: `docs/INTERVIEW_PREP.md` + đồng bộ README/SUBMISSION/FIREBASE_SETUP/ARCHITECTURE/PRODUCT_NOTES/IMPLEMENTATION_PLAN/TEST_PLAN/PROGRESS §32/UI_UX §14.1,§16.2/ADS_PLAN §20. Chưa kiểm chứng: font 200%/rotation/TalkBack grid 2 cột, Language slot 2 crossfade trên UI, luồng cũ trên APK mới, clone sạch `c4ebd49`.
