# UI/UX Design — HabitFlow

Định hướng: **warm minimal, optimistic, TikTok-native**. Giao diện phải đẹp trong 1 giây đầu (quan trọng với user từ quảng cáo), nhưng thao tác check-in phải nhanh và rõ hơn mọi hiệu ứng.

## 1. Nguyên tắc thiết kế

1. **One-tap first:** check-in là hành động nổi bật nhất trên Home; không bắt xác nhận.
2. **Progress, not guilt:** không dùng màu đỏ báo lỗi khi miss habit; dùng ngôn ngữ "Start again", "You've got this".
3. **Tiny commitment:** copy nhấn mạnh thói quen nhỏ, thời gian ngắn (5 minutes, one page, one glass).
4. **Calm canvas + một điểm nhấn:** nền sáng ấm, card trắng, điểm nhấn xanh rêu + mint + vàng nắng.
5. **Thumb-friendly:** CTA chính nằm trong vùng ngón cái; touch target ≥ 48dp.
6. **Fast perceived performance:** hiển thị nội dung trước, animation nhẹ; ads không được làm trắng màn hình quá 5 giây.
7. **Accessible by default:** contrast AA, không truyền tải chỉ bằng màu, hỗ trợ screen reader và font scale.

## 2. Design tokens (Material 3)

### Light
| Token | Giá trị | Dùng cho |
|---|---|---|
| `background` | `#F5F6F0` (warm paper) | Nền toàn app |
| `surface` | `#FFFFFF` | Card habit, dialog |
| `surfaceVariant` | `#E5EEE6` | Card đã check-in, chip |
| `primary` | `#116348` (pine green) | Nút chính, check circle, điểm nhấn |
| `onPrimary` | `#FFFFFF` | Chữ/icon trên primary |
| `onBackground` / `onSurface` | `#16392E` (deep ink) | Chữ chính |
| `onSurfaceVariant` | `#52645E` | Chữ phụ, metadata |
| `secondary/accent` | `#FFCB63` (sun amber) | Pro badge, streak milestone, nắng trong illustration |
| `mint` | `#BCF5CA` | Progress card, highlight |
| `error` | Material default | Chỉ dùng cho xóa/lỗi thực sự |

### Dark
| Token | Giá trị |
|---|---|
| `background` | `#0F1916` |
| `surface` | `#1C2A24` |
| `surfaceVariant` | `#334B40` |
| `primary` | `#BCF5CA` (mint) |
| `onPrimary` | `#104638` |
| `onBackground` / `onSurface` | `#FFFFFF` |
| `onSurfaceVariant` | `#C8D6CE` |

Ưu tiên `isSystemInDarkTheme()`; không cần màn hình chọn theme thủ công ở P0.

### Typography
- Font hệ thống (Roboto) để tránh tăng APK và giữ tốc độ; weight rõ ràng.
- Display/H1: 32–36sp ExtraBold (tiêu đề "Today", số ngày streak).
- H2: 20–22sp Bold (section title).
- Body: 15–17sp; Label: 12–13sp Medium; caption 12sp.
- Line height thoáng (1.2–1.35 cho heading, 1.4 cho body). Không dùng chữ quá nhỏ (< 12sp) cho thông tin quan trọng.

### Shape & spacing
- Bo góc: card 20–26dp; button 16–18dp; chip 50%; dialog 24–28dp.
- Spacing scale: 4 / 8 / 12 / 16 / 20 / 24 / 32dp; padding màn hình 20dp; khoảng cách card 12dp.
- Max content width ~620dp, căn giữa trên màn hình lớn/tablet để tránh dòng chữ quá dài.
- Elevation thấp (card dùng màu/viền thay vì shadow nặng); bottom button có nền surface + padding navigation bar.

