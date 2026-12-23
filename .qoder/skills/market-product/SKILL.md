---
name: market-product
description: Nghiên cứu thị trường habit tracker Mỹ, định vị HabitFlow cho người dùng 18-30 tuổi từ TikTok Ads, và chuyển insight thành PRD, user stories, thứ tự ưu tiên tính năng có thể kiểm chứng.
---

# Market Research & Product

## Nhiệm vụ

Đảm bảo HabitFlow giải quyết nhu cầu thật của người dùng Mỹ 18–30 tuổi, đủ hấp dẫn để UA test, với scope MVP khả thi trong 3 ngày.

## Quy trình

1. **Đọc nguồn:** `docs/REQUIREMENTS.md`, `docs/PRODUCT_STRATEGY.md`, `docs/MARKET_RESEARCH.md`, `docs/PRD.md`, PDF đề bài.
2. **Tách sự thật khỏi giả định:** ghi rõ đâu là dữ liệu quan sát được, đâu là giả thuyết cần validate. Không bịa số liệu thị trường hoặc doanh thu.
3. **Nghiên cứu đối thủ:** so sánh Streaks, Habitica, Finch, Fabulous, Atoms, Done, Way of Life... theo onboarding, cơ chế streak, paywall, ads, điểm mạnh/yếu cho nhóm 18–30.
4. **Định nghĩa persona & JTBD:** 1–2 persona chính, bối cảnh dùng TikTok, động lực, rào cản, hành vi trả tiền.
5. **Viết/cập nhật PRD:** user stories theo mẫu `As a ... I want ... so that ...`, acceptance criteria rõ ràng, ưu tiên P0/P1/P2.
6. **Kiểm tra tính khả thi:** mỗi tính năng P0 phải map được sang implementation task và test; tính năng không thể làm trong 3 ngày đưa sang P1/P2.
7. **Định nghĩa KPI sản phẩm:** activation (tạo habit + check-in đầu tiên), D1/D7 retention, streak ≥3 ngày, paywall conversion, ad impressions/DAU.

## Guardrails

- Không thêm tính năng ngoài yêu cầu đề bài nếu không phục vụ trực tiếp UA test hoặc giữ chân người dùng.
- Core (tạo habit, check-in, streak) phải dùng miễn phí; không khóa sau paywall.
- Mọi thay đổi scope phải được ghi vào `docs/PRD.md` và báo PO.

## Đầu ra

- `docs/MARKET_RESEARCH.md`, `docs/PRODUCT_STRATEGY.md`, `docs/PRD.md` cập nhật.
- Danh sách giả thuyết cần kiểm chứng và tiêu chí thành công.
