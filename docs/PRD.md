# PRD — HabitFlow MVP

Phiên bản: 1.0 (Phase 0) · Ngày: 2026-12-23 · Chủ sản phẩm: Product Owner (MIDAS Studio test)

## 1. Mục tiêu sản phẩm

Người dùng mới tải app từ TikTok có thể **tạo habit và check-in lần đầu trong vòng 60 giây**, quay lại mỗi ngày để giữ streak, gặp quảng cáo/paywall ở mức chấp nhận được, và mọi hành vi chính được đo lường để tối ưu UA.

## 2. Persona & user stories

### P0 — Bắt buộc

| ID | User story | Acceptance criteria |
|---|---|---|
| US-01 | Là người dùng mới, tôi muốn onboarding ngắn để nhanh vào việc | ≤ 3 bước; có thể chọn mục tiêu + habit gợi ý hoặc bỏ qua; hoàn tất được trong < 30 giây; trạng thái onboarding lưu bền vững |
| US-02 | Là người dùng, tôi muốn tạo habit của riêng mình | Tạo với tên 1–40 ký tự; từ chối tên rỗng/trùng (case-insensitive); có quick picks; habit lưu Room và hiện ngay trên Home |
| US-03 | Là người dùng, tôi muốn check-in habit mỗi ngày bằng một chạm | Tap toggle trên habit row → trạng thái checked + streak cập nhật ngay; tap lần nữa để undo; không nhân đôi bản ghi khi tap nhanh/reopen |
| US-04 | Là người dùng, tôi muốn thấy chuỗi ngày hiện tại và kỷ lục | Mỗi habit hiển thị current streak và best streak; đúng sau check-in, undo, restart app |
| US-05 | Là người dùng đi du lịch, tôi muốn streak không bị phá oan khi đổi múi giờ | Streak đúng theo local date; bay đông qua ngày bị nhảy không phá streak; bay tây ngày lặp lại không mất/cộng trùng streak; có test tự động (`docs/TIMEZONE_STRATEGY.md`) |
| US-06 | Là người dùng, tôi muốn xem lịch sử của một habit | Mở chi tiết habit: calendar/tháng hoặc danh sách ngày đã check-in, current/best streak, tổng check-in, nút archive/delete |
| US-07 | Là người dùng, tôi muốn thấy tiến độ hôm nay | Home hiển thị `done / total` hôm nay, dải 7 ngày gần nhất, empty state hướng dẫn tạo habit đầu tiên |
| US-08 | Là người dùng, tôi muốn có thêm habit/insight khi nâng cấp Pro | Free giới hạn 3 habit (Remote Config `free_habit_limit`); khi vượt giới hạn hoặc bấm "Go Pro" mở paywall; mock purchase mở khóa ngay và bền vững |
| US-09 | Là người dùng, tôi muốn thấy quảng cáo không quá phiền | Interstitial hiển thị khi mở app (cold launch) theo cấu hình; có timeout/fallback; Pro tắt quảng cáo; bật/tắt qua Remote Config |
| US-10 | Là người dùng, tôi muốn quản lý dữ liệu/cài đặt | Settings: trạng thái gói, mở paywall, reset demo, thông tin privacy/terms, phiên bản app; (dev) debug flags |
| US-11 | Là Product Owner, tôi muốn bật/tắt ads & paywall từ xa | Remote Config defaults + `fetchAndActivate`; thay đổi có hiệu lực không cần build lại khi Firebase được cấu hình; khi thiếu config dùng default |
| US-12 | Là đội UA, tôi muốn đo funnel | Các event trong `docs/ANALYTICS.md` được log đúng; event không chứa PII |

### P1 — Nên có nếu còn thời gian (sau khi P0 xong và pass test)

| ID | Tính năng | Ghi chú |
|---|---|---|
| US-13 | Nhắc nhở local theo giờ | Notification hằng ngày theo habit; cần quyền POST_NOTIFICATIONS (Android 13+) |
| US-14 | Streak repair/freeze (Pro) | Cứu streak khi miss 1 ngày, giới hạn số lần/tháng; cần định nghĩa rõ với bridge ngày du lịch |
| US-15 | Chia sẻ streak card | Tạo ảnh share (P1, không backend) |
| US-16 | Habit templates phong phú | Thêm thư viện template theo mục tiêu; vẫn dùng Room local |

### P2 — Không làm trong bài test

Cloud sync/đăng nhập, widget, Wear OS, billing thật, backend attribution, localization.

## 3. Đặc tả màn hình & hành vi

### 3.1 Onboarding
- Bước 1: chào mừng + chọn mục tiêu (ví dụ: *Feel healthier*, *Focus better*, *Build a routine*, *Just exploring*).
- Bước 2: chọn habit gợi ý (multi-select chip) hoặc nhập habit riêng; chọn sẵn 1–3 habit phổ biến.
- Bước 3 (tùy chọn): lời hứa "tiny win" ngắn + CTA **Start my streak** → tạo habit đã chọn → Home.
- Có **Skip** ở mọi bước (trừ khi đã chọn habit); onboarding không hiển thị paywall cứng; có thể có soft paywall ở cuối nếu `paywall_show_onboarding_offer=true` (mặc định false cho bản test).
- Ads launch: không chen ngang onboarding lần đầu nếu làm giảm activation; xem `docs/MONETIZATION.md` §4 để biết quyết định chi tiết.

