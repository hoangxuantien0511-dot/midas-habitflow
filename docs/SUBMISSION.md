# Submission — Checklist push GitHub, Firebase access & Email nộp bài

Ngày chuẩn bị: 2026-12-23 · Cập nhật: 2026-12-24 (đã push GitHub public + kiểm chứng Firebase thật) · Deadline nộp: **12h00 ngày 26/12/2026** · Nguồn: `.qoder/skills/release/SKILL.md`, `docs/REQUIREMENTS.md` (R14–R16), PDF đề bài.

> **Trạng thái:** phần kỹ thuật + APK + Firebase thật đã xong. **Đã push GitHub public ngày 2026-12-24:** https://github.com/hoangxuantien0511-dot/midas-habitflow (nhánh `main`, commit tại thời điểm kiểm tra `fd60038`, clone sạch build OK — chi tiết `docs/PROGRESS.md` §29). **Local chưa push (chờ PO duyệt):** commit `fe86ccd` thêm Gradle version catalog + nâng toàn bộ thư viện, APK mới 27,738,761 bytes / SHA-256 `4ec43b83592b104f89670177dc0a1370a281b4eaa77024ab4953ea1b3fd90168` — chi tiết `docs/PROGRESS.md` §30. **Trên GitHub `main` hiện vẫn là `fd60038` với APK cũ 20,307,201 bytes / SHA-256 `dd5024d0…`** nên phải push commit mới trước khi dùng hash mới trong email (nếu không push, dùng lại hash cũ). **Còn lại:** push commit nâng cấp (chờ PO duyệt), cấp quyền Firebase Viewer cho evaluator (cần email Google) và gửi email nộp bài (cần PO xác nhận họ tên/SĐT + duyệt nội dung email).

## 1. Thông tin còn thiếu — PO điền trước khi thực hiện

| # | Thông tin | Gợi ý / mặc định | Giá trị PO xác nhận |
|---|---|---|---|
| 1 | Họ và tên đầy đủ (cho subject email) | — (không lưu vào repo) | |
| 2 | Số điện thoại liên hệ (tùy chọn, ghi trong email) | — | |
| 3 | Tài khoản GitHub dùng để push | `hoangxuantien0511-dot` (`gh` đã đăng nhập) | `hoangxuantien0511-dot` |
| 4 | Tên repo | `midas-habitflow` hoặc `habitflow-android` | `midas-habitflow` |
| 5 | Repo public hay private | **Public** dễ cho evaluator xem; nếu private cần thêm collaborator | **Public** — đã push 2026-12-24 |
| 6 | Nếu private: GitHub username/email evaluator để add collaborator | — | Không áp dụng (repo public) |
| 7 | Email người nhận nộp bài | `hr@midasstudio.app` (theo skill `release`) | |
| 8 | Có gắn APK trực tiếp vào email không (ngoài link repo)? | Có — file ~19.4 MiB, dưới giới hạn thường 25 MB | |
| 9 | Firebase project + `google-services.json` | **Đã xong local:** project `habitflow-4c968`, 30 key Remote Config đã publish, `app/google-services.json` thật đặt local (gitignored, không commit), APK đã build kèm Firebase thật | Đã có |
| 10 | Email evaluator để cấp quyền **Firebase Viewer** trên Firebase Console | — **(còn thiếu)** | |

## 2. Checklist trước khi push (chạy trong phiên, trên cây code cuối)

```bash
cd /d/MIDAS-HabitFlow

# 1) Trạng thái sạch (chỉ còn factory/ untracked có sẵn — KHÔNG commit)
git status --short
# mong đợi: ?? factory/   (app/google-services.json đã gitignore nên không xuất hiện)

# 2) Lịch sử commit nhỏ, Conventional Commits, không có merge rối
git log --oneline

# 3) Secret scan cuối — không có file nhạy cảm nào được track
git ls-files | grep -iE "google-services\.json|\.jks$|\.keystore$|(^|/)\.env|local\.properties|\.pdf$"
# mong đợi: không có kết quả

# 4) Secret scan nội dung — chỉ được khớp các dòng mô tả pattern trong docs/PROGRESS.md
git grep -nIE "AIza[0-9A-Za-z_-]{20,}|BEGIN (RSA |EC )?PRIVATE KEY|api_key[[:space:]]*=|password[[:space:]]*=|Bearer [A-Za-z0-9._-]{10,}" -- . ':!.qoder'

# 5) APK bản nộp khớp checksum
(cd dist && sha256sum -c habitflow-debug.apk.sha256)
# mong đợi: habitflow-debug.apk: OK
# (PowerShell không có sha256sum: (Get-FileHash dist/habitflow-debug.apk -Algorithm SHA256).Hash.ToLower())

# 6) Nếu code/docs đã đổi từ lần build cuối → build sạch lại rồi cập nhật dist/ + checksum
./gradlew --stop && ./gradlew clean testDebugUnitTest connectedDebugAndroidTest lintDebug assembleDebug
cp app/build/outputs/apk/debug/app-debug.apk dist/habitflow-debug.apk
(cd dist && sha256sum habitflow-debug.apk > habitflow-debug.apk.sha256)
# rồi commit lại dist/ nếu checksum thay đổi
```

