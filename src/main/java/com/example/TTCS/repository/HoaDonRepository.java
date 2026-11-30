package com.example.TTCS.repository;

import com.example.TTCS.model.HoaDon;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;

@Repository
public interface HoaDonRepository extends JpaRepository<HoaDon, Integer> {
    List<HoaDon> findByIdPhongOrderByThangNamDesc(String idPhong);
    List<HoaDon> findAllByOrderByThangNamDescIdPhongAsc();
    boolean existsByIdPhongAndThangNam(String idPhong, String thangNam);

    // Khóa dòng để hai lần xác nhận cùng lúc không làm sót trạng thái "Đã đóng".
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select h from HoaDon h where h.idHoaDon = :id")
    Optional<HoaDon> findForUpdate(@Param("id") Integer id);

    // Hóa đơn sinh viên có phần, cộng hóa đơn cũ (chưa chia) của phòng đang ở.
    @Query("""
            select h from HoaDon h
            where exists (select s from HoaDon o join o.shares s where o = h and s.msv = :msv)
               or (h.idPhong = :room and h.shares is empty)
            order by h.thangNam desc
            """)
    List<HoaDon> findForStudent(@Param("msv") String msv, @Param("room") String room);
}
