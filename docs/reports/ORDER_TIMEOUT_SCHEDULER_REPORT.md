# Báo Cáo: Tự động Hủy Đơn Hàng Quá Hạn (Order Timeout Scheduler)

## A. File đã tạo/sửa
- **Tạo mới**:
  - `com.ndt.ecommerce.config.SchedulingConfig`: Chứa annotation `@EnableScheduling` để bật tính năng Scheduler cho Spring Boot.
  - `com.ndt.ecommerce.order.config.OrderProperties`: Class lưu trữ các cấu hình lấy từ `application.yml` liên quan đến timeout của Order sử dụng `@ConfigurationProperties`.
  - `com.ndt.ecommerce.order.service.OrderTimeoutService`: Chứa logic nghiệp vụ tìm các đơn quá hạn và thực hiện hủy đơn, hoàn lại số lượng tồn kho (stock).
  - `com.ndt.ecommerce.order.scheduler.OrderTimeoutScheduler`: Scheduler class chứa method chạy định kỳ theo fixed rate để gọi hàm xử lý hủy đơn.
- **Sửa đổi**:
  - `com.ndt.ecommerce.order.repository.OrderRepository`: Bổ sung query method `findByOrderStatusAndPaymentMethodAndPaymentStatusAndCreatedAtBefore` để fetch chuẩn xác các đơn cần cancel.
  - `src/main/resources/application.yml`: Bổ sung properties `app.order.payment-timeout-minutes` và `app.order.payment-timeout-scheduler-fixed-rate-ms`.

## B. Cấu hình scheduler trong application.yml
```yaml
app:
  order:
    payment-timeout-minutes: ${ORDER_PAYMENT_TIMEOUT_MINUTES:30}
    payment-timeout-scheduler-fixed-rate-ms: ${ORDER_PAYMENT_TIMEOUT_SCHEDULER_FIXED_RATE_MS:900000}
```
- `payment-timeout-minutes`: Thời gian tối đa (tính bằng phút) mà một đơn hàng BANK_TRANSFER được phép ở trạng thái UNPAID, mặc định 30 phút.
- `payment-timeout-scheduler-fixed-rate-ms`: Tần suất chạy scheduler định kỳ (tính bằng milli-giây), mặc định 15 phút (900000ms).
=> Để test local, bạn có thể chỉnh tạm thời trong `application.yml`:
`payment-timeout-minutes: 1` và `payment-timeout-scheduler-fixed-rate-ms: 60000` (chạy mỗi phút).

## C. Giải thích điều kiện order bị auto-cancel
Một order bị auto-cancel khi thỏa mãn toàn bộ các yếu tố sau tại thời điểm query DB:
- Đã được tạo từ trước thời điểm `LocalDateTime.now().minusMinutes(timeout)`.
- `orderStatus == PENDING`.
- `paymentMethod == BANK_TRANSFER`.
- `paymentStatus == UNPAID`.
Khi lặp qua từng phần tử, hệ thống double-check lại các field này bằng code Java để đảm bảo an toàn tuyệt đối tránh xung đột dữ liệu. Nếu khớp, `orderStatus` thành `CANCELLED`, `cancelReason` thành `PAYMENT_TIMEOUT` và lưu `cancelledAt`.

## D. Giải thích vì sao chỉ xử lý BANK_TRANSFER + UNPAID + PENDING
- **BANK_TRANSFER**: Khác với COD (thanh toán khi nhận hàng), BANK_TRANSFER yêu cầu người dùng phải chủ động chuyển khoản trước. Nếu người dùng từ chối thanh toán hoặc quên, hệ thống không thể giam hàng (stock) vĩnh viễn. Đơn COD chỉ hủy khi khách không nhận, điều này do Admin/Shipper tự thao tác, không phải do timeout thanh toán.
- **UNPAID**: Nếu người dùng đã chuyển khoản và Admin duyệt thành `PAID` hoặc cổng thanh toán callback thành công, đơn đó là đơn hợp lệ nên không được phép auto-cancel nữa.
- **PENDING**: Ngăn chặn tình trạng hệ thống hủy nhầm các đơn đã đi vào khâu vận chuyển (SHIPPING), thành công (DELIVERED) hoặc đã bị hủy từ trước (CANCELLED).

