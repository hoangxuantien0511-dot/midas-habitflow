# Timezone Strategy — Streak đúng khi bay qua múi giờ

Đây là phần dễ sai nhất của đề bài. Tài liệu này định nghĩa mô hình dữ liệu, thuật toán và bộ test bắt buộc. Mọi implementation phải khớp với tài liệu này (hoặc cập nhật tài liệu kèm lý do trước).

## 1. Nguyên tắc

1. **Đơn vị của habit là "ngày địa phương của người dùng" (`LocalDate`), không phải UTC day.** Một check-in lúc 23:50 giờ New York vẫn thuộc ngày New York, dù UTC đã sang ngày hôm sau.
2. **Mỗi check-in lưu cả Instant và ngữ cảnh địa phương:** `localDate` (ngày tại thời điểm check-in), `zoneId` (IANA), `utcOffsetSeconds`.
3. **"Hôm nay" luôn tính theo timezone hiện tại của thiết bị:** `clock.instant().atZone(currentZone).toLocalDate()`.
4. **Một habit tối đa một check-in mỗi ngày địa phương** (unique index `(habitId, localDate)`); check-in lặp là idempotent.
5. **Đổi timezone không viết lại lịch sử:** check-in cũ giữ nguyên `localDate` đã ghi. Chỉ trạng thái "hôm nay" và cách tính streak thay đổi theo ngày hiện tại.
6. **Ngày bị "nhảy" khi bay về phía đông** (ví dụ Mỹ → Nhật, mất một ngày lịch) được ghi nhận là **bridge day**: không tính là ngày hoàn thành, nhưng không phá streak. Bridge chỉ áp dụng cho khoảng dịch chuyển thực sự do timezone (xem §3), không miễn trừ việc bỏ lỡ nhiều ngày.
7. **Bay về phía tây** (ngày địa phương lặp lại) không làm mất streak và không cộng thêm ngày: check-in theo `localDate` vẫn chỉ có một bản ghi/ngày; nếu hôm qua (theo lịch đã ghi) vẫn còn thì streak giữ nguyên.

## 2. Mô hình dữ liệu

```kotlin
// Room: check_ins — unique index (habitId, localDate)
data class CheckInEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val habitId: Long,
    val localDate: String,        // ISO yyyy-MM-dd, ngày địa phương lúc check-in
    val checkedInAt: Long,        // epoch millis (Instant)
    val zoneId: String,           // IANA, vd "America/New_York"
    val utcOffsetSeconds: Int     // vd -18000
)

// Room: calendar_bridges — unique index (localDate, reason)
data class BridgeDayEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val localDate: String,        // ISO yyyy-MM-dd — ngày không tồn tại với user
    val reason: String,           // "travel_skip"
    val createdAt: Long
)

// Room: zone_observations (singleton id=1) hoặc DataStore
data class ZoneObservation(
    val observedAt: Long,         // Instant lần quan sát gần nhất
    val observedLocalDate: String,// ngày địa phương tại lần quan sát đó
    val observedZoneId: String
)
```

Quan sát timezone (`ZoneObservation`) được cập nhật **mỗi khi app foreground/resume**, khi check-in/undo, và khi nhận broadcast đổi ngày/giờ/timezone. Nó phản ánh "lần cuối user thực sự ở múi giờ nào, ngày nào" — kể cả khi họ không check-in.

## 3. Travel reconciliation (phát hiện ngày bị nhảy)

Gọi khi app khởi động/resume/check-in/đổi timezone, trước khi tính streak:

