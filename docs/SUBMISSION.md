# Submission — Checklist push GitHub, Firebase access & Email nộp bài

Ngày chuẩn bị: 2026-12-23 · Cập nhật: 2026-12-29 (Language screen compact + tài liệu phỏng vấn Round 3; code/APK 2026-12-25) · Deadline nộp: **12h00 ngày 26/12/2026** (bài đã nộp; Round 3 phỏng vấn 11h00 Thứ Năm 31/12/2026, online) · Nguồn: `.qoder/skills/release/SKILL.md`, `docs/REQUIREMENTS.md` (R14–R16), PDF đề bài.

> **Trạng thái:** phần kỹ thuật + APK + Firebase thật đã xong. **Đã push GitHub public ngày 2026-12-24:** https://github.com/hoangxuantien0511-dot/midas-habitflow (nhánh `main`; push ban đầu `fd60038`, `fa2192e` sau nâng cấp). **Đã push nâng cấp (PO duyệt, 2026-12-24):** `2b0a31b..fa2192e` (`fe86ccd` thêm Gradle version catalog + nâng toàn bộ thư viện, `fa2192e` docs), APK khi đó **27,738,761 bytes** / SHA-256 `4ec43b83592b104f89670177dc0a1370a281b4eaa77024ab4953ea1b3fd90168` — chi tiết `docs/PROGRESS.md` §30. **Cập nhật 2026-12-25 (PO duyệt "commit và push cho tôi đi"):** thêm placement native Language 1/2, native full-screen Onboarding 2→3, banner Habit Detail, Home collapse palette-aware, Settings redesign, tắt popup Native Validator → commit `00767b0`, `192ef31`, `515033a`, `ec71257` + docs `5d85033`, **đã push `main`** ngày 2026-12-25 (`5198508..5d85033`); APK mới **27,837,317 bytes** / SHA-256 `ac55186b709b9f33af807eab9c83ae94db5cf3b743ddeeffc282d706a45fe3c9`; clean build **231 unit pass / 13 connected pass / lint 0 error, 7 warning, 2 hint** — chi tiết `docs/PROGRESS.md` §31. **Cập nhật mới nhất (code/APK 2026-12-25, docs 2026-12-29):** **Language screen compact** — commit `c3c0b2e` (code) + `c4ebd49` (APK) **đã có trên `main`**; APK hiện hành `dist/habitflow-debug.apk` **27,837,317 bytes** / SHA-256 `2d338aa6ad7a2f4fdc8fbbf9432adb0aa3e04ce91490ccca08311bdf590bb230`; clean build 3m 48s, 231 unit pass / 13 connected pass / lint 0 error, 7 warning, 2 hint; manual Language light/dark, English → `Start now` → onboarding, Settings → Arabic + `Apply` → RTL. Thêm `docs/INTERVIEW_PREP.md` cho Round 3 (11h00 31/12/2026) — chi tiết `docs/PROGRESS.md` §32. **Còn lại:** PO publish lại Remote Config **38 key** lên Firebase Console (Console còn 30 key cũ; 8 key mới đang dùng default local), cấp quyền Firebase Viewer cho evaluator (cần email Google), gửi email nộp bài (cần PO xác nhận họ tên/SĐT + duyệt nội dung email) và phản hồi email HR xác nhận phỏng vấn 31/12 + hỏi link cuộc họp.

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
| 8 | Có gắn APK trực tiếp vào email không (ngoài link repo)? | **Khuyến nghị: không đính kèm** — APK hiện 27,837,317 bytes (~26.5 MiB) vượt giới hạn đính kèm 25 MB của Gmail; dùng link raw GitHub (hoặc Google Drive nếu cần) | |
| 9 | Firebase project + `google-services.json` | **Đã xong local:** project `habitflow-4c968`, template Remote Config **38 key** khớp defaults (Console mới publish 30 key cũ — cần PO publish lại 38 key), `app/google-services.json` thật đặt local (gitignored, không commit), APK đã build kèm Firebase thật | Đã có (còn publish 38 key) |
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

