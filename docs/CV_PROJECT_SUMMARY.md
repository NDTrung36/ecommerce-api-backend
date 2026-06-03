# E-commerce Backend API — CV Summary

## 1. CV Summary
**E-commerce Backend API — Java Spring Boot**

## 2. Bullet Points
* Implemented JWT authentication and role-based access control (RBAC).
* Built product search, filter, pagination, and sorting APIs to optimize data retrieval.
* Developed cart and checkout flow with transactional order creation to guarantee data consistency.
* Prevented overselling using atomic stock deduction during the checkout process.
* Added OrderItem snapshot to preserve historical product data independently from active listings.
* Implemented checkout Idempotency-Key to prevent duplicate orders during network retries.
* Added scheduled job to auto-cancel unpaid bank transfer orders and restore stock.
* Added unit/integration tests (JUnit 5, MockMvc) and final regression test script (PowerShell).

## 3. Interview Talking Points (Tiếng Việt)

* **Vì sao không nhận price từ client**: Tránh rủi ro client sửa đổi giá (VD: sửa giá sản phẩm từ 1 triệu xuống 1 ngàn) trước khi gửi request. Backend luôn phải lấy giá gốc từ DB dựa trên product ID lúc checkout để tính toán tổng tiền.
* **Vì sao cần snapshot ở order_items**: Tránh việc khi sản phẩm bị đổi giá, đổi tên hoặc bị xóa trong tương lai, lịch sử đơn hàng của người dùng bị ảnh hưởng. Snapshot giúp lưu lại chính xác thông tin sản phẩm tại thời điểm mua hàng.
* **Vì sao checkout cần transaction**: Checkout là quy trình gồm nhiều bước ghi DB (Tạo Order, lưu OrderItems, trừ Stock, xóa Cart). Transaction đảm bảo tính ACID: nếu trừ stock thất bại (Out of stock), toàn bộ quy trình sẽ rollback, tránh tình trạng tạo Order thành công nhưng không trừ được kho.
* **Vì sao cần atomic stock deduction**: Khi có nhiều request mua cùng 1 sản phẩm đồng thời, nếu dùng logic "đọc stock -> trừ trên RAM -> lưu lại" sẽ gây ra race condition (overselling). Atomic deduction (`UPDATE products SET stock = stock - quantity WHERE id = ? AND stock >= quantity`) đảm bảo database tự handle concurrent updates an toàn.
* **Vì sao cần Idempotency-Key**: Đảm bảo an toàn khi mạng chập chờn, client bấm "Đặt hàng" 2 lần hoặc tự động retry. Idempotency-Key cùng với `user_id` sẽ được kiểm tra. Nếu trùng, API sẽ trả về kết quả của order cũ thay vì tạo thêm order mới, ngăn chặn việc trừ tiền/tạo đơn trùng lặp.
* **Vì sao cần scheduler timeout**: Với phương thức thanh toán chuyển khoản, người dùng có thể đặt hàng để giữ chỗ (giữ stock) nhưng không chịu thanh toán. Scheduler định kỳ quét các đơn `BANK_TRANSFER`, `PENDING` chưa thanh toán quá 30 phút để hủy đơn và hoàn lại stock cho người khác mua.
* **Hạn chế còn lại của project**: 
    - Chưa tích hợp Gateway thanh toán thật (Stripe, VNPay). 
    - Cần thêm Redis để làm Blacklist token (khi logout) và Distributed Lock cho Scheduler để chạy đa instance an toàn. 
    - Chưa test performance/stress test sâu về khả năng chịu tải cao.