- [x] Build sạch (`./gradlew --stop`, xoá `app/build` + `build`, `testDebugUnitTest connectedDebugAndroidTest lintDebug assembleDebug`) — 2026-12-24, **BUILD SUCCESSFUL** (Firebase thật); sau nâng cấp catalog/toolchain (commit `fe86ccd`) build sạch lại **BUILD SUCCESSFUL in 1m 42s** — xem `docs/PROGRESS.md` §30
- [x] `testDebugUnitTest` **227 pass** / 0 failed — 2026-12-24 (chạy lại sau nâng cấp)
- [x] `connectedDebugAndroidTest` **13 pass** / 0 failed (Pixel_4 API 37) — 2026-12-24 (chạy lại sau nâng cấp)
- [x] `lintDebug` **0 error / 6 warning (+2 hint)** — 2026-12-24 (sau nâng cấp; trước nâng cấp 0 error / 33 warning)
- [x] `dist/habitflow-debug.apk` (27,738,761 bytes) + `.sha256` khớp — 2026-12-24 (SHA-256 `4ec43b83592b104f89670177dc0a1370a281b4eaa77024ab4953ea1b3fd90168`; trước nâng cấp 20,307,201 bytes / `dd5024d0ada430f02b24253d4e4d7ec0fe879e0597702277bab4f124e5bfed80`)
- [x] Firebase thật: build có resource `google_app_id`/`project_id`, log `remote_config_fetched params={success=true, updated=true, source=firebase}`, `FA: App measurement initialized, version: 199009` — 2026-12-24, chi tiết `docs/PROGRESS.md` §28; kiểm chứng lại trên APK sau nâng cấp (BoM `35.3.0`): `remote_config_fetched success=true updated=true source=firebase`, launch interstitial `ad_impression`/`ad_paid`, native Home `ad_impression`/`ad_paid` — §30
- [x] Settings hiện `Firebase: Configured`; bấm **Refresh remote config** → snackbar `Remote config refreshed from Firebase.` + log `remote_config_fetched params={success=true, updated=false, source=firebase}` — 2026-12-24 (trước nâng cấp)
- [x] Cài đặt + cold launch smoke OK (sau nâng cấp: cold launch 3962ms; Language 18 ngôn ngữ → onboarding → Home native ad → tạo habit `Drink water` → check-in `1/1`, `1-day streak`) — 2026-12-24
- [x] Clone sạch commit `fe86ccd` (không `google-services.json`/`local.properties`): `testDebugUnitTest assembleDebug` **BUILD SUCCESSFUL in 1m 21s**, 227 unit pass, APK dev fallback 27,736,657 bytes — 2026-12-24 (§30)
- [x] Secret scan sạch — 2026-12-24 (`app/google-services.json` thật nằm ngoài git)
- [ ] Push commit nâng cấp lên GitHub `main` + chạy lại secret scan ngay trước khi push (chờ PO duyệt)

## 3. Push GitHub — ĐÃ HOÀN THÀNH (2026-12-24)

PO đã tự push repo lên GitHub Public trước khi cập nhật link vào tài liệu; clone sạch đã được kiểm chứng (`docs/PROGRESS.md` §29). Các lệnh dưới đây giữ lại làm tài liệu tham khảo/tái lập:

