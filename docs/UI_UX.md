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

## 12. Neo-brutalist sticker redesign — 2026-12-23

PO nhận xét UI "hơi đơn điệu" và muốn "genz phá cách"; sau khi so sánh 3 hướng, PO chọn **Neo-brutalist sticker**. Toàn bộ màn hình chính được restyle, giữ nguyên flow, copy, test-critical string/contentDescription, analytics và logic nghiệp vụ.

### 12.1 Ngôn ngữ thị giác

- **Nền & bề mặt:** light `background #FFF4DC` (cream), `surface #FFFDF6`, `outline #17150F` (ink); dark `background #0F0E0B`, `surface #221F19`, `outline #060605`, `onSurface #F5EFE2`. `primary` violet `#6D3BF5` (light) / lime `#D4FF66` (dark); `error` giữ đỏ Material cho hành động xoá.
- **Pop palette (`Brutal.kt`):** `BrutalInk #17150F`, `BrutalLime #C6FF3D`, `BrutalViolet #7C4DFF`, `BrutalCoral #FF6B4A`, `BrutalSun #FFC93C`, `BrutalSky #5AD1F5`, `BrutalPink #FF8FB1`. Dùng có chủ đích: lime = đã check-in/CTA, amber = streak/ngày, violet = hôm nay/Pro, pink/coral = điểm nhấn phụ.
- **Đặc trưng sticker:** viền ink dày 2–2.5dp, shadow cứng lệch 3–5dp (không blur), bo góc lớn 16–28dp, sticker xoay nhẹ `-2°…+4°`, badge starburst, typography Black/ExtraBold.
- **Typography:** vẫn font hệ thống Roboto; headline `Black`, title/body `ExtraBold/SemiBold`; số liệu lớn 34–40sp Black.
- **Shapes:** `10/14/20/26/30dp`; card 22–28dp, button 16–20dp, chip/dialog full-round/28dp.
- **Chuyển động:** giữ nguyên `ConfettiBurst`, check bounce, progress pop, weekly bar animate, onboarding slide/fade — chỉ đổi màu/độ tương phản cho hợp ngôn ngữ mới (confetti đa màu trên nền lime/cream).

### 12.2 Component dùng chung (`core/designsystem/Brutal.kt`)

| Component | Đặc điểm |
|---|---|
| `BrutalCard` | Bề mặt viền ink + shadow lệch; `clickable` tuỳ chọn; content padding tuỳ biến |
| `BrutalButton` | Nền pop, viền ink, shadow lệch, min-height 48dp; `propagateMinConstraints` để vừa fillMaxWidth vừa wrap content trong header; disabled alpha 0.4 |
| `BrutalOutlineButton` | Nền surface, dùng cho hành động phụ (Settings developer) |
| `Sticker` | Nhãn pill xoay nhẹ, uppercase (ngày, "1 habit", "This week", "Wins only", "Tune up") |
| `StarburstBadge` | Badge 12 cánh (PRO, GO, YAY!) |
| `BrutalChoiceChip` | Chip chọn 1 trong nhiều (onboarding goal/habit) với nền accent khi chọn |
| `Sparkle` | Hình lấp lánh trang trí (đã bỏ coral ở ProgressScene để tránh artifact cuối progress bar) |

### 12.3 Màn hình

