# AGENTS.md — MIDAS HabitFlow

Đây là nguồn hướng dẫn chung cho mọi AI agent làm việc trong repo này (Qoder, Codex, Cursor, Claude Code hoặc trợ lý khác). Đọc file này và các tài liệu được tham chiếu trước khi sửa code.

## 1. Bối cảnh

- **Sản phẩm:** HabitFlow — habit tracker cho người dùng Mỹ 18–30 tuổi, lưu lượng từ TikTok Ads; monetize hybrid IAA + IAP; bản đầu tiên phải đủ tốt để chạy UA test.
- **Bài test:** MIDAS Studio Android Engineer Test, deadline **12h00 ngày 26/12/2026**. Hôm nay: 2026-12-23.
- **Stack bắt buộc:** Kotlin, Jetpack Compose, Material 3, MVVM + Clean Architecture, Hilt, Room, Coroutines/Flow/StateFlow.
- **Tính năng cốt lõi bắt buộc:** tạo habit, daily check-in, xem streak. Streak phải đúng theo timezone của người dùng kể cả khi họ bay sang timezone khác.
- **Ads:** GMA Next-Gen SDK + Preloading API, AdMob test ads, interstitial xuất hiện ngay khi mở app, mock paywall (không dùng Google Play Billing thật), ưu tiên multi ad network có thể chuyển đổi.
- **Firebase:** Remote Config bật/tắt ads và paywall; Analytics ghi event hành vi.
- **Ngôn ngữ:** tài liệu và trao đổi với Product Owner bằng tiếng Việt; code, định danh, analytics event, UI copy tiếng Anh (thị trường Mỹ).

## 2. Quy tắc bất biến (Non-negotiables)

1. **Không tự ý bỏ yêu cầu** trong `docs/REQUIREMENTS.md` hoặc PDF đề bài.
2. **Không dùng API/SDK không tồn tại.** Kiểm tra tài liệu chính thức trước khi tích hợp; ghi link nguồn và ngày kiểm tra vào tài liệu liên quan.
3. **Không tạo kiến trúc phức tạp không cần thiết.** MVP 3 ngày: ưu tiên single-module với ranh giới package rõ ràng.
4. **Không đánh dấu hoàn thành nếu chưa kiểm chứng.** Mọi tuyên bố "đã chạy/đã test" phải kèm command + kết quả thực tế hoặc được ghi rõ là chưa kiểm chứng.
5. **Không che giấu lỗi build hoặc test.** Không tắt test, không `--no-verify`, không sửa kết quả.
6. **Mỗi quyết định kỹ thuật phải có giải thích** (trade-off, phương án thay thế) trong tài liệu hoặc commit message.
7. **Ưu tiên UX người Mỹ 18–30 tuổi**; sản phẩm phải đủ chất lượng để chạy UA test.
8. **Dừng tại các milestone quan trọng** để Product Owner phê duyệt trước khi sang phase kế tiếp.
9. **Không commit API key hoặc secret** dưới bất kỳ hình thức nào: `google-services.json`, keystore, `*.jks`, `*.keystore`, `.env`, `local.properties`, token, mật khẩu. Không in secret ra log.
10. **Không tự publish, push, tạo GitHub repo, tiêu tiền, đăng ký tài khoản hoặc gửi email** khi chưa có phê duyệt rõ ràng của Product Owner.

## 3. Cách vận hành AI Agent Team trong Qoder

Tool hiện tại (Qoder Desktop) chỉ có các subagent built-in: `Explore`, `Plan`, `general-purpose`. **Không có custom subagent theo role.** Vì vậy 10 role được hiện thực bằng **workflow + project skills** tại `.qoder/skills/<role>/SKILL.md`, không phải bằng subagent riêng. Không được tuyên bố đã tạo subagent nếu chưa có.