```bash
cd /d/MIDAS-HabitFlow

# 1) Xác nhận tài khoản gh đúng
gh auth status
# mong đợi: hoangxuantien0511-dot (scopes: gist, read:org, repo, workflow)

# 2) Tạo repo và push nhánh main (chọn đúng 1 trong 2 lệnh)
# Public:
gh repo create hoangxuantien0511-dot/midas-habitflow --public --source=. --remote=origin --push
# Private:
gh repo create hoangxuantien0511-dot/midas-habitflow --private --source=. --remote=origin --push

# 3) Kiểm tra remote + commit trên remote khớp local
git remote -v
git rev-parse HEAD
git ls-remote origin refs/heads/main

# 4) Nếu private: thêm collaborator evaluator (cần GitHub username/email)
gh repo edit hoangxuantien0511-dot/midas-habitflow --add-collaborator <evaluator-github-username>

# 5) Attest repo không lộ secret: clone sạch ra thư mục tạm rồi quét lại
git clone https://github.com/hoangxuantien0511-dot/midas-habitflow.git /tmp/habitflow-attest
cd /tmp/habitflow-attest
git ls-files | grep -iE "google-services\.json|\.jks$|\.keystore$|(^|/)\.env|local\.properties|\.pdf$" || echo "NO SENSITIVE FILES"
(cd dist && sha256sum -c habitflow-debug.apk.sha256)

# 6) Mở repo trên web để kiểm tra README, product notes, APK hiển thị
gh repo view hoangxuantien0511-dot/midas-habitflow --web
```

- [x] Repo GitHub public: https://github.com/hoangxuantien0511-dot/midas-habitflow (nhánh `main`, commit tại thời điểm kiểm tra `fd60038`)
- [x] `gh auth status` đúng tài khoản `hoangxuantien0511-dot`
- [x] Repo đã push thành công, nhánh `main` xuất hiện trên remote
- [x] Clone sạch kiểm tra: không secret, checksum APK OK, README + `docs/PRODUCT_NOTES.md` + `dist/` hiển thị; build sạch + 227 unit test pass (`docs/PROGRESS.md` §29)
- [x] Ghi link repo thật vào email (thay `<REPO_URL>`)
- [ ] Push commit nâng cấp (docs + `fe86ccd`) lên GitHub `main` (chờ PO duyệt) — sau đó email draft dùng hash APK mới; nếu chưa push dùng hash cũ trên `main`
- [ ] PO duyệt nội dung email cuối cùng (họ tên/SĐT/trạng thái Firebase Viewer) trước khi gửi

## 4. Firebase access cho evaluator (PO thực hiện trên Firebase Console)

**Đã làm (2026-12-24):**

1. Tạo Firebase project **`habitflow-4c968`** + bật Google Analytics (GA4).
2. Thêm Android app package `com.midas.habitflow` (nickname `HabitFlow`); không cần SHA-1 cho Analytics/Remote Config.
3. Publish **30 tham số Remote Config** từ `tools/firebase/remote_config_template.json` (khớp 1-1 `res/xml/remote_config_defaults.xml` + `RemoteConfigFlags.defaultsMap()`; danh mục `docs/ANALYTICS.md` §3).
4. Tải `google-services.json` thật vào `app/google-services.json` (local, gitignored, **không commit**); build lại debug APK có Firebase thật; kiểm chứng `remote_config_fetched success=true source=firebase`, Analytics SDK init; chi tiết `docs/PROGRESS.md` §28.

**Còn lại:**

5. **Cấp quyền View cho evaluator:** Firebase Console → Project settings → **Users and permissions** → **Add user** → nhập email evaluator → chọn role **Firebase Viewer** (read-only toàn bộ, gồm Analytics + Remote Config; nếu Console chỉ cho chọn role cơ bản thì thêm **Viewer** + **Firebase Analytics Viewer** + **Firebase Remote Config Viewer**). PO là người thực hiện; không lưu email evaluator vào repo.
6. Sau khi cấp quyền, nhờ evaluator (hoặc PO tự kiểm tra) đăng nhập Firebase Console bằng email đó, thấy project `habitflow-4c968`, xem được **Analytics → DebugView/Events** và **Remote Config → Parameters (30 key)**.

**Chưa kiểm chứng (ghi rõ trong email/README):** xem event realtime trên Console **DebugView**, đổi 1 flag trên Console rồi bấm **Refresh remote config** để thấy giá trị mới áp dụng (đã verify Settings `Firebase: Configured`, Refresh → snackbar `Remote config refreshed from Firebase.`, log `updated=false, source=firebase`), báo cáo Realtime/Events tổng hợp (độ trễ tới 24h), nhánh fetch-fail khi airplane mode với project thật. Không cần đưa `google-services.json` cho evaluator: APK bản nộp đã chứa client config của Firebase và app tự gọi project `habitflow-4c968`; evaluator xem dữ liệu qua Firebase Console nhờ quyền Viewer.