- **Onboarding:** header `HABITFLOW` + `Skip`; progress dots dạng pill (violet hiện tại, lime đã qua); `OnboardingScene` gradient violet + mặt trời cười + sticker-style; step 2 chip chọn habit; step 3 card preview; `Back` (surface) + `Continue`/`Start my streak` (lime) cạnh nhau.
- **Home:** sticker ngày amber + "Today" + `Try Pro`/`Pro demo` pill violet; `ProgressScene` nền lime với starburst `GO`/`YAY!`, progress bar viền ink; `Last 7 days` card với sticker `This week` pink; `My habits` + sticker số habit lime; `HabitRow` đổi nền lime khi check-in, checkbox tròn violet/viền ink, pill streak amber, 7 mini-bar; `New habit` CTA lime cố định; bottom bar là thanh sticker nổi (không phải NavigationBar) với tab đang chọn nền lime.
- **Create habit dialog:** preview nền amber, picker icon 12 ô + 8 màu, `Quick picks` chips, `Create habit` button.
- **Habit detail:** hero nền màu habit, tiêu đề + pill streak trắng viền ink, pill `Checked in today` / `Timezone-safe` trắng, 3 stat card lime/amber/pink, calendar card (done = màu habit, travel day = amber, today = trắng viền ink; chữ đổi sang trắng khi accent tối, ink khi accent sáng) + legend; CTA check-in lime/surface; dialog Delete/Rename/Appearance đồng bộ.
- **Insights:** `Insights` + sticker `Wins only`; 2 stat card lime/pink; `Top habit` card + streak pill; `Last 7 days` bar chart (hôm nay violet, ngày khác amber, viền ink).
- **Paywall:** hero gradient violet + `drawBrandLandscape` + scrim gradient tối `#24105A` 94% ở đáy để chữ trắng đọc rõ; `PRO` starburst lime; lợi ích trong card; `PlanOption` Annual/Weekly (đang chọn nền lime, radio violet, badge `Best value · Save 88%` amber); CTA `Simulate purchase` lime; close button tròn viền ink; disclaimer + Restore/Not now giữ nguyên.
- **Settings:** header + sticker `Tune up`; `PlanCard` (Pro nền lime, Free nền surface); About card; Developer card (debug) với 3 nút outline.

### 12.4 Accessibility giữ nguyên

- Touch target ≥48dp (button `heightIn(min = 48.dp/52.dp)`, checkbox toggle 48dp, chip 48dp).
- `contentDescription` test-critical giữ nguyên: `Check in <habit>`, `Checked in <habit>. Tap to undo`, `Close`, `Back`, calendar `${date} , $status`, week day `${label}, ${count} check-ins`, insights `${date}: ${done} of ${total} habits done`.
- Trạng thái selected của tab/chip/plan có `semantics { selected }` + `Role.Tab/RadioButton/Button`.
- Tương phản: chữ ink trên lime/amber/pink; chữ trắng trên violet đậm; dark mode dùng nền `#0F0E0B` với card surface sáng hơn 1 bậc và viền `#060605`.

Kiểm chứng: xem `docs/PROGRESS.md` §19.

## 13. Playful bento editorial redesign — 2026-12-23

PO phản hồi bản Neo-brutalist "phèn ỉa", chọn lại **mẫu thứ 3 — Playful bento editorial** sau khi xem lại 3 mockup ban đầu. **Mục §12 (Neo-brutalist) bị thay thế bởi mục này**; flow, copy, test-critical semantics, analytics và logic nghiệp vụ giữ nguyên. `Brutal.kt` đã bị xoá, thay bằng `Bento.kt`.

### 13.1 Ngôn ngữ thị giác

- **Nền & bề mặt:** light `background #FAF7F0` (off-white ấm), `surface #FFFFFF`, `surfaceVariant #F1ECE2`, `onSurface #17150F` (ink), `outline #B9B1A3`, `outlineVariant #E2DBCF`. Dark `background #141310`, `surface #201E1A`, `surfaceVariant #2C2924`, `onSurface/onBackground #F5F0E6`, `onSurfaceVariant #B8B0A2`, `outline #5B564C`, `outlineVariant #3A362F`.
- **Primary:** light `#17150F` (pill đen, chữ trắng); dark `#FBE08B` (Butter, chữ ink). `error #D92D20` / dark `#FF6B5E`.
- **Pastel bento (`Bento.kt`):** `BentoInk #17150F`, `BentoPaper #FAF7F0`, `BentoButter #FBE08B`, `BentoLilac #CFC4F7`, `BentoPeach #F9C6B0`, `BentoMint #BFE8C6`, `BentoSky #C4E1F7`, `BentoRose #F6B8C8`. Dùng theo vai trò: Butter = goal/CTA phụ/nổi bật, Lilac = streak/hôm nay/Pro, Peach = nhấn phụ, Mint = timezone/positive, Sky = thống kê, Rose = badge tuần.
- **Đặc trưng bento editorial:** **phẳng hoàn toàn — không viền đậm, không shadow cứng**; card bo 24–30dp; số liệu cỡ poster (30–58sp, `Black`, letter-spacing âm); micro-label uppercase letter-spacing 0.6–1.4sp; sticker badge pill xoay nhẹ `-4°…+4°`; stamp răng cưa `KEEP GOING` / `PRO`; CTA pill tròn đen (light) / Butter (dark); tab bar tối giản có hairline divider.
- **Typography:** Roboto hệ thống; `headlineLarge` Black 40/42 (−1.5sp), `headlineMedium` Black 32/36 (−1sp), `titleLarge` ExtraBold 24/29, `titleMedium` ExtraBold 18/23, body 16/24 & 14/20, label ExtraBold/Bold kèm letter-spacing.
- **Shapes:** `12/16/22/28/32dp`; card 24–30dp, dialog 30dp, chip/tab/CTA pill.
- **Chuyển động:** giữ nguyên `ConfettiBurst` (palette bento), check bounce, số `done/total` pop spring, weekly bar animate 550ms, onboarding slide+fade, progress dots co giãn.

