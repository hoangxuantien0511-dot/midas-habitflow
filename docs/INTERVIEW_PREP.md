# Phỏng vấn Round 3 — MIDAS Studio (Android Engineer, Hybrid Apps IAA + IAP)

> **Buổi phỏng vấn:** 11h00 Thứ Năm, 31/12/2026 — online · **Round 3:** phỏng vấn chuyên sâu kỹ thuật + tư duy sản phẩm cùng đội ngũ chuyên môn của Midas Studio (Công ty CP Công nghệ Medici).
> **Nguồn:** `[MIDAS] JD Android Developer.pdf` + bài test HabitFlow (Round 2) + repo `https://github.com/hoangxuantien0511-dot/midas-habitflow` (nhánh `main`).
>
> **Lưu ý:** file này nằm trong repo **public** — không ghi số điện thoại, email cá nhân, mức lương hay thông tin nhạy cảm vào đây. Các ô `[...]` là chỗ cần điền **kinh nghiệm thật** khi luyện nói; không bịa số liệu.

---

## 0. Tóm tắt nhanh 60 giây (đọc trước khi vào phòng)

- **Vị trí:** Android Engineer (Middle 2–4 năm / Senior 4+ năm) – Hybrid Apps (IAA + IAP), làm chủ 1–3 app end-to-end: ý tưởng → prototype → release → tối ưu doanh thu/retention.
- **5 trục JD sẽ xoáy:**
  1. Kỹ thuật Android: Kotlin, Coroutines/Flow, Jetpack Compose, MVVM/Clean; release Google Play + policy.
  2. Monetization hybrid: mediation (AdMob, AppLovin MAX, Unity LevelPlay, Meta Audience Network) + Google Play Billing (subscription, trial, renewal, restore), onboarding/paywall.
  3. Data/A-B/UA: Firebase Remote Config, Analytics, Crashlytics, MMP (AppsFlyer/Adjust), KPI (ARPDAU, eCPM, paid conversion, retention, LTV/CPI, ROAS).
  4. Product mindset: nghiên cứu thị trường/đối thủ, phối hợp UA/Marketing, tự phân rã mục tiêu (ví dụ tăng D1 retention).
  5. Base code + AI: base dùng chung cho nhiều app (ads, billing, analytics, consent/UMP); dùng AI coding agents hằng ngày; tích hợp AI feature (LLM API, xử lý ảnh, giọng nói); ship **≥4 app mới trong 2 tháng**, crash/ANR thấp, không vi phạm policy.
- **Câu chốt của JD:** *"Trong bối cảnh AI hỗ trợ mạnh mẽ việc viết code, chúng tôi đề cao năng lực định hình và giải quyết bài toán sản phẩm của bạn."* → Luôn trả lời được **vì sao** chọn tính năng/vị trí ad/giá và **đo bằng số nào**.
- **HabitFlow trong 1 câu:** habit tracker cho người Mỹ 18–30, traffic TikTok Ads, "tiny wins, low-guilt", hybrid IAA (9 vị trí ad, GMA Next-Gen + UMP, 38 Remote Config keys) + IAP (mock paywall theo đề), timezone-safe streak, 18 ngôn ngữ, 231 unit test + 13 instrumented test, lint 0 error.
- **3 điều phải nói thật:** (1) paywall là mock theo đề, chưa dùng Play Billing thật; (2) chưa publish lên Google Play, chưa có Crashlytics/MMP/mediation ngoài Google; (3) HabitFlow được làm với AI coding agent có quy trình kiểm chứng, không phải "AI viết hết rồi tin luôn".

---

## 1. Việc phải làm ngay (trước 31/12)

- [ ] **Reply email mời phỏng vấn** của HR để xác nhận tham dự; hỏi thêm: link cuộc họp (Google Meet/Zoom), người phỏng vấn/vai trò, thời lượng dự kiến, có cần chuẩn bị gì thêm (demo live hay slides).
- [ ] Hỏi rõ **hình thức làm việc** (JD ghi 8h30–17h30 T2–T6, T7 cách tuần + địa chỉ Tầng 2B Capital Building, ngõ 36 Giang Văn Minh, Ba Đình, Hà Nội; website careers lại có tin "REMOTE") — hỏi khéo ở cuối buổi hoặc trong email.
- [ ] Xác nhận **link GitHub** gửi kèm: `https://github.com/hoangxuantien0511-dot/midas-habitflow` (public, nhánh `main`).
- [ ] Viết ra giấy **3 câu chuyện kinh nghiệm thật** của bạn (không lấy từ HabitFlow) theo STAR để trả lời câu hỏi hành vi; xem §9.
- [ ] Điền các ô `[...]` trong §2–§3 bằng **số liệu thật** (năm kinh nghiệm, app đã publish, doanh thu/retention nếu được phép chia sẻ).

---

## 2. Thông tin cá nhân cần tự xác nhận (không bịa)

Trước khi trả lời, chốt rõ trong đầu (và ghi riêng, **không lưu vào repo**):

| Câu hỏi | Bạn trả lời | Ghi chú |
|---|---|---|
| Ứng tuyển Middle hay Senior? | `[Middle / Senior]` | JD: Middle 2–4 năm, Senior 4+ năm; Senior cần dẫn dắt 3+ app từ khởi tạo đến doanh thu, có app 100k+ downloads |
| Số năm làm Android thực tế | `[x năm]` | Tính cả thời gian làm việc thật, không tính học |
| Công ty/app tiêu biểu | `[tên app, link Play, vai trò]` | Chuẩn bị 1–2 app kể sâu: team size, stack, kết quả |
| Đã phát hành app lên Google Play chưa? | `[Có / Chưa — app nào]` | JD must-have: kinh nghiệm trực tiếp release + policy/app review |
| Kinh nghiệm doanh thu thật (ads/IAP) | `[mô hình, số liệu nếu chia sẻ được]` | Nếu chưa có: nói rõ HabitFlow là bài test mock; trình bày phương pháp sẽ dùng |
| Đã dùng Google Play Billing thật? | `[Có / Chưa]` | Nếu chưa: trình bày kiến trúc + lifecycle như §6.4 |
| Mediation ngoài AdMob? | `[AppLovin MAX / LevelPlay / Meta / chưa]` | HabitFlow mới có router AdMob + Unity (chưa có game ID thật) |
| MMP (AppsFlyer/Adjust)? | `[Có / Chưa]` | Biết vai trò + event/ROAS như §6.6 |
| Crashlytics/Play Vitals? | `[Có / Chưa]` | HabitFlow chưa tích hợp Crashlytics |
| AI coding agents hằng ngày? | `[Cursor / Claude Code / Copilot / Qoder...]` | Có ví dụ thật + cách verify |
| Tích hợp LLM/AI feature vào app? | `[Có / Chưa — loại gì]` | Nice-to-have; nếu chưa: trình bày thiết kế an toàn như §8.2 |
| Điểm mạnh khác | `[backend, CI/CD, KMP, ...]` | Có thể dùng để bù gap |

**Nguyên tắc trả lời:** nói đúng cái đã làm; cái chưa làm thì nói "chưa làm production, nhưng tôi hiểu kiến trúc/lifecycle và đây là cách tôi sẽ triển khai + kiểm chứng" — không nhận kinh nghiệm không có.

---

## 3. Đối chiếu JD ↔ HabitFlow

### 3.1 Bảng map (dùng khi được hỏi "bạn đã làm gì tương tự?")

| Yêu cầu JD | HabitFlow đã có (bằng chứng) | Mức | Cách nói trung thực / bù gap |
|---|---|---|---|
| Kotlin, Coroutines/Flow, Jetpack Compose, MVVM/Clean | Compose 100%, `StateFlow<UiState>` + `collectAsStateWithLifecycle`, `stateIn(WhileSubscribed(5000))`; Hilt 2.61, Room 2.8.5 (v2 + migration test), DataStore 1.3.0; single-module package-by-feature | **Mạnh** | Chuẩn bị trả lời nhanh Coroutines/Flow/Compose như §6.2 |
| Release Google Play + policy | APK debug `dist/habitflow-debug.apk` (27,837,317 bytes), repo public, README build/test, secret scan, docs policy checklist | **Yếu** | "Chưa upload lên Play; tôi biết checklist Data Safety, privacy policy, target API, UMP, Play Vitals, AAB/R8 — xem §6.7" |
| Ads / mediation / consent | GMA Next-Gen 1.7.0 + Preloading, UMP 4.0.0 consent gate, 9 vị trí ad, gap gate 3 chiều (30s/7s/7s), router AdMob + Unity, test IDs, 38 RC keys, 10 debug toggle | **Khá** | Chưa có AppLovin MAX/LevelPlay/Meta thật, chưa có eCPM/fill/revenue thật; nói rõ kiến trúc adapter + cách thêm network |
| IAP / Subscription / Paywall | Mock paywall theo đề: Annual $29.99/năm (mặc định, badge "Best value · Save 88%" tính động), Weekly $4.99/tuần, free limit 3 habit, rewarded +1 slot/ngày, flow view/select/purchase/cancel/restore | **Trung bình** | **Chưa dùng Play Billing** — điểm gap lớn nhất; chuẩn bị kỹ flow Billing §6.4 |
| Firebase & dữ liệu | Remote Config 38 key + `RemoteConfigCache` last-known-good + defaults + dev fallback; Firebase Analytics event taxonomy; tài liệu A/B E1–E5 | **Khá** | Chưa chạy A/B có traffic thật; chưa tích hợp Crashlytics; chưa có MMP |
| Base code dùng chung | Single-module nhưng tách lớp rõ: `core/ads`, `core/i18n`, `core/designsystem`, `feature/`, `domain/`, `data/`, `ads/`, `reminder/`; `AdUnitCatalog`/`AdWaterfall`/`NativeAdPolicy` tổng quát hóa theo placement | **Trung bình** | Chuẩn bị phương án tách module khi nhân rộng app (§7.3) |
| AI coding agents | Quy trình AI agent có `AGENTS.md`, `.qoder/skills` theo role, phase gate, kiểm chứng bằng clean build + unit + instrumented + lint + manual + secret scan | **Khá** | Kể cụ thể **bạn** quyết định gì, agent làm gì, bạn verify thế nào (§8.1) |
| Tích hợp AI feature (LLM/ảnh/giọng nói) | Chưa có trong HabitFlow | **Gap** | Trình bày thiết kế an toàn: proxy/Firebase AI Logic, không nhúng API key, streaming/cancel, cost cap, fallback, consent (§8.2) |
| Product mindset / UA / dữ liệu | Positioning US 18–30, TikTok Ads, docs `PRODUCT_STRATEGY`, `MARKET_RESEARCH`, `AB_TESTING`, `ANALYTICS`, quyết định giá/limit/placement có trade-off | **Khá** | Chuẩn bị case D1 retention, CPI/creative mismatch, kế hoạch 4 app/2 tháng (§7) |

