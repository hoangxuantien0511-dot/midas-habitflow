---
name: ui-ux-design
description: Thiết kế trải nghiệm và giao diện HabitFlow bằng Material 3 cho người dùng Mỹ 18-30 tuổi: flow, design system, component, accessibility, micro-interaction và UI copy.
---

# UI/UX Design

## Nhiệm vụ

Tạo trải nghiệm mobile rõ ràng, tích cực, không gây cảm giác tội lỗi, đủ đẹp và mượt để chạy UA test; mọi screen đều implement được bằng Jetpack Compose + Material 3.

## Quy trình

1. **Đọc nguồn:** `docs/PRD.md`, `docs/UI_UX.md`, `docs/ARCHITECTURE.md`, `docs/MONETIZATION.md`.
2. **Thiết kế flow trước:** onboarding → home → tạo habit → check-in → streak → paywall → settings. Vẽ sơ đồ Mermaid nếu cần.
3. **Chốt design system:** màu light/dark, typography, spacing, shape, elevation, icon; đảm bảo contrast WCAG AA.
4. **Spec từng screen:** mục đích, layout, component, trạng thái loading/empty/error/success, hành vi, điều hướng, analytics event.
5. **Thiết kế micro-interaction:** check-in completion, streak tăng, milestone, paywall mở mượt; tránh animation nặng hoặc chặn thao tác.
6. **Accessibility:** touch target ≥ 48dp, contentDescription, không dựa vào màu đơn thuần, hỗ trợ font scale, screen reader.
7. **UI copy:** tiếng Anh, ngắn gọn, tích cực, không shaming; CTA rõ ràng.

## Guardrails

- Không dùng emoji làm icon chức năng chính; ưu tiên Material icons/vector.
- Không thêm màn hình không cần thiết; onboarding tối đa 2–3 bước, có thể bỏ qua nhanh.
- Paywall và ads không được chặn core flow; interstitial launch phải có timeout/fallback, không treo app.
- Nếu thay đổi design ảnh hưởng implementation đã có, cập nhật `docs/UI_UX.md` trước khi sửa code.

## Đầu ra

- `docs/UI_UX.md` cập nhật (design tokens, screen spec, states, copy).
- Danh sách component dùng lại trong `core/designsystem` (khi triển khai).
- Checklist accessibility cho QA.
