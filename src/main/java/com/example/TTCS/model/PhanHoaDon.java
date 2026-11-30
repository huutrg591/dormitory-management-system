package com.example.TTCS.model;

import jakarta.persistence.*;
import lombok.Data;

/** Phần tiền của một sinh viên trong hóa đơn phòng. */
@Entity
@Table(name = "phan_hoa_don")
@Data
public class PhanHoaDon {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "msv")
    private String msv;

    @Column(name = "so_tien")
    private Long soTien;

    @Column(name = "da_dong")
    private boolean daDong;
}
