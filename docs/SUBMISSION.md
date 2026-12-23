# Submission — Checklist push GitHub, Firebase access & Email nộp bài

Ngày chuẩn bị: 2026-12-23 · Deadline nộp: **12h00 ngày 26/12/2026** · Nguồn: `.qoder/skills/release/SKILL.md`, `docs/REQUIREMENTS.md` (R14–R16), PDF đề bài.

> **Trạng thái:** đây là tài liệu chuẩn bị. **Chưa push GitHub, chưa tạo repo, chưa cấp quyền Firebase, chưa gửi email.** Chỉ thực hiện các bước dưới đây sau khi PO phê duyệt rõ ràng (P5.4) và cung cấp các thông tin còn thiếu ở §1.

## 1. Thông tin còn thiếu — PO điền trước khi thực hiện

| # | Thông tin | Gợi ý / mặc định | Giá trị PO xác nhận |
|---|---|---|---|
| 1 | Họ và tên đầy đủ (cho subject email) | — (không lưu vào repo) | |
| 2 | Số điện thoại liên hệ (tùy chọn, ghi trong email) | — | |
| 3 | Tài khoản GitHub dùng để push | `hoangxuantien0511-dot` (`gh` đã đăng nhập) | |
| 4 | Tên repo | `midas-habitflow` hoặc `habitflow-android` | |
| 5 | Repo public hay private | **Public** dễ cho evaluator xem; nếu private cần thêm collaborator | |
| 6 | Nếu private: GitHub username/email evaluator để add collaborator | — | |
| 7 | Email người nhận nộp bài | `hr@midasstudio.app` (theo skill `release`) | |
| 8 | Có gắn APK trực tiếp vào email không (ngoài link repo)? | Có — file ~18.7 MiB, dưới giới hạn thường 25 MB | |
| 9 | Firebase project + `google-services.json`: có cung cấp trước khi nộp không? | Nếu không: nộp bản dev fallback và ghi rõ trong email | |
| 10 | Email evaluator để cấp quyền **Viewer** trên Firebase Console | — | |

## 2. Checklist trước khi push (chạy trong phiên, trên cây code cuối)

```bash
cd /d/MIDAS-HabitFlow

# 1) Trạng thái sạch (chỉ còn factory/ untracked có sẵn — KHÔNG commit)
git status --short
# mong đợi: ?? factory/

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

# 6) Nếu code/docs đã đổi từ lần build cuối → build sạch lại rồi cập nhật dist/ + checksum
./gradlew --stop && ./gradlew clean assembleDebug testDebugUnitTest lintDebug
cp app/build/outputs/apk/debug/app-debug.apk dist/habitflow-debug.apk
(cd dist && sha256sum habitflow-debug.apk > habitflow-debug.apk.sha256)
# rồi commit lại dist/ nếu checksum thay đổi

# 7) Số liệu hiện tại (2026-12-23): unit 113 pass, connected 9 pass, lint 0 error/32 warning
```

- [x] Build sạch từ `clean` xanh — 2026-12-23
- [x] `testDebugUnitTest` 113 pass / 0 failed — 2026-12-23
- [x] `connectedDebugAndroidTest` 9 pass / 0 failed (Pixel_4 API 37) — 2026-12-23
- [x] `lintDebug` 0 error / 32 warning — 2026-12-23
- [x] `dist/habitflow-debug.apk` + `.sha256` khớp — 2026-12-23
- [x] Cài đặt + cold launch smoke OK (onboarding hiển thị, không crash) — 2026-12-23
- [x] Secret scan sạch — 2026-12-23
- [ ] Secret scan + `git status` chạy lại ngay trước khi push (bắt buộc)

## 3. Các bước push GitHub (chỉ sau khi PO duyệt P5.4)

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

- [ ] PO duyệt P5.4 (repo, public/private, tài khoản, nội dung email)
- [ ] `gh auth status` đúng tài khoản
- [ ] `gh repo create ... --push` thành công, nhánh `main` xuất hiện trên remote
- [ ] Clone sạch lại kiểm tra: không secret, checksum APK OK, README + `docs/PRODUCT_NOTES.md` + `dist/` hiển thị
- [ ] Ghi link repo thật vào email (thay `<REPO_URL>`)

## 4. Firebase access cho evaluator (PO thực hiện trên Firebase Console)

Hiện repo **không có `google-services.json`**; app chạy dev fallback (local/default flags + logcat analytics). Khi PO có Firebase project thật:

