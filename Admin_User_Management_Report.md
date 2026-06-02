# Báo Cáo: Admin User Management

## A. File đã tạo/sửa
- **Tạo mới**:
  - `com.ndt.ecommerce.user.dto.response.AdminUserResponse`: DTO Response dùng để trả về thông tin user cho Admin mà không bao gồm password/passwordHash.
  - `com.ndt.ecommerce.user.specification.UserSpecification`: Chứa logic query động để filter theo `keyword`, `status` và `roleName`.
  - `com.ndt.ecommerce.user.service.AdminUserService`: Xử lý nghiệp vụ cho phần Admin quản lý user (lấy danh sách, chi tiết, lock, unlock, soft delete).
  - `com.ndt.ecommerce.user.controller.AdminUserController`: Controller expose các API endpoints.
- **Sửa đổi**:
  - `com.ndt.ecommerce.user.repository.UserRepository`: Kế thừa thêm `JpaSpecificationExecutor<User>` để hỗ trợ query động bằng Specification.

## B. Giải thích admin user list/filter
- **API**: `GET /api/v1/admin/users`
- **Logic**: Nhận các tham số filter tuỳ chọn `keyword`, `status`, `roleName` và tham số phân trang, sắp xếp `page`, `size`, `sortBy`, `sortDirection`.
- **Validation**: Đã bổ sung logic kiểm tra các field an toàn (ví dụ: `sortBy` chỉ được trong tập hợp hợp lệ, nếu không sẽ default về `createdAt`).
- **Implementation**: Sử dụng `Specification<User>` để dynamically build các mệnh đề `LIKE` cho `email`, `fullName`, `phoneNumber` và `EQUAL` cho `status`, `roleName`. Kết quả query được map sang `PageResponse<AdminUserResponse>`.

## C. Giải thích admin user detail
- **API**: `GET /api/v1/admin/users/{userId}`
- **Logic**: Tìm user theo ID bằng `UserRepository`. Nếu không tìm thấy, hệ thống sẽ ném ra `ResourceNotFoundException`.
- **Kết quả trả về**: Chuyển đổi Entity sang `AdminUserResponse` để loại bỏ `passwordHash` ra khỏi response body, đảm bảo tính bảo mật.

## D. Giải thích lock user
- **API**: `PATCH /api/v1/admin/users/{userId}/lock`
- **Logic**: Khi Admin thực hiện lock một user:
  1. Kiểm tra xem user có tồn tại không.
  2. Đảm bảo Admin không được tự khoá chính mình (ném `BadRequestException`).
  3. Kiểm tra xem user đã bị soft delete chưa (nếu DELETED thì không thể lock).
  4. Nếu user đang ở trạng thái LOCKED, API sẽ idempotently trả về user hiện tại.
  5. Cập nhật trạng thái của user sang `LOCKED` và lưu lại qua `UserRepository.save()`.

## E. Giải thích unlock user
- **API**: `PATCH /api/v1/admin/users/{userId}/unlock`
- **Logic**: Quá trình ngược lại với lock:
  1. Nếu user ở trạng thái `DELETED`, không cho phép unlock.
  2. Đổi trạng thái user từ `LOCKED` thành `ACTIVE`.
  3. Sau khi cập nhật, lưu xuống DB. User khi đăng nhập với email và password đúng sẽ nhận được token bình thường do trạng thái hiện tại là `ACTIVE` (`isEnabled() == true`).

## F. Giải thích soft delete user và xử lý email unique
- **API**: `DELETE /api/v1/admin/users/{userId}`
- **Logic Soft Delete**: 
  - Không thực hiện gọi `userRepository.delete(user)` để giữ nguyên data, orders, carts... cho audit/lịch sử.
  - Đổi `status` thành `DELETED` và gán `deletedAt = LocalDateTime.now()`.
- **Xử lý Email Unique**: 
  - Khi người dùng bị xoá, email của họ được đổi thành định dạng `[email_cũ]_deleted_[timestamp]`. Việc thêm timestamp giúp tránh trường hợp bị lặp khi user tạo mới với email cũ rồi bị xoá thêm lần nữa. Nhờ suffix này, hệ thống cho phép đăng ký lại một account mới với email gốc mà không bị vi phạm constraint `UNIQUE(email)`.

## G. Giải thích chặn admin tự lock/delete chính mình
- Được thực hiện trong `AdminUserService` bằng phương thức `isCurrentUser(userId)`:
  - Phương thức này sẽ so sánh ID truyền vào với `SecurityUtils.getCurrentUserId()`.
  - Nếu kết quả trả về `true` khi gọi Lock/Delete, hệ thống ngay lập tức throw `BadRequestException("Cannot lock/delete yourself")`.

## H. Kết quả test Postman
- **Không token**: Gọi `GET /api/v1/admin/users` trả về lỗi **401 Unauthorized**.
- **USER token**: Gọi bằng JWT của tài khoản có Role User trả về lỗi **403 Forbidden**.
- **ADMIN token**: Trả về Http Status **200 OK**.
- **List/filter**: Test các tham số `keyword`, `status`, `roleName` trả về đúng danh sách đã lọc, cấu trúc `PageResponse` với `content` chứa danh sách DTO an toàn, có page và totalElements đúng.
- **Detail**: Lấy thành công detail user, trường `passwordHash` không xuất hiện.
- **Lock user**: Thực hiện thành công, `status` trở thành `LOCKED`.
- **Locked user login fail**: Thử đăng nhập lại bằng user vừa bị lock bị từ chối do `isAccountNonLocked()` trong UserDetails trả về false.
- **Unlock user**: Thực hiện unlock thành công, đăng nhập lại thành công.
- **Delete user**: Soft delete chuyển `status` thành `DELETED`, gán `deletedAt`, và update email thêm hậu tố `_deleted_`. Các record liên quan không bị mất.
- **Register lại email đã deleted**: Vì email đã đổi thành `_deleted_...`, có thể gọi đăng ký lại với email ban đầu mà không bị báo lỗi.
- **Self lock/delete**: Thử truyền ID của chính Admin trên JWT token vào sẽ bị bắt và nhận **400 Bad Request**.

## I. SQL kiểm tra
```sql
SELECT id, email, full_name, phone_number, status, deleted_at 
FROM users 
ORDER BY id;
```

## J. Git commit đề xuất
```bash
git add .
git commit -m "feat: implement admin user management APIs"
```
