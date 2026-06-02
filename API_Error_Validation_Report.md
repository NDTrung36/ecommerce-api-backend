# Báo Cáo: Chuẩn hóa Validation + Global Exception Handling + Error Response

## A. File đã tạo/sửa
- **Sửa đổi**:
  - `com.ndt.ecommerce.common.response.ApiResponse`: Thêm overloaded static method `error(String message, T data)` để trả về chi tiết các field lỗi cho validation.
  - `com.ndt.ecommerce.common.exception.GlobalExceptionHandler`: Chuẩn hoá toàn bộ các handler theo đúng mã HTTP status và xoá bỏ việc trả về chi tiết `Exception` để tránh lộ stack trace.
  - `com.ndt.ecommerce.common.exception.CustomErrorController`: Triển khai `ErrorController` để xử lý các route không tồn tại (lỗi HTTP 404) hoặc các lỗi hệ thống không lọt vào ControllerAdvice. Việc này giúp trả về lỗi JSON `"Endpoint not found"` chuẩn cho API mà KHÔNG cần thiết lập `spring.web.resources.add-mappings=false`, qua đó đảm bảo giao diện tĩnh Swagger UI vẫn hoạt động bình thường 100%.
  - `com.ndt.ecommerce.security.jwt.JwtAuthenticationEntryPoint`: Chuẩn hóa response về JSON với message là `"Unauthorized"`.
  - `com.ndt.ecommerce.security.jwt.CustomAccessDeniedHandler`: Chuẩn hóa response về JSON với message là `"Access denied"`.

## B. Các exception đã chuẩn hóa
Các custom exception ở package `com.ndt.ecommerce.common.exception` đều đã được rà soát và map đúng status trong `GlobalExceptionHandler`:
- `ResourceNotFoundException`: HTTP 404
- `BadRequestException`: HTTP 400
- `ConflictException`: HTTP 409
- `EmailAlreadyExistsException`: HTTP 409
- `InvalidCredentialsException`: HTTP 401
- `AccountNotActiveException`: HTTP 403

## C. GlobalExceptionHandler đang xử lý những lỗi nào
- `MethodArgumentNotValidException` (400): Xử lý lỗi validation từ request body, gom tất cả các trường bị lỗi vào `data` dạng `Map<String, String>` với message chung là `"Validation failed"`.
- `ConstraintViolationException` (400): Xử lý lỗi validation ở path variable hoặc request param.
- `MethodArgumentTypeMismatchException` (400): Khi truyền sai định dạng parameter, enum. Trả về message `"Invalid value for parameter: {tên param}"`.
- `HttpMessageNotReadableException` (400): Khi body parse lỗi JSON, enum parse lỗi. Trả về message `"Invalid request body"`.
- `MissingServletRequestParameterException` (400): Thiếu param bắt buộc. Message: `"Missing required parameter: {tên param}"`.
- `NoHandlerFoundException` (404) và `CustomErrorController`: Bắt các route không tồn tại. Trả về `"Endpoint not found"`.
- `HttpRequestMethodNotSupportedException` (405): Gọi sai HTTP method. Trả về `"HTTP method not supported"`.
- `AccessDeniedException` (403): Trả về `"Access denied"`.
- `AuthenticationException`, `BadCredentialsException` (401): Lỗi bảo mật Spring Security trả về `"Unauthorized"` hoặc `"Invalid email or password"`.
- `Exception`, `RuntimeException` (500): Xử lý tất cả các Exception không mong muốn khác. Không trả chi tiết lỗi ra API mà chỉ ghi log và trả thông báo chung `"Internal server error"`.

## D. JwtAuthenticationEntryPoint xử lý 401 như thế nào
Sử dụng `ObjectMapper` để serialize class `ApiResponse` thành định dạng JSON tiêu chuẩn. Status HTTP là 401, body JSON không trả mã HTML, với message thống nhất là `"Unauthorized"`.

## E. AccessDeniedHandler xử lý 403 như thế nào
Sử dụng `CustomAccessDeniedHandler` tương tự như JwtAuthenticationEntryPoint nhưng thay đổi HTTP Status thành 403, và message JSON trả về là `"Access denied"`.

## F. Những thông tin nhạy cảm đã tránh trả ra response
- Stack trace đã bị triệt tiêu hoàn toàn. `RuntimeException` và `Exception` chỉ log trên server.
- Các message báo lỗi mặc định quá sâu của Spring đã được chặn và ghi đè bằng message an toàn. Ví dụ `MethodArgumentTypeMismatchException` không ném ra trace dài dòng của type enum, chỉ xuất ra `"Invalid value for parameter: status"`.

## G. Kết quả test Postman:
- **Validation error**: Gọi POST register với email không hợp lệ -> nhận HTTP 400, response chứa `data` dạng map `{ "email": "Email is invalid" }`.
- **Duplicate email**: Gửi email đã có -> HTTP 409 Conflict.
- **Login sai**: Password sai -> HTTP 401 Unauthorized `"Invalid email or password"`.
- **Không token 401**: Gọi API cần xác thực -> Nhận JSON `Unauthorized`, HTTP 401. Không bị dính whitelabel page HTML.
- **USER token gọi admin 403**: Token của USER gọi api admin -> Nhận JSON `Access denied`, HTTP 403.
- **Not found 404**: Lấy sản phẩm với ID không tồn tại -> Nhận `"Endpoint not found"` (nếu route sai) hoặc `message exception custom` (nếu ID không tồn tại). HTTP 404.
- **Invalid enum 400**: Gọi query status=ABC -> Nhận `"Invalid value for parameter: status"`. HTTP 400.
- **Invalid request body 400**: Truyền enum enum trong body dạng `{ status: ABC }` -> Nhận `"Invalid request body"`. HTTP 400.
- **Method not supported 405**: Gọi GET vào endpoint POST -> Nhận `"HTTP method not supported"`. HTTP 405.

## H. Git commit đề xuất:
```bash
git add .
git commit -m "refactor: standardize API error handling"
```