1. **Tạo/chọn Firebase project** → thêm Android app với package `com.midas.habitflow` (tên hiển thị `HabitFlow`); thêm SHA-1 debug nếu dùng Google Sign-In (không cần cho MVP này).
2. **Remote Config:** thêm 18 tham số trong `docs/ANALYTICS.md` §Remote Config catalog (đối chiếu `res/xml/remote_config_defaults.xml` và `RemoteConfigFlags.defaultsMap()`); Publish changes.
3. **Analytics:** bật Google Analytics; (tùy chọn) bật DebugView để xem event realtime.
4. **Cấp quyền View cho evaluator:** Firebase Console → Project settings → Users and permissions → Add user → nhập email evaluator → chọn role **Viewer** (hoặc Firebase Analytics Viewer nếu chỉ cần xem Analytics/Remote Config). PO là người thực hiện việc này; không lưu email evaluator vào repo.
5. **`google-services.json`:** tải từ Firebase Console, gửi/đặt riêng tại `app/google-services.json` (đã gitignore — **không commit**). Rebuild: `./gradlew assembleDebug`; kiểm tra `BuildConfig.FIREBASE_ENABLED == true`, Settings hiển thị "Firebase connected", log event thật trong DebugView.
6. **Nếu không kịp cấp Firebase trước deadline:** nộp bản dev fallback hiện tại và ghi rõ trong email là app dùng local/default flags khi chưa có `google-services.json`; evaluator có thể cấp file sau để bật Firebase thật theo hướng dẫn ở `README.md`.

- [ ] (Nếu PO cung cấp) đặt `app/google-services.json` cục bộ, rebuild, kiểm chứng `FIREBASE_ENABLED=true` + Remote Config fetch/activate + event trên Firebase DebugView
- [ ] (Nếu không) ghi rõ trong email mục "Firebase note"
- [ ] PO xác nhận đã gửi lời mời Viewer cho evaluator (hoặc ghi rõ chưa có)

## 5. Email nộp bài — draft

- **To:** `hr@midasstudio.app` (xác nhận lại với PO)
- **Subject:** `[Android Engineer Test - <Họ và tên>]`
- **Attachments:** `dist/habitflow-debug.apk` (nếu PO chọn gắn trực tiếp) — 19,562,993 bytes, SHA-256 `cbf19cb1f5ab39eef45284071c1e528f6a09720fb7e16be1f262378c1663f94c`.

### Bản tiếng Việt