### 13.2 Component dùng chung (`core/designsystem/Bento.kt`)

| Component | Đặc điểm |
|---|---|
| `BentoCard` | Mặt phẳng `clip(shape).background(color)` + padding tuỳ biến; `onClick` (Role.Button) tuỳ chọn; không shadow/viền |
| `BentoButton` | Pill `CircleShape`, min-height 52dp, padding 22×14, `LocalContentColor` theo `contentColor`, disabled alpha 0.38 |
| `BentoSoftButton` | Pill phụ `surfaceVariant`/`onSurface` (Settings developer) |
| `BentoBadge` | Nhãn pill uppercase 10sp ExtraBold xoay nhẹ (`this week`, `Wins only`, `Tune up`, `Upgrade`, `1 habit`) |
| `BentoStamp` | Stamp răng cưa 18 múi vẽ Canvas, chữ Black uppercase căn giữa (`KEEP\nGOING`, `PRO`) |
| `BentoChoiceChip` | Chip pill 48dp, nền accent khi chọn + check icon, `semantics { selected }` (onboarding) |
| `BentoSparkle` | Sao 4 cánh phẳng trang trí |

`HabitVisuals.kt` bổ sung `bentoHabitPastel(colorKey)` (map 8 màu habit → pastel bento) và `habitCategoryLabel(iconKey)` (`HYDRATION`, `MOVEMENT`, `LEARNING`, `MOBILITY`, `MINDSET`, `FOCUS`, `MORNING`, `WELLBEING`, `ENERGY`, `GROWTH`, `SLEEP`, `HABIT`); `HabitIconBadge` phẳng không shadow/viền; `drawBrandLandscape` phẳng (mặt trời cười + đồi mint viền ink mảnh).

### 13.3 Màn hình

- **Onboarding:** header `HABITFLOW` + `Skip`; progress dots capsule (hiện tại `primary`, đã qua Lilac); `OnboardingScene` nền pastel theo bước (Butter → Mint → Lilac) với minh họa phẳng; goal chips Lilac/Mint/Butter; habit chips Butter + custom Peach; `Write my own` + `Add`; ReadyStep card pastel + badge icon; `Back` (surfaceVariant) + `Continue`/`Start my streak` (pill đen).
- **Home:** ngày uppercase + `Today` headline + pill `Try Pro`/`Pro demo`; 2 card bento cao bằng nhau — **DAILY GOAL** (Butter, số `done/total` 58sp Black + pop, caption + câu động) và **STREAK** (Lilac, `Nd` poster + stamp `KEEP GOING` Mint); chip `Timezone-safe streak` (Mint) và `Longest active: Nd` (Peach); card `Last 7 days` trắng + badge `this week` (Rose), 7 ô (hôm nay Lilac); `My habits` + badge số habit (Mint); empty state card + `EmptyStateScene`; grid 2 cột card cao bằng nhau (pastel theo màu habit, category label uppercase, vòng check tròn ink + bounce + haptic, tên 21sp Black, streak/7-day dots/`DONE TODAY`/`NOT DONE YET`, menu `Options for <habit>`); CTA `+ New habit` pill đen full-width trong bottomBar; Create dialog (preview Butter, picker icon/màu, Quick picks, `Create habit`).
- **Habit detail:** hero `bentoHabitPastel` bo 30dp (icon badge nền trắng, tên Black, pill streak trắng, chip `Checked in today`/`Timezone-safe`, ghi chú timezone); 3 stat card cao bằng nhau Butter/Peach/Sky (số 30sp Black, tiêu đề uppercase); notice `Travel day — your streak is safe.` nền Mint; calendar card trắng (done = màu habit, travel day = Butter, today = trắng viền ink 2dp) + legend (Today viền outline); CTA `Check in today` (pill `primary`) / `Undo today's check-in` (pill `surfaceVariant`); dialog Delete/Rename/Appearance shape 30dp + `BentoButton`.
- **Insights:** `Insights` + badge `Wins only` (Butter); empty card; 2 stat card Butter/Peach (số 38sp Black); Top habit card + pill streak Butter; `Last 7 days` + badge `this week` (Rose); bar chart phẳng (hôm nay Lilac, ngày khác Butter, bo trên 12dp).
- **Paywall:** hero Lilac bo 30dp + `drawBrandLandscape` (mặt trời trên phải, đồi mint dưới phải), stamp `PRO` (Butter) góc dưới phải, badge `Upgrade` (Mint), tiêu đề `HabitFlow Pro` Black ink; banner `Pro demo is active on this device.` nền Mint; benefits card trắng; `PlanOption` phẳng (chọn nền Butter, radio ink, badge `Best value · Save 88%` Peach); CTA `Simulate purchase` pill đen; close button tròn trắng; disclaimer + `Restore purchase`/`Not now` giữ nguyên.
- **Settings:** `Settings` + badge `Tune up` (Peach); `PlanCard` (Pro Lilac ink / Free surface) + `Go Pro` pill; About card; Developer card + 3 `BentoSoftButton`; `InfoDialog` shape 30dp.
- **Tab bar:** `HorizontalDivider(outlineVariant)` + Row nền `background`; tab = icon 22dp trên label 11sp, active `onSurface`/Black, inactive `onSurfaceVariant`/SemiBold; `selectable(Role.Tab)`, min-height 52dp; route/navigation không đổi.

