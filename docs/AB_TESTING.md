# A/B Testing & Monitoring Plan — HabitFlow

Mục tiêu: biến các quyết định sản phẩm (paywall, onboarding, ads) thành giả thuyết có thể đo, dùng Firebase Remote Config + Analytics, đồng thời thiết lập giám sát chất lượng để bảo vệ UA test. Trong bài test 3 ngày, chưa có lưu lượng thật để đạt ý nghĩa thống kê — tài liệu này định nghĩa cách làm và tiêu chí ra quyết định khi có traffic.

## 1. Nguyên tắc

1. **Một biến mỗi thí nghiệm**; giữ các yếu tố khác cố định.
2. **Đăng ký giả thuyết trước khi chạy:** biến thể, chỉ số chính, chỉ số bảo vệ (guardrail), thời gian, tiêu chí thắng/thua/hủy.
3. **Assignment ổn định:** user được gán variant một lần (Remote Config/`experiment_exposure` lưu local), không đổi giữa các session.
4. **Đo cả exposure và outcome:** log `experiment_exposure` khi user thực sự thấy vị trí thí nghiệm, tránh đếm user không tiếp xúc.
5. **Không tối ưu cục bộ làm hại trải nghiệm/guardrail:** nếu tăng paywall nhưng giảm D1 quá ngưỡng → không nhân rộng.
6. **Không kết luận khi thiếu dữ liệu:** nếu < ngưỡng tối thiểu hoặc thời gian quá ngắn, ghi "inconclusive".

## 2. Hạ tầng thí nghiệm

- **Remote Config parameters** làm biến thí nghiệm:
  - `paywall_experiment_variant`: `control` (annual-first) / `weekly_first` (weekly-first) / `trial_first` (nếu thêm).
  - `paywall_soft_prompt_after_checkins`: `0` (tắt) / `3` / `7`.
  - `onboarding_steps_enabled`: 3 bước đầy đủ vs rút gọn (nếu thử).
  - `interstitial_on_first_launch`: mặc định `true`; có thể thử `false` để bảo vệ activation onboarding (chỉ thử nếu có lưu lượng).
- **Assignment:**
  - Với Firebase A/B Testing (nếu dùng gói/Console hỗ trợ): chọn Remote Config parameter + variant trong Console; SDK tự gán.
  - Nếu không dùng Firebase A/B Testing UI: dùng Remote Config `percent` conditions hoặc gán variant phía client bằng hash ổn định (`sha256(install_id + experiment)` mod 100) lưu DataStore, log `experiment_exposure` một lần; đơn giản và deterministic, nhưng không có giao diện phân tích sẵn của Firebase.
  - Trong dev/demo: có thể override variant ở Settings (debug) để QA kiểm tra cả hai nhánh.
- **Phân tích:** GA4/Firebase funnel theo variant + `experiment_exposure`; xuất BigQuery khi cần kiểm định thống kê.

## 3. Thí nghiệm đề xuất (ưu tiên)

### E1 — Paywall plan order: Annual-first vs Weekly-first
- **Giả thuyết:** người Mỹ 18–30 nhạy cảm giá; Annual-first với badge "Best value" + giá/năm hiển thị sẽ tăng mock purchase rate so với Weekly-first, nhưng có thể giảm tỷ lệ bắt đầu purchase nếu giá năm gây sốc.
- **Biến thể:** `control` = annual mặc định chọn sẵn (badge Best value); `weekly_first` = weekly mặc định chọn sẵn.
- **Chỉ số chính:** `purchase_mock_completed / paywall_viewed` (theo user, cửa sổ 7 ngày).
- **Chỉ số phụ:** `paywall_plan_selected` (phân bố plan), `purchase_mock_started / paywall_viewed`, doanh thu mock/DAU.
- **Guardrail:** `paywall_dismissed` không tăng quá 10% tương đối; D1 retention không giảm quá 5% tương đối; crash-free không đổi.
- **Thời gian/ mẫu:** tối thiểu ~200–300 paywall views/nhánh để có tín hiệu sơ bộ (với tỷ lệ ~3–5%, cần cỡ mẫu lớn hơn nhiều để đạt power 80%; xem §5). Trong bài test chỉ chạy smoke/QA.