### 3.2 Số liệu HabitFlow nên nhớ (nói chính xác, không làm tròn lên)

| Hạng mục | Con số |
|---|---|
| Unit tests | **231 pass / 0 failed** (32 suite XML) |
| Instrumented tests | **13 pass** trên Pixel_4 API 37 (Room 5, DataStore 6, migration 1→2, Compose UI flow chính 1) |
| Lint | **0 error, 7 warning, 2 hint** |
| Clean build | **3m 48s**, 99 tasks (Gradle 9.9.4, AGP 9.5.3, Kotlin 2.5.0) |
| APK bản nộp | `dist/habitflow-debug.apk` **27,837,317 bytes**, SHA-256 `2d338aa6ad7a2f4fdc8fbbf9432adb0aa3e04ce91490ccca08311bdf590bb230` |
| Remote Config | **38 key** (per-placement switch + waterfall/limit/paywall/experiment/gap) |
| Ads placements | **9 vị trí**: launch interstitial, app open, in-app interstitial, rewarded; native Home collapse, native Language 1, native Language 2, native Onboarding full-screen; banner Habit detail |
| Privacy/i18n | UMP consent gate cho mọi ad request; **18 ngôn ngữ** (System + 17), **212 key** i18n, RTL Arabic |
| Toolchain | Kotlin 2.5.0, Compose BOM 2026.12.00, AGP 9.5.3, Gradle 9.9.4, KSP 2.3.16, Hilt 2.61, Room 2.8.5, DataStore 1.3.0, Coroutines 1.11.0, Navigation 2.10.2, Firebase BoM 35.3.0, GMA Next-Gen 1.7.0, UMP 4.0.0, Unity Ads 4.22.0; minSdk 26, compileSdk 37.1, targetSdk 37, JVM 17 |
| Firebase | project thật `habitflow-4c968`; `app/google-services.json` local gitignored (không commit); đã verify `remote_config_fetched success=true updated=true source=firebase`; Console đang có 30/38 key (8 key placement mới chưa publish) |

---

## 4. Pitch & demo

### 4.1 Giới thiệu bản thân 60–90 giây (tiếng Việt)

> "Em chào anh/chị, em là **[Họ tên]**, hiện có **[x năm]** làm Android, tập trung vào **[Kotlin/Compose/...]**. Ở công ty gần nhất em làm **[app tiêu biểu]** — vai trò **[...]**, kết quả **[số liệu thật nếu có]**.
>
> Với bài test của Midas, em làm **HabitFlow** — habit tracker cho người Mỹ 18–30, traffic TikTok Ads, monetize hybrid IAA + IAP. Trong 3 ngày em làm trọn vòng: nghiên cứu đối thủ/định vị → prototype Compose + Clean Architecture → timezone-safe streak → ads GMA Next-Gen + UMP + Remote Config 38 key → mock paywall → test (231 unit, 13 instrumented, lint 0 error) → tài liệu và APK.
>
> Điểm em muốn nhấn mạnh là em làm **product-minded**: mỗi quyết định như vị trí ad, free limit 3 habit, giá annual-first hay onboarding đều có lý do và có kế hoạch đo bằng A/B. Em cũng dùng AI coding agent hằng ngày nhưng luôn kiểm chứng bằng build, test và log thực tế."

### 4.2 Self-introduction 60–90 seconds (English)

> "Hi, I'm **[Name]**, an Android engineer with **[x years]** of experience, mainly in **[Kotlin, Jetpack Compose, ...]**. Recently I worked on **[app]**, where I owned **[scope]** and delivered **[real metric]**.
>
> For Midas' test I built **HabitFlow**, a habit tracker for US users aged 18–30, designed for TikTok Ads traffic and hybrid IAA + IAP monetization. In three days I covered the full loop: market/competitor research, a Compose + Clean Architecture app, a timezone-safe streak engine, GMA Next-Gen ads with UMP consent and 38 Remote Config keys, a mock paywall, 231 unit tests, 13 instrumented tests, and 0 lint errors.
>
> What I want to highlight is the product thinking: every choice — ad placement, the 3-habit free limit, annual-first pricing, onboarding length — has a reason and an A/B plan. I use AI coding agents daily, but I verify everything with builds, tests and real device logs."

### 4.3 Demo HabitFlow 5–7 phút (chuẩn bị trước, không bị động)

**Setup trước khi vào phòng:**
- Emulator `Pixel_4` (`emulator-5554`, API 37) đang chạy, cài `dist/habitflow-debug.apk`; đặt lại trạng thái sạch: `adb shell pm clear com.midas.habitflow` + chỉnh light mode (`adb shell cmd uimode night no`) + `adb shell cmd alarm set-timezone America/New_York` (timezone Mỹ).
- Android Studio mở sẵn repo; các tab: `docs/TIMEZONE_STRATEGY.md`, `docs/ADS_PLAN.md`, `docs/AB_TESTING.md`, `docs/ANALYTICS.md`, `docs/PROGRESS.md` (§31–§32).
- **Backup:** video quay sẵn 2 lần dry-run + screenshot paywall/Home/ad/dark mode để dùng nếu mạng/phòng lỗi. Có bản APK trên điện thoại thật để fallback.

**Kịch bản (thời gian / thao tác / câu chốt):**

1. **Cold launch (0:00–0:45):** mở app → splash → AdMob test interstitial trên splash → `Close`.
   - Chốt: "Ad launch dùng GMA Next-Gen Preloading API, gate bằng UMP `canRequestAds()`, tôn trọng Remote Config từng vị trí, timeout 8s và gap 30s nên không bao giờ chặn vào app quá lâu; lỗi/offline thì vào app bình thường."
2. **Language screen (0:45–1:30):** grid 2 cột 18 ngôn ngữ, native ad bên dưới, tap `English` → `Start now`.
   - Chốt: "Màn này em vừa làm lại compact để danh sách ngôn ngữ hiện được 10+ dòng ngay trên fold đầu, CTA thu gọn 48dp; ad native nằm dưới CTA, không che nút; vẫn giữ 2 slot crossfade và test-critical semantics."
3. **Onboarding 3 bước (1:30–2:15):** chọn goal → chọn habit → Continue → native full-screen overlay giữa bước 2→3 → Close → bước ready → `Start my streak`.
   - Chốt: "Overlay chỉ hiện khi ad ready + consent + online + chưa Pro + cờ RC bật; chưa ready thì đi thẳng, không cho user chờ."
4. **Home + check-in (2:15–3:15):** 2 card `DAILY GOAL`/`STREAK`, FAB `+ New habit` (cuộn → thu tròn), check-in `Drink water` → confetti/bounce/streak 1-day; native Home collapse → `Minimize ad` → strip dưới bottom nav; chuyển Insights → strip vẫn còn nguyên, không reload.
   - Chốt: "Native Home giữ nguyên `NativeAd` khi đổi tab, không destroy/reload; thu nhỏ chỉ đổi layout. Core loop check-in luôn miễn phí, không khóa sau ad/paywall."
5. **Free limit + paywall (3:15–4:30):** tạo tới habit thứ 4 → dialog `Free slots full` (hoặc tạo để mở paywall `habit_limit`) → mock paywall Annual $29.99 (`Best value · Save 88%` tính từ giá), Weekly $4.99 → thử `Simulate purchase` → Pro → ẩn ads; hoặc `Not now` → in-app interstitial sau khi đóng paywall.
   - Chốt: "Paywall là mock đúng theo đề, không phải Billing thật; flow đã tách sẵn để thay bằng Play Billing + server verify. Giá/limit/placement đều nằm trong Remote Config và có experiment keys cho A/B."
6. **Habit detail + reminder (4:30–5:15):** mở `Drink water` → note timezone, calendar, đổi icon/màu, bật `Daily reminder` chọn giờ → banner anchored adaptive dưới đáy.
   - Chốt: "Streak lưu `Instant + localDate + zoneId + utcOffsetSeconds`; reminder là local notification theo giờ địa phương, không cần server, không xin `SCHEDULE_EXACT_ALARM`."
7. **Settings & docs (5:15–6:00):** Settings → PlanCard, Notifications, Language, Privacy options, nhóm Developer (chỉ debug): Remote Config status, Ads debug 10 toggle; mở `docs/PROGRESS.md` §31–§32 và `docs/AB_TESTING.md`.
   - Chốt: "Mọi flag có kill switch từ xa; tài liệu ghi rõ cái đã kiểm chứng và cái chưa — em không đánh dấu done cái chưa chạy."

**Nếu được hỏi sâu sau demo — 3 file nên mở:**
- `docs/TIMEZONE_STRATEGY.md` (thuật toán + test cases TZ-01…).
- `docs/ADS_PLAN.md` §13–§19 + `docs/ANALYTICS.md` (38 key, event taxonomy).
- `docs/AB_TESTING.md` (E1–E5, guardrail, sample size).

### 4.4 Ba quyết định kỹ thuật tâm đắc (kể theo vấn đề → lựa chọn → trade-off → kiểm chứng)

