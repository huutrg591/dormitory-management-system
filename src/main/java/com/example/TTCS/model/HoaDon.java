package com.example.TTCS.model;

import jakarta.persistence.*;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "hoa_don")
@Data
public class HoaDon {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_hoa_don")
    private Integer idHoaDon;

    @Column(name = "id_phong")
    private String idPhong;

    @Column(name = "thang_nam")
    private String thangNam;

    @Column(name = "chi_so_dien_cu")
    private Integer chiSoDienCu;

    @Column(name = "chi_so_dien_moi")
    private Integer chiSoDienMoi;

    @Column(name = "chi_so_nuoc_cu")
    private Integer chiSoNuocCu;

    @Column(name = "chi_so_nuoc_moi")
    private Integer chiSoNuocMoi;

    @Column(name = "tong_tien")
    private Double tongTien;

    @Column(name = "trang_thai")
    private String trangThai;

    // Hóa đơn lập trước khi có chia tiền sẽ không có phần nào.
    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @JoinColumn(name = "id_hoa_don", nullable = false, updatable = false)
    @OrderBy("msv")
    private List<PhanHoaDon> shares = new ArrayList<>();

    // Dữ liệu cũ có cả "Da dong" không dấu.
    public boolean isPaid() {
        return "Đã đóng".equalsIgnoreCase(trangThai) || "Da dong".equalsIgnoreCase(trangThai);
    }
}
