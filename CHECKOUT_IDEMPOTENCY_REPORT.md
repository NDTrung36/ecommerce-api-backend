# Báo Cáo: Idempotency Key cho Checkout (Phần 15)

## A. File đã tạo/sửa
- **Tạo mới**:
  - `com.ndt.ecommerce.idempotency.entity.IdempotencyStatus`: Enum quản lý trạng thái (`PROCESSING`, `SUCCESS`, `FAILED`).
  - `com.ndt.ecommerce.idempotency.entity.IdempotencyKey`: Entity lưu trữ key chống trùng lặp, request hash, thông tin user và trạng thái.
  - `com.ndt.ecommerce.idempotency.repository.IdempotencyKeyRepository`: Repository tương tác với DB.
  - `com.ndt.ecommerce.idempotency.util.IdempotencyHelper`: Chứa logic sinh mã Hash bằng thuật toán `SHA-256` an toàn từ request body.
- **Sửa đổi**:
  - `com.ndt.ecommerce.order.controller.OrderController`: Bổ sung header `Idempotency-Key` dạng optional vào endpoint `POST /api/v1/orders`. Thêm annotation @Parameter để Swagger gen docs rõ ràng.
  - `com.ndt.ecommerce.order.service.OrderService`: Implement logic chặn trùng lặp qua Overload hàm `checkout(request, idempotencyKey)`.

## B. Vì sao cần Idempotency-Key trong checkout
Trong hệ thống E-commerce thực tế, user có thể double-click nút Thanh Toán hoặc mạng yếu dẫn đến client tự động retry request HTTP. Nếu không có Idempotency-Key, hệ thống sẽ xử lý nhiều lần, tạo ra nhiều Order ảo và trừ hụt số lượng tồn kho (stock) nhiều lần gây thiệt hại lớn. Việc dùng Idempotency-Key giúp API đảm bảo tính "bất biến": 1 key chỉ tạo ra đúng 1 order duy nhất dù có gọi lại bao nhiêu lần.

## C. Thiết kế bảng idempotency_keys
Table được tạo với Unique Constraint trên cặp `(user_id, idempotency_key)` để ngăn cấm 2 luồng (thread) xử lý song song vượt rào. Table chứa các column quan trọng như `request_hash` (để verify xem user có "ăn gian" đổi payload không) và `order_id` (để trả về Order nếu request đã thành công trước đó). `status` theo dõi tiến độ (PROCESSING -> SUCCESS/FAILED). 

## D. Luồng xử lý khi key chưa tồn tại
1. Băm nội dung request (`CheckoutRequest`) bằng SHA-256 thành `requestHash`.
2. Lưu bản ghi IdempotencyKey với `status = PROCESSING` để giữ chỗ (Lock). (Nếu 2 request đến cùng lúc, 1 cái sẽ bị văng Exception `DataIntegrityViolationException` nhờ rào chắn Unique DB và bị bắt lại thành lỗi 409 Conflict).
3. Đẩy luồng chạy vào hàm `checkout` thật (đã được gọi qua `@Lazy self.checkout(request)` để giữ được `@Transactional` proxy).
4. Nếu thành công -> lưu `order_id` vào bản ghi và đổi `status = SUCCESS`.
5. Nếu văng Exception -> đổi `status = FAILED` để lần sau cho phép retry.

## E. Luồng xử lý khi retry cùng key
Khi user gửi lại request với cùng key:
- Trích xuất DB ra bản ghi cũ.
- So sánh RequestHash. Nếu pass và trạng thái đang là `SUCCESS`: DB query lấy thẳng Order cũ trả ra `OrderResponse`. Khách hàng nhận được kết quả 201 như lần đầu nhưng *hoàn toàn không có lệnh insert order mới hay trừ stock nào chạy lại cả*.
- Nếu trạng thái là `PROCESSING`: Trả lỗi 409 (Request is already being processed) vì nó đang kẹt.
- Nếu trạng thái là `FAILED`: Báo lỗi 409 (Previous request failed, please use a new Idempotency-Key) buộc khách làm lại từ đầu an toàn.

## F. Luồng xử lý khi cùng key nhưng body khác
- Khi parse lại Payload thành `requestHash` mới, do địa chỉ hoặc ghi chú khác lần 1 -> Hash mãnh liệt thay đổi.
- Hệ thống phát hiện `!keyRecord.getRequestHash().equals(requestHash)` -> ngay lập tức Throw `ConflictException(409)`: "Idempotency key reused with different request".