| Role | Skill (` .qoder/skills/... `) | Trách nhiệm chính |
|---|---|---|
| Lead Orchestrator | `lead-orchestrator` | Điều phối phase, kiểm tra gate, tổng hợp báo cáo, cập nhật PROGRESS |
| Market Research & Product | `market-product` | Nghiên cứu thị trường, định vị, PRD, ưu tiên tính năng |
| UI/UX Design | `ui-ux-design` | Flow, wireframe, design system, accessibility, copy |
| Android Architecture | `android-architecture` | Quyết định kiến trúc, schema, ADR, timezone model |
| Android Developer | `android-developer` | Triển khai code, test, giữ code xanh |
| Monetization | `monetization` | Paywall mock, gói giá, ad placement, frequency cap |
| Firebase & Analytics | `firebase-analytics` | Remote Config, Analytics events, A/B experiment wiring |
| QA & Testing | `qa-testing` | Test plan, test matrix, kiểm chứng thực tế, báo lỗi |
| Security & Code Review | `security-review` | Review code, secrets, quyền riêng tư, dependency |
| Release | `release` | APK, README build, product notes, checklist nộp bài |

**Khi nào dùng subagent built-in:** `Explore` cho tìm kiếm code rộng; `Plan` cho thiết kế phương án khi task phức tạp; `general-purpose` cho công việc có thể giao phó độc lập sau khi đã có scope rõ. Không dùng subagent để né việc kiểm chứng. Nếu skill chưa được Qoder nạp trong phiên hiện tại, thực hiện checklist tương ứng thủ công và ghi rõ hạn chế.

## 4. Phase gates

- **Phase 0 — Initialization (đã hoàn thành sau khi PO duyệt báo cáo):** đọc PDF, kiểm tra môi trường, khởi tạo repo, tạo AGENTS.md + skills + tài liệu nền, chưa viết code sản phẩm.
- **Phase 1 — Foundation & Domain:** Gradle/app skeleton, theme, Hilt/Room/DataStore, domain model, streak engine theo timezone + unit tests.
- **Phase 2 — Core UX:** onboarding, home, create/edit/archive habit, check-in, streak, chi tiết habit, insights, settings.
- **Phase 3 — Monetization & Firebase:** GMA Next-Gen init/preload/interstitial, multi-network routing, mock paywall, Remote Config + Analytics, dev fallback.
- **Phase 4 — QA & Hardening:** unit/integration/UI tests, manual matrix, timezone/airplane tests, accessibility, performance, security review, sửa lỗi.
- **Phase 5 — Release & Submission:** APK release/debug, README, product notes, kiểm tra không có secret, GitHub + quyền View Firebase, email nộp bài.

Mỗi phase kết thúc bằng báo cáo ngắn: đã làm, bằng chứng kiểm chứng, rủi ro, đề xuất bước tiếp theo. **Không bắt đầu phase kế tiếp nếu chưa có phê duyệt của Product Owner.**

## 5. Tài liệu nguồn (source of truth)

Đọc trước khi làm:

- `docs/REQUIREMENTS.md` — yêu cầu và acceptance criteria.
- `docs/PRD.md` — tính năng, user stories, flow.
- `docs/ARCHITECTURE.md` — kiến trúc, package, schema, quyết định kỹ thuật.
- `docs/TIMEZONE_STRATEGY.md` — thuật toán streak và test bắt buộc.
- `docs/MONETIZATION.md` — paywall, ads, multi-network, Remote Config keys.
- `docs/ANALYTICS.md` — event taxonomy, Remote Config catalog.
- `docs/AB_TESTING.md` — experiment và KPI.
- `docs/TEST_PLAN.md` — chiến lược test và exit criteria.
- `docs/UI_UX.md` — design system, screen spec.
- `docs/PRODUCT_STRATEGY.md`, `docs/MARKET_RESEARCH.md` — định vị và giả định kinh doanh.
- `docs/IMPLEMENTATION_PLAN.md`, `docs/PROGRESS.md` — kế hoạch và trạng thái.

## 6. Ràng buộc kỹ thuật đã xác minh (2026-12-23)

- **GMA Next-Gen:** `com.google.android.libraries.ads.mobile.sdk:ads-mobile-sdk:1.7.0`; `minSdk >= 24`, `compileSdk >= 35`, Kotlin >= 1.9.
  - Khởi tạo `MobileAds.initialize(...)` trên background thread; với mediation phải chờ callback hoàn tất rồi mới load ad.
  - Preloading: `InterstitialAdPreloader.start(preloadId, PreloadConfiguration(request, bufferSize))` → `pollAd(preloadId)` → gán `adEventCallback` → `show(activity)`. Không gọi `start`/`pollAd`/`destroy` bên trong `PreloadCallback`; không giữ tham chiếu ad đã preload.
  - Test IDs: app `ca-app-pub-3940256099942544~3347511713`; interstitial `ca-app-pub-3940256099942544/1033173712`.
  - Mediation: loại trừ toàn cục `com.google.android.gms:play-services-ads` và `play-services-ads-lite` khi thêm adapter; cần tài khoản/ad unit/mediation group thật để có fill ngoài Google.
