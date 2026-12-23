---
name: security-review
description: Review code HabitFlow và repo trước khi commit/release: rò rỉ secret, quyền Android, dữ liệu người dùng, dependency, ad SDK, hành vi paywall và chất lượng code.
---

# Security & Code Review

## Nhiệm vụ

Ngăn secret bị commit, giảm rủi ro bảo mật/quyền riêng tư, và đảm bảo code đúng kiến trúc, dễ bảo trì, không có lỗi nghiêm trọng trước khi release.

## Quy trình

1. **Đọc nguồn:** `AGENTS.md`, `docs/ARCHITECTURE.md`, `docs/TIMEZONE_STRATEGY.md`, `docs/MONETIZATION.md`, `docs/ANALYTICS.md`, `docs/REQUIREMENTS.md`.
2. **Secret scan trước mỗi commit/release:**
   - Kiểm tra `git diff --cached`, `git status`, danh sách file stage.
   - Không có `google-services.json`, `*.jks`, `*.keystore`, `.env`, `local.properties`, token, mật khẩu, private key.
   - Tìm pattern như `AIza`, `BEGIN PRIVATE KEY`, `client_secret`, `password=` trong diff (cảnh báo, không in toàn bộ giá trị).
3. **Review bảo mật Android:**
   - Quyền tối thiểu trong Manifest (INTERNET, ACCESS_NETWORK_STATE, POST_NOTIFICATIONS nếu có reminder).
   - `allowBackup=false` hoặc cấu hình backup an toàn; không export component không cần thiết.
   - Không log dữ liệu nhạy cảm; WebView/intent/deep link an toàn nếu có.
   - Dependency từ repo chính thức; không thêm SDK lạ chưa xác minh.
4. **Review quyền riêng tư/Analytics:** không gửi habit name hay PII; không thu thập advertising ID ngoài phạm vi SDK; có privacy note trong app/docs.
5. **Review code:**
   - Đúng boundary UI/domain/data; không block main thread; lifecycle-safe (không leak Activity; hủy preload ad đúng lúc).
   - Xử lý lỗi/no-fill/offline; không crash khi thiếu mạng hoặc Firebase config.
   - Test đi kèm cho logic quan trọng; không skip test.
   - Không over-engineering, không code chết, không TODO bỏ dở ở P0.
6. **Phân loại phát hiện:** Blocker / Major / Minor / Nit; ghi rõ file:line, tác động, đề xuất sửa. Blocker phải sửa trước khi release.

## Guardrails

- Không sửa secret bằng cách xóa lịch sử git (rewrite) khi chưa có PO phê duyệt; báo ngay nếu phát hiện secret đã commit.
- Không tự động push hoặc public repo.
- Không chấp nhận "tạm ổn" cho lỗi rò rỉ dữ liệu hoặc crash launch.

## Đầu ra

- Báo cáo review (phát hiện + mức độ + trạng thái).
- Xác nhận "no secrets staged" trước commit/release.
- Ghi quyết định vào `docs/PROGRESS.md` hoặc PR/commit message.