```text
Input:
  observation   = lần quan sát trước (nếu có)
  nowInstant    = clock.now()
  currentZone   = timeProvider.currentZone()
  currentToday  = nowInstant.atZone(currentZone).toLocalDate()

Nếu chưa có observation:
  lưu observation = (nowInstant, currentToday, currentZone)
  return

projectedPrevDate = observation.observedAt.atZone(currentZone).toLocalDate()
shiftDays = ChronoUnit.DAYS.between(observation.observedLocalDate, projectedPrevDate)

Nếu shiftDays > 0:
  // User đã "nhảy" qua shiftDays ngày lịch do tăng offset (bay về phía đông / đổi zone)
  // Giới hạn an toàn: tối đa MAX_BRIDGE_DAYS (ví dụ 2) ngày mỗi lần reconcile,
  // và mọi ngày bridge phải nằm giữa observedLocalDate và currentToday (exclusive).
  for offset in 1..min(shiftDays, MAX_BRIDGE_DAYS):
      bridgeDate = observation.observedLocalDate.plusDays(offset)
      nếu bridgeDate < currentToday:
          insert bridge(bridgeDate, reason="travel_skip") nếu chưa có

// shiftDays <= 0: bay về phía tây (ngày lặp lại) hoặc không đổi — không tạo bridge.
// Không bao giờ tạo bridge cho khoảng thời gian app không mở (offline lâu):
//   ví dụ observation 4 ngày trước, bay đông 1 ngày:
//   projectedPrevDate = observedLocalDate + 1; shiftDays = 1
//   → chỉ bridge đúng ngày bị nhảy (observed+1); 3 ngày còn lại vẫn là ngày bỏ lỡ và phá streak.

Cập nhật observation = (nowInstant, currentToday, currentZone)
```

**Giải thích vì sao dùng `projectedPrevDate`:** lấy Instant của lần quan sát trước, chiếu vào timezone hiện tại. Nếu offset hiện tại lớn hơn offset cũ, cùng một Instant sẽ rơi vào ngày muộn hơn → chênh lệch chính là số ngày lịch bị nhảy. Ví dụ:

- 22:00 ngày 10/03 giờ New York (UTC-5) = 03:00 ngày 11/03 UTC.
- Bay tới Tokyo (UTC+9): cùng Instant đó là 12:00 ngày 11/03 → `projectedPrevDate = 11/03`, `observedLocalDate = 10/03` → `shiftDays = 1` → bridge ngày 11/03 (nếu hôm nay ≥ 12/03; nếu hôm nay = 11/03 thì chưa cần bridge vì 11/03 đang là "hôm nay").
- Bay ngược lại Tokyo → New York: offset giảm → `shiftDays` âm → không bridge; ngày có thể lặp lại, xử lý ở §4 (westward grace).

**Giới hạn & an toàn:**

- `MAX_BRIDGE_DAYS = 2` (không thể bay qua quá ±1 ngày lịch trong một chuyến liên tục; đặt 2 để bao trùm chuyến bay dài + đổi ngày). Nếu `shiftDays` lớn hơn (dữ liệu bất thường hoặc user đổi máy), chỉ bridge tối đa 2 ngày, phần còn lại coi như ngày thường.
- Không tin tuyệt đối đồng hồ thiết bị (user có thể chỉnh tay); đây không phải security boundary, chỉ cần hành vi hợp lý. Có thể bỏ qua thay đổi thời gian bất thường (ví dụ lùi ngày) bằng cách vẫn cập nhật observation; không tạo ngày tương lai.
- Bridge là **global** (không gắn habitId): ngày không tồn tại với user thì không tồn tại với mọi habit.

## 4. Thuật toán tính streak

Cho một habit:

- `S` = tập `LocalDate` đã check-in của habit (từ `check_ins`).
- `B` = tập `LocalDate` là bridge day (từ `calendar_bridges`, `reason = travel_skip`).
- `today` = ngày địa phương hiện tại.

### 4.1 Current streak

```text
fun currentStreak(S: Set<LocalDate>, B: Set<LocalDate>, today: LocalDate): Int {
    // 1) Bay về phía tây (ngày lặp lại): nếu ngày mai (today+1) đã check-in, user đã
    //    sống qua ngày đó trước khi ngày local lặp lại. Anchor = today+1 để đếm cả
    //    today+1 lẫn today (nếu today cũng đã check-in) — khớp TZ-10/TZ-11.
    //    Không bao giờ cộng trùng một localDate vì S là tập ngày địa phương.
    // 2) Nếu hôm nay chưa check-in:
    //    - Nếu hôm qua (today-1) đã check-in hoặc là bridge → streak vẫn còn "sống",
    //      bắt đầu đếm lùi từ hôm qua (chưa đến nửa đêm nên chưa coi là đứt).
    // 3) Nếu hôm nay đã check-in → anchor = today.
    // 4) Đếm lùi từ anchor: ngày ∈ S thì +1; ngày ∈ B thì +0 nhưng tiếp tục; còn lại dừng.
    val anchor: LocalDate = when {
        today.plusDays(1) in S -> today.plusDays(1)      // westward repeat (TZ-10, TZ-11)
        today in S -> today
        today.minusDays(1) in S || today.minusDays(1) in B -> today.minusDays(1)
        else -> return 0
    }
    var count = 0
    var d = anchor
    while (d in S || d in B) {
        if (d in S) count++
        d = d.minusDays(1)
    }
    return count
}
```