### Iconography & illustration
- Icon chức năng: Material Icons (Add, Check, MoreVert, Settings, Calendar, Lock, Close...). Không dùng emoji làm icon chức năng chính.
- Habit icon: bộ chọn icon vector/emoji tùy chọn ở P1; P0 có thể dùng màu + thứ tự.
- Illustration: artwork vector đơn giản tự vẽ bằng Compose Canvas/vector (ví dụ "sunrise over hills" trong progress card — xanh rêu, mint, vàng nắng). Không dùng asset có bản quyền chưa rõ.
- Launcher icon: adaptive icon 2 lớp PNG + lớp monochrome vector — xem §11.

## 3. Information architecture

```text
Bottom nav (3 tab, khi có):
  Today (Home)  |  Insights  |  Settings
Home:
  - Header ngày + Pro/Upgrade
  - Progress card hôm nay
  - Last 7 days strip
  - Habit list
  - [New habit] CTA cố định
Habit detail (từ tap vào habit)
Paywall (modal/sheet toàn màn hình)
Onboarding (trước main khi first launch)
```

Quyết định: **3 tab** để giữ đơn giản; nếu Insights chưa kịp ở P0, có thể đặt trong Home/Settings và giảm còn 2 tab. Không thêm tab thứ 4.

## 4. Screen specs

### 4.1 Splash / Launch ad gate
- Hiển thị nền brand (pine/mint) + logo chữ "HabitFlow" và câu "Tiny wins, every day."; không spinner dài.
- Nếu `ads_enabled && interstitial_open_enabled && !premium`: khởi tạo ads + preload interstitial trên background; khi sẵn sàng và Activity RESUMED → show.
- **Timeout cứng ≤ 4–5 giây** (kể cả init + load + show decision). Hết timeout, no-fill, offline, hoặc lỗi → vào app bình thường; không hiển thị lỗi cho user.
- Lần đầu cài đặt: quyết định trong `docs/MONETIZATION.md` — ưu tiên không chặn onboarding; ad xuất hiện ở cold launch đầu tiên sau khi người dùng đã vào app (lần mở thứ 2) hoặc ngay sau onboarding nếu đủ điều kiện cụ thể. Ghi rõ trong product notes để evaluator hiểu.
- Không show ad khi app resume từ background (chỉ cold launch).

### 4.2 Onboarding
- **Step 1 — Welcome/Goal:** headline "Small habits, big momentum."; chọn 1 mục tiêu (chip): Feel healthier / Focus better / Build a routine / Just exploring. CTA Continue; Skip.
- **Step 2 — Pick your first habits:** grid/chip các gợi ý: Drink water, 5-minute walk, Read 10 pages, Stretch, Journal, No doomscrolling, Skincare, Make my bed. Có ô "Write my own". CTA Continue (enabled khi chọn ≥ 1 hoặc bấm Skip).
- **Step 3 — Ready:** xác nhận danh sách habit sẽ tạo; CTA **Start my streak**; (tùy chọn) toggle nhắc nhở P1.
- Progress indicator dạng 3 chấm; back hoạt động; không bắt đăng nhập/email.
- Nếu `paywall_show_onboarding_offer=true`: sau Step 3 hiện soft paywall (có "Maybe later"); mặc định false để không cản activation.

### 4.3 Home ("Today")
- Header: label ngày (`EEEE, MMM d`, Locale.US) + title "Today"; bên phải: nút "Try Pro" (free, màu amber nhạt) hoặc "Pro demo" (đã premium).
- Progress card (nền pine, illustration nắng/đồi): label "DAILY GOAL"; số `done / total` cỡ lớn; câu theo trạng thái:
  - total = 0 → "Day one" + "Start small."
  - done = total → "All done!"
  - done = 0 → "You've got this."
  - còn lại → "Keep going!"
- Last 7 days: 7 cột (T/W/T/F/S/S/M theo ngày thực), ngày hôm nay có nền pine + chữ trắng; dot cho biết có ít nhất 1 check-in ngày đó. contentDescription đầy đủ cho từng ngày.
- Habit list: mỗi row surface bo 20dp, gồm:
  - Toggle tròn 48dp (vòng tròn outline khi chưa xong; hình tròn primary + check khi xong).
  - Tên habit (17sp Bold), dòng "N-day streak" (13sp).
  - Mini 7-day strip (7 thanh nhỏ, primary nếu đã check-in).
  - Menu ⋮: View details, Archive, Delete.
  - Hành vi: tap toggle → check-in/undo; tap row (không phải toggle/menu) → chi tiết habit. Nếu dễ nhầm, ưu tiên toggle + menu; chi tiết qua menu ở P0.