- [x] Build sạch (`./gradlew --stop`, xoá `app/build` + `build`, `testDebugUnitTest connectedDebugAndroidTest lintDebug assembleDebug`) — 2026-12-24 **BUILD SUCCESSFUL in 1m 42s** (sau nâng cấp catalog/toolchain, `docs/PROGRESS.md` §30); **2026-12-25** với placement mới + fix validator **BUILD SUCCESSFUL in 2m 48s** (`docs/PROGRESS.md` §31); **2026-12-25** với Language compact **BUILD SUCCESSFUL in 3m 48s** (99 tasks, `docs/PROGRESS.md` §32)
- [x] `testDebugUnitTest` **231 pass** / 0 failed (32 suite) — 2026-12-25 (thêm `AdUnitCatalogTest` 3 + `NativeAdPolicyTest` +1; `RemoteConfigFlagsTest` 38 key; trước đó 227 pass)
- [x] `connectedDebugAndroidTest` **13 pass** / 0 failed (Pixel_4 API 37) — 2026-12-25 (chạy lại trong clean build Language compact)
- [x] `lintDebug` **0 error / 7 warning (+2 hint)** — 2026-12-25 (`ConfigurationScreenWidthHeight` ×4, `DataExtractionRules`, `ObsoleteSdkInt`, `UnusedResources`; hint `AutoboxingStateCreation` ×2; trước đó 6 warning)
- [x] `dist/habitflow-debug.apk` (**27,837,317 bytes**) + `.sha256` khớp (`sha256sum -c` OK) — 2026-12-25 Language compact: SHA-256 `2d338aa6ad7a2f4fdc8fbbf9432adb0aa3e04ce91490ccca08311bdf590bb230`; trước đó cùng ngày (placement mới, cùng size): `ac55186b709b9f33af807eab9c83ae94db5cf3b743ddeeffc282d706a45fe3c9`; trước đó 27,738,761 bytes / `4ec43b83…`, trước nâng cấp 20,307,201 bytes / `dd5024d0…`
- [x] Firebase thật: build có resource `google_app_id`/`project_id`, log `remote_config_fetched params={success=true, updated=true, source=firebase}`, `FA: App measurement initialized, version: 199009` — 2026-12-24, chi tiết `docs/PROGRESS.md` §28; kiểm chứng lại trên APK sau nâng cấp (BoM `35.3.0`): `remote_config_fetched success=true updated=true source=firebase`, launch interstitial `ad_impression`/`ad_paid`, native Home `ad_impression`/`ad_paid` — §30
- [x] Settings hiện `Firebase: Configured`; bấm **Refresh remote config** → snackbar `Remote config refreshed from Firebase.` + log `remote_config_fetched params={success=true, updated=false, source=firebase}` — 2026-12-24 (trước nâng cấp)
- [x] Cài đặt + cold launch smoke OK (sau nâng cấp: cold launch 3962ms; Language 18 ngôn ngữ → onboarding → Home native ad → tạo habit `Drink water` → check-in `1/1`, `1-day streak`) — 2026-12-24
- [x] Clone sạch commit `fe86ccd` (không `google-services.json`/`local.properties`): `testDebugUnitTest assembleDebug` **BUILD SUCCESSFUL in 1m 21s**, 227 unit pass, APK dev fallback 27,736,657 bytes — 2026-12-24 (§30). **Chưa chạy lại clone sạch cho commit 2026-12-25.**
- [x] Secret scan sạch — 2026-12-25 (`app/google-services.json` thật nằm ngoài git; chỉ còn AdMob test ID công khai)
- [x] Push commit nâng cấp lên GitHub `main` + chạy lại secret scan ngay trước khi push — 2026-12-24 (PO duyệt; `2b0a31b..fa2192e`; remote sạch)
- [x] Push commit 2026-12-25 (`00767b0`, `192ef31`, `515033a`, `ec71257` + docs `5d85033`) lên GitHub `main` — 2026-12-25 (PO duyệt "commit và push cho tôi đi"): `5198508..5d85033  main -> main`; `origin/main` = `5d85033b140752dd0039b0cd4d27311b903b1616`; remote 232 file, không có `google-services.json`/`factory/`/`local.properties`/PDF/keystore; `dist/habitflow-debug.apk.sha256` trên remote khớp `ac55186b…` (xem `docs/PROGRESS.md` §31)
- [x] Push commit Language compact (`c3c0b2e` code, `c4ebd49` APK) + docs `b1df10a` lên GitHub `main` — 2026-12-29 (PO duyệt): `c4ebd49..b1df10a  main -> main`; `origin/main` = `b1df10a07c51ac816756d328e0530e253acbb805`; remote 233 file, không có `google-services.json`/`factory/`/`local.properties`/PDF/keystore; `dist/habitflow-debug.apk.sha256` trên remote = `2d338aa6ad7a2f4fdc8fbbf9432adb0aa3e04ce91490ccca08311bdf590bb230 *habitflow-debug.apk`; có `docs/INTERVIEW_PREP.md` (xem `docs/PROGRESS.md` §32)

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
- [x] Push commit nâng cấp (`fe86ccd` + docs `fa2192e`) lên GitHub `main` — 2026-12-24 (PO duyệt): `2b0a31b..fa2192e`, `origin/main` = `fa2192e`; tree remote sạch (không `google-services.json`/`factory/`/`local.properties`/PDF), `gradle/libs.versions.toml` có trên remote, `dist/habitflow-debug.apk.sha256` khớp hash mới
- [x] Push commit 2026-12-25 (placement mở rộng + Settings redesign + fix validator + APK mới + docs) lên GitHub `main` — 2026-12-25 (PO duyệt): `5198508..5d85033`; `origin/main` sạch, `dist/habitflow-debug.apk.sha256` = `ac55186b709b9f33af807eab9c83ae94db5cf3b743ddeeffc282d706a45fe3c9 *habitflow-debug.apk` (232 file tracked; không `google-services.json`/`factory/`/`local.properties`/PDF/keystore). Ghi chú: commit tài liệu ghi nhận push nằm sau `5d85033`.
- [x] Push commit Language compact + docs phỏng vấn (`c3c0b2e`, `c4ebd49`, `b1df10a`) lên GitHub `main` — 2026-12-29: `c4ebd49..b1df10a`; `origin/main` lúc verify = `b1df10a07c51ac816756d328e0530e253acbb805`; 233 file tracked, không có `google-services.json`/`factory/`/`local.properties`/PDF/keystore; `dist/habitflow-debug.apk.sha256` = `2d338aa6ad7a2f4fdc8fbbf9432adb0aa3e04ce91490ccca08311bdf590bb230 *habitflow-debug.apk`; `docs/INTERVIEW_PREP.md` có trên remote. Follow-up docs `eaf054b` ghi nhận push này và push tiếp (remote tiến thêm 1 commit docs, code/APK không đổi).
- [ ] PO duyệt nội dung email cuối cùng (họ tên/SĐT/trạng thái Firebase Viewer) trước khi gửi

