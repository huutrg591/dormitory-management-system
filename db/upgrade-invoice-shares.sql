-- Database tạo trước khi có chia hóa đơn: thêm bảng phần tiền của từng sinh viên.
CREATE TABLE IF NOT EXISTS phan_hoa_don (
    id         INT AUTO_INCREMENT PRIMARY KEY,
    id_hoa_don INT         NOT NULL,
    msv        VARCHAR(30) NOT NULL,
    so_tien    BIGINT      NOT NULL,
    da_dong    BOOLEAN     NOT NULL DEFAULT FALSE,
    UNIQUE (id_hoa_don, msv),
    FOREIGN KEY (id_hoa_don) REFERENCES hoa_don (id_hoa_don)
);