- Empty state: card "What's one small win?" + hướng dẫn + CTA New habit.
- Bottom CTA: "New habit" (full width, 56dp, bo 18dp), luôn thấy khi list dài.

### 4.4 Create/Edit habit
- Modal dialog hoặc bottom sheet: title "New daily habit"; OutlinedTextField "Habit name" (≤ 40 ký tự, đếm ký tự, báo lỗi trùng "Already on your list", lỗi rỗng nhẹ); Quick picks chips (Drink water, Walk for 5 minutes, Read 10 pages...); CTA "Create habit" (disabled khi invalid); Cancel.
- P1: chọn icon + màu accent.
- Nếu vượt free limit: đóng dialog → mở paywall với ngữ cảnh "Unlock unlimited habits" (analytics `paywall_viewed` placement=`habit_limit`).

### 4.5 Habit detail
- Top bar back + tên habit + menu (Archive/Delete).
- Stats row: Current streak | Best streak | Total check-ins.
- Calendar tháng hiện tại (hoặc list 30 ngày): ngày đã check-in tô primary; hôm nay viền; ngày bridge du lịch hiển thị dấu khác (không tính là check-in). Điều hướng tháng trước/sau.
- Nút check-in hôm nay (nếu chưa archive).
- Delete: AlertDialog xác nhận rõ "permanently deleted".

### 4.6 Insights (P0 gọn)
- Card tổng quan 7 ngày: số habit hoàn thành/ngày (bar đơn giản hoặc dot), tỷ lệ hoàn thành trung bình, habit có streak cao nhất.
- Nếu chưa có dữ liệu: empty state "Your progress will show up here after your first check-in."
- Pro có thể mở khóa chi tiết hơn (P1); không khóa toàn bộ Insights ở P0 để tránh rỗng nội dung.

### 4.7 Paywall (mock)
- Full-screen sheet hoặc dialog lớn, nền pine/cream, tiêu đề "HabitFlow Pro" + icon vương miện/ngôi sao.
- Lợi ích (icon + text): Unlimited habits · Advanced insights · No ads · (P1) Streak freeze · Full habit library.
- Plan cards: **Annual — $29.99/year** (badge "Best value", mặc định chọn; có thể đổi thứ tự theo experiment), **Weekly — $4.99/week**. Có thể thêm Lifetime $59.99 (P2).
- CTA chính: "Start free trial" hoặc "Simulate purchase" (rõ ràng là demo); dưới CTA: "Demo only. No payment or subscription."; link "Restore purchase" (mock đọc local) và "Not now".
- Sau "Simulate purchase": loading ngắn (300–500ms) → đóng paywall → trạng thái Pro cập nhật; log `purchase_mock_completed`.
- Nếu `paywall_enabled=false`: không mở paywall; coi như Pro demo (unlimited + no ads) — ghi rõ trong Settings.
- Không dùng từ ngữ gây hiểu nhầm rằng đang thu tiền thật.

### 4.8 Settings
- Header "Settings".
- Card gói: "Free plan" hoặc "HabitFlow Pro (demo)" + nút "Go Pro"/"Manage plan" (mở paywall hoặc dialog demo).
- Preferences (P1): reminder toggle/time.
- About: Privacy policy, Terms, Version.
- Developer section (chỉ debug): trạng thái remote config, nút refresh, reset onboarding, reset mock entitlement.
- Reset demo: xóa entitlement + onboarding (giữ hoặc xóa habit tùy chọn — ghi rõ trong dialog).

## 5. Motion & micro-interactions

