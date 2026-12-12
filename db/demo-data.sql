-- Tài khoản dùng thử cho bản demo (chạy sau sample-data.sql). Chỉ dùng dữ liệu giả.
-- Mật khẩu viết thường ở đây, ứng dụng tự băm BCrypt khi khởi động.
INSERT INTO sinh_vien (msv, ho_ten, ngay_sinh, gioi_tinh, sdt, que_quan, id_phong) VALUES
('DEMO01', 'Nguyễn Văn Demo', '2004-01-02', 'Nam', '0900000001', 'Hà Nội', 'P101-B1'),
('DEMO02', 'Trần Văn Mẫu', '2004-03-04', 'Nam', '0900000002', 'Hải Phòng', 'P101-B1');

INSERT INTO tai_khoan (username, password, role) VALUES
('DEMO01', 'demo-ktx-2026', 'student'),
('DEMO02', 'demo-ktx-2026', 'student');

UPDATE phong SET dang_o = 2 WHERE id_phong = 'P101-B1';