### 3.2 Home
- Header: ngày hiện tại theo timezone thiết bị (ví dụ "Tuesday, Dec 23"), tiêu đề "Today"; nút "Try Pro"/"Pro demo" nếu paywall/premium bật.
- Progress card: `done / total` habit hôm nay + câu động viên theo trạng thái.
- Dải 7 ngày gần nhất (hôm nay ở cuối) với dot đã check-in hay chưa.
- Danh sách habit: icon check-in, tên, current streak, mini 7-day strip, menu (view detail, archive/delete).
- Nút **New habit** cố định ở đáy (≥ 56dp).
- Empty state: "What's one small win?" + hướng dẫn tạo habit.
- Khi bấm check-in: animation nhẹ, cập nhật progress + streak ngay (optimistic hoặc qua Flow DB).

### 3.3 Tạo habit
- Dialog/bottom sheet: tên (≤ 40 ký tự), quick picks, (P1: icon/màu); validate rỗng/trùng; CTA Create.
- Nếu vượt `free_habit_limit` và chưa premium: hiện paywall thay vì tạo; sau mock purchase quay lại tạo được.
- Analytics: `habit_created` với `source` (`onboarding`, `quick_pick`, `custom`).

### 3.4 Chi tiết habit
- Tên, current streak, best streak, tổng check-in.
- Lịch tháng đánh dấu ngày đã check-in (theo local date đã lưu, không đổi theo timezone hiện tại); những ngày bridge du lịch có thể hiển thị mờ/chú thích "travel".
- Toggle check-in hôm nay, nút Archive (ẩn khỏi Home nhưng giữ lịch sử) và Delete (xóa vĩnh viễn, có confirm).

### 3.5 Paywall (mock)
- Tiêu đề "HabitFlow Pro"; lợi ích: unlimited habits, advanced insights, no ads, (P1 streak freeze), full templates.
- Plans: annual (highlight, "Best value"), weekly; giá demo hiển thị rõ; ghi chú **"Demo only. No payment or subscription."**
- CTA "Simulate purchase" → lưu entitlement local → đóng paywall, UI cập nhật Pro ngay.
- CTA "Restore" (mock) → đọc entitlement local; "Not now"/close.
- Không gọi Play Billing; không hiển thị như giao dịch thật.
- Nếu `paywall_enabled=false`: ẩn mọi entry point paywall, coi như premium demo (theo `docs/MONETIZATION.md`).

### 3.6 Insights (P0 tối giản)
- Tổng quan 7 ngày: tỷ lệ hoàn thành theo ngày, habit tốt nhất, tổng check-in.
- Có thể đặt trong bottom nav/tab hoặc mục trong Home (quyết định cuối ở UI_UX); không làm phức tạp chart.

### 3.7 Settings
- Gói hiện tại + nút mở paywall/quản lý demo.
- Privacy/Terms (nội dung ngắn, placeholder rõ ràng).
- About/version.
- Debug section chỉ hiện ở debug build: trạng thái flags, nút refresh config, reset onboarding/entitlement.

## 4. Yêu cầu phi chức năng

- **Hiệu năng:** cold start không bị chặn quá 5 giây bởi ads; UI 60fps cơ bản; thao tác check-in phản hồi < 100ms (cảm nhận).
- **Ổn định:** không crash khi offline, no-fill ad, thiếu `google-services.json`, xoay màn hình, process death.
- **Bảo mật/riêng tư:** local-first; không gửi tên habit lên Analytics; không commit secret.
- **Accessibility:** touch target ≥ 48dp; contentDescription cho toggle và nút; contrast AA; hỗ trợ dark mode và font scale.
- **Khả năng cấu hình:** ads/paywall/giới hạn habit điều khiển bằng Remote Config với default local.
- **Khả năng bảo trì:** code Kotlin rõ ràng, test cho logic quan trọng, tài liệu quyết định.

## 5. Luồng chính (happy path)

1. Cold launch → (interstitial nếu bật & đủ điều kiện; tối đa 5 giây chờ) → Onboarding (lần đầu) hoặc Home.
2. Chọn mục tiêu → chọn "Drink water" → Start → Home với 1 habit.
3. Tap check-in → progress 1/1, streak 1, `habit_checked_in` + `streak_updated` được log.
4. Ngày hôm sau mở app → streak vẫn 1 (nếu chưa check-in hôm nay), tap check-in → streak 2.
5. Tạo habit thứ 4 (free limit 3) → paywall → Simulate purchase → Pro → tạo được habit.
6. Settings → Pro demo → Reset demo → quay lại free.

## 6. Edge cases quan trọng

- Bay từ Mỹ sang châu Á qua đường đổi ngày (mất một ngày lịch) → streak không bị phá oan.
- Bay ngược lại (ngày lặp lại) → không mất streak, không cộng trùng.
- Check-in lúc 23:50 giờ địa phương (UTC đã sang ngày khác) → vẫn tính đúng ngày địa phương.
- Qua DST (ngày 23h/25h) → không ảnh hưởng vì dùng `LocalDate`.
- Undo check-in hôm nay → streak giảm đúng; undo ngày cũ (nếu cho phép) → tính lại.
- Xóa habit → xóa check-in liên quan; confirm rõ ràng.
- Offline lần đầu → default flags vẫn hoạt động; ads không treo; analytics ghi local/không chặn UI.
- Firebase config thiếu → chạy dev mode; không crash.

## 7. Analytics & thí nghiệm

Xem `docs/ANALYTICS.md` và `docs/AB_TESTING.md`. Mọi tính năng P0 phải có event tương ứng.

## 8. Phụ thuộc & câu hỏi mở

- Firebase project + `google-services.json` + quyền View cho evaluator (PO).
- Ad network accounts/ad unit IDs (nếu muốn chứng minh fill ngoài Google); nếu không, dùng test IDs và ghi rõ giới hạn.
- GitHub repo đích và quyền truy cập.
- Xác nhận tên app/package và thông tin nộp bài.