- **Firebase BoM:** project đang dùng `34.5.0` + google-services plugin `4.6.0` (chốt Phase 3). Đã thử `35.3.0` (Analytics `24.0.0`, Remote Config `24.0.2`) nhưng KSP fail vì `play-services-measurement-api/impl-24.0.0` compile bằng Kotlin metadata `2.4.0` > Kotlin `2.1.0` của project; chỉ nâng lại khi nâng Kotlin hoặc có BoM tương thích. API: `Firebase.remoteConfig`, `Firebase.analytics`, `setDefaultsAsync`, `fetchAndActivate`, `logEvent`, `setUserProperty`.
- **Không có `google-services.json` trong repo.** Khi thiếu file này, app chạy bằng local/default flags + analytics logger nội bộ (dev fallback); khi có file (được cung cấp riêng, bị gitignore), bật Firebase thật. Không âm thầm giả lập Firebase trong bản production.
- **JDK:** PATH đang trỏ Java 11; bắt buộc dùng JDK 17 qua `JAVA_HOME=C:\Users\tienh\scoop\apps\temurin17-jdk\current`. Gradle không có trên PATH — dùng `./gradlew`.

## 7. Bất biến Timezone/Streak (không được vi phạm)

- Check-in lưu `Instant` + `localDate` theo timezone thiết bị tại thời điểm check-in + `zoneId` + `utcOffsetSeconds`. Không bao giờ dùng UTC epoch day làm "ngày".
- "Hôm nay" và "đã check-in hôm nay" tính theo timezone hiện tại.
- Khi phát hiện ngày bị nhảy (bay về phía đông qua đổi ngày), ghi bridge cho các ngày không tồn tại của người dùng; bridge không làm tăng streak nhưng không phá streak.
- Bay về phía tây (ngày lặp lại) không làm mất streak và không cộng trùng ngày.
- Ngày bị bỏ lỡ thực sự phải phá streak; không bridge mọi ngày offline.
- Chi tiết thuật toán + test cases: `docs/TIMEZONE_STRATEGY.md`. Mọi thay đổi logic streak phải có unit test chứng minh.

## 8. Build & kiểm chứng

```bash
# Git Bash trên Windows
export JAVA_HOME="/c/Users/tienh/scoop/apps/temurin17-jdk/current"
export PATH="$JAVA_HOME/bin:$PATH"
cd /d/MIDAS-HabitFlow

./gradlew assembleDebug          # build APK debug
./gradlew testDebugUnitTest      # unit tests
./gradlew lintDebug              # lint (nếu task khả dụng)
```

- APK debug dự kiến: `app/build/outputs/apk/debug/app-debug.apk`.
- Không ghi "PASS" nếu chưa chạy lệnh trong phiên hiện tại; ghi rõ command, thời điểm, kết quả.
- Khi sửa UI: chạy app trên emulator (`Pixel_4`, `emulator-5554`) và kiểm tra flow thực tế nếu có thể; nếu không kiểm tra được, nói rõ.

## 9. Quy ước code & commit

- Package gốc: `com.midas.habitflow`. Một Activity (`MainActivity`), Compose + Navigation; ViewModel expose `StateFlow<UiState>`; repository trả `Flow` từ Room; dùng `stateIn(WhileSubscribed(5000))`.
- Không hardcode UI string rải rác nếu có thể dùng resource; UI copy tiếng Anh, tone tích cực, không shaming.
- Không thêm abstraction/thư viện ngoài nhu cầu; ưu tiên code dễ đọc, dễ test.
- Commit nhỏ, tuần tự theo bước, Conventional Commits (`docs:`, `feat:`, `test:`, `chore:`, `fix:`). Stage file cụ thể; kiểm tra `git diff --cached` trước khi commit; không commit file secret hoặc build output.