```text
Kính gửi Anh/Chị MIDAS Studio,

Em gửi bài test vị trí Android Engineer của mình cho dự án HabitFlow.

• Họ và tên: <Họ và tên>
• Điện thoại (tùy chọn): <Số điện thoại>
• GitHub repo: <REPO_URL>
• APK (debug): <REPO_URL>/raw/main/dist/habitflow-debug.apk (đính kèm nếu có)
  SHA-256: cbf19cb1f5ab39eef45284071c1e528f6a09720fb7e16be1f262378c1663f94c
• Tài liệu: README.md (build & test), docs/PRODUCT_NOTES.md (ý tưởng, tính năng,
  monetization, A/B testing & monitoring), docs/PROGRESS.md (nhật ký & bằng chứng kiểm chứng)

Tóm tắt sản phẩm:
- HabitFlow — habit tracker cho người dùng Mỹ 18–30 tuổi: onboarding 3 bước, tạo habit,
  check-in/undo hằng ngày, streak đúng theo timezone người dùng kể cả khi bay sang
  timezone khác, habit detail, insights, settings.
- Stack: Kotlin, Jetpack Compose + Material 3, MVVM + Clean Architecture, Hilt, Room,
  DataStore, Coroutines/Flow/StateFlow.
- Monetization: GMA Next-Gen SDK 1.7.0 + Preloading API (AdMob test ID), interstitial
  khi cold launch có timeout/skip rules, router đa mạng AdMob + Unity (Unity bỏ qua an
  toàn nếu chưa có game ID), mock paywall HabitFlow Pro (Weekly $4.99, Annual $29.99;
  không dùng Google Play Billing, ghi rõ "Demo only. No payment or subscription.").
- Firebase Remote Config + Analytics: đủ 18 Remote Config keys và event taxonomy;
  khi chưa có google-services.json app tự chạy dev fallback với local/default flags
  (không giả lập Firebase).

Kiểm chứng trên bản nộp (build sạch 2026-12-23):
- Unit tests: 113 pass; Instrumented tests (Room, DataStore, Compose UI flow chính):
  9 pass trên emulator Pixel_4 API 37; lint: 0 error (32 warning chủ yếu gợi ý version).
- Manual trên emulator: timezone Honolulu ↔ Kiritimati (streak không mất/không cộng
  trùng), offline/airplane, dark/light, font 200%, cold launch ×10 (1689–1886ms),
  process death, rotation, 20 habit, accessibility (touch target ≥48dp), reset demo.

Lưu ý trung thực:
- AdMob đang dùng test ID công khai theo đề bài (chưa có ID production).
- Paywall là bản mock theo đề bài, không phát sinh giao dịch thật.
- Firebase thật (Remote Config/Analytics) chưa được kiểm chứng trong build này vì chưa
  có google-services.json; khi có file đặt tại app/google-services.json app sẽ tự bật
  Firebase. <Nếu PO đã cấp quyền Firebase Viewer, ghi rõ email/tài khoản evaluator ở đây>
- Unity Ads fill thật/mediation cần game ID và tài khoản ad network thật; router đã có
  unit test và sẵn sàng cấu hình qua Remote Config.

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
• GitHub repo: <REPO_URL>
• Debug APK: <REPO_URL>/raw/main/dist/habitflow-debug.apk (attached if applicable)
  SHA-256: cbf19cb1f5ab39eef45284071c1e528f6a09720fb7e16be1f262378c1663f94c
• Docs: README.md (build & test), docs/PRODUCT_NOTES.md (idea, features, monetization,
  A/B testing & monitoring), docs/PROGRESS.md (decisions & verified evidence)

Summary:
- HabitFlow — habit tracker for US users aged 18–30: 3-step onboarding, create habit,
  daily check-in/undo, timezone-correct streak including when flying across timezones,
  habit detail, insights, settings.
- Stack: Kotlin, Jetpack Compose + Material 3, MVVM + Clean Architecture, Hilt, Room,
  DataStore, Coroutines/Flow/StateFlow.
- Monetization: GMA Next-Gen SDK 1.7.0 + Preloading API (AdMob test ID), cold-launch
  interstitial with timeout/skip rules, multi-network router AdMob + Unity (Unity skipped
  safely when no game ID), mock HabitFlow Pro paywall (Weekly $4.99, Annual $29.99, no
  Google Play Billing, "Demo only. No payment or subscription.").
- Firebase Remote Config + Analytics: 18 Remote Config keys and full event taxonomy;
  without google-services.json the app runs a dev fallback with local/default flags
  (Firebase is never simulated).
- Verified on the submitted build (clean build 2026-12-23): 113 unit tests, 9 instrumented
  tests on Pixel_4 API 37 (Room, DataStore, main Compose UI flow), lint 0 errors; manual
  matrix covers timezone travel (Honolulu ↔ Kiritimati), offline, dark/light, font 200%,
  cold launch ×10 (1689–1886ms), process death, rotation, 20 habits, accessibility ≥48dp.

Honest notes:
- AdMob test IDs are used as required by the brief (no production IDs yet).
- The paywall is a mock as required (no real transactions).
- Real Firebase Remote Config/Analytics was not verified in this build because there is no
  google-services.json; placing the file at app/google-services.json enables Firebase
  automatically. <If Firebase Viewer access is granted, state evaluator account here>
- Real Unity Ads fill/mediation requires a game ID and real ad network accounts; the
  router is unit-tested and configurable via Remote Config.

Thank you for your time and consideration.

Best regards,
<Full Name>
<Phone / email>
```

## 6. Sau khi gửi — bằng chứng & lưu trữ

- Chụp/ảnh màn hình email đã gửi hoặc lưu `Message-ID` + thời điểm gửi (không lưu vào repo nếu chứa thông tin cá nhân; ghi vào `docs/PROGRESS.md` §15.4 dạng tóm tắt không có PII).
- Cập nhật `docs/PROGRESS.md` §15.4: thời điểm push, link repo, commit hash trên remote, thời điểm gửi email, trạng thái Firebase access.
- Đánh dấu `P5.4` trong `docs/IMPLEMENTATION_PLAN.md` và dòng Phase 5 trong `AGENTS.md` §10.
- Kiểm tra deadline: gửi xong **trước 12h00 ngày 26/12/2026**, nên gửi sớm trong ngày 25/12 để có buffer.

- [ ] Đã push + verify repo sạch
- [ ] (Nếu có) Firebase Viewer đã cấp + đã ghi rõ trong email
- [ ] Đã gửi email + lưu bằng chứng
- [ ] Đã cập nhật PROGRESS/IMPLEMENTATION_PLAN/AGENTS

## 7. Guardrails

- Không push, tạo repo, đổi quyền Firebase hay gửi email khi chưa có phê duyệt rõ ràng của PO.
- Không commit hoặc dán vào repo: `google-services.json`, keystore, `.env`, token, họ tên/số điện thoại/email cá nhân.
- Không đưa tuyên bố "đã kiểm chứng" cho Firebase thật, Unity fill hay thiết bị thật nếu chưa chạy thực tế.