## 4. Firebase access cho evaluator (PO thực hiện trên Firebase Console)

**Đã làm (2026-12-24):**

1. Tạo Firebase project **`habitflow-4c968`** + bật Google Analytics (GA4).
2. Thêm Android app package `com.midas.habitflow` (nickname `HabitFlow`); không cần SHA-1 cho Analytics/Remote Config.
3. Publish **30 tham số Remote Config** từ `tools/firebase/remote_config_template.json` ngày 2026-12-24 (khớp 1-1 `res/xml/remote_config_defaults.xml` + `RemoteConfigFlags.defaultsMap()`; danh mục `docs/ANALYTICS.md` §3). **Cập nhật 2026-12-25:** template đã lên **38 tham số** (thêm 8 key cho Language native 1/2, Onboarding full-screen, Habit Detail banner) — **Console vẫn giữ 30 key cũ**, cần publish lại toàn bộ template 38 key (xem bước 5).
4. Tải `google-services.json` thật vào `app/google-services.json` (local, gitignored, **không commit**); build lại debug APK có Firebase thật; kiểm chứng `remote_config_fetched success=true source=firebase`, Analytics SDK init; chi tiết `docs/PROGRESS.md` §28, §30, §31.

**Còn lại:**

5. **Publish lại Remote Config 38 key:** Firebase Console → Remote Config → Parameters → menu `⋮` → **Publish from a file** → chọn `tools/firebase/remote_config_template.json` (38 key: 13 BOOLEAN, 9 NUMBER, 16 STRING) → **Publish**. 8 key mới: `native_language_1_enabled`, `admob_native_language_1_unit_ids`, `native_language_2_enabled`, `admob_native_language_2_unit_ids`, `native_onboarding_full_enabled`, `admob_native_onboarding_unit_ids`, `banner_habit_detail_enabled`, `admob_banner_habit_detail_unit_ids` (hiện app dùng default local: bật + CSV trống → test ID).
6. **Cấp quyền View cho evaluator:** Firebase Console → Project settings → **Users and permissions** → **Add user** → nhập email evaluator → chọn role **Firebase Viewer** (read-only toàn bộ, gồm Analytics + Remote Config; nếu Console chỉ cho chọn role cơ bản thì thêm **Viewer** + **Firebase Analytics Viewer** + **Firebase Remote Config Viewer**). PO là người thực hiện; không lưu email evaluator vào repo.
7. Sau khi cấp quyền, nhờ evaluator (hoặc PO tự kiểm tra) đăng nhập Firebase Console bằng email đó, thấy project `habitflow-4c968`, xem được **Analytics → DebugView/Events** và **Remote Config → Parameters (38 key sau khi publish lại)**.