1. **Timezone-safe streak:** không dùng epoch day; lưu `Instant + localDate + zoneId + utcOffsetSeconds`; `TravelReconciler` tạo bridge day khi bay về phía đông (ngày bị nhảy không phá streak, không tăng streak); bay về phía tây không cộng trùng/không mất; offline lâu không bridge. Trade-off: bridge tin vào observation gần nhất, nếu xóa dữ liệu/đổi máy giữa chuyến bay thì không tái tạo được lịch sử — đã ghi rõ trong docs. Kiểm chứng: `StreakCalculatorTest`, `TravelReconcilerTest`, `ReconcileClockUseCaseTest`, manual Honolulu ↔ Kiritimati.
2. **Ads architecture:** tách `AdUnitCatalog`/`AdWaterfall`/`NativeAdPolicy`/`AdNetworkRouter`/`AdGapGate`/`FullScreenGate` khỏi UI; mọi ad request đi qua consent gate; per-placement RC flag + test ID fallback + timeout; 3-way gap gate (30s/7s/7s) + full-screen gate 1 ad/lúc. Trade-off: nhiều lớp hơn cho MVP nhưng đổi network/placement/tắt khẩn cấp không cần phát hành app mới.
3. **Testing + verification discipline:** fake clock/ZoneId, `MainDispatcherRule`, migration test thật 1→2, Compose UI test end-to-end, clean build + lint + manual matrix; bug thật đã bắt được nhờ kiểm chứng: consent budget 4s → 7s (GMA init callback vượt budget làm `ad_skipped consent`), popup Native Validator đè nút `Start now` → `.setNativeValidatorDisabled()`, `AbstractMethodError` migration test do lệch `kotlinx-serialization-core` 1.7.3 / json 1.8.1 → align 1.13.0.

### 4.5 Điều HabitFlow chưa làm (nói thẳng khi bị hỏi "có gì chưa xong?")

- **Chưa dùng Google Play Billing thật** — mock paywall theo đề; chưa có trial/renewal/restore/RTDN production.
- **Chưa publish lên Google Play**; chưa chạy app review/closed testing.
- **Chưa có Crashlytics, MMP (AppsFlyer/Adjust), user-level ad revenue** (chỉ có `ad_paid` từ SDK ghi vào analytics nội bộ/Firebase).
- **Chưa tích hợp mediation AppLovin MAX/Unity LevelPlay/Meta Audience Network**; router mới có AdMob + Unity, chưa có game ID/fill thật; UMP form thật & ad production ID chưa có.
- **Chưa tích hợp LLM/AI feature** trong app; AI mới dùng ở workflow code.
- **Chưa kiểm chứng:** DebugView/đổi RC trên Console, Unity fill, ad native/banner thật không validator, một số mục a11y (TalkBack, font 200%, rotation) cho layout/placement mới, clone sạch ở commit mới nhất, máy thật/Doze, release/R8.
- **Chất lượng dịch:** 16 ngôn ngữ là bản dịch máy nháp (tiếng Việt đã rà tay), cần native review trước launch.
- **8/38 RC key chưa publish lên Firebase Console** (Console còn 30 key; app dùng default local).

---

## 5. Trả lời câu hỏi mở đầu thường gặp

**Q: Hãy giới thiệu về HabitFlow.**
A: (dùng §4.1 + 4.3 bản ngắn) Bài toán → người dùng/positioning → kiến trúc/monetization → kết quả kiểm chứng → giới hạn/roadmap.

**Q: Vì sao chọn HabitFlow / người dùng Mỹ 18–30?**
A: Nhóm trẻ nghiện điện thoại, quan tâm self-improvement, nhạy cảm giá, dễ tiếp cận qua TikTok creative; habit tracker có core loop đơn giản (check-in), giữ chân bằng streak, monetize hybrid tự nhiên: free đủ dùng, ad ở điểm nghỉ, Pro mở khóa giới hạn. Đối thủ tham khảo: Habitify/Streaks/Finch/Habitica/Habit Diary... HabitFlow khác ở "tiny wins, low-guilt", không shaming, timezone-safe.

**Q: Nếu được làm lại trong 1 tuần thay vì 3 ngày?**
A: (1) thay mock paywall bằng Play Billing + server verify + trial; (2) thêm Crashlytics + Play Vitals dashboard; (3) tách base module `core-ads`/`core-monetization`/`core-analytics`/`core-ui`; (4) test UI/accessibility đầy đủ + font 200%/TalkBack/rotation; (5) publish internal/closed testing với UMP form thật và production ad ID; (6) chạy thật E1–E4 khi có traffic; (7) native review 16 ngôn ngữ.

**Q: Vì sao single-module? Clean Architecture có bị nặng?**
A: MVP 3 ngày + 1 app: single module + package-by-feature (`feature/`, `domain/`, `data/`, `core/`, `ads/`, `navigation/`, `reminder/`, `di/`) giữ ranh giới layer rõ mà không tốn thời gian Gradle multi-module; đổi lại khi nhân bản 4+ app sẽ tách module dùng chung (xem §7.3). Không thêm abstraction cho vui: use case chỉ cho logic thật (check-in, streak, paywall, limit...), repository interface ở `domain`, implementation Room/DataStore/Firebase ở `data`.

---

## 6. Deep-dive kỹ thuật: câu hỏi + khung trả lời

### 6.1 Timezone & streak (điểm nhấn kỹ thuật số 1 của HabitFlow)

**Q: Vì sao không dùng `epochDay` / UTC làm "ngày"?**
A: "Hôm nay" là khái niệm theo timezone người dùng. Check-in lưu `Instant` + `localDate` (theo `ZoneId` thiết bị lúc check-in) + `zoneId` + `utcOffsetSeconds`. Không bao giờ derive ngày từ UTC epoch day; tính `today`, `checkedToday`, `last7Days` theo zone hiện tại.

**Q: Bay về phía đông (mất 1 ngày lịch) xử lý thế nào?**
A: `TravelReconciler` so `previous.observedAt` chiếu vào zone mới với `previous.observedLocalDate` để tính `shiftDays`; nếu `shiftDays > 0` tạo bridge cho các ngày bị nhảy (tối đa `MAX_BRIDGE_DAYS = 2`), chỉ bridge ngày nằm giữa observation cũ và hôm nay. Bridge là global (ngày không tồn tại với user thì không tồn tại với mọi habit), không tính là done, không tăng streak nhưng không phá streak. `ReconcileClockUseCase` bọc `Mutex`, ghi bridge idempotent (`insertIfAbsent`), log `timezone_changed`/`travel_bridge_created`.

**Q: Bay về phía tây (ngày lặp lại) thì sao?**
A: `shiftDays <= 0` → không tạo bridge. `StreakCalculator.currentStreak` có nhánh westbound: nếu `today + 1` đã check-in (đã check-in ngày 12/03 ở Tokyo, về NY vẫn 11/03) thì anchor ở `today + 1`, nên không mất streak và cũng không cộng trùng. Nếu check-in thêm ngày 11/03 thì đó là 2 ngày địa phương khác nhau → streak 2. Toggle theo `localDate` nên check-in trùng ngày trước khi bay sẽ là undo, không tạo bản ghi mới.

**Q: Làm sao phân biệt bay xa/offline lâu với ngày bỏ lỡ thật?**
A: `shiftDays` chỉ phản ánh độ lệch ngày do đổi zone (ví dụ +1 khi NY→Tokyo), không phải số ngày kể từ lần mở app. Nếu user offline 4 ngày rồi bay đông 1 ngày, chỉ ngày bị nhảy là bridge; 3 ngày còn lại vẫn là missed và phá streak — không bridge mọi ngày offline. Giới hạn đã biết: bridge tin vào observation gần nhất; nếu xóa dữ liệu/đổi máy giữa chuyến bay thì không tái tạo được lịch sử (ghi trong `TIMEZONE_STRATEGY.md` §8).

**Q: Test những gì?**
A: `StreakCalculatorTest` + `TravelReconcilerTest` (TZ-01…TZ-20: bay đông, bay tây, bay tây rồi check-in ngày lặp, offline lâu + bay, đổi timezone setting, best streak có bridge, nhiều habit), `ReconcileClockUseCaseTest`, Room integration, manual emulator `Honolulu ↔ Kiritimati` (streak 2-day giữ nguyên, không cộng trùng).

**Q: Bridge có bị lạm dụng không?**
A: Có `MAX_BRIDGE_DAYS = 2`, chỉ tạo khi có observation trước và `shiftDays > 0`, bridge nằm giữa observation và hôm nay, unique index `(localDate, reason)`. Rủi ro còn lại: đổi giờ thủ công/đổi zone liên tục cũng tạo bridge (chấp nhận, giống đổi timezone setting — nhất quán). Nếu production cần chặt hơn có thể dùng `TelephonyManager`/location để xác nhận travel, nhưng tăng quyền riêng tư/complexity — không cần cho MVP.

### 6.2 Kotlin, Coroutines/Flow, Compose, MVVM/Clean

**Q: Coroutines structured concurrency hiểu thế nào?**
A: Mọi coroutine thuộc một scope (parent-child); hủy parent hủy children; `viewModelScope` tự cancel khi ViewModel clear; không dùng `GlobalScope`; exception không bị nuốt ngoài `SupervisorJob` khi cần cô lập; `withContext(Dispatchers.IO)` cho Room/DataStore/network, `Dispatchers.Default` cho CPU; `Mutex` cho section ghi observation/bridge; `StateFlow` cho UI state, `SharedFlow` cho event one-shot.

**Q: `StateFlow` vs `SharedFlow`? `stateIn(WhileSubscribed(5000))` để làm gì?**
A: `StateFlow` có value hiện tại, conflate, cần initial value, phù hợp UI state (`StateFlow<UiState>`); `SharedFlow` không có value hiện tại, dùng cho event (snackbar/navigation, `replay=0`, `extraBufferCapacity`). `stateIn(viewModelScope, WhileSubscribed(5000), initial)` giữ upstream Room/Flow sống 5s sau khi UI không collect để xoay màn hình không reload, nhưng không giữ mãi khi background; ViewModel collect bằng `collectAsStateWithLifecycle`.

**Q: `flatMapLatest`, `combine`, `debounce` khi nào dùng?**
A: `flatMapLatest` đổi query/filter (hủy flow cũ); `combine` nhiều nguồn state (habits + today + paywall + preferences); `debounce` cho search/input (app này ít dùng). Trong HabitFlow UI state chủ yếu `combine` các Flow từ Room/DataStore/use case.

**Q: Compose recomposition — làm sao tránh jank?**
A: State đọc càng gần nơi dùng càng tốt (`derivedStateOf` cho `isScrollInProgress`, tránh đọc list state toàn màn hình); Lazy list có `key` ổn định (`LazyVerticalGrid` items key = language code); `remember` cho object tính toán, tránh tạo lambda/nặng trong composition; dùng `collectAsStateWithLifecycle`; tránh side effect trong composition (`LaunchedEffect`, `DisposableEffect` cho teardown ad, `rememberSaveable` cho state dialog/selection); tham chiếu Activity trong banner dùng `WeakReference` tránh leak.