### E2 — Soft paywall trigger timing
- **Giả thuyết:** hiện paywall sau 3 check-in giúp user trải nghiệm giá trị trước khi bị bán, tăng conversion mà không giảm retention; hiện sau 1 check-in có thể tăng view nhưng gây khó chịu.
- **Biến thể:** `0` (không soft prompt) / `3` (mặc định đề xuất) / `7`.
- **Chỉ số chính:** `paywall_viewed(soft_prompt)` → `purchase_mock_completed`; D7 retention.
- **Guardrail:** `app_open` D1/D7, `habit_checked_in` sau paywall không giảm; `paywall_dismissed` không tăng đột biến.
- **Lưu ý:** soft prompt chỉ hiện 1 lần/user/experiment; không lặp.

### E3 — Onboarding độ dài
- **Giả thuyết:** onboarding 2 bước (goal + habits) tăng completion so với 3 bước (có bước Ready) mà không giảm activation (tạo habit + check-in đầu tiên).
- **Biến thể:** `control` = 3 bước; `short` = gộp Ready vào bước habits, CTA Start ngay.
- **Chỉ số chính:** `onboarding_completed / onboarding_started`.
- **Chỉ số phụ:** activation rate, thời gian từ `onboarding_started` → `habit_checked_in` đầu tiên.
- **Guardrail:** số habit tạo trung bình không giảm mạnh; D1 không giảm.

### E4 — Launch interstitial & activation
- **Giả thuyết:** interstitial ở cold launch đầu tiên sau onboarding không làm giảm D1 đáng kể và tăng impressions/DAU.
- **Biến thể:** `interstitial_open_enabled=true` vs `false` (hoặc `interstitial_on_first_launch`).
- **Chỉ số chính:** `ad_impression(launch)/DAU`; D1 retention; activation.
- **Guardrail:** activation rate, onboarding completion, crash/ANR, thời gian cold start cảm nhận (không quá timeout).
- **Lưu ý:** không có ad khi `premium`; test với test IDs.

### E5 — Giá (khi có billing thật / khảo sát)
- **Giả thuyết:** $29.99/năm phù hợp hơn $19.99 hoặc $39.99 với nhóm 18–30.
- **Cách làm:** trong bài test chỉ khảo sát định tính (5–8 người) + mock; không kết luận doanh thu thật. Khi có Play Billing + traffic, chạy price test theo chính sách Google Play (giá có thể khác nhau theo region; tuân thủ policy).

## 4. Monitoring plan

### 4.1 Dashboard theo dõi hằng ngày (khi có traffic)
- **Acquisition:** installs/first_open theo nguồn (nếu có referrer), CPI (từ Ads Manager), store listing CVR.
- **Activation funnel:** first_open → onboarding_started → onboarding_completed → habit_created → habit_checked_in (1st).
- **Engagement/Retention:** DAU, D1/D7/D30, sessions/user, check-in rate/DAU, streak ≥3, ≥7.
- **Monetization:** paywall view rate, mock purchase rate, plan mix, ad impressions/DAU, launch ad show rate, latency, ad failures theo network/stage.
- **Quality:** crash-free users/sessions, ANR rate, cold start time (adb/log hoặc Play vitals), ad timeout rate.
- **Tính toàn vẹn dữ liệu:** đối chiếu `ad_impression` trong app với AdMob reporting (chênh lệch chấp nhận được do attribution/latency).