**Chưa kiểm chứng (ghi rõ trong email/README):** xem event realtime trên Console **DebugView**, đổi 1 flag trên Console rồi bấm **Refresh remote config** để thấy giá trị mới áp dụng (đã verify Settings `Firebase: Configured`, Refresh → snackbar `Remote config refreshed from Firebase.`, log `updated=false, source=firebase`), báo cáo Realtime/Events tổng hợp (độ trễ tới 24h), nhánh fetch-fail khi airplane mode với project thật. Không cần đưa `google-services.json` cho evaluator: APK bản nộp đã chứa client config của Firebase và app tự gọi project `habitflow-4c968`; evaluator xem dữ liệu qua Firebase Console nhờ quyền Viewer.

- [ ] PO đã publish lại Remote Config **38 key** trên Firebase Console (Console hiện còn 30 key cũ)
- [ ] PO xác nhận đã gửi lời mời **Firebase Viewer** cho evaluator (hoặc ghi rõ trong email là chưa cấp)
- [ ] (Khuyến nghị) PO đổi thử 1 Remote Config key trên Console → Refresh trong app để xác nhận điều khiển từ xa hoạt động (ví dụ `free_habit_limit` `3` → `1`, tạo habit thứ 2 Free → paywall `habit_limit`, đổi lại `3`)
- [ ] (Tùy chọn) Bật DebugView để xem event realtime: `adb shell setprop debug.firebase.analytics.app com.midas.habitflow` → Console → Analytics → DebugView; tắt bằng `.none.`

## 5. Email nộp bài — draft

- **To:** `hr@midasstudio.app` (xác nhận lại với PO)
- **Subject:** `[Android Engineer Test - <Họ và tên>]`
- **Attachments:** **khuyến nghị không đính kèm** (APK hiện **27,837,317 bytes (~26.5 MiB)** vượt giới hạn đính kèm 25 MB của Gmail) — gửi link raw GitHub; SHA-256 `2d338aa6ad7a2f4fdc8fbbf9432adb0aa3e04ce91490ccca08311bdf590bb230`.

> **Lưu ý trước khi gửi:** kích thước/hash/README/product notes trên đây khớp commit mới nhất (`c4ebd49`, code/APK Language compact, 2026-12-25) nên `raw/main/dist/habitflow-debug.apk` có hash `2d338aa6…`. Chỉ còn chờ PO xác nhận họ tên/SĐT, publish lại Remote Config 38 key, email Google evaluator (cấp Firebase Viewer) + duyệt nội dung email.

### Bản tiếng Việt