### 13.4 Accessibility giữ nguyên

- Touch target ≥48dp (CTA ≥52–58dp, checkbox toggle 48dp, chip 48dp, tab ≥52dp).
- `contentDescription` test-critical giữ nguyên: `Check in <habit>`, `Checked in <habit>. Tap to undo`, `Options for <habit>`, `Habit options`, `Close`, `Back`, `Previous month`, `Next month`, calendar `${date} , $status`, week day `${label}, ${count} check-ins`, insights `${date}: ${done} of ${total} habits done`, `Icon $key`, `Color $key`.
- Trạng thái selected của tab/chip/plan có `semantics { selected }` + `Role.Tab/RadioButton/Button`.
- Tương phản: chữ `BentoInk` trên mọi nền pastel (Butter/Lilac/Peach/Mint/Sky/Rose đều sáng); dark mode nền `#141310`, card pastel giữ nguyên màu sáng + chữ ink; surface tối `#201E1A` với chữ `#F5F0E6`; CTA dark dùng Butter + chữ ink.

Kiểm chứng: xem `docs/PROGRESS.md` §20.

## 14. Language screen + runtime i18n + FAB "New habit" thu gọn (2026-12-24)

### 14.1 Màn hình chọn ngôn ngữ (giống Mixora)

- **First run (compact 2026-12-25):** sau splash gate, trước onboarding — `LanguageScreen(firstRun = true)`: `Spacer(10.dp)` + tiêu đề `Choose your language` (26sp/30sp Black), subtitle `Pick the language you're most comfortable with. You can change it later in Settings.` (13sp/17sp Medium), 6dp trước danh sách; `LazyVerticalGrid` **2 cột** (spacing 8dp, key = language code) với hàng `Default language` full-width (`GridItemSpan(maxLineSpan)`) + 17 ngôn ngữ còn lại dạng tile 2 cột (English, Español, Deutsch, Português, हिन्दी, Tiếng Việt, العربية, Français, Bahasa Indonesia, Filipino, ไทย, 中文, 日本語, 한국어, Italiano, Nederlands, Türkçe); tile bo 16dp, `heightIn(min=48.dp)`, tên tiếng Anh 13sp/17sp SemiBold/Black + tên bản ngữ 11sp/14sp Medium (`maxLines=1`, ellipsis), chọn nền `BentoButter` + `SelectedCheck` tròn 18dp ink; `Role.RadioButton` + `semantics { selected }`; nút `Start now` (BentoButton đen, `minHeight=48.dp`, padding 16/10dp, chữ 15sp/18sp ExtraBold) chỉ hiện khi đã chọn (AnimatedVisibility). Chưa chọn thì chưa qua màn (lưu `language_code` vào DataStore; `null` = chưa chọn, `""` = theo ngôn ngữ thiết bị). Native ad `LanguageNativeAdSlot` nằm dưới CTA, padding top 6dp.
- **Settings → Language:** cùng màn `firstRun = false`, header back 48dp + `Language` (`headlineSmall` Black), grid 2 cột như trên, preselect mã đang lưu (`""` nếu đang theo thiết bị), nút `Apply` (`minHeight=48.dp`, 15sp/18sp ExtraBold) luôn hiện (enabled khi DataStore đã load); đổi xong pop về Settings và toàn app đổi ngay. Row `Language` trong Settings hiển thị tên tiếng Anh của ngôn ngữ hiệu lực.
- **i18n runtime không dùng appcompat/strings.xml:** `core/i18n/AppLanguage` (18 mã), `AppStrings` nạp `assets/i18n/<code>.json` (key = chuỗi tiếng Anh, thiếu key/bảng thì fallback tiếng Anh), `LocalStrings` + `tr(key, args)` cho Compose, `AppStrings.t(...)` cho semantics/lambda scope, `localizedMessage(...)` map message động từ ViewModel (Bonus slot, Pick limit), `rememberDateFormatter(pattern)` theo `LocalStrings.current.locale`. Arabic bật `LocalLayoutDirection.Rtl` + `android:supportsRtl="true"` (icon `ArrowBack` dùng bản AutoMirrored). ViewModel vẫn phát message tiếng Anh để unit test không phụ thuộc locale; debug section trong Settings giữ tiếng Anh có chủ đích.
- **Bản dịch:** sinh tự động bằng `tools/i18n/translate.mjs` (Google Translate gtx, batch 20 key, kiểm tra placeholder `{0}`/`{1}`, fallback per-key, override tay tại `tools/i18n/overrides/<code>.json`) từ `tools/i18n/keys.json` (199 key, sinh bởi `tools/i18n/extract_keys.py`). Tiếng Việt đã được rà và override tay các thuật ngữ habit (Streak → Chuỗi ngày, Check in → Điểm danh, Insights → Thống kê, Go Pro → Nâng cấp Pro, Journal → Viết nhật ký, category labels…). 16 ngôn ngữ còn lại là bản máy dịch nháp, cần native review trước khi launch thật.

