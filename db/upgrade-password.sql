-- Database tạo trước khi có băm mật khẩu: nới cột để chứa được chuỗi BCrypt (60 ký tự).
ALTER TABLE tai_khoan MODIFY password VARCHAR(100) NOT NULL;