- [ ] PO xác nhận đã gửi lời mời **Firebase Viewer** cho evaluator (hoặc ghi rõ trong email là chưa cấp)
- [ ] (Khuyến nghị) PO đổi thử 1 Remote Config key trên Console → Refresh trong app để xác nhận điều khiển từ xa hoạt động (ví dụ `free_habit_limit` `3` → `1`, tạo habit thứ 2 Free → paywall `habit_limit`, đổi lại `3`)
- [ ] (Tùy chọn) Bật DebugView để xem event realtime: `adb shell setprop debug.firebase.analytics.app com.midas.habitflow` → Console → Analytics → DebugView; tắt bằng `.none.`

## 5. Email nộp bài — draft

- **To:** `hr@midasstudio.app` (xác nhận lại với PO)
- **Subject:** `[Android Engineer Test - <Họ và tên>]`
- **Attachments:** `dist/habitflow-debug.apk` (nếu PO chọn gắn trực tiếp) — **27,738,761 bytes (~26.5 MiB)**, SHA-256 `4ec43b83592b104f89670177dc0a1370a281b4eaa77024ab4953ea1b3fd90168`.

> **Lưu ý trước khi gửi:** kích thước/hash/README/product notes trên đây thuộc commit local `fe86ccd` sau nâng cấp toolchain (chưa push). Chỉ gửi email sau khi PO duyệt push commit này lên `main` (khi đó `raw/main/dist/habitflow-debug.apk` khớp hash mới). Nếu PO không push, dùng lại bản đang có trên `main`: 20,307,201 bytes, SHA-256 `dd5024d0ada430f02b24253d4e4d7ec0fe879e0597702277bab4f124e5bfed80`.

### Bản tiếng Việt

```text
Kính gửi Anh/Chị MIDAS Studio,

Em gửi bài test vị trí Android Engineer của mình cho dự án HabitFlow.

• Họ và tên: <Họ và tên>
• Điện thoại (tùy chọn): <Số điện thoại>
• GitHub repo: https://github.com/hoangxuantien0511-dot/midas-habitflow
• APK (debug): https://github.com/hoangxuantien0511-dot/midas-habitflow/raw/main/dist/habitflow-debug.apk (đính kèm nếu có)
  SHA-256: 4ec43b83592b104f89670177dc0a1370a281b4eaa77024ab4953ea1b3fd90168
• Firebase project (quyền xem cho evaluator): habitflow-4c968
  <Nếu đã cấp Firebase Viewer, ghi rõ email evaluator được mời; nếu chưa, ghi rõ đang chờ email evaluator>
• Tài liệu: README.md (build & test), docs/PRODUCT_NOTES.md (ý tưởng, tính năng,
  monetization, A/B testing & monitoring), docs/PROGRESS.md (nhật ký & bằng chứng kiểm chứng),
  docs/FIREBASE_SETUP.md (cấu hình Firebase & 30 key Remote Config)

Tóm tắt sản phẩm:
- HabitFlow — habit tracker cho người dùng Mỹ 18–30 tuổi: chọn ngôn ngữ (18 ngôn ngữ,
  RTL Arabic), onboarding 3 bước, tạo habit (icon/màu), check-in/undo hằng ngày có
  celebration, streak đúng theo timezone người dùng kể cả khi bay sang timezone khác,
  habit detail, insights, settings, nhắc nhở hằng ngày theo giờ địa phương (local
  notification, bỏ qua khi đã check-in, reschedule khi reboot/đổi timezone).
- Stack: Kotlin 2.5.0, Jetpack Compose BOM 2026.12.00 + Material 3, MVVM + Clean
  Architecture, Hilt 2.61, Room 2.8.5 (v2 + migration), DataStore 1.3.0,
  Coroutines/Flow/StateFlow 1.11.0; AGP 9.5.3 + Gradle 9.9.4, Gradle version catalog
  (gradle/libs.versions.toml).
- Monetization: GMA Next-Gen SDK 1.7.0 + Preloading API + UMP consent (AdMob test ID),
  5 vị trí quảng cáo (launch interstitial trên splash, in-app interstitial khi đóng paywall
  không mua, app open, rewarded +1 habit slot/ngày, native collapsible Home), gap gate
  3 chiều, router đa mạng AdMob + Unity (Unity bỏ qua an toàn nếu chưa có game ID), mock
  paywall HabitFlow Pro (Weekly $4.99, Annual $29.99; không dùng Google Play Billing,
  ghi rõ "Demo only. No payment or subscription.").
- Firebase Remote Config + Analytics thật: project habitflow-4c968, 30 Remote Config keys
  bật/tắt từng vị trí ads/paywall/giới hạn/experiment, 41 analytics events; khi thiếu
  google-services.json app tự chạy dev fallback với local/default flags (không giả lập
  Firebase).

Kiểm chứng trên bản nộp (build sạch 2026-12-24, rebuild sau nâng cấp toolchain/version catalog):
- Unit tests: 227 pass; Instrumented tests (Room, migration 1→2, DataStore, Compose UI
  flow chính): 13 pass trên emulator Pixel_4 API 37; lint: 0 error (6 warning + 2 hint;
  trước nâng cấp 33 warning). Clone sạch không google-services.json vẫn build được (227 unit pass).
- Manual trên emulator: timezone Honolulu ↔ Kiritimati (streak không mất/không cộng
  trùng), offline/airplane, dark/light, font 200%, cold launch ×10, process death,
  rotation, 20 habit, accessibility (touch target ≥48dp), reset demo; reminder: notification
  đúng giờ, bỏ qua khi đã check-in, tap mở Habit detail, kill process/reboot vẫn hoạt động,
  đổi timezone reschedule đúng, tiếng Việt localize; ads Giai đoạn A/B/C với AdMob test ads.
- Firebase thật: app log remote_config_fetched success=true source=firebase; Firebase
  Analytics SDK khởi tạo (App measurement initialized) và gửi event qua
  Firebase.analytics cùng logcat; Settings hiện Firebase: Configured và nút Refresh
  remote config báo "Remote config refreshed from Firebase.".

Lưu ý trung thực:
- AdMob đang dùng test ID công khai theo đề bài (chưa có ID production).
- Paywall là bản mock theo đề bài, không phát sinh giao dịch thật.
- Firebase thật đã kiểm chứng Remote Config fetch/activate và Analytics SDK khởi tạo trên
  emulator; chưa xem event realtime trên DebugView và chưa đổi thử flag trên Console để
  quan sát giá trị mới (đã ghi rõ trong docs/PROGRESS.md §28.3). Evaluator cần quyền
  Firebase Viewer trên project habitflow-4c968 để xem Analytics/Remote Config trực tiếp.
- Unity Ads fill thật/mediation cần game ID và tài khoản ad network thật; router đã có
  unit test và sẵn sàng cấu hình qua Remote Config. UMP consent form production cần
  AdMob account/Privacy & messaging form thật.

Em cảm ơn Anh/Chị đã xem xét bài test.

Trân trọng,
<Họ và tên>
<Số điện thoại / email liên hệ>
```