- Check-in: scale nhẹ của toggle (1.0 → 0.9 → 1.0) + màu chuyển mượt 150–200ms; card đổi nền `surfaceVariant`.
- Progress card: animate số/số và câu trạng thái khi thay đổi; không chạy animation khi mở màn (tránh chậm cảm nhận).
- Streak milestone (7, 30, 100): hiển thị snackbar/dialog nhẹ chúc mừng, log `streak_milestone`.
- Chuyển màn hình: fade/slide mặc định của Navigation Compose; paywall dùng slide-up.
- Tôn trọng giảm animation nếu hệ thống bật (kiểm tra animation scale nếu khả thi).

## 6. Empty / loading / error states

| Trạng thái | Hiển thị |
|---|---|
| Home chưa có habit | Card hướng dẫn + CTA New habit |
| Insights chưa có dữ liệu | Empty state text nhẹ |
| Habit detail chưa có check-in | "Day one starts with one tap." + nút check-in |
| Ads loading | Splash/không chặn UI; timeout tự động |
| Ads lỗi/no-fill | Không báo lỗi; vào app bình thường |
| Remote Config lỗi | Dùng default local; log event thất bại (không hiện lỗi user) |
| Firebase thiếu (dev) | Chạy bình thường với local flags/logger |

## 7. Accessibility checklist

- [ ] Mọi nút/toggle có `contentDescription` rõ ràng (ví dụ "Check in Drink water", "Options for Drink water").
- [ ] Touch target ≥ 48dp; toggle và nút đáy ≥ 56dp.
- [ ] Contrast chữ/nền ≥ 4.5:1 (kiểm tra cả dark mode).
- [ ] Trạng thái check-in không chỉ khác bằng màu (có icon check + contentDescription "checked").
- [ ] Hỗ trợ font scale 200% không cắt chữ quan trọng; layout scroll được.
- [ ] Thứ tự focus/reading hợp lý cho TalkBack; dialog bẫy focus đúng chuẩn Compose.
- [ ] Nội dung lỗi form được đọc bởi screen reader (`supportingText`, `isError`).

## 8. UI copy guidelines

- Tone: ấm áp, ngắn, tích cực, không áp lực; xưng "you"/"your", không dùng từ shaming ("failed", "lazy").
- Ví dụ: "You've got this." / "Pick up where you left off." / "One tap. That's it." / "Your streak is safe."
- Paywall: rõ ràng về demo, không dark pattern (không giả countdown, không nút close giả).
- Ngôn ngữ hiển thị: tiếng Anh (Mỹ); ngày dùng `Locale.US`.

## 9. Design QA

Trước khi coi UI đạt: chụp/kiểm tra trên emulator ở light + dark, font mặc định + scale lớn, xoay màn hình (nếu hỗ trợ), trạng thái rỗng/có dữ liệu/nhiều habit, paywall, dialog tạo habit, ads launch. Ghi lại điểm chưa đạt thay vì bỏ qua.

## 10. Visual Polish Pass (Option A) — 2026-12-23

Sau khi so sánh với app habit tracker thị trường, bản UI được nâng cấp (giữ nguyên flow, copy chính và accessibility):

- **Ngôn ngữ thị giác:** hero gradient `BrandGradient` + minh họa `drawBrandLandscape` (đồi nhiều lớp, mặt trời) ở Home progress card và paywall; card bo 20–28dp, shadow nhẹ 1dp; `Shapes` 8/12/18/24/28dp; typography có `letterSpacing` âm cho headline.
- **Habit icon & màu:** 12 icon × 8 màu (`HabitAppearance`), vẽ bằng Canvas (`HabitIconBadge`, `HabitGlyph`) — không dùng `material-icons-extended`. Gợi ý tự động theo từ khóa tên habit, fallback hash ổn định. Chọn trong dialog tạo habit (có preview) và `AppearanceDialog` ở Habit detail.
- **Micro-interaction:** check-in có `ConfettiBurst` (1100ms), check bounce (spring 1.18→1), haptic; progress số `done / total` pop spring; weekly bars Insights animate 550ms; onboarding chuyển bước slide+fade, progress dots co giãn/màu.
- **Empty state:** Home và Insights dùng `EmptyStateScene` trong card bo 26dp, headline + body rõ ràng.
- **Timezone story trên UI:** pill "Timezone-safe" + `GlobeGlyph` và ghi chú "Streaks follow your local timezone — even when you travel." trong Habit detail hero.
- **Paywall:** `ProHeroCard` gradient có scrim tối ở đáy để tagline đọc rõ (cả light/dark); card Annual/Weekly highlight gói đang chọn; badge "Best value · Save X%" tính động từ giá (`PaywallPricing.kt`), fallback "Best value" khi không tính được.
- **Tương phản:** calendar tô theo màu habit, chữ trên màu sáng chuyển sang `BrandPine` (luminance > 0.45) để giữ tương phản.