**Q: Hilt scopes?**
A: `@Singleton` cho repository/usecase/coordinator/ad coordinator; `@ViewModelScoped`/ViewModel injection cho state màn hình; `@ActivityScoped`/`@ActivityRetainedScoped` khi cần giữ qua config change (HabitFlow có `AdBanner`/banner gắn Activity); module binding interface → impl (`@Binds`) cho repository/ad source; tránh giữ `Context` sai scope.

**Q: Room migration 1→2 làm gì?**
A: Thêm cột nullable `reminderMinuteOfDay` (INTEGER) vào bảng habit qua `MIGRATION_1_2` (`ALTER TABLE ... ADD COLUMN`), export schema `2.json`; `HabitFlowMigrationTest` dùng `MigrationTestHelper` tạo DB v1, insert dữ liệu, chạy migration, kiểm tra dữ liệu còn nguyên. Lưu ý dependency: phải align `kotlinx-serialization-core/json` 1.13.0 vì Room 2.8.5 kéo json 1.8.1 còn Lifecycle pin core 1.7.3 gây `AbstractMethodError` trong test migration — một bài học debug dependency thực tế.

**Q: Vì sao dùng DataStore?**
A: Đọc/ghi bất đồng bộ (Flow), an toàn hơn SharedPreferences; HabitFlow lưu: entitlement mock, onboarding/language, debug overrides, gift/reward slot, ad gap timestamps, reminder scheduled IDs, clock observation... (nhiều file DataStore tách theo domain, inject `DataStore<Preferences>`).

**Q: Compose + MVVM: ViewModel expose gì?**
A: `StateFlow<UiState>` immutable data class + hàm `onEvent(...)`; không expose mutable state, không giữ View/navigation trong ViewModel; message động từ ViewModel trả key tiếng Anh (`UiText`/`localizedMessage`) để unit test không phụ thuộc locale; UI dùng `tr(...)`/`LocalStrings`.

### 6.3 Ads: GMA Next-Gen, mediation, consent, frequency

**Q: Vì sao dùng GMA Next-Gen Preloading API thay vì load ad lúc show?**
A: Ad native/full-screen load mất 1–5s+ (emulator đo launch ad `ad_loaded` 2–4s) → nếu load lúc show sẽ treo splash/UX. Preloading chuẩn bị sẵn ad: `InterstitialAdPreloader.start(preloadId, PreloadConfiguration(request, bufferSize))` → `pollAd(preloadId)` → gán callback → show. Quy tắc SDK: không gọi `start`/`pollAd`/destroy bên trong `PreloadCallback`; không giữ tham chiếu ad đã preload; `MobileAds.initialize` chạy background và với mediation phải chờ callback hoàn tất mới load ad.

**Q: Consent gate UMP hoạt động thế nào?**
A: `ConsentInformation.requestConsentInfoUpdate(activity, params, ...)` → nếu form available và cần → `loadAndShowConsentFormIfRequired` → chỉ khi `canRequestAds()` mới được request ad (mọi placement đều check trong policy/coordinator). Settings có `Privacy options` (`showPrivacyOptionsForm`) khi UMP yêu cầu. Debug build có `-PumpDebugEea=true` bật `ConsentDebugSettings` EEA để test form. Lưu ý testing phase của UMP: chọn "Do not consent" vẫn có thể trả `canRequestAds()=true` — app gate theo đúng `canRequestAds()`; production cần AdMob account + Privacy & messaging form thật.

**Q: Mediation waterfall vs bidding?**
A: **Waterfall:** thứ tự network theo eCPM giả định; request lần lượt, network sau chỉ fill khi network trước no-fill (hoặc hết timeout) → có thể chậm nếu nhiều bước; cần cập nhật giá thủ công. **Bidding:** các network cùng đấu giá real-time, trả giá trong response, SDK chọn cao nhất → ít latency, tăng fill/eCPM nhưng cần network có bidding adapter + setup mediation group. Thực tế dùng **hybrid**: bidding + waterfall dự phòng. Trong HabitFlow: `AdWaterfall`/`AdUnitCatalog` đọc CSV unit IDs theo thứ tự từ Remote Config (waterfall đơn giản, có floor tier `test`/`high`/`normal`), `AdNetworkRouter` chọn network (`admob`/`unity`). Chưa tích hợp AppLovin MAX/LevelPlay/Meta vì cần tài khoản/mediation group/ad unit thật và adapter SDK; khi thêm, cần loại trừ toàn cục legacy `com.google.android.gms:play-services-ads` + `play-services-ads-lite` nếu xung đột, chờ `MobileAds.initialize` callback hoàn tất (mediation), bật bằng Remote Config có kill switch.

**Q: Vị trí ad & tần suất của HabitFlow — vì sao?**
A: 9 vị trí, tất cả có switch RC riêng + debug override + gate chung:
- **Launch interstitial** trên splash: theo yêu cầu đề; preload + timeout 8s + gap 30s; bỏ qua nếu Pro/offline/disabled/gap.
- **App open** khi warm resume (không phải cold start): TTL 4h, bỏ qua foreground đầu tiên, skip `after_ad_click`/`after_rewarded`/`onboarding`/gap.
- **In-app interstitial** sau khi đóng paywall mà không mua (`purchaseCompleted=false`)
- **Rewarded** opt-in trong dialog `Free slots full` (`Watch video · +1 slot`, tối đa 1 slot/ngày) — không ép xem.
- **Native Home collapse** (`home_collapse`): thẻ lớn overlay → thu nhỏ thành strip dưới bottom nav ở cả 3 tab, giữ nguyên ad khi đổi tab; không đặt ở Insights/Settings.
- **Native Language 1/2**: slot 1 floor high, slot 2 preload floor normal, crossfade khi tap chọn ngôn ngữ lần đầu.
- **Native full-screen onboarding** giữa bước 2→3: có nút Close, bỏ qua im lặng nếu chưa ready.
- **Banner Habit detail**: anchored adaptive banner ở `Scaffold.bottomBar`, không đè nội dung.
- **Nguyên tắc:** không có ad trong core loop check-in, không che CTA/nút chức năng; gap gate 3 chiều (inter↔inter 30s, open↔open 7s, inter↔open 7s) + `FullScreenGate` 1 ad toàn màn hình/lúc; Pro tắt hết ad; mọi quyết định ad đều có thể tắt từ xa bằng RC.

**Q: Ad revenue đo thế nào?**
A: GMA callback `onAdPaid(AdValue)` (native `NativeAdEventCallback.onAdPaid`, full-screen `FullScreenAdEventCallback.onAdPaid`) trả `valueMicros` + `currencyCode` → log `ad_paid` kèm `placement`, `network`, `floor_tier`… để đối soát với AdMob reporting và tính eCPM/ARPDAU (ước tính). Muốn user-level ad revenue/LTV chính xác cần tích hợp ad revenue từ mediation (ILRD) + MMP/analytics; HabitFlow chưa có.

**Q: Ad policy/UX cần chú ý gì?**
A: Không ad giả/mạo danh nút, không che nút đóng, không show quá dày (frequency/gap), không show khi consent chưa cho phép, không show cho trẻ em (app 18+), tôn trọng `canRequestAds()`, không dùng test ad trên production, không tự click ad; full-screen ad nên có skip/close rõ; tránh "app-open ad gây khó chịu" bằng skip rules + RC kill switch. Với launch interstitial, cân nhắc trade-off activation vs revenue bằng A/B E4 (`interstitial_on_first_launch`).

### 6.4 Google Play Billing & Subscription (HabitFlow chưa dùng — phải nắm chắc để trả lời)

**Q: Flow tích hợp Play Billing cho subscription?**
A (trình bày theo lớp):
1. **Dependencies & init:** thêm Play Billing Library; `BillingClient.newBuilder(context).setListener(purchasesUpdatedListener).enablePendingPurchases().build()`; `startConnection` với retry/backoff, xử lý `onBillingServiceDisconnected` (reconnect).
2. **Product config:** tạo subscription product + base plan/offer trong Play Console (chu kỳ tháng/năm, free trial, intro price); app query `queryProductDetailsAsync` với `ProductType.SUBS` → lấy `productDetails` + `offerToken` để hiển thị giá theo locale/region từ Play (không hardcode giá).
3. **Purchase:** `launchBillingFlow(activity, params)` với `ProductDetailsParams` + `offerToken`; kết quả về `onPurchasesUpdated(billingResult, purchases)` xử lý `OK`, `USER_CANCELED`, `ITEM_ALREADY_OWNED`, lỗi khác; trạng thái `PENDING` (ví dụ thanh toán tiền mặt) phải chờ, không cấp Pro vội.
4. **Verify server-side (bắt buộc để an toàn):** app gửi `purchaseToken` + productId lên backend; backend gọi Google Play Developer API (`purchases.subscriptionsv2.get`) kiểm tra package/product/trạng thái, verify signature/order, cấp entitlement; dùng **RTDN** (Real-time Developer Notifications qua Cloud Pub/Sub) cho gia hạn/hủy/refund/grace period để cập nhật entitlement kể cả khi app tắt. Không tin `premium=true` lưu local đơn thuần.
5. **Acknowledge/consume:** subscription → `acknowledgePurchase` đúng hạn sau khi verify (nếu không sẽ bị hoàn tiền/revoke); consumable thì `consumeAsync` (không áp dụng cho subscription).
6. **Restore:** `queryPurchasesAsync(ProductType.SUBS)` khi app start/login hoặc bấm Restore → đồng bộ lại entitlement; hỗ trợ cài lại/đổi máy.
7. **Entitlement & offline:** backend là nguồn chính; cache entitlement local kèm thời điểm, offline grace ngắn hạn; khi mất mạng/không verify được, dùng cache đến hạn rồi yêu cầu retry — không khóa oan user đang trả tiền.