### 14.2 FAB "New habit" (bottom-right, collapse khi scroll)

- Thay CTA full-width trong bottomBar bằng **floating pill** góc dưới-phải overlay trên `LazyColumn` (căn `BottomEnd` trong cột max 620dp, padding end/start 20dp, bottom 14dp); `LazyColumn` tăng `contentPadding` bottom lên 96dp để card cuối không bị FAB che.
- **Trạng thái:** đứng yên → pill `+ New habit` (icon Add + label, `minHeight = 58.dp`, `horizontalPadding = 22.dp`); đang cuộn (`listState.isScrollInProgress` qua `derivedStateOf`) → thu còn nút tròn `+` (`horizontalPadding = 17.dp`, `animateContentSize`, label `AnimatedVisibility` fade + shrink ngang, icon Add vẫn giữ `contentDescription = tr("New habit")` khi collapsed để accessibility/test bấm được); ngừng cuộn → tự giãn lại thành pill. `contentDescription` của FAB giữ nguyên `New habit` nên test hiện có (`HabitFlowUiTest`) vẫn pass.
- Trong RTL (Arabic) FAB mirror sang góc dưới-trái theo `LocalLayoutDirection` (hành vi chuẩn Compose).

## 15. Nhắc nhở hằng ngày trong Habit detail (2026-12-24)

