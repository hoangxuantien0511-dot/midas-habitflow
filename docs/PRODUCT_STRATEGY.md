# Product Strategy — HabitFlow

## 1. Tóm tắt sản phẩm

**HabitFlow** là habit tracker "tiny wins, low-guilt" cho người Mỹ 18–30 tuổi: tạo một thói quen nhỏ, check-in mỗi ngày bằng một chạm, và thấy chuỗi ngày (streak) lớn lên mà không bị cảm giác tội lỗi hay áp lực gamification quá mức.

- **Một câu định vị:** *The habit tracker that makes keeping a tiny promise feel better than scrolling.*
- **Không phải:** ứng dụng năng suất phức tạp, RPG quản lý task, hay app "self-care" nhiều nội dung.
- **Điểm khác biệt:** cực nhanh để bắt đầu (2 phút), streak đáng tin cậy kể cả khi du lịch/đổi múi giờ, thiết kế tích cực phù hợp TikTok-native, không khóa core sau paywall.

## 2. Người dùng mục tiêu

### Persona chính — "Maya, 23, new grad"
- Ở thành phố lớn nước Mỹ, dùng TikTok/Instagram mỗi ngày, điện thoại luôn trong tay.
- Muốn "fix" nhịp sống: ngủ đủ, uống nước, đi bộ, đọc sách, giảm doomscrolling, skincare.
- Đã thử habit tracker rồi bỏ vì: quá nhiều bước setup, giao diện nặng nề, bị "shame" khi miss ngày, streak mất oan khi bay/đổi múi giờ.
- Sẵn sàng trả tiền nhỏ để bỏ quảng cáo và mở khóa thêm habit/insight nếu thấy vui và có ích.

### Persona phụ — "Jordan, 19, sinh viên"
- Tải app từ một TikTok ad ("3 habits that changed my morning").
- Thời gian chú ý ngắn: cần onboarding dưới 60 giây, ưu tiên có thể check-in ngay.
- Nhạy cảm với giá; gói annual kèm dùng thử/ưu đãi hấp dẫn hơn weekly.

## 3. Vấn đề & cơ hội

- **Vấn đề người dùng:** duy trì thói quen nhỏ khó vì thiếu phản hồi tích cực tức thì và dễ bỏ sau vài ngày.
- **Cơ hội:** TikTok cho phép phân phối creative ngắn về "small habits" với chi phí thấp; app đơn giản, đẹp, on-brand dễ chuyển đổi hơn app năng suất truyền thống.
- **Giả thuyết quan trọng:** người dùng 18–30 phản hồi tốt với **visual streak + một chạm** hơn là hệ thống điểm/phức tạp; và **streak không bị phá oan khi du lịch** là điểm nhớ/truyền miệng (cần kiểm chứng qua phỏng vấn và creative test).

## 4. Giá trị cốt lõi (P0)

1. **Bắt đầu trong 60 giây:** onboarding chọn mục tiêu + habit gợi ý, không bắt đăng ký.
2. **Một chạm mỗi ngày:** home là danh sách habit hôm nay; tap là xong.
3. **Streak đáng tin cậy:** tính theo ngày địa phương, xử lý bay đông/tây và DST đúng đắn; có best streak.
4. **Nhìn thấy tiến bộ:** vòng tiến độ ngày, dải 7 ngày, chi tiết habit với lịch sử.
5. **Monetization không chặn core:** ads nhẹ nhàng (interstitial khi mở app, có thể tắt bằng Pro), mock paywall minh bạch, Pro mở khóa giới hạn habit + insight + trải nghiệm không quảng cáo.

## 5. Không làm gì (Scope discipline)

- Không xây backend/cloud sync trong 3 ngày.
- Không làm mạng xã hội, feed, chat, hay nội dung khóa học dài.
- Không làm hệ thống điểm phức tạp, leaderboard, hay RPG.
- Không tích hợp billing thật (đề bài cho phép mock paywall).
- Không thêm nhiều màn hình trước khi core + ads + paywall + analytics chạy ổn định.

## 6. Chiến lược tăng trưởng & UA test

- **Kênh:** TikTok Ads (video ngắn 9:16), thông điệp xoay quanh "one tiny habit", "don't lose your streak when you travel", "stop doomscrolling".
- **Creative angle cần test:** (a) Before/after mood, (b) POV: streak day 30, (c) "3 habits for a 5-minute morning", (d) du lịch lệch múi giờ nhưng streak vẫn còn.
- **Landing flow:** ad → store listing → install → onboarding → first check-in. Mọi bước được instrument bằng Analytics để biết drop-off.
- **Tiêu chí sẵn sàng UA:** app không crash, core flow trọn vẹn, ads/paywall hoạt động và tắt được, event analytics đủ đo funnel, store-ready copy/asset (ở phạm vi bài test).
- **Lưu ý trung thực:** chưa có dữ liệu chiến dịch thật trong 3 ngày; mọi chỉ số mục tiêu dưới đây là giả thuyết để đo, không phải cam kết.

## 7. Chỉ số Bắc Đẩu (giả thuyết)

| Tầng | Chỉ số | Mục tiêu đề xuất để đánh giá UA test |
|---|---|---|
| Acquisition | Install → onboarding complete | ≥ 70% |
| Activation | Tạo ≥1 habit và check-in đầu tiên trong session đầu | ≥ 60% |
| Habit | Check-in ngày 1 sau cài đặt (D1) | ≥ 25–30% (giả thuyết) |
| Retention | D7 retention (mở app) | ≥ 12–15% (giả thuyết) |
| Streak | Tỷ lệ user có streak ≥ 3 ngày | ≥ 20% (giả thuyết) |
| Ads | Impressions/DAU, interstitial show rate | Theo dõi, không đặt cứng |
| Paywall | Paywall view → mock purchase | ≥ 2–5% (giả thuyết) |
| Quality | Crash-free sessions / ANR | ≥ 99% / không ANR |

## 8. Chiến lược theo phase

- **Phase 0 (xong):** chốt hướng sản phẩm, tài liệu, môi trường, AI workflow.
- **Phase 1–2:** xây core đáng tin cậy + thiết kế tích cực, tối ưu "time to first check-in".
- **Phase 3:** monetization + Firebase; đảm bảo Remote Config có thể tắt ads/paywall nếu UA test cần.
- **Phase 4:** test kỹ timezone, ads fallback, paywall state, UI thực tế trên emulator.
- **Phase 5:** đóng gói nộp bài; đề xuất thí nghiệm tiếp theo cho đội UA.

## 9. Rủi ro sản phẩm

- **Thiếu Firebase config/tài khoản ads:** giảm khả năng chứng minh Remote Config/Analytics/mạng thứ ba; xem phương án fallback trong `docs/ANALYTICS.md`, `docs/MONETIZATION.md`.
- **Scope creep:** cắt P1/P2 nếu ảnh hưởng core hoặc test.
- **Streak sai do timezone:** rủi ro cao nhất về chất lượng; ưu tiên unit test và mô hình dữ liệu tách bạch (`docs/TIMEZONE_STRATEGY.md`).
- **Interstitial làm rơi user mới:** giới hạn tần suất, timeout ngắn, chỉ show khi app thực sự mở, có thể tắt qua Remote Config; đo `onboarding_completed` trước/sau khi bật ads.
