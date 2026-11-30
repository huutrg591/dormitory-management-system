# Hệ thống quản lý ký túc xá

Ứng dụng web cho quản lý và sinh viên: hồ sơ sinh viên, phòng ở, hóa đơn điện nước và yêu cầu sửa chữa.
Giao diện HTML/CSS/JavaScript nằm trong `src/main/resources/static` và được Spring Boot phục vụ cùng API
(repo frontend riêng trước đây đã được gộp vào đây).

**Công nghệ:** Java 17, Spring Boot 3.5, Spring Security, Spring Data JPA, MySQL 8, Maven.

## Chức năng

| Quản trị viên | Sinh viên |
|---|---|
| Thêm, sửa, tìm kiếm sinh viên; xuất Excel | Xem phòng, bạn cùng phòng, hóa đơn của mình |
| Xem phòng theo tòa, xếp và chuyển phòng | Sửa thông tin cá nhân (không đổi phòng, giới tính) |
| Lập hóa đơn, xác nhận đã đóng tiền | Gửi và theo dõi yêu cầu sửa chữa |
| Xử lý yêu cầu sửa chữa | Tự đăng ký tài khoản bằng MSV và ngày sinh |

## Bảo mật

- Mật khẩu băm bằng BCrypt.
- Đăng nhập bằng session, có chống CSRF.
- API kiểm tra vai trò; sinh viên chỉ truy cập được dữ liệu của mình.
- Đăng ký yêu cầu hồ sơ sinh viên có sẵn và đúng ngày sinh.

## Cấu trúc dự án

```text
src/main/java/com/example/TTCS
├── config/       cấu hình bảo mật, bộ lọc cache
├── controller/   REST API
├── service/      xử lý nghiệp vụ
├── repository/   truy vấn dữ liệu (Spring Data JPA)
├── model/        entity
└── dto/          dữ liệu trả về
src/main/resources/static   giao diện web
db/                         script SQL
```

## API chính

| Đường dẫn | Chức năng | Quyền |
|---|---|---|
| `/api/auth/login`, `/logout`, `/register` | Đăng nhập, đăng xuất, đăng ký | Công khai |
| `GET`, `POST /api/students` | Danh sách, thêm sinh viên | Admin |
| `PUT /api/students/{msv}` | Cập nhật hồ sơ | Admin hoặc chính sinh viên |
| `GET /api/rooms` | Danh sách phòng | Admin |
| `/api/invoices/**` | Lập, sửa, xóa, xác nhận đóng tiền | Admin |
| `GET /api/student-portal/{msv}` | Phòng, bạn cùng phòng, hóa đơn | Admin hoặc chính sinh viên |
| `GET`, `POST /api/repairs` | Xem, gửi yêu cầu sửa chữa | Admin hoặc chính sinh viên |
| `/api/repairs/admin`, `/{id}/status` | Quản lý yêu cầu sửa chữa | Admin |

## Cài đặt

Cần JDK 17 trở lên và MySQL 8.

1. Tạo database và bảng:

   ```bash
   mysql -u root -p -e "CREATE DATABASE ql_ky_tuc_xa CHARACTER SET utf8mb4"
   mysql -u root -p --default-character-set=utf8mb4 ql_ky_tuc_xa -e "source db/schema.sql"
   mysql -u root -p --default-character-set=utf8mb4 ql_ky_tuc_xa -e "source db/sample-data.sql"
   ```

   Nếu đã có database từ phiên bản cũ, chỉ cần chạy `db/upgrade-password.sql`.
   Mật khẩu cũ được băm tự động ở lần khởi động kế tiếp (nên sao lưu database trước).

2. Đặt biến môi trường (PowerShell):

   ```powershell
   $env:DB_USERNAME = "root"
   $env:DB_PASSWORD = "<mật khẩu MySQL>"
   $env:APP_ADMIN_PASSWORD = "<mật khẩu admin>"
   ```

   `APP_ADMIN_PASSWORD` chỉ dùng để tạo tài khoản `admin` khi database chưa có quản trị viên.

3. Chạy:

   ```powershell
   .\mvnw.cmd spring-boot:run
   ```

   Mở <http://localhost:8081>.

## Kiểm thử

```powershell
.\mvnw.cmd test
```

Test dùng database H2 trong bộ nhớ, không cần MySQL.

## Hạn chế hiện tại

- Yêu cầu sửa chữa lưu trong file `data/repair-requests.json`, chưa chuyển sang MySQL.
- Đăng nhập và đăng ký chưa giới hạn số lần thử.