## 10. Trạng thái hiện tại

- Phase 0: DONE — PO đã duyệt.
- Phase 1: DONE (2026-12-23) — PO đã cho phép làm tiếp.
- Phase 2: DONE (2026-12-23) — PO đã cho phép làm tiếp Phase 3. Bằng chứng: `testDebugUnitTest` 62 pass, `connectedDebugAndroidTest` 7 pass trên Pixel_4, `lintDebug` 0 error/30 warning, `assembleDebug` OK; manual flow trên emulator (onboarding 3 bước + skip, check-in/undo, tạo habit, free limit → mock paywall → Pro, habit detail/rename/archive/delete, insights, settings, reset onboarding/demo, dark mode). Xem `docs/PROGRESS.md` §12. Mock paywall UI cơ bản đã có trong Phase 2; ads/interstitial + Firebase thật vẫn ở Phase 3. Build dùng AGP `8.13.2` + Gradle `8.14`, compileSdk/targetSdk `37`. Blocker cần PO quyết định: Firebase project/`google-services.json`, tài khoản ad network, xử lý `Home.kt`/`LaunchAds.kt`/`factory/`, GitHub repo.
- Phase 3: DONE (2026-12-23) — PO đã duyệt. Bằng chứng: `testDebugUnitTest` 88 pass, `connectedDebugAndroidTest` 8 pass trên Pixel_4, `lintDebug` 0 error/31 warning, `assembleDebug` OK; manual trên emulator: first launch skip `first_launch` + `app_open`, cold launch lần 2 hiện AdMob test interstitial (load 3585ms, `network_selected`→`ad_requested`→`ad_loaded`→`ad_impression`→`ad_dismissed`), warm resume không show lại, premium skip `premium`, airplane mode skip `offline`, paywall `paywall_viewed`/`experiment_exposure`/`purchase_mock_started`/`purchase_mock_cancelled`/`purchase_mock_completed`, Settings debug hiển thị Firebase "Dev fallback (local flags)" + refresh message. Xem `docs/PROGRESS.md` §13. Chưa kiểm chứng thật: Firebase Remote Config/Analytics với `google-services.json`, Unity fill với game ID, soft prompt/onboarding offer/weekly_first/frequency cap trên UI (đã có unit test; mặc định local flags tắt các tính năng này).
- Phase 4: DONE (2026-12-23) — chờ PO phê duyệt trước Phase 5. Bằng chứng: `testDebugUnitTest` 113 pass (thêm `HomeViewModelTest` 9, `OnboardingViewModelTest` 7, `PaywallViewModelTest` 5, `SettingsViewModelTest` 4), `connectedDebugAndroidTest` 9 pass trên Pixel_4 (thêm `HabitFlowUiTest` Compose end-to-end), `lintDebug` 0 error/32 warning, `assembleDebug` OK (20,271,224 bytes (~19.3 MiB)); manual matrix trên `emulator-5554`: timezone Honolulu ↔ Kiritimati (streak 2-day giữ nguyên, không cộng trùng khi ngày lặp lại), offline (`ad_skipped offline`), dark/light, font 200%, cold launch ×10 (1689–1886ms, không crash/ANR), process death, rotation, 20 habit (gfxinfo 15.24% janky trên software GPU), accessibility touch target ≥48dp, reset demo; secret scan sạch (chỉ AdMob test ID). Bug đã sửa: BF-01 message onboarding còn treo (`ae65bbb`), BF-02 thiếu launcher icon (`3cad673`). Xem `docs/PROGRESS.md` §14. Giới hạn chưa kiểm chứng: Firebase thật, Unity fill/mediation, skipped-day bridge manual (đã có unit + Room test), TalkBack, thiết bị thật, release/R8. File untracked `Home.kt`/`LaunchAds.kt`/`factory/` vẫn giữ nguyên theo yêu cầu PO (cần PO quyết định trước Phase 5).
- Phase 5: phần local DONE (2026-12-23) — chờ PO phê duyệt P5.4 (push GitHub/cấp quyền Firebase/gửi email; **chưa push, chưa gửi email**). Đã loại `Home.kt`/`LaunchAds.kt` khỏi source set (lưu `archive/phase0-drafts/`, gitignored) và xoá `HabitCompatibility.kt`. Build sạch từ `clean`: `testDebugUnitTest` 113 pass, `connectedDebugAndroidTest` 9 pass trên Pixel_4, `lintDebug` 0 error/32 warning, `assembleDebug` OK; APK `dist/habitflow-debug.apk` (19,562,993 bytes, SHA-256 `cbf19cb1f5ab39eef45284071c1e528f6a09720fb7e16be1f262378c1663f94c`) + `.sha256`; cài đặt + cold launch 2304ms + onboarding OK; secret scan sạch; README hoàn chỉnh + `docs/PRODUCT_NOTES.md`. Xem `docs/PROGRESS.md` §15. `factory/` vẫn untracked (không vào APK/không commit).
- UI Polish Pass (Option A) DONE (2026-12-23) — PO chọn Option A sau khi so sánh UI với app thị trường. Thêm habit icon/màu (12 icon × 8 màu vẽ Canvas, lưu cột nullable `iconKey`/`colorKey`, không migration), celebration check-in (confetti + check bounce + haptic), minh họa onboarding/empty state + progress dots động, hero Home/Detail/Paywall, badge "Save X%" tính động (`PaywallPricing.kt`), pill "Timezone-safe" + ghi chú timezone ở Habit detail, `AppearanceDialog` đổi icon/màu. Build sạch từ `clean`: `testDebugUnitTest` **127 pass**, `connectedDebugAndroidTest` 9 pass trên Pixel_4, `lintDebug` 0 error/32 warning, `assembleDebug` OK; APK `dist/habitflow-debug.apk` (19,644,913 bytes, SHA-256 `12d899a0928f73e79c16090579721225a9bba97e111e601f32bf20c8bf0868e6`) + `.sha256` khớp `sha256sum -c`; manual trên emulator: onboarding có minh họa, check-in confetti/bounce, tạo habit heart+violet, detail đổi leaf+teal lưu đúng, paywall "Best value · Save 88%", Insights/Settings, dark mode, font 200%, empty state, AdMob test interstitial vẫn hiện khi cold relaunch. Xem `docs/PROGRESS.md` §16. Chưa push GitHub, chưa gửi email (P5.4 chờ PO).
- Fix ads visibility (2026-12-23) — PO báo không thấy quảng cáo. Nguyên nhân: mặc định `interstitial_on_first_launch=false` (skip lần mở đầu, onboarding xong trong cùng process nên không có ad) + ngân sách load 4500ms quá sát (emulator mạng chậm load 4–6s → `timeout`). Đã đổi mặc định `interstitialOnFirstLaunch=true` (`AppFlags` + `remote_config_defaults.xml`) và `LOAD_BUDGET_MS=8000L`; cập nhật test (`LaunchAdCoordinatorTest`, `LocalFeatureFlagRepositoryTest`) và tài liệu ads. Kiểm chứng: `testDebugUnitTest` **127 pass**, `connectedDebugAndroidTest` **9 pass** trên Pixel_4, `lintDebug` 0 error/32 warning; manual: fresh data → Skip onboarding → `ad_loaded latency_ms=4171` → `ad_impression` (AdMob test interstitial hiện), cold launch lại → `ad_loaded latency_ms=4246` → hiện; APK `dist/habitflow-debug.apk` 19,644,913 bytes, SHA-256 `9e18adf54c878ed90d6fd638a5416f5f8d7e9200bcf4233588e6584169f57f46`. Xem `docs/PROGRESS.md` §17. Chưa push GitHub, chưa gửi email (P5.4 chờ PO).
- Launcher icon redesign (2026-12-23) — PO yêu cầu thiết kế lại icon cho đẹp hơn, tham khảo icon đối thủ (Streaks, Habitify, Finch, Habitica, Fabulous, HabitKit, Onrise, Atoms). Thay vector đơn sắc bằng **adaptive icon 2 lớp PNG** (nền gradient pine `#0B3A30`→`#176B52`→`#2FA070` + glow amber góc trên phải + đồi mint; foreground glow mint, vòng cung mint 270°, dấu check trắng có bóng mềm, chấm sun amber gradient) sinh bởi [tools/icon/IconGen.java](tools/icon/IconGen.java); giữ lớp `monochrome` vector cho themed icons. Xoá `drawable/ic_launcher_foreground.xml` và `values/colors.xml` cũ. Lưu ý launcher: vòng sáng mint quanh icon trên dock của Pixel Launcher (API 37) là backplate của hotseat cho icon nền tối, không phải lỗi resource (icon sạch trên home grid và app drawer; DJ Mixer cũng bị vòng lavender trong dock). Kiểm chứng: build sạch từ `clean`: `testDebugUnitTest` **127 pass**, `connectedDebugAndroidTest` **9 pass** trên Pixel_4, `lintDebug` 0 error/32 warning, `assembleDebug` OK; APK `dist/habitflow-debug.apk` 19,895,671 bytes, SHA-256 `5c88ea31b1704c1367dbedd79caf027d6ccdc9d74f4488f1d43a1a24ff31e589`, `sha256sum -c` OK; manual: icon hiển thị đúng trên home grid, app drawer, dock. Xem `docs/PROGRESS.md` §18. Chưa kiểm chứng themed/monochrome icon trên launcher. Chưa push GitHub, chưa gửi email (P5.4 chờ PO).
- Neo-brutalist sticker redesign (2026-12-23) — PO chọn hướng "Neo-brutalist sticker" sau khi báo UI đơn điệu. Thêm `core/designsystem/Brutal.kt` (`BrutalCard`/`BrutalButton`/`Sticker`/`StarburstBadge`/`BrutalChoiceChip`/`Sparkle`), theme cream/ink + pop lime/violet/coral/amber/pink, dark `#0F0E0B`; restyle Onboarding/Home/Create dialog/Habit detail/Insights/Settings/Paywall/bottom bar; giữ nguyên flow, copy, test-critical contentDescription, analytics, domain. Sửa 4 lỗi visual trong quá trình (BrutalButton chiếm full width header, coral Sparkle cuối progress bar, chữ paywall thiếu scrim, "1 HABITS"). Kiểm chứng: build sạch (`./gradlew --stop`, xoá `app/build` + `build`, `testDebugUnitTest connectedDebugAndroidTest lintDebug assembleDebug`) **BUILD SUCCESSFUL**; `testDebugUnitTest` **127 pass**, `connectedDebugAndroidTest` **9 pass** trên Pixel_4, `lintDebug` 0 error/32 warning; APK `dist/habitflow-debug.apk` 19,944,823 bytes, SHA-256 `11181a4ff93ae6bfe7ff99e1a4ce3696035e15264aa0f1f38ee25c10e0b56c18`, `sha256sum -c` OK; manual fresh data: onboarding 3 bước → AdMob test interstitial → Home 0/1 → check-in confetti + "1-day streak" → paywall scrim + `Simulate purchase` → `Pro demo` → Insights/Settings/dialog; dark mode Home + Habit detail; `dist` APK cold launch 3166ms OK; secret scan sạch. Xem `docs/PROGRESS.md` §19, `docs/UI_UX.md` §12. Chưa chụp lại font 200%/rotation/TalkBack sau redesign. Chưa push GitHub, chưa gửi email (P5.4 chờ PO).
- Playful bento editorial redesign (2026-12-23) — PO phản hồi Neo-brutalist "phèn ỉa", chọn lại mẫu thứ 3 (Playful bento editorial). Xoá `Brutal.kt`, thêm `core/designsystem/Bento.kt` (`BentoCard`/`BentoButton`/`BentoSoftButton`/`BentoBadge`/`BentoStamp`/`BentoChoiceChip`, token ink/paper/butter/lilac/peach/mint/sky/rose), theme off-white `#FAF7F0` + dark `#141310`, minh họa phẳng, `HabitIconBadge` phẳng + `bentoHabitPastel`/`habitCategoryLabel`; restyle Onboarding/Home/Create dialog/Habit detail/Insights/Settings/Paywall/bottom bar tối giản; giữ nguyên flow, copy, test-critical contentDescription, analytics, domain. Kiểm chứng: build sạch (`./gradlew --stop`, `rm -rf app/build build`, `testDebugUnitTest connectedDebugAndroidTest lintDebug assembleDebug`) **BUILD SUCCESSFUL in 2m 30s**; `testDebugUnitTest` **127 pass**, `connectedDebugAndroidTest` **9 pass** trên Pixel_4, `lintDebug` 0 error/32 warning; APK `dist/habitflow-debug.apk` 19,944,823 bytes, SHA-256 `9940d0dc9caa1fc99cdbeeec236758a22e32b99f05033000611c9505a9e7ebac`, `sha256sum -c` OK; manual fresh data: onboarding 3 bước → AdMob test interstitial → Home (card `DAILY GOAL`/`STREAK` số poster, stamp `KEEP GOING`) → check-in `Drink water` → Habit detail → Insights → Settings → Paywall → `Simulate purchase` → `Pro demo`; dark mode Home + Habit detail; `dist` APK cold launch 2747ms OK; secret scan sạch. Xem `docs/PROGRESS.md` §20, `docs/UI_UX.md` §13. Chưa chụp lại font 200%/rotation/TalkBack/dialog sau redesign. Chưa push GitHub, chưa gửi email (P5.4 chờ PO).
- Ads Giai đoạn A (UMP consent + banner Home/Insights + RC cache + debug override) DONE (2026-12-23) — PO duyệt "ok làm đi". Thêm UMP `user-messaging-platform:4.0.0`, `AdConsent`/`AdsInitializer` (consent gate cho mọi ad request, `showPrivacyOptions`, `ConsentDebugSettings` EEA chỉ debug qua `-PumpDebugEea=true`), `AdUnitCatalog`/`AdWaterfall`, `BannerPolicy`/`GmaBannerSource`/`BannerAdViewModel`/`AdBannerSlot` (adaptive banner cuối scroll Home `home_banner` + Insights `insights_banner`, auto-reload 60s, retry 3, collapse khi fail), 7 RC key mới (tổng 25), `RemoteConfigCache` last-known-good, `DebugAdOverrides` + dialog `Ads debug` (debug only), hàng `Privacy options` trong Settings, event consent/`ad_paid`/`unit_index`/`unit_source`. Hook debug-only `MainActivity.EXTRA_DISABLE_ADS` cho UI test. Kiểm chứng: build sạch từ `clean` **BUILD SUCCESSFUL**; `testDebugUnitTest` **150 pass** (+23), `connectedDebugAndroidTest` **9 pass** trên Pixel_4, `lintDebug` 0 error/32 warning; APK `dist/habitflow-debug.apk` 19,994,227 bytes, SHA-256 `4e2ae8ffcf700a7607c3addbe27b193fba8b4fd0909f48d45b7f8faccba0a6e7`, `sha256sum -c` OK; manual emulator: launch interstitial, Home banner (`ad_loaded` ~1s + `ad_impression` + `ad_paid`), Insights banner, `Ads debug` toggle/reset, Pro ẩn banner, airplane `offline`, xoay ngang reload 915ms, dark mode; EEA build `-PumpDebugEea=true`: form consent + Settings `Privacy options` → form. Lưu ý UMP testing phase: "Do not consent" vẫn có thể trả `canRequestAds()=true` (code gate đúng theo `canRequestAds()`). Xem `docs/ADS_PLAN.md` §13, `docs/PROGRESS.md` §21. Chưa kiểm chứng: Firebase thật (`google-services.json`), UMP form thật, fill ngoài Google, Giai đoạn B native Insights, Giai đoạn C app open/in-app interstitial/rewarded. Chưa push GitHub, chưa gửi email (P5.4 chờ PO).
- Ads Giai đoạn B (Native Insights) DONE (2026-12-23) — PO yêu cầu "làm tiếp Giai đoạn B đi". Thêm `GmaNativeSource`/`NativeAdSource` (GMA Next-Gen `NativeAdLoader` + `NativeAdView`), `NativeAdPolicy`, `NativeInsightsViewModel` (1 ad/lần vào màn Insights, TTL 30 phút, giữ qua pause, không retry trong phiên, waterfall `admob_native_unit_ids`, event `insights_native`), `AdInsightsSlot` (native → banner fallback sau khi đã quyết định; chưa quyết định thì không compose banner để không tốn request), `NativeAdCard` (nhãn "Ad", advertiser, headline, body, media, icon, CTA; padding/bo góc bento; CTA đổi màu theo light/dark), `InsightsScreen` dùng `AdInsightsSlot`, `AppModule` bind `NativeAdSource`. Không đổi schema/flag (đã có `native_insights_enabled=true`, `admob_native_unit_ids`; test native ID `ca-app-pub-3940256099942544/2247696110`). Kiểm chứng: build sạch từ `clean` **BUILD SUCCESSFUL in 2m 55s**; `testDebugUnitTest` **165 pass** (+15: `NativeAdPolicyTest` 5, `NativeInsightsViewModelTest` 10), `connectedDebugAndroidTest` **9 pass** trên Pixel_4, `lintDebug` 0 error/32 warning; APK `dist/habitflow-debug.apk` 20,026,995 bytes, SHA-256 `6cbf213d3c69c1c569f3aad6d984142877c5ba0da07c714a2c78b23257b2f20e`, `sha256sum -c` OK; manual emulator: 1 request `insights_native` (không tốn request banner trước đó) → card native + validator AdMob test "No implementation issues found" → `ad_loaded`→`ad_impression`→`ad_paid`; tắt `Native on Insights` → `ad_skipped disabled` + fallback `insights_banner`; bật lại → native thay banner; Pro ẩn toàn bộ; reset demo khôi phục; xoay ngang reload; dark mode CTA tương phản đúng; bấm CTA → `ad_clicked`; rời màn dừng load/vào lại giữ ad cũ. Xem `docs/ADS_PLAN.md` §14, `docs/PROGRESS.md` §22. Chưa kiểm chứng: ad native thật không validator, luồng native fail → banner trên UI (chỉ unit test; UI mới thấy nhánh `disabled`), airplane-specific native, font 200%/TalkBack cho native card, Firebase thật, UMP form thật, fill ngoài Google; Giai đoạn C (app open/in-app interstitial/rewarded) chưa làm. Chưa push GitHub, chưa gửi email, chưa cấp quyền Firebase (P5.4 chờ PO).
- Ads placement refactor — Home collapse ad theo hướng Mixora (2026-12-23) — PO báo template ads xấu/đặt sai chỗ, yêu cầu lấy template Mixora, strip dưới bottom nav ở Home, bỏ native Insights. Bỏ banner Home/Insights + native Insights (xoá 8 file + 2 test), thêm `HomeCollapseAdViewModel`/`HomeCollapseAdSlot` (native collapsible: thẻ lớn overlay theo `NativeCollapseAd` → thu nhỏ thành strip trong `Scaffold.bottomBar` dưới bottom nav, chỉ ở tab Today; landscape hiển thị strip), `GmaNativeSource`/`NativeAdPolicy`/`AdWaterfall` giữ lại; RC còn 22 key (`admob_native_unit_ids`, `native_home_enabled`, `native_home_reload_gap_sec`, `ad_load_timeout_ms`), `DebugAdOverrides` còn 2 toggle, paywall placement `home_banner` → `home_header`; chỉ còn 2 placement: launch interstitial + Home collapse. Kiểm chứng: build sạch từ `clean` (`./gradlew --stop`, `rm -rf app/build build`, `testDebugUnitTest connectedDebugAndroidTest lintDebug assembleDebug`) **BUILD SUCCESSFUL in 2m 1s**; `testDebugUnitTest` **164 pass**, `connectedDebugAndroidTest` **9 pass** trên Pixel_4, `lintDebug` 0 error/32 warning; APK `dist/habitflow-debug.apk` 20,026,895 bytes, SHA-256 `bcf6fe347d0ce045b7224f70cac555a548bb24bfeec33cefaf808d94b7039d1c`, `sha256sum -c` OK; manual emulator: thẻ lớn + validator AdMob test "No implementation issues found" → `Minimize ad` → strip dưới bottom nav → Insights không ad → `Ads debug` / Pro ẩn → landscape strip + xoay dọc lại không reload → dark mode; `dist` APK cold launch 3049ms. Xem `docs/PROGRESS.md` §23, `docs/ADS_PLAN.md` §15. Chưa kiểm chứng: ad native thật (không validator), airplane-specific native Home, font 200%/TalkBack cho thẻ mới, tablet, Firebase thật, UMP form thật, fill ngoài Google; Giai đoạn C chưa làm. Chưa push GitHub, chưa gửi email, chưa cấp quyền Firebase (P5.4 chờ PO).
