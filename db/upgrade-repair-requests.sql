-- Database tạo trước khi yêu cầu sửa chữa chuyển vào MySQL.
CREATE TABLE IF NOT EXISTS yeu_cau_sua_chua (
    id         BIGINT AUTO_INCREMENT PRIMARY KEY,
    msv        VARCHAR(30)   NOT NULL,
    id_phong   VARCHAR(20)   NOT NULL,
    loai       VARCHAR(100),
    mo_ta      VARCHAR(1000) NOT NULL,
    trang_thai VARCHAR(30)   NOT NULL,
    ngay_tao   VARCHAR(16)   NOT NULL
);