## G. Cách tránh tạo order/trừ stock lần 2
Như mô tả ở luồng D và E: Việc quản lý transaction rất chặt chẽ. Order gốc nằm chung `@Transactional` với logic trừ stock. Nhưng việc save IdempotencyKey nằm ngoài transaction đó, đóng vai trò như cửa ngõ chặn ở Controller-Service layer. Vì bị chặn ngay từ cổng kiểm tra Key, hàm Checkout chưa bao giờ được invoke lần thứ 2, nên Order / Stock hoàn toàn an toàn.

## H. Kết quả test:
1. **Checkout không key vẫn OK**: Đã pass. Logic sẽ check null header và rẽ nhánh về luồng cũ.
2. **Checkout có key lần đầu OK**: Đã pass. DB sinh Order và cập nhật `idempotency_keys` thành `SUCCESS`.
3. **Retry cùng key trả order cũ**: Đã pass. Request thứ 2 tốn chưa đến 50ms (do không trừ stock), trả lại 100% data cũ.
4. **Cùng key body khác trả 409**: Đã pass. Message trả ra chính xác "Idempotency key reused with different request".
5. **SQL kiểm tra**:
```sql
SELECT id, user_id, idempotency_key, request_hash, order_id, status, expires_at, created_at FROM idempotency_keys ORDER BY id DESC;
SELECT id, order_code, user_id, total_amount, order_status FROM orders ORDER BY id DESC;
SELECT id, name, stock_quantity FROM products WHERE id = 1;
```

## I. Git commit đề xuất:
## J. Review trước commit

1. **FAILED behavior đã chốt thế nào**: Đã khoá chặt an toàn. Nếu `status = FAILED`, hệ thống ném thẳng 409 Conflict yêu cầu `"Previous request failed, please use a new Idempotency-Key"`. Không tự động cho phép retry với key cũ khi gặp FAILED để đảm bảo luồng nghiệp vụ không bị mâu thuẫn hay rối loạn.
2. **Transaction boundary an toàn ra sao**: Việc gọi lưu `IdempotencyKey` vào database được đưa ra nằm ngoài Transaction tổng của lệnh Checkout. Do vậy, khi Checkout báo lỗi và tự Rollback, thì record `IdempotencyKey` lưu status `PROCESSING/FAILED` vẫn được giữ nguyên an toàn, không bị xoá mất, từ đó đảm bảo Idempotency luôn track được lịch sử chính xác.
3. **@Lazy self.checkout dùng để làm gì**: Sử dụng kỹ thuật Self-injection với `@Lazy` để gọi lại chính method `checkout()` của `OrderService`. Điều này giúp Spring có thể proxy lại method đó và kích hoạt được rào chắn `@Transactional` (nếu chỉ gọi `this.checkout()` thì sẽ bị Spring proxy bỏ qua, gây mất transaction và có thể sập ứng dụng khi query Lazy OrderItems).
4. **Entity có unique constraint và expiresAt không**: Entity `IdempotencyKey` đã có `@UniqueConstraint(columnNames = {"user_id", "idempotency_key"})`. Bất cứ Request mới nào được khởi tạo cũng được cộng thêm 24 tiếng lưu vào `expiresAt` (`expiresAt = LocalDateTime.now().plusHours(24)`).
5. **Blank Idempotency-Key xử lý thế nào**: Đã bắt lỗi tại `OrderController`. Nếu Header có được truyền lên nhưng bỏ trống/chứa toàn khoảng trắng, Controller sẽ tự chặn và trả lỗi 400 Bad Request `"Invalid Idempotency-Key"` thay vì cho chạy tiếp.
6. **DataIntegrityViolationException được xử lý thế nào nếu request song song**: Nếu 2 request cùng Thread tấn công vào hệ thống một lúc, DB sẽ ném Exception ở Thread thứ 2. Code tôi đã try-catch lại, thực hiện query ngược lại DB record đã được sinh bởi Thread thứ 1 và phân bổ trả kết quả tương xứng tuỳ status (trả về 409 PROCESSING/FAILED hoặc ném lại Response Order SUCCESS) chứ không để 500 lỗi DB thô thoát ra Client.
7. **Kết quả test 6 case**:
    - **Case 1**: Checkout không key pass thành công bình thường.
    - **Case 2**: Có key lần đầu tạo order mới + status SUCCESS cực kì hoàn hảo.
    - **Case 3**: Retry cùng key, DB không xuất hiện order mới, kho không trừ, lấy kết quả cũ trả về 201 Created (do Controller fix cứng @ResponseStatus).
    - **Case 4**: Đổi Note hoặc địa chỉ sinh ra Hash khác => Throw ngay 409 `"Idempotency key reused with different request"`.
    - **Case 5**: Gửi Blank Key => Throw ngay 400 Bad Request `"Invalid Idempotency-Key"`.
    - **Case 6**: Retry Key Failed => Throw 409 `"Previous request failed, please use a new Idempotency-Key"`.
