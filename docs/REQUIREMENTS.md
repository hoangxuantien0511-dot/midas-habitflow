# Requirements — MIDAS HabitFlow

Nguồn gốc: `[MIDAS] Android Engineer Test.pdf` và brief của Product Owner (Phase 0). Tài liệu này chuyển yêu cầu thành acceptance criteria có thể kiểm chứng. Nếu có mâu thuẫn, PDF đề bài và xác nhận của PO là ưu tiên cao nhất.

## 1. Bối cảnh & mục tiêu

Xây dựng phiên bản đầu tiên của một habit tracker cho **thị trường Mỹ**, người dùng **18–30 tuổi** được thu hút qua **TikTok Ads**, monetize **hybrid IAA + IAP**. Sản phẩm phải đủ hoàn thiện để chạy **UA test** (không cần đủ mọi tính năng nâng cao, nhưng core phải đúng, ổn định, không crash, có ads/paywall/analytics hoạt động và cấu hình được).

Thời hạn: **12h00 ngày 26/12/2026** (3 ngày kể từ khi nhận đề).

## 2. Yêu cầu bắt buộc

| ID | Yêu cầu | Acceptance criteria |
|---|---|---|
| R1 | Kotlin + Jetpack Compose + Material 3 | Toàn bộ UI viết bằng Compose; theme Material 3; app build và chạy được trên emulator/device |
| R2 | Tạo habit | Người dùng tạo habit với tên (và tùy chọn icon/màu); validate tên rỗng/trùng; lưu bền vững qua restart |
| R3 | Daily check-in | Check-in một lần/ngày/habit theo timezone người dùng; undo được; không nhân đôi khi bấm lặp; trạng thái phản ánh đúng sau khi mở lại app |
| R4 | Xem streak | Hiển thị current streak và best streak cho từng habit; cập nhật ngay sau check-in/undo |
| R5 | Streak đúng theo timezone | Streak đúng khi người dùng ở timezone khác UTC, khi bay qua nhiều múi giờ (đông/tây), qua DST; có unit test cho các kịch bản bắt buộc (`docs/TIMEZONE_STRATEGY.md`) |
| R6 | GMA Next-Gen SDK + Preloading API | Dùng `ads-mobile-sdk` Next-Gen (không chỉ legacy SDK); interstitial dùng `InterstitialAdPreloader.start` + `pollAd` + `show`; init trên background thread |
| R7 | AdMob test ads + Interstitial khi mở app | Dùng test app ID/interstitial ID chính thức; khi cold launch, interstitial xuất hiện ngay khi mở app (sau splash/điều kiện tối thiểu), có timeout/fallback để không treo app; bật/tắt được qua Remote Config |
| R8 | Mock paywall | Paywall giả lập gói trả phí, không gọi Google Play Billing, không phát sinh giao dịch thật; ghi rõ "Demo only"; mô phỏng mua thành công và lưu trạng thái premium cục bộ |
| R9 | Multi ad network | Kiến trúc cho phép nhiều ad network và chuyển đổi/ưu tiên qua cấu hình; ít nhất 2 network được tích hợp ở mức code (ví dụ AdMob + Unity Ads trực tiếp hoặc mediation adapter) và có fallback khi network trước không fill |
| R10 | Remote Config bật/tắt ads & paywall | `ads_enabled`, `interstitial_open_enabled`, `paywall_enabled` (và các key liên quan) điều khiển hành vi app; có default hoạt động offline; fetch/activate từ Firebase khi có cấu hình |
| R11 | Firebase Analytics | Log các event chính của funnel (onboarding, habit, check-in, streak, paywall, ads) qua `Firebase.analytics.logEvent`; có event taxonomy rõ ràng |
| R12 | Kiến trúc | Kotlin, MVVM, Clean Architecture, Hilt, Room, Coroutines, Flow, StateFlow; phân tách UI/domain/data hợp lý, không over-engineer |
| R13 | Testing | Có unit test (bắt buộc cho streak/timezone/use case), integration test (Room/repository), UI test (luồng chính); ghi rõ loại nào đã chạy thực tế |
| R14 | Git commits | Repo GitHub với commit nhỏ theo từng bước, lịch sử rõ ràng; có AI config (`AGENTS.md`, `.qoder/skills`) trong repo |
| R15 | Deliverables | Repo công khai/được cấp quyền có README build instructions, APK, product notes (ý tưởng, feature, monetization, A/B testing & monitoring); PDF đề bài và secret không được commit |
| R16 | Firebase access | Hướng dẫn/đảm bảo evaluator có quyền View trên Firebase project của app (PO là người cấp quyền trên project thật) |