### Bản tiếng Anh (dùng nếu PO muốn)

```text
Subject: [Android Engineer Test - <Full Name>]

Dear MIDAS Studio Team,

Please find my Android Engineer Test submission for HabitFlow below.

• Full name: <Full Name>
• Phone (optional): <Phone>
• GitHub repo: https://github.com/hoangxuantien0511-dot/midas-habitflow
• Debug APK: https://github.com/hoangxuantien0511-dot/midas-habitflow/raw/main/dist/habitflow-debug.apk (attached if applicable)
  SHA-256: 4ec43b83592b104f89670177dc0a1370a281b4eaa77024ab4953ea1b3fd90168
• Firebase project (evaluator read access): habitflow-4c968
  <If Firebase Viewer access is granted, state the invited evaluator email; otherwise state pending>
• Docs: README.md (build & test), docs/PRODUCT_NOTES.md (idea, features, monetization,
  A/B testing & monitoring), docs/PROGRESS.md (decisions & verified evidence),
  docs/FIREBASE_SETUP.md (Firebase setup & 30 Remote Config keys)

Summary:
- HabitFlow — habit tracker for US users aged 18–30: language picker (18 languages,
  Arabic RTL), 3-step onboarding, create habit (icon/color), daily check-in/undo with
  celebration, timezone-correct streak including when flying across timezones, habit
  detail, insights, settings, daily local reminders (skip when already checked in,
  reschedule on reboot/timezone change).
- Stack: Kotlin 2.5.0, Jetpack Compose BOM 2026.12.00 + Material 3, MVVM + Clean
  Architecture, Hilt 2.61, Room 2.8.5 (v2 + migration), DataStore 1.3.0,
  Coroutines/Flow/StateFlow 1.11.0; AGP 9.5.3 + Gradle 9.9.4, Gradle version catalog
  (gradle/libs.versions.toml).
- Monetization: GMA Next-Gen SDK 1.7.0 + Preloading API + UMP consent (AdMob test IDs),
  5 ad placements (launch interstitial on splash, in-app interstitial after closing
  paywall without purchase, app open, rewarded +1 habit slot/day, native collapsible
  Home), 3-way gap gate, multi-network router AdMob + Unity (Unity safely skipped when
  no game ID), mock HabitFlow Pro paywall (Weekly $4.99, Annual $29.99; no Google Play
  Billing, "Demo only. No payment or subscription.").
- Real Firebase Remote Config + Analytics: project habitflow-4c968, 30 Remote Config keys
  to toggle each ad placement/paywall/limits/experiments, 41 analytics events; without
  google-services.json the app runs a dev fallback with local/default flags (Firebase
  is never simulated).

Verified on the submitted build (clean build 2026-12-24, rebuilt after toolchain/version catalog upgrade):
- 227 unit tests pass; 13 instrumented tests pass on Pixel_4 API 37 (Room, migration
  1→2, DataStore, main Compose UI flow); lint 0 errors / 6 warnings (+2 hints; 33 warnings
  before the upgrade). A clean clone without google-services.json still builds and passes
  227 unit tests (dev fallback).
- Manual matrix on emulator: timezone travel (Honolulu ↔ Kiritimati), offline, dark/light,
  font 200%, cold launch ×10, process death, rotation, 20 habits, accessibility ≥48dp;
  reminders (on-time notification, skip after check-in, tap opens habit detail, survives
  process kill/reboot, timezone reschedule, Vietnamese localization); ads Phases A/B/C
  with AdMob test ads.
- Real Firebase: app logs remote_config_fetched success=true source=firebase; Firebase
  Analytics SDK initialized (App measurement initialized) and events sent via
  Firebase.analytics + logcat; Settings shows Firebase: Configured and Refresh remote
  config reports "Remote config refreshed from Firebase.".

Honest notes:
- AdMob test IDs are used as required by the brief (no production IDs yet).
- The paywall is a mock as required (no real transactions).
- Real Firebase verified for Remote Config fetch/activate and Analytics SDK
  initialization on emulator; realtime DebugView events and changing a Console flag to
  observe the new value were not visually confirmed (see docs/PROGRESS.md §28.3).
  Evaluator needs Firebase Viewer access on project habitflow-4c968 to inspect
  Analytics/Remote Config directly.
- Real Unity Ads fill/mediation requires a game ID and real ad network accounts; the
  router is unit-tested and configurable via Remote Config. A production UMP consent
  form requires a real AdMob account/Privacy & messaging form.

Thank you for your time and consideration.

Best regards,
<Full Name>
<Phone / email>
```

