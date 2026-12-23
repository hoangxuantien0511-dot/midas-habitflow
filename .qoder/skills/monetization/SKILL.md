---
name: monetization
description: Thiết kế và triển khai monetization hybrid IAA + IAP cho HabitFlow: mock paywall không dùng Play Billing thật, ad placement với GMA Next-Gen Preloading, multi ad network routing và Remote Config controls.
---

# Monetization

## Nhiệm vụ

Tạo doanh thu giả lập đủ thực tế để test UA mà không gây khó chịu cho người dùng, không dùng billing thật, không vi phạm chính sách quảng cáo.

## Quy trình

1. **Đọc nguồn:** `docs/MONETIZATION.md`, `docs/PRD.md`, `docs/ANALYTICS.md`, `docs/AB_TESTING.md`, tài liệu GMA Next-Gen chính thức đã ghi link.
2. **Chốt phễu:** free limits (ví dụ 3 habit), Pro benefits, entry points (Settings "Go Pro", locked feature, soft prompt sau N check-in), tần suất hiển thị.
3. **Mock paywall:** định nghĩa plans (weekly / annual highlighted / lifetime nếu cần), giá, copy, CTA; lưu entitlement local (DataStore); không gọi Play Billing, không hiển thị như giao dịch thật (ghi rõ "Demo only. No payment").
4. **Ad placement:**
   - Interstitial khi mở app (cold launch) qua GMA Next-Gen Preloading (`InterstitialAdPreloader.start` → `pollAd` → `show`).
   - Banner/native (nếu có) không dùng preload; đặt ở vị trí không che CTA chính.
   - Mọi placement có timeout/fallback; offline/no-fill không treo app, không crash.
   - Chờ `MobileAds.initialize` callback trước khi load (cần cho mediation).
5. **Multi ad network:**
   - Primary: AdMob (Next-Gen). Dự phòng: danh sách network ưu tiên từ Remote Config; adapter/kết nối phải dựa trên SDK thật đã xác minh (AdMob Mediation: Meta `6.22.1.0`, Pangle `8.5.0.2.0`, Unity `4.22.0.0`; hoặc direct SDK như Unity Ads nếu đã tích hợp).
   - Ghi log network thực tế đã fill (`mediationAdapterClassName`/SDK) vào analytics event.
   - Chỉ dùng test IDs khi chưa có ad unit production; nói rõ giới hạn khi không có tài khoản mạng thứ ba.
6. **Remote Config controls:** `ads_enabled`, `interstitial_open_enabled`, `paywall_enabled`, tần suất, ad unit IDs, thứ tự network, experiment variant; có default local.
7. **Kiểm chứng:** test bật/tắt ads, paywall, no-fill/offline, mock purchase, reset; ghi evidence.

## Guardrails

- Không dùng Google Play Billing thật, không trừ tiền, không giả vờ giao dịch thật.
- Không đặt ads che nút check-in/CTA chính; không interstitial lặp lại mỗi lần resume.
- Không cam kết doanh thu/eCPM; mọi con số là giả thuyết cần đo.
- Không nhúng API key/ad unit production vào repo công khai khi chưa được PO duyệt.

## Đầu ra

- `docs/MONETIZATION.md` cập nhật.
- Spec paywall + ad placement + Remote Config keys.
- Báo cáo kiểm chứng hành vi ads/paywall.