**Q: Các trạng thái subscription cần biết?**
A: `PENDING` (chờ thanh toán), `ACTIVE` (đang hiệu lực), `GRACE_PERIOD` (thanh toán lỗi nhưng còn grace — vẫn cấp quyền), `ON_HOLD` (tạm giữ — thường không cấp quyền hoặc hạn chế tùy policy), `PAUSED` (tạm dừng), `CANCELED` (đã hủy, còn hiệu lực tới hết kỳ đã trả), `EXPIRED`. App phải map chính xác các trạng thái này thay vì chỉ boolean `purchased`.

**Q: Trial, renewal, price testing?**
A: Trial là offer trên base plan (duration, có thể có intro price); app chỉ hiển thị điều kiện rõ ràng, tính ngày hết trial từ server/Play; renewal do Play xử lý, app nhận RTDN/cập nhật entitlement; nếu giá thay đổi Play sẽ thông báo cho subscriber. Price test: dùng công cụ/chính sách của Google Play (price experiments/regional pricing), không tự đổi giá trong app ngoài cơ chế Play; mọi test giá phải đọc giá thật từ `ProductDetails` để hiển thị đúng. Một số lưu ý VN/khác: quy định thuế/pháp lý theo thị trường — không cần đi sâu trừ khi bị hỏi.

**Q: Chuyển từ mock paywall HabitFlow sang Billing thật cần làm gì?**
A: Giữ interface `PaywallRepository`/usecase; thay `DataStore` mock bằng `BillingRepository` + backend entitlement; thêm dependency Play Billing; thêm event `billing_connected`, `purchase_started`, `purchase_completed`, `purchase_failed`, `purchase_pending`, `restore_started/completed`, `subscription_state_changed`; thêm test với license testers/test track + quan sát RTDN; giữ Remote Config `paywall_enabled`/`free_habit_limit`/giá hiển thị cho experiment; bỏ disclaimer "Demo only"; dự phòng kill switch `paywall_enabled=false` (mở full feature) nếu lỗi billing. Vì repo hiện không có backend, production cần thêm backend nhỏ (Cloud Functions/API) để verify purchase + RTDN hoặc dùng server có sẵn của studio.

**Q: Paywall UX/no dark pattern?**
A: Hiển thị rõ giá/chu kỳ/gói, lợi ích, nút đóng rõ ràng, restore có mặt, không countdown giả, không ẩn nút hủy, không tự trừ tiền ngoài mô tả, free tier vẫn dùng core (check-in/streak) vĩnh viễn; giá lấy từ Play theo region; nhắc trial sắp hết hạn nếu policy cho phép; A/B annual-first vs weekly-first có guardrail D1 Retention & dismiss rate.

### 6.5 Firebase Remote Config, Analytics, A/B

**Q: Remote Config kiến trúc của HabitFlow?**
A: 38 key trong `remote_config_defaults.xml` + `tools/firebase/remote_config_template.json` khớp 1-1; `FirebaseRemoteConfig` (khi có `google-services.json`) hoặc `LocalFeatureFlagRepository` (dev fallback khi thiếu file — không giả lập Firebase); `RemoteConfigCache` lưu last-known-good để không mất config khi fetch fail; `setDefaultsAsync` → `fetchAndActivate` (debug interval ngắn 60s, production 3600s) → log `remote_config_fetched` (`success`, `updated`, `source=firebase/cache/defaults`); `AppFlags` map typed (Boolean/Long/String). Mọi key có default an toàn; key mới thêm thì template + defaults + test `RemoteConfigFlagsTest` cập nhật cùng lúc.

**Q: Thiết kế A/B test tổng quát?**
A: 1 biến/thí nghiệm; giả thuyết + biến thể + metric chính + guardrail + thời gian + tiêu chí thắng/thua/hủy chốt trước; assignment ổn định (Firebase A/B Testing hoặc Remote Config conditions/percent hoặc hash `install_id + experiment` lưu DataStore); log `experiment_exposure` khi user thực sự thấy vị trí; không đổi variant giữa session; tính sample size trước (binary: `n ≈ 2(zα/2+zβ)^2 p(1-p)/(p1-p0)^2`), chạy tối thiểu 7–14 ngày, không peek liên tục, báo cáo CI; ra quyết định → rollout 10% → 100% bằng RC, rollback bằng RC. HabitFlow có E1–E5 trong `AB_TESTING.md`: E1 plan order annual-first vs weekly-first; E2 soft prompt sau 0/3/7 check-in; E3 onboarding 3 bước vs rút gọn; E4 launch interstitial & activation (`interstitial_on_first_launch`); E5 giá khi có Billing thật.

**Q: "Tăng D1 retention" bạn làm thế nào?**
A: (khung 5 bước) 1) Định nghĩa cohort D1 + metric chính (D1 = user quay lại ngày hôm sau / install cohort) + guardrail (crash-free, CPI, conversion). 2) Phân tích funnel bằng Analytics: `first_open → onboarding_started → onboarding_step_viewed → onboarding_completed → habit_created → habit_checked_in (1st) → D1` + breakdown theo country, source/campaign (MMP), onboarding variant, ad exposure, language, reminder opt-in. 3) Liệt kê giả thuyết: onboarding dài; empty Home chưa có habit; không hiểu streak; ad launch làm mất activation; không có reminder; language mặc định;... ưu tiên theo impact × confidence / effort. 4) Hành động: ví dụ giảm bước onboarding hoặc prefill habit template; đưa CTA tạo habit đầu tiên nhanh; bật reminder sau check-in đầu (permission ask đúng lúc có context); thử `interstitial_on_first_launch=false` cho cohort mới; A/B từng cái với guardrail D1 + monetization. 5) Đo 7–14 ngày, rollout nếu thắng; theo dõi cohort D7/D30 sau đó. Nói rõ HabitFlow chưa có traffic thật nên chưa có kết luận A/B — đây là phương pháp.

**Q: `experiment_exposure` khác gì event outcome?**
A: Exposure log lúc user *thực sự* thấy setup thí nghiệm (ví dụ paywall variant hiển thị) để mẫu số đúng; không đếm user không tiếp xúc. Outcome (`purchase_mock_completed`...) log khi hành vi xảy ra. Cần join hai loại theo `experiment`/`variant` + user/install id.

**Q: Analytics event taxonomy — nguyên tắc?**
A: Tên snake_case, động từ/hành vi rõ (`habit_created`, `paywall_viewed`, `ad_impression`, `ad_paid`), property hạn chế cardinality (enum/placement/network/floor_tier; không log tên habit user tự nhập, không PII); user properties: `premium_status`, `onboarding_completed`, `experiment_variant`; debug logs có prefix riêng; mọi event phục vụ câu hỏi kinh doanh/funnel. Khi thêm backend/MMP, map event server-side để tránh trùng.

**Q: Crashlytics (chưa tích hợp) sẽ làm gì?**
A: Thêm plugin/dependency, mapping file R8 upload, custom keys (`screen`, `app_version`, `placement`, `remote_config_variant`), non-fatal cho lỗi ad/billing (không crash app), Breadcrumbs; bật ở release; dashboard crash-free users/sessions, ANR/Play Vitals; alert threshold (ví dụ crash-free < 99% → dừng scale UA, hotfix); không log PII/token. Trong HabitFlow đã có cấu trúc log event/analytics để nối vào Crashlytics + Play Vitals.

**Q: MMP AppsFlyer/Adjust để làm gì, khác Firebase Analytics thế nào?**
A: Firebase Analytics không phải attribution: không biết install đến từ campaign/creative nào một cách chính chủ. MMP xử lý attribution (install, in-app event, deep link), nhận dữ liệu từ network (Meta/TikTok/Google...), gửi postback tối ưu UA, cung cấp cohort ROAS/LTV theo campaign/creative, hỗ trợ SKAdNetwork/Privacy Sandbox; trên Android còn dùng Install Referrer/GAID. Kiến trúc: app gửi event (`af_purchase`/`af_ad_revenue`...) hoặc map từ event nội bộ; backend/MMP dashboard đối chiếu; báo cáo ROAS D0/D7/D30 theo cohort. HabitFlow chưa tích hợp MMP — bước tiếp theo khi chạy UA.

### 6.6 KPI, công thức & ví dụ (học thuộc)

| Chỉ số | Công thức / định nghĩa | Ý nghĩa & lưu ý |
|---|---|---|
| DAU / MAU | user active ngày / tháng | DAU/MAU đo stickiness |
| D1 / D7 / D30 retention | user quay lại ở Dn / user trong cohort install ngày D0 | Retention cohort, không lẫn với "session" |
| CPI | chi tiêu UA / installs | Cost per install theo campaign |
| CPA | chi tiêu UA / conversion (trial hoặc purchase) | Đắt hơn CPI nhưng đúng mục tiêu |
| ROAS (Dn) | doanh thu attributed (ads + IAP) trong n ngày / chi tiêu UA | D0/D7/D30; mục tiêu tùy model (IAA+IAP thường cần ROAS D30 ≥ 100%+) |
| ARPDAU | (doanh thu ads + IAP + subscription) / DAU | Doanh thu trên mỗi user active/ngày |
| ARPU | doanh thu / active users trong kỳ | Dùng trong LTV |
| LTV | ARPU × lifetime (hoặc cộng ARPU theo ngày trong vòng đời) | Ước tính; cần theo dõi LTV/CAC |
| Payback period | CPI / ARPDAU (xấp xỉ, gross) | Thời gian hoàn vốn UA |
| eCPM | (ad revenue / impressions) × 1000 | So sánh network/placement; cẩn thận khi chia theo request vs impression |
| Fill rate | ad filled / ad requests | Chất lượng mediation/waterfall |
| Impressions/DAU | tổng impression / DAU | Tần suất ad; tăng quá cao dễ hại retention |
| Paywall view rate | user thấy paywall / DAU | Đo độ phủ paywall |
| Paid conversion | payer / active users (hoặc purchase_completed / paywall_viewed) | Ghi rõ mẫu số khi báo cáo |
| Trial-to-paid | user trả tiền sau trial / user bắt đầu trial | Quan trọng khi có trial |
| Churn | subscription hủy / active subscription trong kỳ | Phân biệt voluntary/involuntary (billing issue) |