## 3. Quyết định sản phẩm thuộc về ứng viên (PO giao)

- Onboarding (nội dung, độ dài, có bỏ qua được không).
- Ad placement bổ sung (ngoài interstitial khi mở app) và tần suất.
- Gói giá, cấu trúc paywall, entry point.
- Event analytics cụ thể.
- Chi tiết UI/UX, tên app, tính năng hỗ trợ (insights, streak repair...).

Các quyết định đã chọn được mô tả trong `docs/PRD.md`, `docs/MONETIZATION.md`, `docs/UI_UX.md`.

## 4. Ngoài phạm vi bắt buộc (không làm ở MVP nếu có rủi ro)

- Google Play Billing thật, xác thực subscription với server.
- Đăng nhập/đồng bộ cloud, backend riêng.
- Widget, Wear OS, tablet layout chuyên biệt, localization đa ngôn ngữ (MVP tiếng Anh).
- Notification nhắc nhở phức tạp (có thể P1 nếu còn thời gian).
- Mua bản quyền hình ảnh/âm thanh bên ngoài; mọi asset dùng nguồn tự tạo hoặc mã nguồn mở tương thích.

## 5. Ràng buộc chất lượng (Quality Gates)

1. Không tự ý bỏ yêu cầu trong đề bài.
2. Không sử dụng API hoặc SDK không tồn tại — tra tài liệu chính thức trước khi tích hợp.
3. Không tạo kiến trúc phức tạp không cần thiết.
4. Không đánh dấu hoàn thành nếu chưa kiểm chứng.
5. Không che giấu lỗi build hoặc test.
6. Mỗi quyết định kỹ thuật phải có giải thích.
7. Ưu tiên trải nghiệm người dùng Mỹ 18–30 tuổi.
8. Sản phẩm đủ chất lượng để UA chạy test.
9. Dừng tại các milestone quan trọng để Product Owner phê duyệt.

## 6. Bảo mật & riêng tư

- **Không commit API key hay secret** (`google-services.json`, keystore, token...). `google-services.json` được cung cấp ngoài git hoặc qua CI secret.
- Không dùng production ad unit ID/tiền thật khi chưa được duyệt; demo dùng test IDs.
- Analytics không gửi habit name hoặc dữ liệu định danh cá nhân.
- Mock paywall không thực hiện giao dịch, không thu tiền.

## 7. Tiêu chí "đủ tốt để UA test"

- Người dùng mới hoàn thành onboarding, tạo habit, check-in đầu tiên trong vòng < 60 giây, không cần đọc hướng dẫn.
- Không crash trong 10 phút sử dụng liên tục và qua 20 lần cold launch.
- Interstitial launch hiển thị (khi bật) hoặc bỏ qua an toàn trong ≤ 5 giây nếu no-fill/offline/timeout.
- Paywall mở được từ ít nhất 2 entry point, mock purchase cập nhật trạng thái Pro ngay và bền vững sau restart.
- Tắt ads/paywall bằng Remote Config/default làm thay đổi hành vi rõ ràng mà không cần build lại (khi Firebase hoạt động).
- Analytics event xuất hiện đúng theo taxonomy (DebugView/Logcat).

## 8. Câu hỏi mở cần PO quyết định

1. **Firebase project & `google-services.json`**: PO tạo project/app Android (package `com.midas.habitflow`) hay ứng viên tạo bằng tài khoản cá nhân? Ai cấp quyền View cho evaluator?
2. **Tài khoản ad network**: có tài khoản AdMob/Unity/Meta/Pangle để lấy ad unit/placement production test không? Nếu không, dùng test IDs + mô tả rõ giới hạn fill mạng thứ ba.
3. **GitHub**: repo nên đặt tên gì, public hay private + cấp quyền? Có dùng tài khoản `hoangxuantien0511-dot` đang đăng nhập `gh` không?
4. **Tên app/package**: giữ `HabitFlow` / `com.midas.habitflow` hay đổi?
5. **Thông tin nộp bài**: họ tên đầy đủ để điền subject email `[Android Engineer Test - Họ và tên]` (không lưu vào repo).