## 6. Sau khi gửi — bằng chứng & lưu trữ

- Chụp/ảnh màn hình email đã gửi hoặc lưu `Message-ID` + thời điểm gửi (không lưu vào repo nếu chứa thông tin cá nhân; ghi vào `docs/PROGRESS.md` dạng tóm tắt không có PII).
- Cập nhật `docs/PROGRESS.md`: thời điểm push, link repo, commit hash trên remote, thời điểm gửi email, trạng thái Firebase Viewer access.
- Đánh dấu `P5.4` trong `docs/IMPLEMENTATION_PLAN.md` và dòng Phase 5 trong `AGENTS.md` §10.
- Kiểm tra deadline: gửi xong **trước 12h00 ngày 26/12/2026**, nên gửi sớm trong ngày 25/12 để có buffer.

- [x] Đã push + verify repo sạch (`docs/PROGRESS.md` §29)
- [ ] Đã cấp Firebase Viewer cho evaluator + đã ghi rõ trong email
- [ ] Đã gửi email + lưu bằng chứng
- [x] Đã cập nhật PROGRESS/IMPLEMENTATION_PLAN/AGENTS/SUBMISSION/README/ADS_PLAN (link repo + trạng thái push; bổ sung tiếp khi cấp Firebase Viewer và gửi email)

## 7. Guardrails

- Không push, tạo repo, đổi quyền Firebase hay gửi email khi chưa có phê duyệt rõ ràng của PO.
- Không commit hoặc dán vào repo: `google-services.json` thật, keystore, `.env`, token, họ tên/số điện thoại/email cá nhân. API key trong APK là client config công khai theo thiết kế Firebase; không dán giá trị key vào tài liệu/chat/log.
- Không đưa tuyên bố "đã kiểm chứng" cho Firebase DebugView, Unity fill hay thiết bị thật nếu chưa chạy thực tế.
