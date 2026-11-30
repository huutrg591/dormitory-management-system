package com.example.TTCS.controller;

import com.example.TTCS.config.Access;
import com.example.TTCS.dto.StudentInfoDTO;
import com.example.TTCS.repository.StudentRepository;
import com.example.TTCS.service.StudentService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/students")
public class StudentController {

    @Autowired
    private StudentService studentService;

    @Autowired
    private StudentRepository studentRepository;

    @GetMapping
    public ResponseEntity<List<StudentInfoDTO>> getAllStudents(
            @RequestParam(required = false) String toa,
            @RequestParam(required = false) String phong) {
        return ResponseEntity.ok(studentRepository.findStudentsWithRoom(toa, phong));
    }

    @PostMapping
    public ResponseEntity<?> createStudent(@RequestBody Map<String, Object> payload) {
        try {
            studentService.saveStudent(payload);
            return ResponseEntity.ok("Lưu thành công!");
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.badRequest().body("Lỗi: " + e.getMessage());
        }
    }

    @PutMapping("/{msv}")
    public ResponseEntity<?> updateStudent(@PathVariable String msv, @RequestBody Map<String, Object> payload,
                                           Authentication user) {
        Access.requireSelfOrAdmin(user, msv);
        Map<String, Object> changes = new HashMap<>(payload);
        if (!Access.isAdmin(user)) {
            // Sinh viên không được tự đổi phòng hay giới tính (quy tắc xếp phòng).
            changes.remove("idPhong");
            studentRepository.findById(msv).ifPresent(s -> changes.put("gioiTinh", s.getGioiTinh()));
        }
        try {
            studentService.updateStudent(msv, changes);
            return ResponseEntity.ok("Cập nhật thành công!");
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.badRequest().body("Lỗi: " + e.getMessage());
        }
    }
}
