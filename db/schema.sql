-- Chạy trong database ql_ky_tuc_xa (MySQL 8).
CREATE TABLE IF NOT EXISTS phong (
    id_phong   VARCHAR(20) PRIMARY KEY,
    id_toa     VARCHAR(10) NOT NULL,
    ten_phong  VARCHAR(100),
    loai_phong VARCHAR(50),
    suc_chua   INT NOT NULL,
    dang_o     INT DEFAULT 0,
    gia_thue   DOUBLE,
    trang_thai VARCHAR(30),
    gioi_tinh  VARCHAR(20)
);

CREATE TABLE IF NOT EXISTS sinh_vien (
    msv       VARCHAR(30) PRIMARY KEY,
    ho_ten    VARCHAR(100),
    ngay_sinh VARCHAR(10),
    gioi_tinh VARCHAR(20),
    sdt       VARCHAR(15),
    que_quan  VARCHAR(100),
    id_phong  VARCHAR(20),
    FOREIGN KEY (id_phong) REFERENCES phong (id_phong)
);

CREATE TABLE IF NOT EXISTS tai_khoan (
    username VARCHAR(30) PRIMARY KEY,
    password VARCHAR(100) NOT NULL,
    role     VARCHAR(20) NOT NULL
);

CREATE TABLE IF NOT EXISTS hoa_don (
    id_hoa_don     INT AUTO_INCREMENT PRIMARY KEY,
    id_phong       VARCHAR(20) NOT NULL,
    thang_nam      VARCHAR(7)  NOT NULL,
    chi_so_dien_cu  INT,
    chi_so_dien_moi INT,
    chi_so_nuoc_cu  INT,
    chi_so_nuoc_moi INT,
    tong_tien      DOUBLE,
    trang_thai     VARCHAR(30),
    UNIQUE (id_phong, thang_nam),
    FOREIGN KEY (id_phong) REFERENCES phong (id_phong)
);

CREATE TABLE IF NOT EXISTS phan_hoa_don (
    id         INT AUTO_INCREMENT PRIMARY KEY,
    id_hoa_don INT         NOT NULL,
    msv        VARCHAR(30) NOT NULL,
    so_tien    BIGINT      NOT NULL,
    da_dong    BOOLEAN     NOT NULL DEFAULT FALSE,
    UNIQUE (id_hoa_don, msv),
    FOREIGN KEY (id_hoa_don) REFERENCES hoa_don (id_hoa_don)
);

CREATE TABLE IF NOT EXISTS yeu_cau_sua_chua (
    id         BIGINT AUTO_INCREMENT PRIMARY KEY,
    msv        VARCHAR(30)   NOT NULL,
    id_phong   VARCHAR(20)   NOT NULL,
    loai       VARCHAR(100),
    mo_ta      VARCHAR(1000) NOT NULL,
    trang_thai VARCHAR(30)   NOT NULL,
    ngay_tao   VARCHAR(16)   NOT NULL
);
