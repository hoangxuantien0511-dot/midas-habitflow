---
name: release
description: Chuẩn bị bản nộp HabitFlow: APK, README build, product notes, kiểm tra secret, GitHub repo và quyền View Firebase; chỉ thực hiện bước công khai khi Product Owner phê duyệt.
---

# Release

## Nhiệm vụ

Đóng gói và bàn giao sản phẩm đúng yêu cầu đề bài, đủ bằng chứng, an toàn và có thể tái lập.

## Quy trình

1. **Đọc nguồn:** `README.md`, `docs/REQUIREMENTS.md`, `docs/TEST_PLAN.md`, `docs/PROGRESS.md`, PDF đề bài.
2. **Kiểm tra trước release:**
   - Build sạch từ trạng thái hiện tại: `./gradlew clean assembleDebug` (và `assembleRelease` nếu cấu hình signing an toàn; không commit keystore).
   - Unit/integration/UI tests đã chạy và pass (hoặc ghi rõ giới hạn).
   - Manual smoke test trên emulator/device: onboarding, tạo habit, check-in, streak, paywall mock, ads test, bật/tắt Remote Config defaults.
   - Kiểm tra không có secret/build artifact/log bị track; `git status` sạch sau commit.
3. **Đóng gói APK:** copy APK vào `dist/` với tên rõ ràng (ví dụ `dist/habitflow-debug.apk`); ghi checksum và kích thước; đảm bảo APK không chứa `google-services.json`/secret ngoài ý muốn.
4. **README:** hướng dẫn build chính xác (JDK 17, SDK, lệnh Gradle), cách cấu hình Firebase tùy chọn, kiến trúc tóm tắt, tính năng, giới hạn đã biết.
5. **Product notes:** tài liệu ngắn gọn về ý tưởng, feature list, monetization, A/B testing/monitoring plan (có thể dùng các docs hiện có + bản tóm tắt trong README/`docs/PRODUCT_NOTES.md` nếu cần).
6. **GitHub & Firebase access (chỉ sau khi PO duyệt):**
   - Tạo/push repo theo hướng dẫn của PO; kiểm tra repo không chứa secret.
   - Hướng dẫn PO cấp quyền Viewer cho evaluator trên Firebase project và đảm bảo `google-services.json` thật được cung cấp riêng cho build/attest.
7. **Nộp bài (sau khi PO duyệt):** email `hr@midasstudio.app`, subject `[Android Engineer Test - Họ và tên]`, kèm link repo/APK/ghi chú; lưu lại bằng chứng đã gửi.

## Guardrails

- Không push/public repo, không gửi email, không thay đổi quyền Firebase khi chưa có phê duyệt rõ ràng của PO.
- Không đưa ra tuyên bố "pass" cho bước chưa chạy.
- Không commit keystore/secret; nếu cần release signing, dùng biến môi trường/keystore riêng ngoài repo.

## Đầu ra

- APK trong `dist/`, checksum.
- README + product notes hoàn chỉnh.
- Checklist release đã tick kèm bằng chứng; báo cáo bàn giao cho PO.
