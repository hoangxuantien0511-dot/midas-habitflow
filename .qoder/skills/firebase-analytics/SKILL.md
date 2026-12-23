---
name: firebase-analytics
description: Tích hợp Firebase Remote Config và Google Analytics cho HabitFlow đúng API chính thức, định nghĩa event taxonomy, defaults và fallback dev khi không có google-services.json, không commit secret.
---

# Firebase & Analytics

## Nhiệm vụ

Cho phép bật/tắt ads, paywall và thí nghiệm từ Remote Config; ghi nhận hành vi người dùng bằng Analytics để đo funnel và A/B test; không rò rỉ dữ liệu nhạy cảm.

## Quy trình

1. **Đọc nguồn:** `docs/ANALYTICS.md`, `docs/AB_TESTING.md`, `docs/MONETIZATION.md`, tài liệu Firebase chính thức (đã ghi link trong README).
2. **Kiểm tra cấu hình:** `app/google-services.json` phải tồn tại cục bộ và **không được track** (đã gitignore). Nếu thiếu, dùng local defaults + logger nội bộ cho dev; không giả lập Firebase trong bản production.
3. **Remote Config:**
   - Định nghĩa defaults trong code/resource để app hoạt động offline ngay lần đầu.
   - `Firebase.remoteConfig`, `remoteConfigSettings { minimumFetchIntervalInSeconds = ... }` (dev thấp, production 3600/12h), `setDefaultsAsync`, `fetchAndActivate`.
   - Map sang interface `FeatureFlagRepository`; UI/domain không gọi Firebase trực tiếp.
4. **Analytics:**
   - Dùng `Firebase.analytics` + `logEvent` với `Bundle`/DSL `param(...)`.
   - Chỉ log qua interface `AnalyticsTracker`; dev dùng `LogcatAnalyticsTracker`.
   - Không log habit name, email, hay dữ liệu định danh cá nhân; dùng habit template/category hoặc ID cục bộ ẩn danh.
5. **Event taxonomy:** tuân thủ bảng trong `docs/ANALYTICS.md`; event snake_case, param snake_case, giá trị hạn chế cardinality.
6. **Kiểm chứng:** dùng `adb shell setprop log.tag.FA VERBOSE` + `adb logcat -s FA FA-SVC` (nếu có Firebase thật) hoặc Logcat của dev tracker; xác nhận event khi bật/tắt flag.
7. **A/B test:** dùng Remote Config parameter làm variant; log `experiment_exposure` một lần/user/experiment; không đổi variant giữa session.

## Guardrails

- Không commit `google-services.json`, `firebase_options`, token, service account.
- Không thêm dependency ngoài BoM đã xác minh; không dùng API/KTX lỗi thời chưa kiểm tra.
- Không gửi dữ liệu y tế/nhạy cảm; habit chỉ ở mức category/template.
- Nếu chưa có Firebase project, ghi rõ blocker và yêu cầu PO cung cấp cấu hình an toàn.

## Đầu ra

- `docs/ANALYTICS.md` cập nhật (event, param, flag, defaults).
- Implementation `FeatureFlagRepository`, `AnalyticsTracker` + flavor/dev fallback.
- Bằng chứng log event và remote flag hoạt động.