> **Ghi chú phiên bản (2026-12-23, Phase 1):** pseudocode ban đầu kiểm tra `today in S` trước `today+1 in S`, khiến kịch bản TZ-11 (check-in 12/03 Tokyo, bay về NY còn 11/03, check-in 11/03) chỉ trả về 1 thay vì 2 như bảng §4.1 yêu cầu. Đã đảo thứ tự ưu tiên `today+1` lên trước (không thay đổi TZ-10: vẫn 1) và có unit test `StreakCalculatorTest.TZ-11` chứng minh.

**Kiểm tra các tình huống:**

| Tình huống | Kết quả | Giải thích |
|---|---|---|
| Check-in hôm nay, hôm qua, hôm kia | 3 | Đếm thường |
| Hôm qua check-in, hôm nay chưa | 1 (hoặc N) | Streak còn sống tới hết hôm nay theo giờ địa phương |
| Bỏ hôm qua (không check-in, không bridge), hôm nay chưa check-in | 0 | Đứt streak |
| Bỏ hôm qua, hôm nay đã check-in | 1 | Bắt đầu chuỗi mới từ hôm nay |
| Bay đông: check-in 10/03 (NY), bay tới Tokyo, hôm nay 12/03, ngày 11/03 là bridge | 1 (nếu chưa check-in 12/03) | 12/03 chưa check-in, 11/03 ∈ B → anchor 11/03 → 11/03 +0, 10/03 +1; không mất streak |
| Check-in thêm 12/03 | 2 | 12/03 +1, 11/03 +0, 10/03 +1 |
| Bay tây: check-in 12/03 (Tokyo), bay về NY, hôm nay lại là 11/03 | 1 | `today+1 = 12/03 ∈ S` → anchor 12/03 → đếm 12/03 = 1; không cộng trùng ngày 11/03 (chưa check-in) |
| Bay tây, hôm nay 11/03, check-in 11/03 sau khi đã check-in 12/03 | 2 | Hai ngày địa phương khác nhau 11/03, 12/03; tính là 2 ngày (hợp lý: user sống qua cả hai ngày) |
| Hôm nay 12/03, chỉ có check-in 10/03, 11/03 bridge, 12/03 chưa | 1 | Không mất streak do bridge; chưa check-in hôm nay nhưng streak còn sống |

> **Ghi chú về trường hợp bay tây rồi check-in trùng ngày:** nếu user đã check-in ngày 11/03 trước khi bay (giờ Tokyo), sang NY vẫn ngày 11/03 → `localDate` 11/03 đã có → toggle sẽ là **undo** chứ không tạo bản ghi mới. UI hiển thị đúng trạng thái "đã check-in hôm nay". Đây là hành vi idempotent theo ngày địa phương, chấp nhận được và nhất quán.

### 4.2 Best streak (longest)

```text
fun bestStreak(S: Set<LocalDate>, B: Set<LocalDate>): Int {
    if (S.isEmpty()) return 0
    val sorted = S.sorted()
    var best = 1
    var run = 1
    for (i in 1 until sorted.size) {
        val prev = sorted[i - 1]
        val cur = sorted[i]
        val gap = ChronoUnit.DAYS.between(prev, cur)
        // Hai ngày check-in liên tiếp trong chuỗi nếu mọi ngày ở giữa đều là bridge.
        val bridged = gap > 1 && (1 until gap).all { prev.plusDays(it.toLong()) in B }
        run = if (gap == 1L || bridged) run + 1 else 1
        best = maxOf(best, run)
    }
    return best
}
```

