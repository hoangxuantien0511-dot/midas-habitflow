---
name: qa-testing
description: Lập kế hoạch và thực thi kiểm thử HabitFlow: unit test timezone/streak, integration, UI Compose, test ads/paywall/Remote Config, manual matrix và exit criteria trung thực.
---

# QA & Testing

## Nhiệm vụ

Chứng minh sản phẩm đáp ứng đề bài bằng bằng chứng thực tế; phát hiện lỗi sớm, đặc biệt ở streak timezone và ads/paywall.

## Quy trình

1. **Đọc nguồn:** `docs/REQUIREMENTS.md`, `docs/TEST_PLAN.md`, `docs/TIMEZONE_STRATEGY.md`, `docs/PRD.md`, `docs/MONETIZATION.md`, `docs/ANALYTICS.md`.
2. **Lập/chốt test matrix:** map từng yêu cầu → test case → loại test (unit/integration/UI/manual) → trạng thái.
3. **Unit test bắt buộc:**
   - Streak: check-in hôm nay, hôm qua, đứt streak, bay đông qua đổi ngày, bay tây lặp ngày, DST, undo, idempotent, nhiều habit, offline lâu.
   - Domain/use case: giới hạn habit free, mock entitlement, paywall trigger.
   - ViewModel: state loading/empty/error/success.
4. **Integration test:** Room DAO + repository (in-memory DB), DataStore clock/entitlement, mapping.
5. **UI test:** onboarding, tạo habit, check-in/undo, streak hiển thị, paywall mock, settings; test accessibility cơ bản.
6. **Manual/device test:** emulator `Pixel_4` (API 37, Play Store) và thiết bị thật nếu có; đổi timezone/múi giờ, bật/tắt mạng, xoay màn hình, dark mode, font scale, cold launch ad.
7. **Ads/Firebase test:** dùng test ad IDs; xác nhận interstitial xuất hiện khi mở app (hoặc fallback an toàn); bật/tắt bằng Remote Config/default; kiểm tra mock paywall không gọi billing.
8. **Báo cáo:** ghi command, kết quả pass/fail, log/screenshot evidence vào `docs/PROGRESS.md` hoặc thư mục evidence; không che giấu fail.

## Guardrails

- Không đánh dấu pass nếu chưa chạy; không xóa test fail để build xanh.
- Không dùng ad unit production hoặc billing thật khi test.
- Test timezone phải inject `Clock`/`ZoneId`, không phụ thuộc giờ máy thực.
- Bug nghiêm trọng (crash, mất streak, treo launch do ad) chặn release.

## Đầu ra

- `docs/TEST_PLAN.md` cập nhật + test code.
- Báo cáo test với bằng chứng và danh sách bug còn mở.
- Đề xuất pass/fail cho quality gate.
