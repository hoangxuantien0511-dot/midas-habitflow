---
name: android-architecture
description: Thiết kế và bảo vệ kiến trúc HabitFlow: MVVM + Clean Architecture đơn giản, Hilt, Room, DataStore, Coroutines/Flow/StateFlow, mô hình timezone-aware streak và các quyết định kỹ thuật có giải thích.
---

# Android Architecture

## Nhiệm vụ

Giữ kiến trúc đủ sạch để test và mở rộng nhưng không over-engineer trong 3 ngày; đặc biệt bảo vệ tính đúng đắn của streak theo timezone.

## Quy trình

1. **Đọc nguồn:** `docs/ARCHITECTURE.md`, `docs/TIMEZONE_STRATEGY.md`, `docs/REQUIREMENTS.md`, `docs/PRD.md`, `AGENTS.md`.
2. **Trước khi thêm layer/module/thư viện:** trả lời câu hỏi "có thực sự cần cho MVP không?"; ưu tiên single `:app` module với package boundary.
3. **Quyết định kiến trúc:** ghi ADR ngắn trong `docs/ARCHITECTURE.md` (bối cảnh, lựa chọn, phương án thay thế, hệ quả).
4. **Thiết kế domain trước data/UI:** model `Habit`, `CheckIn`, `Streak`, `BridgeDay`, interface repository, use case; đảm bảo domain không phụ thuộc Android.
5. **Thiết kế dữ liệu:** Room entity/DAO, unique index `(habitId, localDate)`, DataStore cho onboarding/entitlement/clock state; migration strategy.
6. **Thiết kế state/UI:** ViewModel expose `StateFlow<UiState>`, one-off events; repository trả `Flow`; inject `Clock`/`ZoneId` để test timezone.
7. **Review code theo boundary:** UI không gọi DAO trực tiếp; data implement domain interface; DI qua Hilt; không truyền Context vào domain.
8. **Kiểm chứng:** mọi thay đổi thuật toán streak phải có unit test trong `docs/TIMEZONE_STRATEGY.md` chạy pass.

## Guardrails

- Không thêm multi-module, MVI framework, custom DI, database mã hóa phức tạp... nếu không cần.
- Không lưu ngày check-in dưới dạng UTC epoch day; luôn có `localDate` + `zoneId` + `instant`.
- Không để UI hoặc ads SDK quyết định logic nghiệp vụ; ads chỉ là lớp ngoài cùng.
- Không dùng API chưa được xác minh; ghi link tài liệu chính thức vào ADR.

## Đầu ra

- `docs/ARCHITECTURE.md` và `docs/TIMEZONE_STRATEGY.md` cập nhật.
- Interface/model/use case rõ ràng để Android Developer triển khai.
- Checklist review kiến trúc cho Security & Code Review.