- **`ReminderCard`** (`BentoMint` BentoCard) nằm trong Habit detail (ẩn nếu habit đã archive): hàng `Daily reminder` với `Switch` (semantics `Role.Switch`, contentDescription = label), dòng phụ `Every day at {0}` (định dạng giờ theo locale thiết bị, ví dụ `9:00 AM`) khi đã đặt hoặc `Get a gentle nudge to check in.` khi chưa, và nút `BentoSoftButton` `Change time`.
- **Chọn giờ:** Material3 `TimePicker` trong `AlertDialog` tiêu đề `Reminder time` (mặc định `09:00`), nút `Cancel` / `Save`. Lưu thành công → cập nhật card + hẹn alarm + log `habit_reminder_set`.
- **Quyền thông báo (Android 13+):** bật switch lần đầu sẽ xin `POST_NOTIFICATIONS`; nếu bị từ chối hoặc thông báo đang tắt ở hệ thống → snackbar `Notifications are off. Turn them on in system settings to get reminders.`.
- **Settings:** hàng đầu tiên `Notifications` (trạng thái `On`/`Off`, refresh khi resume) mở `Settings.ACTION_APP_NOTIFICATION_SETTINGS`.
- **Notification:** icon nhỏ `ic_notification` (vector một nét), channel `habit_reminders` (IMPORTANCE_HIGH, tên/mô tả đã dịch), tiêu đề tên habit, body theo streak (`Keep your {0}-day streak going — tap to check in.` hoặc `A tiny win is waiting — tap to check in.`), `BigTextStyle`, `autoCancel`; tap mở `MainActivity` (singleTop) và điều hướng `habit/{id}`. Copy tiếng Anh, đã có bản dịch 16 ngôn ngữ (tổng 212 key).

## 16. Settings redesign + placement native/banner mới (2026-12-25)

### 16.1 Settings

- **`PlanCard`** ở đầu màn: bento card hero — Free dùng nền **lilac**, Pro dùng nền **mint** kèm stamp `PRO`; hiển thị plan hiện tại + CTA `Go Pro`/`Pro demo`; giữ test tag/semantics cũ.
- **Nhóm `Notifications` + `Language`:** hàng `Notifications` có `StatusPill` `On`/`Off` (refresh khi resume) mở cài đặt thông báo hệ thống; hàng `Language` có icon globe + tên ngôn ngữ hiện tại, mở Language screen.
- **Nhóm `About`:** `Privacy policy`, `Privacy options` (chỉ hiện khi UMP yêu cầu), `Terms`, `Version`; `SectionTitle("About")`.
- **Nhóm `Developer`** (chỉ debug build): trạng thái Firebase/flags, `Refresh remote config`, hàng `Ads debug` mở dialog 10 toggle theo placement (`Ads enabled`, `Launch interstitial`, `In-app interstitial`, `App open ad`, `Rewarded ad`, `Native ad on Home`, `Native Language 1`, `Native Language 2 (click)`, `Native Full (Onb 2→3)`, `Banner Habit Detail`) + `Use Remote Config values`; InfoRows thêm 4 dòng unit mới; `Reset onboarding`, `Reset demo entitlement`.
- **Row style:** icon pastel tròn theo token bento, tiêu đề + subtitle, chevron; giữ nguyên flow/copy/analytics, không đổi contentDescription/test-critical.

### 16.2 Màn hình có ad mới

- **Language screen (first run):** dưới grid ngôn ngữ 2 cột (compact 2026-12-25) + CTA `Start now` có **native card slot 1** (`language_native_1`, floor `high`, padding top 6dp); khi người dùng chạm chọn ngôn ngữ lần đầu, slot **crossfade sang slot 2** (`language_native_2`, preload sẵn, floor `normal`). Ad nằm trong layout, không che CTA; popup AdMob Native Validator (test ad) đã được tắt để không che nút `Start now`.
- **Onboarding — bước 2→3:** sau khi bấm `Continue` ở bước `Pick your first habits`, hiện **full-screen native overlay** `onboarding_native_full` (nền tối mờ phủ màn hình, card native với badge `Ad`, media 16:9, icon, headline/body, CTA `INSTALL`, nút `Close` góc trên). Chỉ hiện khi ad ready + consent + online + chưa Premium + cờ bật; nếu chưa sẵn sàng thì đi thẳng sang bước `ready`. Đóng overlay → vào bước `ready`.
- **Habit detail:** **anchored adaptive banner** `habit_detail_banner` gắn `Scaffold.bottomBar` (dưới nội dung, không đè lịch sử/nút), shimmer khi load, teardown khi rời màn; hiển thị `Test Ad` với test unit ID.
- **Home collapse native:** palette-aware light/dark (`rememberAdPalette()`), media `FIT_CENTER`, thẻ lớn overlay + strip dưới bottom nav như §13; màu surface/border/badge/shimmer theo theme thay vì tối hard-code.