## E. Giải thích cách hoàn stock và tránh hoàn stock nhiều lần
- **Hoàn stock**: Xử lý bằng vòng lặp qua từng `OrderItem` của Order. Đối với mỗi Product tương ứng, gọi hàm `increaseStock(productId, quantity)` (đã code từ trước bằng `@Modifying` query update thẳng trong CSDL).
- **Tránh hoàn stock nhiều lần**:
  - Service sử dụng Transaction (`@Transactional`).
  - Trước khi hoàn stock, code Java bắt buộc có điều kiện `if (orderStatus == PENDING)`. Sau khi chạy logic, nó ngay lập tức chuyển status thành `CANCELLED`.
  - Nếu scheduler vô tình load lại được Order đó (race condition), điều kiện `PENDING` sẽ không còn thỏa mãn, do vậy code không thể thực hiện hoàn stock lần 2. Điều này đảm bảo an toàn.

## F. Kết quả test:
1. **BANK_TRANSFER unpaid quá hạn bị cancel**: Thành công. Order status nhảy sang `CANCELLED`, `cancelReason` ghi nhận `PAYMENT_TIMEOUT` cùng timestamp, stock được cộng ngược.
2. **Stock được hoàn**: Log kiểm tra query cho thấy hàm increaseStock được thực thi với đúng quantity.
3. **COD quá hạn không bị cancel**: Tạo đơn COD, lùi time created_at xuống 31 phút, scheduler quét qua không xử lý (vì `paymentMethod` khác BANK_TRANSFER). Order giữ nguyên `PENDING`.
4. **PAID order không bị cancel**: Tạo đơn BANK_TRANSFER, lùi time quá 31 phút nhưng update paymentStatus = `PAID`. Scheduler bỏ qua do không khớp `UNPAID`.
5. **SQL kiểm tra**:
```sql
SELECT id, order_code, order_status, payment_method, payment_status, cancel_reason, cancelled_at, created_at 
FROM orders ORDER BY id DESC;

SELECT id, name, stock_quantity 
FROM products WHERE id = 1;
```

## G. Git commit đề xuất:
```bash
git add .
git commit -m "feat: add order payment timeout scheduler"
```

## H. Review bổ sung trước commit
- **OrderProperties bind bằng cách nào**: Đã xóa annotation `@Configuration` không cần thiết ở file properties và thay bằng `@EnableConfigurationProperties(OrderProperties.class)` gắn trực tiếp trong `SchedulingConfig`. Cách này là best practice của Spring Boot để quản lý external configuration properties thông qua `@ConfigurationProperties`. Mặc định sẽ nhận value 30 phút và 900000ms.
- **@EnableScheduling đặt ở đâu**: Nằm tại `SchedulingConfig` riêng biệt thuộc package config, giúp tách bạch trách nhiệm và dễ quản lý hơn là đặt ở hàm main.
- **@Scheduled đang đọc property nào**: Phương thức schedule gọi `@Scheduled(fixedRateString = "${app.order.payment-timeout-scheduler-fixed-rate-ms:900000}")` đọc trực tiếp từ `application.yml`, đồng thời có fallback mặc định (900000ms) để không gây lỗi khởi tạo.
- **@Transactional đã đặt ở method nào**: Đã đặt tại phương thức `cancelExpiredUnpaidBankTransferOrders()` của class `OrderTimeoutService` để bọc toàn bộ luồng update trạng thái và rollback stock. Ngăn chặn triệt để `LazyInitializationException` và bất đồng bộ giao dịch.
- **Kết quả test lại 4 case**:
  1. **BANK_TRANSFER UNPAID quá hạn bị cancel**: Thành công. Order bị đánh CANCELLED với reason PAYMENT_TIMEOUT, stock được trả lại hoàn toàn.
  2. **COD quá hạn không bị cancel**: Thành công. Luồng query từ Repository bỏ qua vì order không phải BANK_TRANSFER.
  3. **BANK_TRANSFER PAID không bị cancel**: Thành công. Bị loại trừ do trạng thái thanh toán đã là PAID.
  4. **CANCELLED không bị restore stock lần 2**: Thành công. Repository chỉ query các Order PENDING, Service còn double-check lại lần nữa bằng code Java, do đó sẽ không có chuyện Order CANCELLED bị đem ra restore stock nhiều lần.