- Bridge không làm tăng best streak (chỉ nối các ngày có check-in thật).
- Check-in trong tương lai (do chỉnh đồng hồ) không nên xuất hiện trong thực tế; nếu có, best streak vẫn tính theo tập S — ghi nhận là edge case không ưu tiên.

### 4.3 Trạng thái UI

- `checkedToday = today in S` (chỉ check-in hôm nay mới tính là đã hoàn thành hôm nay; bridge không làm `checkedToday = true`).
- `isTodayBridge = today in B` → hiển thị ghi chú nhỏ "Travel day — your streak is safe" (nếu hôm nay là bridge; thường bridge nằm ở quá khứ sau reconcile).
- `last7Days = (6 downTo 0).map { today.minusDays(it) }` với trạng thái `Done / Missed / Bridge / Future?`; ngày bridge hiển thị khác (không tính done).

## 5. Đồng bộ "hôm nay" theo thời gian thực

- `TimeProvider.observeToday()` phát `TodaySnapshot(instant, zoneId, today)` khi:
  - App vào foreground (`ProcessLifecycleOwner` ON_START) — bắt thay đổi timezone/ngày khi app ở background.
  - Broadcast `Intent.ACTION_TIMEZONE_CHANGED`, `ACTION_DATE_CHANGED`, `ACTION_TIME_CHANGED` (đăng ký động với `ContextCompat.registerReceiver(..., RECEIVER_NOT_EXPORTED)` trên API 33+).
  - Ticker `delay` tới nửa đêm kế tiếp theo zone hiện tại (tính bằng `ZonedDateTime` để đúng cả ngày DST 23h/25h); sau khi phát, lên lịch lại cho nửa đêm tiếp theo.
- Mỗi lần snapshot mới: chạy `ReconcileClockUseCase` (ghi bridge nếu cần) rồi cập nhật observation; các Flow Room tự phát lại và UI tính streak theo `today` mới.
- Không dùng `AlarmManager`/WorkManager cho P0 (không cần reminder); ticker trong process đủ cho khi app đang mở. Khi app mở lại từ background, reconcile + observeToday xử lý phần thời gian đã trôi qua.

## 6. Check-in / Undo semantics

- **Check-in:** nếu chưa có bản ghi `(habitId, today)` → insert với `checkedInAt=now`, `zoneId=currentZone.id`, `utcOffsetSeconds=currentZone.rules.getOffset(now).totalSeconds`; nếu đã có → không tạo trùng (UI toggle sẽ gọi undo thay vào đó).
- **Undo:** xóa bản ghi `(habitId, today)`; không đụng bridge; streak tự tính lại qua Flow.
- **Archive:** set `archivedAt`; ẩn khỏi Home nhưng giữ check-in và lịch sử; không tính vào progress hôm nay.
- **Delete:** xóa habit + check-in liên quan (CASCADE); không xóa bridge (global).
- **Edit tên:** giữ nguyên lịch sử; không tạo ngày mới.

## 7. Các kịch bản test bắt buộc

Dùng `FakeTimeProvider` (set `Instant` + `ZoneId` tùy ý), không phụ thuộc giờ hệ thống. Tên test gợi ý:

