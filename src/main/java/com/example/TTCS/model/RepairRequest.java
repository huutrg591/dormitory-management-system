package com.example.TTCS.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "yeu_cau_sua_chua")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class RepairRequest {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String msv;
    @Column(name = "id_phong")
    private String roomId;
    @Column(name = "loai")
    private String category;
    @Column(name = "mo_ta")
    private String description;
    @Column(name = "trang_thai")
    private String status;
    @Column(name = "ngay_tao")
    private String createdAt;
}