Kiểm chứng: xem `docs/PROGRESS.md` §16.

## 11. Launcher icon (2026-12-23)

Thiết kế lại sau khi tham khảo artwork chính thức trên App Store của Streaks, Habitify, Finch, Habitica, Fabulous, HabitKit, Onrise, Atoms: điểm chung là **một biểu tượng tiêu điểm lớn, nền màu đậm/chuyển sắc, ít chi tiết, có điểm nhấn ấm** để đọc rõ ở kích thước 48dp. HabitFlow giữ tinh thần "tiny wins, low-guilt" qua hình ảnh *mặt trời mọc sau đồi + vòng streak + check*.

- **Cấu trúc:** `<adaptive-icon>` tại `mipmap-anydpi-v26/ic_launcher.xml` gồm 2 lớp PNG (`mipmap-{mdpi..xxxhdpi}/ic_launcher_background.png` + `ic_launcher_foreground.png`, viewport 108×108, kích thước 108/162/216/324/432 px) và lớp `monochrome` vector (`drawable/ic_launcher_monochrome.xml`).
- **Background:** gradient tuyến tính `#0B3A30 → #176B52 → #2FA070` (góc trên-trái → dưới-phải), glow radial amber `#FFCB63` (alpha 0x55→0) tại (78, 26) bán kính 48, hai lớp đồi cong `#BCF5CA` (alpha 0x1F) và `#23A876` (alpha 0x2E) ở đáy.
- **Foreground (trong safe-zone ~66dp):** glow radial mint `#BCF5CA` (0x33→0) tâm (54, 54) bán kính 29; vòng nền tối `#10343A` (0x40) stroke 7.4; cung streak mint `#BCF5CA` 270° từ góc 25° (stroke 5.6, round cap); dấu check trắng `#FFFFFF` (stroke 7, round join/cap, toạ độ 43.8,55.6 → 51.6,62.8 → 65.2,46.4) kèm bóng đổ mềm `#10343A` (0x3D, dịch 0.5,1.0); chấm "sun" amber radial `#FFDF8F → #F6B43F` tâm (61.5, 33.3) bán kính 5.5 + highlight trắng alpha 0x8C.
- **Monochrome:** cùng hình học (cung 270°, check, chấm tròn) với `stroke/fill #FF000000` để launcher tự tô màu theo themed icon.
- **Sinh lại asset:** `java tools/icon/IconGen.java app/src/main/res` (Java2D, cần JDK 17). Lý do chọn PNG thay vector: vector Android không có drop shadow/soft glow nhiều lớp; PNG cho cùng một kết quả render trên mọi OEM; chi phí ~268 KB cho 10 file. Lớp monochrome vẫn để vector vì chỉ là silhouette 1 màu.
- **Đã xoá:** `drawable/ic_launcher_foreground.xml` và `values/colors.xml` (chỉ chứa `ic_launcher_background` cũ, không còn dùng).
- **Lưu ý launcher Pixel (API 37):** icon nền tối đặt trong dock/hotseat có thể được launcher vẽ thêm vòng backplate màu tint (với icon HabitFlow là vòng mint `#92E4CF`) — đây là hành vi của Pixel Launcher, không phải lỗi resource; icon hiển thị sạch trên home grid và app drawer. Chi tiết điều tra: `docs/PROGRESS.md` §18.
