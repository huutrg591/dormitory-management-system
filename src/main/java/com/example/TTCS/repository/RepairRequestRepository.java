package com.example.TTCS.repository;

import com.example.TTCS.model.RepairRequest;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface RepairRequestRepository extends JpaRepository<RepairRequest, Long> {
    List<RepairRequest> findByMsvIgnoreCaseOrderByIdDesc(String msv);
}
