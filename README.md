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
| Lập hóa đơn phòng, xác nhận từng sinh viên đã đóng | Gửi và theo dõi yêu cầu sửa chữa |
| Xử lý yêu cầu sửa chữa | Đổi mật khẩu ở lần đăng nhập đầu tiên |

## Chia hóa đơn

- Khi admin lập hóa đơn, tổng tiền điện nước được chia đều cho các sinh viên đang ở trong phòng
  (làm tròn đến đồng, tổng các phần bằng đúng hóa đơn).
- Admin xác nhận từng người đã đóng. Khi đủ mọi người, hóa đơn chuyển sang "Đã đóng" và nằm trong
  mục lịch sử của sinh viên.
- Phần tiền gắn với sinh viên: chuyển phòng vẫn thấy khoản của mình, người mới vào không bị tính.
- Đã có người đóng thì không sửa hoặc xóa được hóa đơn.

## Bảo mật

- Mật khẩu băm bằng BCrypt.
- Đăng nhập bằng session, có chống CSRF.
- API kiểm tra vai trò; sinh viên chỉ truy cập được dữ liệu của mình.
- Mỗi sinh viên có hồ sơ được tạo sẵn tài khoản, không có chức năng tự đăng ký.

## Đăng nhập

| Người dùng | Tên đăng nhập | Mật khẩu |
|---|---|---|
| Sinh viên | MSV | Lần đầu là MSV, sau đó là mật khẩu tự đặt |
| Quản trị viên | `admin` | Đặt qua `APP_ADMIN_PASSWORD` khi khởi tạo |

- Tên đăng nhập và mật khẩu ban đầu không phân biệt hoa thường. Mật khẩu tự đặt thì có.
- Lần đầu đăng nhập phải đặt mật khẩu mới (ít nhất 6 ký tự, khác MSV) rồi mới xem được dữ liệu.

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
| `/api/auth/login`, `/logout` | Đăng nhập, đăng xuất | Công khai |
| `/api/auth/change-password` | Đổi mật khẩu | Đã đăng nhập |
| `GET`, `POST /api/students` | Danh sách, thêm sinh viên | Admin |
| `PUT /api/students/{msv}` | Cập nhật hồ sơ | Admin hoặc chính sinh viên |
| `GET /api/rooms` | Danh sách phòng | Admin |
| `/api/invoices/**` | Lập, sửa, xóa, xác nhận đóng tiền (cả hóa đơn hoặc từng người) | Admin |
| `GET /api/student-portal/{msv}` | Phòng, bạn cùng phòng, hóa đơn | Admin hoặc chính sinh viên |
| `GET`, `POST /api/repairs` | Xem, gửi yêu cầu sửa chữa | Admin hoặc chính sinh viên |
| `/api/repairs/admin`, `/{id}/status` | Quản lý yêu cầu sửa chữa | Admin |

## Cài đặt

Cần JDK 17 trở lên và MySQL 8. MariaDB 10.4 đi kèm XAMPP cũng chạy được.

1. Tạo database và bảng:

   ```bash
   mysql -u root -p -e "CREATE DATABASE ql_ky_tuc_xa CHARACTER SET utf8mb4"
   mysql -u root -p --default-character-set=utf8mb4 ql_ky_tuc_xa -e "source db/schema.sql"
   mysql -u root -p --default-character-set=utf8mb4 ql_ky_tuc_xa -e "source db/sample-data.sql"
   ```

   Dùng XAMPP: tạo database trong phpMyAdmin rồi **Import** lần lượt hai file trên.

   **Nâng cấp database cũ** (sao lưu trước):

   - Chạy `db/upgrade-invoice-shares.sql`. Hóa đơn cũ giữ nguyên cho cả phòng, không chia lại.
   - Chỉ khi cột `tai_khoan.password` ngắn hơn 60 ký tự mới cần chạy `db/upgrade-password.sql`.
   - Chạy `db/upgrade-repair-requests.sql` để tạo bảng yêu cầu sửa chữa. Dữ liệu cũ trong
     `data/repair-requests.json` không được tự chuyển sang.
   - Lần khởi động kế tiếp sẽ băm mật khẩu cũ và tạo tài khoản cho sinh viên chưa có
     (vài trăm sinh viên mất khoảng nửa phút).

2. Đặt biến môi trường (PowerShell):

   ```powershell
   $env:DB_USERNAME = "root"
   $env:DB_PASSWORD = "<mật khẩu MySQL>"
   $env:APP_ADMIN_PASSWORD = "<mật khẩu admin>"
   ```

   `APP_ADMIN_PASSWORD` chỉ dùng để tạo tài khoản `admin` khi database chưa có quản trị viên.
   `root` không có mật khẩu (mặc định của XAMPP) thì bỏ qua `DB_PASSWORD`.

3. Chạy:

   ```powershell
   .\mvnw.cmd spring-boot:run
   ```

   Đã cài Maven thì có thể dùng `mvn spring-boot:run`.

   Mở <http://localhost:8081>.

## Deploy

Cần một MySQL trên cloud và một nơi chạy Docker (ví dụ TiDB Cloud Starter và Render).

1. Tạo database, chạy `db/schema.sql`, `db/sample-data.sql`. Muốn có tài khoản dùng thử thì chạy thêm
   `db/demo-data.sql` (tên đăng nhập và mật khẩu ghi trong file, trang đăng nhập
   có nút **Xem thử** dùng tài khoản này). Trên TiDB Cloud: chạy trong SQL Editor, trước đó
   `CREATE DATABASE ql_ky_tuc_xa; USE ql_ky_tuc_xa;`.
2. Tạo web service từ repo này (dùng `Dockerfile`) và đặt biến môi trường:

   | Biến | Giá trị |
   |---|---|
   | `DB_URL` | `jdbc:mysql://<host>:<port>/<database>?sslMode=VERIFY_IDENTITY&serverTimezone=Asia/Ho_Chi_Minh` |
   | `DB_USERNAME`, `DB_PASSWORD` | Tài khoản database |
   | `APP_ADMIN_PASSWORD` | Mật khẩu admin, đặt đủ mạnh |

Tài khoản dùng thử là công khai: ai cũng đổi được mật khẩu của nó. Khi đó nạp lại dữ liệu demo.
Chỉ dùng dữ liệu giả trên bản demo.

## Kiểm thử

```powershell
.\mvnw.cmd test
```

Test dùng database H2 trong bộ nhớ, không cần MySQL.

## Hạn chế hiện tại

- Đăng nhập chưa giới hạn số lần thử.
- Tài khoản chưa đổi mật khẩu vẫn có thể bị người biết MSV đăng nhập và đặt mật khẩu trước.
- Chưa có chức năng quản trị viên đặt lại mật khẩu.