**Ví dụ số giả định để nói chuyện với UA (ghi rõ là giả định, không phải số thật):**
Giả sử ARPDAU = `$0.06` (ads `$0.04` + IAP/sub `$0.02`), CPI = `$1.20` → payback ≈ `1.20 / 0.06 = 20 ngày` (gross, chưa trừ phí store/thuế). Nếu user giữ trung bình 60 ngày → LTV ≈ `$3.60`, LTV/CPI = `3.0` → có cửa scale UA. Nếu CPI tăng lên `$2.00` mà ARPDAU không đổi → payback 33 ngày, LTV/CPI 1.8 → cần tăng ARPDAU (placement/paywall) hoặc tối ưu creative/onboarding trước khi scale. Luôn nói rõ: HabitFlow chưa có số thật; đây là cách tôi sẽ tính khi chạy UA.

### 6.7 Release, Google Play policy, chất lượng

**Q: Checklist phát hành app lên Google Play?**
A: (1) Release build: signing keystore (không commit!), R8/minify + shrink resources, resource shrinking, mapping upload, AAB; (2) Play Console: app content (privacy policy, Data safety, ads declaration, content rating, target audience, quyền giải thích `POST_NOTIFICATIONS`), store listing/ASO, screenshots; (3) target API level theo quy định Play hiện hành; (4) testing track (internal → closed → production), closed testing requirement nếu tài khoản cá nhân mới; pre-launch report; (5) review kỹ policy quảng cáo (không ad giả, không full-screen ad bất ngờ gây khó chịu), UMP/GDPR cho EEA, Data Safety khớp thực tế SDK (AdMob, Firebase, Unity); (6) rollout theo % + theo dõi Play Vitals (crash/ANR), rating; (7) phiên bản hoá versionCode/versionName, migration DB test, feature flags/kill switch; (8) xoá dữ liệu người dùng nếu có account (chính sách Play yêu cầu URL xoá dữ liệu), privacy policy công khai.

**Q: Làm sao giữ crash/ANR thấp?**
A: Crashlytics + Play Vitals + test trên nhiều API/device; không block main thread (Room/DataStore/network `IO`); tránh ANR do BroadcastReceiver/Alarm/WorkManager sai (dùng `goAsync`/worker đúng cách); tránh leak Activity/Context (banner dùng `WeakReference`, teardown `DisposableEffect`); R8 đúng proguard rules; test process death/rotation; kiểm soát ad SDK lifecycle (không giữ ad ref, không gọi SDK trong callback cấm); phóng thích tài nguyên; defensive with third-party SDK failures (fallback/runCatching) và kill switch RC.

**Q: `AlarmManager` vs `WorkManager` vs ForegroundService?**
A: `WorkManager` cho tác vụ deferrable chắc chắn chạy (sync/upload/retry); `AlarmManager` cho thời điểm cụ thể (reminder hằng ngày) — dùng `setAndAllowWhileIdle` inexact để không cần `SCHEDULE_EXACT_ALARM` (tránh bị Google Play soi quyền), chấp nhận trễ vài phút; `ForegroundService` cho tác vụ đang chạy foreground (media/location) — không dùng cho reminder. HabitFlow: reminder dùng AlarmManager + BroadcastReceiver, receiver tự hẹn ngày kế tiếp, skip nếu đã check-in hôm nay; reschedule khi `BOOT_COMPLETED`, `TIME_SET`, `TIMEZONE_CHANGED`, `MY_PACKAGE_REPLACED`; đây là lý do không cần server.

**Q: DataStore vs SharedPreferences? Room vs DataStore?**
A: DataStore async, transactional, Flow, không block main thread, phù hợp key-value cấu hình/state nhỏ; SharedPreferences sync/legacy, chỉ dùng khi bắt buộc. Room cho dữ liệu quan hệ/cần query (habit, check-in, bridge day), hỗ trợ Flow, migration; không dùng Room chỉ để lưu 1 flag và không dùng DataStore để lưu danh sách lớn phức tạp.

**Q: `minSdk 26` vì sao?**
A: `java.time` (LocalDate, ZoneId, Instant) có sẵn từ API 26, tránh desugaring/extra dependency; đổi lại giảm user cũ nhưng với thị trường Mỹ 18–30 gần như không đáng kể. Trade-off đã ghi trong docs.

**Q: R8/ProGuard có gì đáng lo với Room/Hilt/Compose/Firebase?**
A: Giữ rule của các thư viện (consumer rules tự động), Room entity/schema, Hilt generated, Firebase/AdMob/Unity cần rule; serialize reflection cần keep; bật `isMinifyEnabled`/`isShrinkResources` cho release, kiểm tra mapping + test release build; HabitFlow hiện chỉ build debug (chưa test R8 release) — nói thật.

**Q: Baseline profile / macrobenchmark / startup?**
A: Baseline Profile giảm jank/khởi động bằng cách precompile code paths nóng; thêm `baseline-prof.txt`/module, macrobenchmark đo cold start/jank/frame timing; HabitFlow có đo cold start tay (adb `am start -W`) và `gfxinfo` software GPU (15.24% janky — ghi rõ là emulator software) nhưng chưa làm baseline profile/macrobenchmark. Khi lên production nên thêm.

---

## 7. Tư duy sản phẩm, UA & kế hoạch 2 tháng

### 7.1 Case 1 — "D1 retention đang giảm, bạn làm gì?"

Trả lời theo khung: **định nghĩa → dữ liệu → giả thuyết → thử nghiệm → quyết định.**
1. Xác nhận D1 cohort theo ngày install (không lẫn metric khác), phạm vi: tất cả hay theo version/country/source/creative/OS.
2. Chia theo funnel: `first_open → onboarding_completed → habit_created → habit_checked_in đầu tiên`; theo onboarding variant, ad exposure (launch interstitial, native Language/Onboarding), ngôn ngữ, reminder opt-in, số habit tạo, force/rating.
3. Giả thuyết xếp hạng:
   - Ad launch quá tay hoặc chậm → thử `interstitial_on_first_launch=false` cho cohort mới (E4), giảm timeout.
   - Onboarding dài/khó → E3 onboarding 2 bước vs 3.
   - User không tạo/check-in habit đầu tiên → prefill template, CTA nổi bật, bỏ bước thừa.
   - Không có lý do quay lại → reminder sau check-in đầu (hỏi quyền đúng lúc), streak copy, push/notification.
   - Language mismatch → kiểm tra tỷ lệ user không nói tiếng Anh bị rơi; default language theo thiết bị.
4. Chọn 1–2 thử nghiệm impact lớn/effort nhỏ, chốt metric chính D1 + guardrail (onboarding completion, crash-free, ARPDAU không giảm > x%, paid conversion).
5. Chạy đủ sample/thời gian, báo cáo CI; nếu thắng rollout RC 10% → 100%; theo dõi D7/D30; nếu thua ghi nhận & thử giả thuyết kế tiếp.
Nói thêm: "Em không tối ưu D1 bằng cách tăng ad/paywall gây khó chịu; em đo cả doanh thu và retention để tránh tối ưu cục bộ."

### 7.2 Case 2 — "UA báo CPI cao / creative TikTok hứa hẹn khác app, bạn phối hợp thế nào?"

- Nghe creative & target persona từ UA: creative đang hứa gì ("habit tracker 30 ngày", "streak không bao giờ mất khi đi du lịch"...)? Store listing/screenshot/first screens có khớp không?
- Kiểm tra số liệu theo campaign/creative (MMP hoặc UTM/install referrer): CPI, D1 retention, activation (`habit_created`/`habit_checked_in`), ROAS D0/D7, paywall conversion theo creative → creative rẻ nhưng user kém chất lượng vẫn phá LTV.
- Đề xuất phối hợp: facade/onboarding khớp lời hứa creative (ví dụ deep-link hoặc variant onboarding cho campaign); sửa screenshot/store listing; đề xuất creative mới/test hook khác; rút ngắn time-to-value (habit đầu tiên trong < 30s); theo dõi retention cohorts theo ngày phát hành creative.
- Trong HabitFlow: onboarding 3 bước ngắn, Language trước onboarding, template habit nhanh, `habit_checked_in` là activation event, event taxonomy đã sẵn để gửi MMP sau này.

### 7.3 Case 3 — "Mục tiêu 2 tháng: phát hành ≥4 app mới từ base code studio, bạn làm thế nào?"

**Giai đoạn 1 — Tuần 1–2: tách & gia cố base code**
- Tách module: `core-ads` (GMA Next-Gen, UMP consent, mediation router, gap/frequency gate, RC catalog, test IDs), `core-monetization` (Billing/subscription, entitlement, paywall components, price formatting), `core-analytics` (Firebase Analytics + Crashlytics + event schema, Remote Config + defaults/cache, dev fallback), `core-consent` (UMP/GDPR, privacy options), `core-ui` (theme/bento design system, i18n runtime, language/onboarding/settings templates), `core-data` (Room/DataStore base, migrations), `core-reminder` (AlarmManager + receivers), `core-testing` (fakes, fake clock, test rules).
- Template app mới: chỉ cần config appId, theme/colors, copy/i18n, feature chính (core loop), RC template, unit IDs, Firebase project; giữ 1 checklist "definition of done" cho mỗi app (xem dưới).
- Quy trình: version catalog dùng chung, CI build + unit test + lint + secret scan, code review, Conventional Commits.

**Giai đoạn 2 — Tuần 3–8: 4 app × ~2 tuần/app (2 tuần đầu làm base + app 1 song song)**
- Mỗi app 1 tuần–10 ngày build + 3–4 ngày test/QA + submit; chọn niche đơn giản, core loop rõ, ít backend (habit tracker, countdown, water/step tracker nhẹ... — tránh scope creep).
- Mỗi app phải có: onboarding/language, paywall + billing entitlement, 2–4 placement ad có kill switch, analytics event cơ bản (funnel + ad_paid/purchase), Remote Config defaults, privacy policy/Data Safety, Crashlytics, test unit + manual matrix, APK/AAB.
- **Definition of Done mỗi app:**
  - [ ] Build release AAB ký đúng, R8 không crash, smoke trên thiết bị thật.
  - [ ] Unit test critical logic + ít nhất 1 UI/instrumented test.
  - [ ] Remote Config + analytics event có dashboard; `experiment_exposure`/`paywall_viewed`/`purchase_completed`/`ad_impression`/`ad_paid` hoạt động.
  - [ ] UMP consent gate hoạt động + privacy options + Data Safety khớp SDK.
  - [ ] Kill switch RC cho ads/paywall; paywall mock/real billing test xong.
  - [ ] Play policy checklist: quyền, content rating, target audience, privacy policy, ads declaration; không vi phạm ad policy.
  - [ ] Crash-free > 99%, ANR thấp, cold start chấp nhận được, font 200%/dark mode/rotation pass cơ bản.
  - [ ] Store listing/screenshot/icon/ASO theo app.
  - [ ] Docs ngắn: quyết định, bằng chứng kiểm chứng, giới hạn chưa kiểm chứng.
