package com.example.TTCS.service;

import com.example.TTCS.model.RepairRequest;
import com.example.TTCS.model.Student;
import com.example.TTCS.repository.RepairRequestRepository;
import com.example.TTCS.repository.StudentRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Service
public class RepairRequestService {

    private static final DateTimeFormatter DATE_FORMATTER =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private static final List<String> ALLOWED_STATUSES = List.of(
            "Chờ tiếp nhận",
            "Đã tiếp nhận",
            "Đang xử lý",
            "Đã hoàn thành"
    );

    private static final Map<String, String> STATUS_ALIASES = createStatusAliases();

    @Autowired
    private RepairRequestRepository repairRequestRepository;

    @Autowired
    private StudentRepository studentRepository;

    public List<RepairRequest> getByMsv(String msv) {
        return repairRequestRepository.findByMsvIgnoreCaseOrderByIdDesc(msv);
    }

    public List<RepairRequest> getAll(String status) {
        return repairRequestRepository.findAll(Sort.by(Sort.Direction.DESC, "id")).stream()
                .filter(r -> matchesStatus(r, status))
                .toList();
    }

    public RepairRequest create(
            String msv,
            String roomId,
            String category,
            String description
    ) {

        if (msv == null || msv.isBlank()) {
            throw new IllegalArgumentException("MSV không được để trống");
        }

        if (description == null || description.isBlank()) {
            throw new IllegalArgumentException("Mô tả không được để trống");
        }

        // Khớp độ dài cột trong db/schema.sql.
        if (description.trim().length() > 1000) {
            throw new IllegalArgumentException("Mô tả tối đa 1000 ký tự");
        }
        if (category != null && category.trim().length() > 100) {
            throw new IllegalArgumentException("Loại yêu cầu tối đa 100 ký tự");
        }

        Student student = studentRepository.findById(msv)
                .orElseThrow(() ->
                        new IllegalArgumentException("Không tìm thấy sinh viên"));

        if (student.getIdPhong() == null || student.getIdPhong().isBlank()) {
            throw new IllegalArgumentException(
                    "Sinh viên chưa được xếp phòng, không thể gửi yêu cầu sửa chữa"
            );
        }

        String finalRoomId = student.getIdPhong();

        RepairRequest request = new RepairRequest(
                null,
                msv.trim(),
                finalRoomId,
                category == null || category.isBlank() ? "Khác" : category.trim(),
                description.trim(),
                "Chờ tiếp nhận",
                LocalDateTime.now().format(DATE_FORMATTER)
        );

        return repairRequestRepository.save(request);
    }

    public RepairRequest updateStatus(Long id, String status) {
        String normalizedStatus = normalizeStatus(status);

        RepairRequest request = repairRequestRepository.findById(id)
                .orElseThrow(() ->
                        new IllegalArgumentException("Không tìm thấy yêu cầu sửa chữa"));

        request.setStatus(normalizedStatus);
        return repairRequestRepository.save(request);
    }

    private boolean matchesStatus(RepairRequest item, String status) {
        if (status == null || status.isBlank()) return true;

        return normalizeStatus(status)
                .equals(normalizeStatus(item.getStatus()));
    }

    private String normalizeStatus(String status) {
        if (status == null || status.isBlank()) {
            throw new IllegalArgumentException("Trạng thái không hợp lệ");
        }

        String normalized = status.trim().toLowerCase(Locale.ROOT);

        String alias = STATUS_ALIASES.get(normalized);
        if (alias != null) return alias;

        return ALLOWED_STATUSES.stream()
                .filter(s -> s.toLowerCase(Locale.ROOT).equals(normalized))
                .findFirst()
                .orElseThrow(() ->
                        new IllegalArgumentException("Trạng thái không hợp lệ"));
    }

    private static Map<String, String> createStatusAliases() {
        Map<String, String> aliases = new HashMap<>();
        aliases.put("cho tiep nhan", "Chờ tiếp nhận");
        aliases.put("da tiep nhan", "Đã tiếp nhận");
        aliases.put("dang xu ly", "Đang xử lý");
        aliases.put("da hoan thanh", "Đã hoàn thành");
        return aliases;
    }
}