| # | Kịch bản | Thiết lập | Kỳ vọng |
|---|---|---|---|
| TZ-01 | Check-in đêm muộn giờ Mỹ | Zone `America/New_York`, 23:50 ngày 10/03 (đã là 11/03 UTC) | `localDate=10/03`, `checkedToday=true` ngày 10/03; UTC day không ảnh hưởng |
| TZ-02 | Streak cơ bản | Check-in liên tiếp 3 ngày, hôm nay đã check-in | current=3, best=3, checkedToday=true |
| TZ-03 | Streak còn sống trong ngày | Check-in hôm qua, hôm nay chưa | current=1, checkedToday=false |
| TZ-04 | Đứt streak | Check-in hôm kia, bỏ hôm qua, hôm nay chưa | current=0 |
| TZ-05 | Bắt đầu lại | Check-in hôm nay sau khi đứt | current=1 |
| TZ-06 | Undo hôm nay | Check-in hôm nay rồi undo | current giảm đúng; checkedToday=false; bản ghi bị xóa |
| TZ-07 | Idempotent | Gọi check-in 2 lần cùng ngày | Chỉ 1 bản ghi; streak không đổi |
| TZ-08 | Bay đông qua đổi ngày | Check-in 10/03 NY; chuyển sang `Asia/Tokyo`, instant tương ứng 12/03 Tokyo; reconcile | Bridge 11/03 được tạo; current không mất (xem §4.1); checkedToday=false ngày 12/03 |
| TZ-09 | Bay đông rồi check-in tiếp | Tiếp TZ-08, check-in 12/03 | current=2 (12/03 + 10/03, bỏ qua bridge 11/03); best=2 |
| TZ-10 | Bay tây lặp ngày | Check-in 12/03 Tokyo; đổi sang NY, hôm nay 11/03 | current=1 (anchor 12/03); checkedToday=false; không tạo bridge |
| TZ-11 | Bay tây rồi check-in ngày lặp | Tiếp TZ-10, check-in 11/03 | current=2; best=2; hai bản ghi 11/03, 12/03 |
| TZ-12 | Offline lâu + bay | Observation 4 ngày trước; bay đông 1 ngày; hôm nay cách observation 5 ngày | Chỉ bridge 1 ngày bị nhảy; các ngày bỏ lỡ khác vẫn phá streak |
| TZ-13 | DST spring forward | Zone có DST, check-in 23:30 ngày trước và 00:30 ngày sau (ngày 23h) | Hai `localDate` liên tiếp; streak=2 |
| TZ-14 | DST fall back | Ngày 25h, check-in 2 lần trong ngày (khác giờ) | Cùng `localDate`; idempotent, chỉ 1 bản ghi |
| TZ-15 | Đổi timezone không bay (đổi setting) | User đổi zone làm ngày nhảy 1 | Xử lý như bay đông (bridge) — nhất quán |
| TZ-16 | Lùi ngày (bay tây / chỉnh giờ) | `shiftDays < 0` | Không tạo bridge; không trừ streak oan |
| TZ-17 | Best streak có bridge | Check-in 10/03, 11/03 bridge, 12/03 | best=2, current=2 (nếu hôm nay 12/03 đã check-in) |
| TZ-18 | Nhiều habit | Habit A check-in liên tiếp, Habit B bỏ ngày | Streak tính độc lập; bridge global áp dụng cả hai |
| TZ-19 | Archive/Delete | Archive habit có streak | Không tính vào Home; lịch sử còn; delete xóa cascade |
| TZ-20 | Persistence | Ghi check-in, đóng/mở DB (in-memory hoặc reopen) | Dữ liệu còn; unique index chặn trùng |

Ngoài unit test pure cho `StreakCalculator`/`TravelReconciler`, cần integration test Room+repository cho TZ-06/07/08/20 và ít nhất một UI/manual test đổi timezone trên emulator (`adb shell cmd alarm set-timezone ...` hoặc Settings).

## 8. Giới hạn đã biết (ghi rõ, không che giấu)

- Không chống gian lận đồng hồ thiết bị (không phải security boundary).
- Bridge tin vào observation gần nhất; nếu user xóa dữ liệu app hoặc đổi thiết bị giữa chuyến bay, không thể tái tạo chính xác lịch sử di chuyển — khi đó chỉ dữ liệu còn lại được dùng.
- Bay qua nhiều chặng liên tiếp không mở app (ví dụ +1 ngày rồi -1 ngày rồi +1 ngày) chỉ được reconcile theo observation cuối; `MAX_BRIDGE_DAYS=2` giới hạn số bridge để tránh lạm dụng.
- Check-in trong tương lai do chỉnh đồng hồ có thể xuất hiện trong tập S; không ảnh hưởng current streak theo thuật toán trên (anchor không nhảy tới tương lai trừ trường hợp +1 ngày westward grace), nhưng best streak có thể bị ảnh hưởng — chấp nhận ở P0.