- **Đo lường & phối hợp UA:** mỗi app có funnel + event chuẩn để UA chạy campaign tuần 1; A/B đầu tiên là onboarding/paywall; tuần 2 tối ưu CPI/creative/ROAS; báo cáo tuần cho team.
- **Rủi ro & giảm thiểu:** policy rejection (checklist trước submit, tránh exact alarm/ads khó chịu/quyền không cần), chất lượng thấp khi ship nhanh (dùng template + checklist, không copy lỗi cũ), phụ thuộc SDK (abstract source + fallback), thiếu thời gian (scope cố định 1 core loop, cut P1).

### 7.4 Các quyết định sản phẩm HabitFlow nên kể khi bị hỏi "vì sao?"

- **Free limit 3 habit:** đủ để trải nghiệm giá trị (tạo habit, check-in, streak) trước khi gặp paywall; ít quá (1) user chưa thấy giá trị, nhiều quá (10) không có lý do mua Pro → kiểm chứng bằng A/B E2/E1; RC `free_habit_limit` chỉnh từ xa.
- **Annual-first $29.99/năm vs Weekly $4.99/tuần:** annual-first tăng LTV và tạo điểm neo "Save 88%" (tính động từ giá); weekly-first giảm rào cản giá cho nhóm 18–30 → đưa vào E1, đo conversion + plan mix + guardrail dismiss/D1.
- **Rewarded +1 slot/ngày thay vì ép xem video:** opt-in giữ trải nghiệm không phá core; giới hạn 1 slot/ngày chống farm; event `ad_reward_earned` + `reward_granted`; nếu rewarded fill kém/không tăng retention thì tắt bằng RC `rewarded_enabled`.
- **Không đặt banner/ad trong lúc check-in và không che CTA:** native Home collapse, Language ad nằm dưới CTA, onboarding overlay có Close; ưu tiên activation; nếu ad ảnh hưởng D1 → giảm/tắt bằng RC theo placement.
- **Vì sao bỏ banner Home/Insights + native Insights sau khi thử:** ad banner rời rạc làm UI rối, template xấu so với thị trường; chuyển sang native collapsible kiểu Mixora (thẻ lớn → strip) giữ trải nghiệm gọn, đổi lại phức tạp hơn về state; kết quả giữ 1 NativeAd khi chuyển tab không reload.
- **Language screen compact 2 cột:** first-run cần user thấy được nhiều ngôn ngữ ngay trên màn hình đầu, giảm scroll trước khi vào onboarding; CTA thu gọn nhưng vẫn ≥ 48dp touch target; chấp nhận chữ tile nhỏ hơn (13sp/11sp) và test thêm RTL.
- **Vì sao reminder local thay vì push server:** không cần backend, không cần tài khoản, hoạt động offline, giờ địa phương chính xác; đổi lại không nhắc được theo hành vi server-side/campaign; phù hợp MVP.

---

## 8. AI: coding agents & AI feature

### 8.1 Cách HabitFlow được xây với AI coding agents (kể cụ thể, trung thực)

- **Tài liệu điều hướng agent:** `AGENTS.md` (vai trò, phase gate, quy tắc bất biến, lệnh build), `.qoder/skills/<role>/SKILL.md` cho 10 vai trò (lead, market, UX, architecture, Android dev, monetization, Firebase, QA, security, release), `docs/*` là source of truth (requirements, architecture, timezone, monetization, analytics, AB testing, test plan...).
- **Quy trình:** chia phase/gate → agent đề xuất kế hoạch → triển khai từng bước nhỏ → **luôn kiểm chứng bằng command thực tế** (clean build, `testDebugUnitTest`, `connectedDebugAndroidTest`, `lintDebug`, `assembleDebug`, `sha256sum -c`, manual emulator, secret scan) → ghi kết quả/bằng chứng vào `docs/PROGRESS.md` kể cả phần chưa kiểm chứng.
- **Phần mình quyết định / agent làm:** mình chốt kiến trúc, mô hình timezone/streak, monetization placement, trade-off và tiêu chí chấp nhận; agent tăng tốc viết code, test, tài liệu, tìm lỗi; mình đọc diff, chạy lại test, tự tay manual trên emulator và không chấp nhận "agent nói pass" nếu chưa có log.
- **Ví dụ bug thật đã bắt nhờ kiểm chứng:**
  - Launch interstitial bị `ad_skipped consent` trên emulator: consent + `MobileAds.initialize` callback vượt budget 4000ms → nâng `CONSENT_BUDGET_MS` lên 7000ms, kiểm chứng lại `ad_requested → ad_loaded → ad_impression`.
  - Popup AdMob Native Validator che nút `Start now` trên Language screen → `.setNativeValidatorDisabled()` (validator đã báo "No implementation issues found" trước đó), kiểm chứng tap được ngay.
  - `HabitFlowMigrationTest` lỗi `AbstractMethodError` do lệch `kotlinx-serialization-core` 1.7.3 / json 1.8.1 → align 1.13.0, test migration pass.
  - Nâng toolchain: AGP 9.5.3 built-in Kotlin (bỏ plugin Kotlin Android), `compileSdk 37 + compileSdkMinor 1` cho Compose 1.13.1, thêm `kotlin-metadata-jvm` cho Hilt 2.61.
- **Nguyên tắc an toàn khi dùng AI:** không dán secret/API key/token/`google-services.json` vào prompt; không commit secret; review code trước khi commit; kiểm tra license/dependency; không để agent tự push/tiêu tiền/gửi email khi chưa duyệt.
- **Định lượng:** 3 ngày từ đề → APK hoàn chỉnh + 231 unit tests + 13 instrumented + lint 0 error + docs; nhưng không nói "AI làm hết" — nhấn mạnh vòng verify và sự hiểu bản chất (có thể bị hỏi xoáy bất kỳ đoạn code nào: phải giải thích được).

### 8.2 Nếu được hỏi "tích hợp AI feature vào app thế nào?"

HabitFlow chưa tích hợp LLM/voice/image — nói thật, sau đó trình bày thiết kế:
- **Kiến trúc an toàn:** không bao giờ nhúng API key LLM vào APK (dễ bị trích xuất); gọi qua **backend proxy** (Firebase Cloud Functions/Cloud Run hoặc server studio) hoặc **Firebase AI Logic** để bảo vệ key + auth user + rate limit; backend kiểm soát prompt/model/cost.
- **Luồng UX:** ví dụ "AI habit coach" gợi ý habit theo mục tiêu; "AI insights" tóm tắt tuần; voice input dùng SpeechRecognizer/ML Kit on-device → text → gửi backend; ảnh (chụp tờ giấy/menu?) dùng ML Kit/vision on-device hoặc gửi proxy nếu cần LLM vision.
- **Độ tin cậy & chi phí:** timeout + retry backoff + cancel khi rời màn (coroutine scope), streaming response, cache kết quả theo prompt/context, rate limit/user + daily cost cap, fallback template tĩnh khi offline/lỗi/rate-limited; theo dõi cost per DAU và feature adoption; đặt sau Pro hoặc giới hạn số lần/ngày.
- **Privacy & policy:** hỏi consent trước khi gửi dữ liệu cá nhân lên LLM, tối thiểu hoá dữ liệu (không gửi tên habit/PII nếu không cần), chính sách lưu log, Play Data Safety khai báo đúng; tránh nội dung gây hại bằng system prompt + moderation; AI không thay thế lời khuyên y tế (habit liên quan sức khỏe cần disclaimer).
- **Đo lường/A-B:** event `ai_feature_opened`, `ai_request_success/failed`, `ai_response_accepted`, `ai_cost_micros`; A/B AI suggestion vs template: metric retention/activation/Pro conversion, guardrail latency/crash/cost.
- **On-device:** ML Kit (text recognition, translation, speech) giảm latency/chi phí, không cần gửi dữ liệu; cân nhắc kích thước app/model (Gemini Nano/ML Kit tùy thiết bị & availability — kiểm tra official docs trước khi tích hợp, như HabitFlow luôn ghi ngày check nguồn).
- **Nếu bị hỏi "đã làm LLM thật chưa?"** → trả lời thật theo §2; bù bằng phần thiết kế + kiến thức production ở trên.

---

## 9. Câu hỏi hành vi / STAR (chuẩn bị 4–6 câu chuyện thật)

Chuẩn bị mỗi câu theo **Situation → Task → Action → Result** (60–90 giây), ưu tiên số liệu thật. Gợi ý câu chuyện từ HabitFlow (nếu chưa có kinh nghiệm khác, dùng làm case mở rộng; đừng gán số liệu công ty nếu không có thật):

| Câu hỏi thường gặp | Câu chuyện HabitFlow có thể kể | Điểm nhấn |
|---|---|---|
| Lần tự chủ cao nhất của bạn? | Nhận đề 3 ngày, tự lên kế hoạch phase/gate, research đối thủ, chốt MVP, build/test/docs/APK | Tự phân rã mục tiêu + quyết định ưu tiên |
| Lần debug khó nhất? | Launch ad "mất" → kiểm tra logcat thấy consent + GMA init vượt budget 4s → nâng 7s, kiểm chứng lại; hoặc popup validator đè CTA | Đọc log/đo đạc thay vì đoán; verify sau khi sửa |
| Xử lý feedback tiêu cực/đổi hướng liên tục? | UI qua 3 hướng (Option A → Neo-brutalist → Bento); PO chê "phèn" → đổi hướng, giữ nguyên test/flow/semantics; Language compact sau feedback | Không bảo thủ, giữ invariant kỹ thuật |
| Khi bạn phát hiện mình sai? | Đổi mặc định `interstitial_on_first_launch=true` và tăng `LOAD_BUDGET_MS` sau khi PO không thấy ad; sửa test/docs theo | Nhận sai, sửa gốc, ghi lại thành tài liệu |
| Làm sao đảm bảo chất lượng khi deadline gấp? | Checklist phase, 231 unit + 13 instrumented, lint, manual matrix, secret scan, clone sạch | Ưu tiên rủi ro cao, bằng chứng thật |
| Làm việc nhóm/khách hàng thế nào? | Cập nhật trạng thái ngắn gọn bằng bảng đã làm/chưa kiểm chứng/đề xuất; hỏi khi mơ hồ thay vì tự đoán | Giao tiếp rõ ràng, không che lỗi |

