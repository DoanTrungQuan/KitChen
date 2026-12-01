# Bếp Nhà — Hệ thống đặt món và quản lý nhà hàng

Ứng dụng web MVP theo SRS: khách quét QR bàn để xem thực đơn, gửi và theo dõi order; nhân viên phục vụ tiếp nhận order và xem tình trạng bàn; bếp cập nhật món; quản lý lập hóa đơn, xác nhận thanh toán, quản lý thực đơn và xem doanh thu.

## Công nghệ và chạy ứng dụng

- Backend: Java 17, Spring Boot 3.5, Spring Web, Spring Security, Spring Data JPA.
- Frontend: HTML/CSS/JavaScript thuần trong `frontend/`, được Spring Boot phục vụ.
- Database: MySQL 8. Hibernate tạo/cập nhật bảng khi khởi động; DDL tham khảo nằm trong `database/schema.sql`.

Cấu hình MySQL bằng các biến `DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USERNAME`, `DB_PASSWORD`, sau đó chạy:

```bash
mvn spring-boot:run
```

Mở `http://localhost:8080`. Có thể chạy toàn bộ bằng Docker Compose:

```bash
docker compose up --build
```

Compose phục vụ ứng dụng tại `http://localhost:1111`. Đặt `APP_PUBLIC_URL` nếu mã QR cần trỏ đến hostname công khai sau reverse proxy.

## Tài khoản mẫu

| Vai trò | Tên đăng nhập | Mật khẩu mặc định |
|---|---|---|
| Nhân viên phục vụ | `nhanvien` | `NhanVien123!` |
| Nhân viên bếp | `bep` | `Bep123!` |
| Quản lý | `quanly` | `QuanLy123!` |

Có thể cấu hình bằng `STAFF_USERNAME`, `STAFF_PASSWORD`, `KITCHEN_USERNAME`, `KITCHEN_PASSWORD`, `MANAGER_USERNAME`, `MANAGER_PASSWORD`. Đây là thông tin demo; hãy đổi trước khi dùng trên môi trường chia sẻ.

## Chức năng

| SRS | Triển khai |
|---|---|
| FR-01, FR-02 | Xem thực đơn, chọn món/số lượng, gửi order; mã QR mở trang theo số bàn. |
| FR-03 | Theo dõi trạng thái order bằng mã tracking; giao diện tự làm mới. |
| FR-04 | Đăng nhập Basic Auth và phân quyền nhân viên, bếp, quản lý. Bản đồ có 20 bàn với trạng thái trống, có khách, chờ thanh toán. |
| FR-05 | Nhân viên tiếp nhận order khách gửi và tạo order hộ khách tại bàn. |
| FR-06, FR-07 | Bếp xem order đã tiếp nhận và cập nhật trạng thái từng món; màn hình tự làm mới mỗi 2,5 giây. |
| FR-08 | Quản lý xem/lập hóa đơn cho order đã sẵn sàng và xác nhận tiền mặt hoặc QR giả lập. Thanh toán QR không kết nối cổng bên ngoài. |
| FR-09 | Quản lý thêm, sửa, ngừng bán và mở bán món ăn. Món đã được gọi được lưu giá/tên tại thời điểm order. |
| FR-10 | Báo cáo số hóa đơn, doanh thu và giá trị trung bình theo khoảng ngày, có chi tiết từng ngày. |

## REST API

| Method | Endpoint | Quyền | Mục đích |
|---|---|---|---|
| `GET` | `/api/menu` | Công khai | Danh mục và món đang bán. |
| `GET` | `/api/tables/{tableNumber}/qr` | Công khai | Ảnh QR mở trang khách theo bàn. |
| `POST` | `/api/orders` | Công khai | Khách tạo order. |
| `GET` | `/api/orders/tracking/{trackingCode}` | Công khai | Theo dõi order. |
| `GET` | `/api/auth/me` | Nhân viên | Kiểm tra phiên Basic Auth và vai trò. |
| `GET` | `/api/staff/orders` | Nhân viên, quản lý | Danh sách order chưa hoàn tất. |
| `POST` | `/api/staff/orders` | Nhân viên, quản lý | Tạo order hộ khách. |
| `GET` | `/api/staff/tables` | Nhân viên, quản lý | Sơ đồ và trạng thái 20 bàn. |
| `POST` | `/api/staff/orders/{id}/accept` | Nhân viên, quản lý | Tiếp nhận order. |
| `GET` | `/api/kitchen/orders` | Bếp | Order đang cần chế biến. |
| `PATCH` | `/api/kitchen/orders/{orderId}/items/{itemId}/status` | Bếp | Cập nhật món thành `PREPARING` hoặc `READY`. |
| `GET` | `/api/management/menu` | Quản lý | Danh sách món, gồm cả món đang ngừng bán. |
| `POST` | `/api/management/menu/items` | Quản lý | Thêm món. |
| `PUT` | `/api/management/menu/items/{id}` | Quản lý | Sửa hoặc mở bán món. |
| `DELETE` | `/api/management/menu/items/{id}` | Quản lý | Ngừng bán món (xóa mềm để giữ lịch sử order). |
| `GET` | `/api/management/orders/{id}/invoice` | Quản lý | Xem hóa đơn. |
| `POST` | `/api/management/orders/{id}/payment` | Quản lý | Xác nhận thanh toán, body `{"method":"CASH"}` hoặc `{"method":"QR"}`. |
| `GET` | `/api/management/revenue?from=YYYY-MM-DD&to=YYYY-MM-DD` | Quản lý | Báo cáo doanh thu. |

Order công khai có body ví dụ:

```json
{"tableNumber":1,"customerName":"Quân","items":[{"menuItemId":1,"quantity":2}]}
```

Các trạng thái bàn được suy ra từ order đang mở: không có order là `FREE`, có order đang xử lý là `OCCUPIED`, có order đã sẵn sàng là `WAITING_PAYMENT`. Số bàn của sơ đồ hiện là 1–20; QR API hỗ trợ số bàn 1–200.