```text
Kính gửi Anh/Chị MIDAS Studio,

Em gửi bài test vị trí Android Engineer của mình cho dự án HabitFlow.

• Họ và tên: <Họ và tên>
• Điện thoại (tùy chọn): <Số điện thoại>
• GitHub repo: https://github.com/hoangxuantien0511-dot/midas-habitflow
• APK (debug): https://github.com/hoangxuantien0511-dot/midas-habitflow/raw/main/dist/habitflow-debug.apk
  SHA-256: 2d338aa6ad7a2f4fdc8fbbf9432adb0aa3e04ce91490ccca08311bdf590bb230
• Firebase project (quyền xem cho evaluator): habitflow-4c968
  <Nếu đã cấp Firebase Viewer, ghi rõ email evaluator được mời; nếu chưa, ghi rõ đang chờ email evaluator>
• Tài liệu: README.md (build & test), docs/PRODUCT_NOTES.md (ý tưởng, tính năng,
  monetization, A/B testing & monitoring), docs/PROGRESS.md (nhật ký & bằng chứng kiểm chứng),
  docs/FIREBASE_SETUP.md (cấu hình Firebase & 38 key Remote Config)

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
  8 vị trí quảng cáo (launch interstitial trên splash, in-app interstitial khi đóng paywall
  không mua, app open, rewarded +1 habit slot/ngày, native collapsible Home, native
  Language 1/2, native full-screen giữa onboarding bước 2→3, anchored banner Habit detail),
  gap gate 3 chiều, router đa mạng AdMob + Unity (Unity bỏ qua an toàn nếu chưa có game ID),
  mock paywall HabitFlow Pro (Weekly $4.99, Annual $29.99; không dùng Google Play Billing,
  ghi rõ "Demo only. No payment or subscription.").
- Firebase Remote Config + Analytics thật: project habitflow-4c968, 38 Remote Config keys
  bật/tắt từng vị trí ads/paywall/giới hạn/experiment (Console đã publish 30 key cũ; 8 key
  mới cho placement mở rộng đang chờ publish lại), 41 analytics events; khi thiếu
  google-services.json app tự chạy dev fallback với local/default flags (không giả lập
  Firebase).

Kiểm chứng trên bản nộp (build sạch 2026-12-25, placement mở rộng + Settings redesign + fix validator):
- Unit tests: 231 pass; Instrumented tests (Room, migration 1→2, DataStore, Compose UI
  flow chính): 13 pass trên emulator Pixel_4 API 37; lint: 0 error (7 warning + 2 hint).
  Clone sạch không google-services.json vẫn build được (đã kiểm chứng ở commit 2026-12-24, 227 unit pass).
- Manual trên emulator: timezone Honolulu ↔ Kiritimati (streak không mất/không cộng
  trùng), offline/airplane, dark/light, font 200%, cold launch ×10, process death,
  rotation, 20 habit, accessibility (touch target ≥48dp), reset demo; reminder: notification
  đúng giờ, bỏ qua khi đã check-in, tap mở Habit detail, kill process/reboot vẫn hoạt động,
  đổi timezone reschedule đúng, tiếng Việt localize; ads Giai đoạn A/B/C + placement mới
  (Language native 1/2, onboarding full-screen, Habit Detail banner) với AdMob test ads.
- Firebase thật: app log remote_config_fetched success=true source=firebase; Firebase
  Analytics SDK khởi tạo (App measurement initialized) và gửi event qua
  Firebase.analytics cùng logcat; Settings hiện Firebase: Configured và nút Refresh
  remote config báo "Remote config refreshed from Firebase.".

Lưu ý trung thực:
- AdMob đang dùng test ID công khai theo đề bài (chưa có ID production); popup AdMob
  Native Validator (chỉ test ad) đã tắt để không che nút Start now trên Language screen.
- Paywall là bản mock theo đề bài, không phát sinh giao dịch thật.
- Firebase thật đã kiểm chứng Remote Config fetch/activate và Analytics SDK khởi tạo trên
  emulator; chưa xem event realtime trên DebugView và chưa đổi thử flag trên Console để
  quan sát giá trị mới (đã ghi rõ trong docs/PROGRESS.md §28.3, §31.3). 8 Remote Config
  key mới của placement mở rộng chưa publish lên Console (đang dùng default local).
  Evaluator cần quyền Firebase Viewer trên project habitflow-4c968 để xem Analytics/Remote
  Config trực tiếp.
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
• Debug APK: https://github.com/hoangxuantien0511-dot/midas-habitflow/raw/main/dist/habitflow-debug.apk
  SHA-256: 2d338aa6ad7a2f4fdc8fbbf9432adb0aa3e04ce91490ccca08311bdf590bb230
• Firebase project (evaluator read access): habitflow-4c968
  <If Firebase Viewer access is granted, state the invited evaluator email; otherwise state pending>
• Docs: README.md (build & test), docs/PRODUCT_NOTES.md (idea, features, monetization,
  A/B testing & monitoring), docs/PROGRESS.md (decisions & verified evidence),
  docs/FIREBASE_SETUP.md (Firebase setup & 38 Remote Config keys)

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
  8 ad placements (launch interstitial on splash, in-app interstitial after closing
  paywall without purchase, app open, rewarded +1 habit slot/day, native collapsible
  Home, native Language 1/2, native full-screen between onboarding steps 2→3, anchored
  Habit Detail banner), 3-way gap gate, multi-network router AdMob + Unity (Unity safely
  skipped when no game ID), mock HabitFlow Pro paywall (Weekly $4.99, Annual $29.99; no
  Google Play Billing, "Demo only. No payment or subscription.").
- Real Firebase Remote Config + Analytics: project habitflow-4c968, 38 Remote Config keys
  to toggle each ad placement/paywall/limits/experiments (30 keys published on Console;
  8 new placement keys pending re-publish), 41 analytics events; without
  google-services.json the app runs a dev fallback with local/default flags (Firebase
  is never simulated).

Verified on the submitted build (clean build 2026-12-25, new placements + Settings redesign + validator fix):
- 231 unit tests pass; 13 instrumented tests pass on Pixel_4 API 37 (Room, migration
  1→2, DataStore, main Compose UI flow); lint 0 errors / 7 warnings (+2 hints). A clean
  clone without google-services.json still builds and passes 227 unit tests at the
  2026-12-24 commit (dev fallback).
- Manual matrix on emulator: timezone travel (Honolulu ↔ Kiritimati), offline, dark/light,
  font 200%, cold launch ×10, process death, rotation, 20 habits, accessibility ≥48dp;
  reminders (on-time notification, skip after check-in, tap opens habit detail, survives
  process kill/reboot, timezone reschedule, Vietnamese localization); ads Phases A/B/C
  plus new placements (Language native 1/2, onboarding full-screen, Habit Detail banner)
  with AdMob test ads.
- Real Firebase: app logs remote_config_fetched success=true source=firebase; Firebase
  Analytics SDK initialized (App measurement initialized) and events sent via
  Firebase.analytics + logcat; Settings shows Firebase: Configured and Refresh remote
  config reports "Remote config refreshed from Firebase.".

Honest notes:
- AdMob test IDs are used as required by the brief (no production IDs yet); the AdMob
  Native Validator popup (test ads only) was disabled so it no longer covers the
  Start now button on the Language screen.
- The paywall is a mock as required (no real transactions).
- Real Firebase verified for Remote Config fetch/activate and Analytics SDK
  initialization on emulator; realtime DebugView events and changing a Console flag to
  observe the new value were not visually confirmed (see docs/PROGRESS.md §28.3, §31.3).
  The 8 new Remote Config keys for the new placements have not been published on Console
  yet (app uses local defaults). Evaluator needs Firebase Viewer access on project
  habitflow-4c968 to inspect Analytics/Remote Config directly.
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
- [x] Đã push commit 2026-12-25 + verify `origin/main` + `dist/habitflow-debug.apk.sha256` khớp hash mới (placement mở rộng: `ac55186b…`; Language compact: `2d338aa6…`, commit `c3c0b2e` + `c4ebd49`; docs `b1df10a` push 2026-12-29, remote `b1df10a07c51ac816756d328e0530e253acbb805`, 233 file sạch)
- [ ] Đã publish lại Remote Config 38 key trên Firebase Console
- [ ] Đã cấp Firebase Viewer cho evaluator + đã ghi rõ trong email
- [ ] Đã gửi email + lưu bằng chứng
- [x] Đã cập nhật PROGRESS/IMPLEMENTATION_PLAN/AGENTS/SUBMISSION/README/ADS_PLAN (link repo + trạng thái push; bổ sung tiếp khi cấp Firebase Viewer và gửi email)

## 7. Guardrails

- Không push, tạo repo, đổi quyền Firebase hay gửi email khi chưa có phê duyệt rõ ràng của PO.
- Không commit hoặc dán vào repo: `google-services.json` thật, keystore, `.env`, token, họ tên/số điện thoại/email cá nhân. API key trong APK là client config công khai theo thiết kế Firebase; không dán giá trị key vào tài liệu/chat/log.
- Không đưa tuyên bố "đã kiểm chứng" cho Firebase DebugView, Unity fill hay thiết bị thật nếu chưa chạy thực tế.