**Nếu được hỏi "điểm yếu của bạn?"**: chọn điểm yếu thật + đang cải thiện, ví dụ: chưa có kinh nghiệm production Play Billing/MMP/mediation ngoài Google → đang bù bằng cách đọc tài liệu chính thức + xây flow/checklist (không nói "cầu toàn quá").

**Nếu được hỏi "vì sao rời công ty cũ / vì sao Midas?"**: trả lời tích cực, hướng về học hybrid monetization/scale app, ít nói tiêu cực công ty cũ; chuẩn bị câu riêng.

---

## 10. Câu hỏi ngược cho team Midas (chọn 4–6, hỏi tổ chức)

**Team & quy trình**
- Team Android hiện có bao nhiêu người, đang duy trì bao nhiêu app song song? Vai trò của Android Engineer trong 1 app là end-to-end hay chia module?
- Base code/shared module hiện tại của studio đã có những gì (ads, billing, analytics, consent, UI)? Tách multi-module hay shared library? Em sẽ được đóng góp vào base code ngay hay đứng riêng từng app?
- Quy trình release hiện tại: nhánh, review, CI/CD, test track, ai chịu trách nhiệm submit Play? Tần suất phát hành app mới thế nào?
- Làm việc onsite/hybrid/remote ra sao? (JD ghi giờ 8h30–17h30, T2–T6 + T7 cách tuần, địa chỉ văn phòng; trang careers ghi "REMOTE" — em muốn làm rõ để không hiểu nhầm.)

**Kỹ thuật & monetization**
- Stack ads/mediation hiện tại là gì (AdMob/AppLovin MAX/LevelPlay/Meta)? Đang dùng waterfall hay bidding? Có team riêng quản lý ad unit/placement không?
- Billing/subscription: dùng Play Billing trực tiếp hay qua SDK/backend nội bộ nào? Ai làm server verify/RTDN/entitlement? App có account/login hay chỉ install-based?
- MMP/attribution và analytics stack: AppsFlyer/Adjust/Firebase? Có dùng BigQuery/warehouse không? Ai phân tích cohort/ROAS?
- Crash/ANR và process: Crashlytics/Play Vitals/Sentry? Có quality gate trước khi launch UA không?
- Quan điểm về AI coding agents: team đang dùng tool nào, có policy/review gì? Có app nào tích hợp AI feature (LLM/voice/image) chưa?

**Product, KPI & kỳ vọng**
- North-star/KPI của 2 tháng đầu với vị trí này là gì? (JD ghi ≥4 app mới, crash/ANR thấp, A/B monetization có kết luận rõ ràng — em muốn hiểu cách đo "thành công".)
- Quy trình phối hợp với UA/Marketing: ai chọn niche/creative, idea app đến từ đâu, bao lâu từ ý tưởng đến launch?
- "A/B có kết luận rõ ràng" được định nghĩa thế nào (đủ traffic/sample size, thời gian tối thiểu, báo cáo dạng gì)? Team có sẵn dashboard/BI chưa?
- Điều gì khiến một Android Engineer thành công ở Midas trong 6 tháng tới? Có gì anh/chị mong em đóng góp ngay từ tháng đầu?
- (Nếu cần) Có thể chia sẻ mức lương/benefits cho vị trí này và các bước tiếp theo trong quy trình tuyển dụng không?

---

## 11. Lịch chuẩn bị 29–31/12

### Tối 29/12
- [ ] Gửi email xác nhận + hỏi link/người phỏng vấn/thời lượng; hỏi rõ onsite/remote.
- [ ] Điền §2 bằng thông tin thật; viết 3 câu chuyện STAR §9.
- [ ] Luyện pitch §4.1/§4.2 3 lần (ghi âm 1 lần để nghe lại).
- [ ] Đọc lại `docs/PROGRESS.md` §31–§32, `docs/ADS_PLAN.md` §19, `docs/AB_TESTING.md`, `docs/TIMEZONE_STRATEGY.md` (mục 4 & 7).

### 30/12
- [ ] Học kỹ phần gap: Google Play Billing flow/lifecycle (§6.4), mediation waterfall vs bidding (§6.3), MMP/ROAS (§6.6), Crashlytics/Play policy (§6.7).
- [ ] Luyện 3 case product §7.1–§7.3 nói to thành tiếng (mỗi case 2–3 phút).
- [ ] Dry-run demo §4.3 2 lần; quay video backup (màn hình emulator + logcat nếu được); chụp sẵn screenshot paywall, Home native, dark mode, Language compact, Settings.
- [ ] Tự mock 15 câu hỏi khó: "Chưa dùng Billing thật?", "Chưa publish Play?", "Vì sao single module?", "Vì sao mock?", "Bạn dùng AI thế nào?", "4 app/2 tháng thế nào?", "Tăng D1 thế nào?", "Mediation chọn gì?"...
- [ ] Chuẩn bị file/notes offline (PDF tài liệu, video) phòng khi mất mạng.

### Sáng 31/12
- [ ] Reset emulator sạch: `pm clear`, light mode, timezone `America/New_York`, cài lại `dist/habitflow-debug.apk`; kiểm tra `adb devices`.
- [ ] Mở sẵn Android Studio + repo + docs + GitHub repo; kiểm tra mic/camera/tai nghe; pin đầy; 4G backup; tắt thông báo/ứng dụng nền.
- [ ] Vào phòng online sớm **10:50**; chuẩn bị nước uống, sổ ghi câu hỏi; mặc lịch sự (smart casual).
- [ ] Hít thở, nhớ câu chốt: **trung thực — có phương pháp — kiểm chứng bằng dữ liệu/log — luôn nghĩ về retention & revenue, không tối ưu cục bộ.**

### Sau buổi phỏng vấn (trong 24h)
- [ ] Gửi email cảm ơn ngắn (nếu phù hợp) nhắc lại điểm mạnh + link repo.
- [ ] Ghi chú lại câu hỏi bị xoáy/câu trả lời chưa tốt để rút kinh nghiệm; cập nhật file này.

---

## 12. Cheat sheet cuối (1 trang — nếu được cầm notes lúc vào phòng)

- **HabitFlow numbers:** 231 unit (32 suite) · 13 instrumented (Pixel_4 API 37) · lint 0 error / 7 warning / 2 hint · build sạch 3m 48s · APK `27,837,317 bytes` SHA-256 `2d338aa6ad7a2f4fdc8fbbf9432adb0aa3e04ce91490ccca08311bdf590bb230` · 38 RC keys · 9 ad placements · 18 languages / 212 i18n keys · 3 bước onboarding · free limit 3 · Annual $29.99 / Weekly $4.99 · gap 30s/7s/7s · load budget 8s · consent budget 7s.
- **Streak:** `Instant + localDate + zoneId + utcOffsetSeconds`; eastbound → bridge (không +, không phá); westbound → không trùng, không mất; offline lâu không bridge; `MAX_BRIDGE_DAYS=2`; test TZ-01…TZ-20.
- **Ads flow:** UMP consent gate → `canRequestAds()` → flag RC + online + !premium → router waterfall → load (preload/reload) → show → `ad_impression`/`ad_paid`; gap/full-screen gate; skip reasons (`premium`, `offline`, `disabled`, `gap`, `timeout`, `not_ready`...).
- **Remote Config:** 38 key, defaults + template khớp 1-1, `RemoteConfigCache` last-known-good, debug 60s/prod 3600s, dev fallback khi không có `google-services.json`.
- **A/B:** E1 plan order (annual-first vs weekly-first) · E2 soft prompt sau 0/3/7 check-in · E3 onboarding 3 bước vs ngắn · E4 launch interstitial & activation (`interstitial_on_first_launch`) · E5 giá khi có Billing thật.
- **Công thức:** ARPDAU = (ads + IAP)/DAU · eCPM = revenue/impressions×1000 · CPI = spend/installs · ROAS = revenue/spend · LTV = ARPU × lifetime · Payback = CPI/ARPDAU (gross) · D1 = user active D1/cohort D0 · Trial-to-paid = paid/trial started.
- **Billing (nói đúng):** query `ProductDetails` (base plan/offer) → `launchBillingFlow` → `onPurchasesUpdated` → gửi `purchaseToken` lên server verify qua Play Developer API → `acknowledgePurchase` → cấp entitlement; restore = `queryPurchasesAsync`; RTDN cho renewal/hủy/refund; trạng thái `PENDING/ACTIVE/GRACE_PERIOD/ON_HOLD/PAUSED/CANCELED/EXPIRED`; không tin local boolean; không hardcode giá.
- **Mediation:** waterfall (theo eCPM giả định) vs bidding (đấu giá real-time) → hybrid; network ngoài Google cần adapter SDK + mediation group + tài khoản thật; exclude legacy `play-services-ads`/`-ads-lite` khi cần; chờ `MobileAds.initialize` callback với mediation; luôn có RC kill switch.
- **4 app/2 tháng:** tách base module (ads/monetization/analytics/consent/ui/data/reminder) → template app → DoD checklist (build release ký/R8, unit+UI test, RC+analytics dashboard, UMP+Data Safety, kill switch, policy checklist, crash-free > 99%, store listing) → 2 tuần/app → A/B onboarding/paywall → báo cáo KPI tuần.
- **Câu nói nên nhớ:** "Em kiểm chứng bằng build/test/log thực tế, chưa chạy thì em ghi rõ chưa kiểm chứng." / "Em không thêm ad/paywall làm hỏng core loop — em đo cả retention và doanh thu." / "Em chưa làm production [Billing/MMP/mediation ngoài Google/AI feature], nhưng đây là kiến trúc và kế hoạch triển khai + kiểm chứng của em."
