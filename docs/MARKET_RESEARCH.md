# Market Research — Habit Tracker (US, 18–30)

> **Mức độ chắc chắn:** đây là desk research định tính phục vụ ra quyết định sản phẩm trong 3 ngày. Không có dữ liệu trả phí (Sensor Tower, data.ai, Similarweb...) trong workspace; mọi con số thị trường/doanh thu bên dưới là **giả thuyết cần kiểm chứng**, không phải số liệu công bố. Trước khi trích dẫn ra ngoài, cần kiểm tra lại nguồn công khai.

## 1. Bối cảnh thị trường

- Habit tracking là danh mục trưởng thành trên App Store/Google Play, cạnh tranh bằng **onboarding, thẩm mỹ, cơ chế streak và paywall** hơn là tính năng.
- Nhóm 18–30 tuổi khám phá app qua **TikTok/Instagram Reels**; quyết định tải phụ thuộc creative và độ đơn giản của lần mở đầu tiên.
- Xu hướng liên quan: "small habits"/"atomic habits", "digital minimalism", "that girl routine", "low-guilt productivity", "self-care app" (Finch), "gamified habit" (Habitica). Các xu hướng này lặp lại theo mùa (đầu năm, đầu học kỳ) — cần kiểm chứng bằng TikTok Creative Center/Google Trends trước khi đặt ngân sách.

## 2. Bản đồ đối thủ (desk research)

| App | Định vị | Điểm mạnh đáng học | Điểm yếu/khoảng trống cho HabitFlow |
|---|---|---|---|
| **Streaks** | Tracker tối giản, trả phí một lần, Apple ecosystem | Rất gọn, tập trung streak, không quảng cáo | Ít cá tính trẻ, không tối ưu cho UA TikTok; ít yếu tố "reward" cảm xúc |
| **Habitica** | RPG gamification | Cộng đồng, động lực game hóa mạnh | Phức tạp với người mới; không phù hợp người muốn nhanh gọn |
| **Finch** | Self-care pet, nuôi thú cưng bằng thói quen | Cảm xúc tích cực, giữ chân tốt, thẩm mỹ dễ thương | Nội dung nhiều, có thể "nặng" với người chỉ muốn tracker; monetization qua subscription/coins |
| **Fabulous** | Coaching routine/thói quen theo chương trình | Hình ảnh đẹp, storytelling | Onboarding dài, nhiều bước, dễ rơi; giá cao |
| **Atoms** | "Tiny habits", tối giản | Thông điệp nhỏ-gọn, UI sạch | Ít tính năng xã hội/insight sâu; ít hiện diện trên Android |
| **Done** | Tracker đa mục tiêu, linh hoạt | Tùy biến tốt, hỗ trợ nhiều kiểu thói quen | UI truyền thống, ít "wow" với nhóm trẻ |
| **Way of Life** | Theo dõi thói quen xấu/tốt | Lịch sử màu rõ ràng | Giao diện cũ, không tập trung vào cảm xúc/streak trẻ trung |

**Kết luận cạnh tranh:** khoảng trống phù hợp là **tracker cực nhanh, thẩm mỹ "warm minimal" trẻ trung, streak đáng tin cậy (kể cả du lịch), không phán xét, monetization nhẹ nhàng**. Không cố thắng Habitica/Finch ở chiều sâu nội dung.

## 3. Insight người dùng 18–30 (giả thuyết cần phỏng vấn)

1. **"Tôi muốn cảm thấy mình đang tiến bộ, không phải bị quản lý."** → UI không dùng màu đỏ/báo lỗi khi miss; copy tích cực; streak có thể cứu (P1) thay vì trừng phạt.
2. **"Setup lâu là tôi thoát."** → onboarding ≤ 3 bước, gợi ý habit phổ biến, có thể bỏ qua.
3. **"Streak của tôi bị mất khi đi du lịch/đổi múi giờ."** → điểm khác biệt kỹ thuật có thể dùng làm hook creative và tính năng đáng tin cậy.
4. **"Quảng cáo xen ngang lúc tôi đang cố làm việc thì tôi xóa app."** → interstitial chỉ ở launch (không chen giữa check-in), có frequency cap, Pro bỏ quảng cáo.
5. **"Tôi ghét đăng ký tài khoản trước khi thử."** → local-first, không bắt login.
6. **"Tôi thích thứ gì đó để khoe/check-in nhanh."** → 7-day strip đẹp, chia sẻ streak (P1) nếu còn thời gian.

## 4. Phân tích monetization của đối thủ (định tính)

- **Streaks:** trả phí một lần (premium app), không ads — chứng minh người dùng trả tiền cho sự tối giản, nhưng không có doanh thu IAA.
- **Finch:** subscription + tiền ảo; tập trung vào cảm xúc và nội dung liên tục.
- **Habitica:** subscription + mua vật phẩm; cần cộng đồng lớn.
- **Fabulous:** subscription coaching, giá cao, onboarding dài.
- **HabitFlow:** hybrid IAA + IAP phù hợp với yêu cầu đề bài và kênh UA TikTok: free đủ tốt để giữ user, ads tài trợ hạ tầng, Pro giá thấp–trung bình để bỏ ads + mở khóa giới hạn/insight.

**Giả thuyết giá (cần test):** annual $29.99 (highlight, ~$2.50/tháng) / weekly $4.99 / lifetime optional $59.99; không dùng billing thật trong bài test.

## 5. Kênh & creative (TikTok UA)

- **Format:** 9:16, 9–21 giây, hook 1–2 giây đầu, caption lớn, nhịp nhanh.
- **Hook đề xuất:** "I stopped breaking my streak when I fly", "3 tiny habits for people who hate routines", "POV: your streak survives the timezone change", "I replaced doomscrolling with 3 taps".
- **Landing:** store listing nhấn mạnh "2-minute setup", "no account needed", "streak that travels with you".
- **Đo lường:** UTM/creative ID không cần backend; dùng install referrer (P1) hoặc ít nhất theo dõi funnel trong app. Trong phạm vi bài test, ghi rõ giới hạn attribution.

## 6. Điều cần kiểm chứng trước khi scale

| Giả định | Cách kiểm chứng | Tiêu chí xác nhận |
|---|---|---|
| Người dùng thích onboarding ≤ 3 bước | A/B onboarding ngắn vs dài | Completion rate cao hơn, không giảm D1 |
| Streak du lịch là điểm bán hàng | Creative test + retention của nhóm dùng tính năng | CTR/CVR cao hơn; phỏng vấn 5–8 user |
| Annual-first paywall chuyển đổi tốt hơn weekly-first | Remote Config A/B | Mock purchase rate cao hơn, refund/không áp dụng |
| Interstitial launch không làm giảm activation | A/B bật/tắt launch interstitial | Onboarding complete/D1 không giảm quá ngưỡng |
| Giá $29.99/năm phù hợp | Khảo sát + thử price points | Mock conversion và willingness-to-pay |

## 7. Hạn chế của nghiên cứu này

- Không có phỏng vấn người dùng thật, không có dữ liệu tải/cài đặt/doanh thu theo khu vực.
- Thông tin đối thủ có thể thay đổi theo thời gian; cần kiểm tra lại trên store trước khi dùng trong tài liệu chính thức.
- Cần bổ sung: review app store gần đây của đối thủ, TikTok creative center, Google Trends, khảo sát 5–10 người thuộc nhóm 18–30.