### 4.2 Ngưỡng cảnh báo (alert thresholds — giả thuyết)
| Chỉ số | Ngưỡng cảnh báo | Hành động |
|---|---|---|
| Crash-free sessions | < 99% | Dừng UA scale, điều tra log/Firebase Crashlytics |
| Launch ad timeout | > 15% cold launch đủ điều kiện | Kiểm tra mạng/init, giảm timeout hoặc tắt flag |
| Onboarding completion | giảm > 10% tương đối so với baseline | Kiểm tra variant mới/ads |
| D1 retention | giảm > 10% tương đối | Xem lại paywall/ads/onboarding |
| Mock purchase rate | giảm > 30% tương đối | Kiểm tra flag/paywall bug |
| Ad failure rate | > 20% theo network | Chuyển network ưu tiên hoặc tắt network lỗi |

### 4.3 Quy trình phản ứng sự cố
1. Phát hiện qua dashboard/log/QA → xác nhận phạm vi (flag nào, phiên bản nào).
2. **Tắt bằng Remote Config** (`ads_enabled=false`, `interstitial_open_enabled=false`, `paywall_enabled=false`...) nếu lỗi từ monetization; không cần phát hành bản mới.
3. Ghi nhận sự cố + thời gian + hành động vào `docs/PROGRESS.md` hoặc incident log.
4. Sửa gốc, test hồi quy, phát hành; bật lại flag từ từ (10% → 100%).

## 5. Cỡ mẫu & thời gian (hướng dẫn, không phải cam kết)

- Với tỷ lệ nền ~3–5% (mock purchase/paywall view), để phát hiện mức tăng tương đối 20–30% với power 80%, α=0.05, thường cần **hàng nghìn lượt paywall view mỗi nhánh** (ví dụ ~5,000–15,000 tùy baseline). Vì vậy:
  - Trong bài test 3 ngày: chỉ smoke test luồng A/B, không kết luận thống kê.
  - Khi chạy UA thật: chạy tối thiểu 7–14 ngày (bao gồm ít nhất 1 chu kỳ cuối tuần), dừng sớm nếu guardrail xấu; dùng công cụ sample size calculator trước khi chốt.
- Với chỉ số nhị phân, công thức xấp xỉ:
  `n/ nhánh ≈ 2 * (z_{α/2} + z_β)^2 * p(1-p) / (p1-p0)^2` (dùng công cụ để tính chính xác; không tự bịa số trong báo cáo).
- Luôn báo cáo khoảng tin cậy, không chỉ điểm ước lượng; tránh "peeking" liên tục làm sai α (nếu dùng sequential testing, chọn phương pháp phù hợp).

## 6. Kế hoạch kiểm chứng trong phạm vi bài test

| Hoạt động | Cách làm | Bằng chứng |
|---|---|---|
| QA hai variant paywall | Override `paywall_experiment_variant` (debug) → chụp/kiểm tra UI + event `experiment_exposure`, `paywall_plan_selected` | Log + mô tả trong PROGRESS |
| QA bật/tắt flags | Override local hoặc Remote Config (nếu có Firebase) → kiểm tra ads/paywall biến mất/xuất hiện | Log + video/screenshot nếu có |
| Đo funnel bằng Logcat | Chạy luồng mới → đối chiếu chuỗi event với taxonomy | Log trích xuất |
| Giả thuyết & kế hoạch | Tài liệu này + `docs/MARKET_RESEARCH.md` | Tài liệu |

## 7. Giới hạn & ghi chú trung thực

- Chưa có traffic thật, chưa có dữ liệu Firebase Analytics/AdMob; mọi ngưỡng và KPI là giả thuyết để định hướng.
- Chưa có Firebase A/B Testing được kiểm chứng trong môi trường này (không có project/credentials); phần assignment client-side/Remote Config là thiết kế dự phòng, cần kiểm chứng khi có Firebase.
- Không cam kết doanh thu, eCPM, fill rate hay LTV.
- Không chạy thí nghiệm ảnh hưởng đến trải nghiệm core khi chưa có guardrail rõ ràng.
