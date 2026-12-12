package com.example.TTCS;

import com.example.TTCS.model.Account;
import com.example.TTCS.model.HoaDon;
import com.example.TTCS.model.Student;
import com.example.TTCS.repository.AccountRepository;
import com.example.TTCS.repository.HoaDonRepository;
import com.example.TTCS.repository.StudentRepository;
import com.example.TTCS.service.AccountService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.io.FileSystemResource;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import jakarta.servlet.http.Cookie;

import javax.sql.DataSource;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class SecurityTests {

    @Autowired MockMvc mvc;
    @Autowired AccountRepository accounts;
    @Autowired StudentRepository students;
    @Autowired HoaDonRepository invoices;
    @Autowired AccountService accountService;
    @Autowired PasswordEncoder encoder;
    @Autowired JdbcTemplate jdbc;
    @Autowired DataSource dataSource;

    @BeforeEach
    void seed() {
        invoices.deleteAll();
        accounts.deleteAll();
        students.deleteAll();
        jdbc.update("DELETE FROM phong");
        jdbc.update("INSERT INTO phong VALUES ('P1','B1','101','4',4,2,1.0,'Còn chỗ','Nam')");
        jdbc.update("INSERT INTO phong VALUES ('P2','B1','102','4',4,0,1.0,'Còn chỗ','Nam')");
        students.save(new Student("SV1", "An", "2004-01-02", "Nam", "0900000001", "HN", "P1"));
        students.save(new Student("SV2", "Binh", "2004-03-04", "Nam", "0900000002", "HN", "P1"));
        account("admin", encoder.encode("admin-pass"), "admin");
        account("SV1", encoder.encode("sv1-pass"), "student");
    }

    private void account(String user, String password, String role) {
        Account a = new Account();
        a.setUsername(user);
        a.setPassword(password);
        a.setRole(role);
        accounts.save(a);
    }

    private ResultActions send(org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder request,
                               MockHttpSession session, String json) throws Exception {
        if (session != null) request.session(session);
        if (json != null) request.contentType(MediaType.APPLICATION_JSON).content(json);
        // Gửi token đúng như trình duyệt: cookie và header giống nhau.
        return mvc.perform(request.cookie(new Cookie("XSRF-TOKEN", "t")).header("X-XSRF-TOKEN", "t"));
    }

    private ResultActions tryLogin(String user, String password) throws Exception {
        return send(post("/api/auth/login"), null,
                "{\"username\":\"" + user + "\",\"password\":\"" + password + "\"}");
    }

    private MockHttpSession login(String user, String password) throws Exception {
        return (MockHttpSession) tryLogin(user, password).andExpect(status().isOk())
                .andReturn().getRequest().getSession(false);
    }

    @Test
    void anonymousCanOpenPagesButNotData() throws Exception {
        mvc.perform(get("/login.html")).andExpect(status().isOk()).andExpect(cookie().exists("XSRF-TOKEN"));
        mvc.perform(get("/api/students")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/student-portal/SV1")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/repairs/admin")).andExpect(status().isUnauthorized());
    }

    @Test
    void loginChecksPasswordAndLogoutEndsSession() throws Exception {
        tryLogin("admin", "wrong").andExpect(status().isUnauthorized());
        tryLogin("nobody", "wrong").andExpect(status().isUnauthorized());
        MockHttpSession admin = login("admin", "admin-pass");
        send(get("/api/students"), admin, null).andExpect(status().isOk());
        send(post("/api/auth/logout"), admin, null).andExpect(status().isOk());
        assertTrue(admin.isInvalid());
    }

    @Test
    void writeWithoutCsrfTokenIsRejected() throws Exception {
        MockHttpSession admin = login("admin", "admin-pass");
        mvc.perform(post("/api/invoices").session(admin).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void studentSeesOnlyOwnData() throws Exception {
        MockHttpSession sv1 = login("SV1", "sv1-pass");
        send(get("/api/students"), sv1, null).andExpect(status().isForbidden());
        send(get("/api/invoices"), sv1, null).andExpect(status().isForbidden());
        send(get("/api/student-portal/SV1"), sv1, null).andExpect(status().isOk());
        send(get("/api/student-portal/sv1"), sv1, null).andExpect(status().isOk());
        send(get("/api/student-portal/SV2"), sv1, null).andExpect(status().isForbidden());
        send(get("/api/repairs?msv=SV2"), sv1, null).andExpect(status().isForbidden());
        send(post("/api/repairs"), sv1, "{\"msv\":\"SV2\",\"description\":\"x\"}")
                .andExpect(status().isForbidden());
    }

    @Test
    void studentCannotChangeRoomOrGenderOrOtherProfiles() throws Exception {
        MockHttpSession sv1 = login("SV1", "sv1-pass");
        String body = "{\"hoTen\":\"An Moi\",\"ngaySinh\":\"2004-01-02\",\"gioiTinh\":\"Nữ\","
                + "\"sdt\":\"0900000009\",\"queQuan\":\"HP\",\"idPhong\":\"P2\"}";
        send(put("/api/students/SV2"), sv1, body).andExpect(status().isForbidden());
        send(put("/api/students/SV1"), sv1, body).andExpect(status().isOk());
        Student after = students.findById("SV1").orElseThrow();
        assertEquals("An Moi", after.getHoTen());
        assertEquals("P1", after.getIdPhong());
        assertEquals("Nam", after.getGioiTinh());
    }

    @Test
    void onlyAdminMarksInvoicePaid() throws Exception {
        HoaDon invoice = new HoaDon();
        invoice.setIdPhong("P1");
        invoice.setThangNam("10/2026");
        invoice.setTrangThai("Chưa thanh toán");
        String url = "/api/invoices/" + invoices.save(invoice).getIdHoaDon() + "/pay";
        send(put(url), login("SV1", "sv1-pass"), null).andExpect(status().isForbidden());
        send(put(url.replace("/pay", "/shares/SV1/pay")), login("SV1", "sv1-pass"), null)
                .andExpect(status().isForbidden());
        send(put(url), login("admin", "admin-pass"), null).andExpect(status().isOk());
    }

    private ResultActions changePassword(MockHttpSession session, String old, String next) throws Exception {
        return send(post("/api/auth/change-password"), session, "{\"oldPassword\":\"" + old
                + "\",\"newPassword\":\"" + next + "\",\"confirmPassword\":\"" + next + "\"}");
    }

    @Test
    void everyStudentGetsOneAccountWithMsvAsPassword() throws Exception {
        accountService.createStudentAccounts();
        accountService.createStudentAccounts();
        assertEquals(3, accounts.count());
        assertTrue(encoder.matches("SV2", accounts.findById("SV2").orElseThrow().getPassword()));
        // Tài khoản có sẵn giữ nguyên mật khẩu.
        login("SV1", "sv1-pass");
        send(post("/api/auth/register"), null, "{}").andExpect(status().is4xxClientError());
    }

    @Test
    void defaultPasswordIgnoresCaseButChosenPasswordDoesNot() throws Exception {
        account("B21TEST", encoder.encode("B21TEST"), "student");
        MockHttpSession session = (MockHttpSession) tryLogin("b21test", "b21test").andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("B21TEST"))
                .andExpect(jsonPath("$.mustChangePassword").value(true))
                .andReturn().getRequest().getSession(false);
        tryLogin("B21TEST", "B21Test").andExpect(status().isOk());
        changePassword(session, "b21test", "Moi-123456").andExpect(status().isOk());
        tryLogin("b21test", "moi-123456").andExpect(status().isUnauthorized());
        tryLogin("b21test", "Moi-123456").andExpect(status().isOk());
        tryLogin("b21test", "b21test").andExpect(status().isUnauthorized());
    }

    @Test
    void addingAStudentCreatesTheAccount() throws Exception {
        send(post("/api/students"), login("admin", "admin-pass"),
                "{\"msv\":\"SV3000\",\"hoTen\":\"C\",\"ngaySinh\":\"2004-01-02\",\"gioiTinh\":\"Nam\","
                        + "\"sdt\":\"0900000003\",\"queQuan\":\"HN\",\"idPhong\":\"P2\"}")
                .andExpect(status().isOk());
        tryLogin("SV3000", "SV3000").andExpect(status().isOk())
                .andExpect(jsonPath("$.mustChangePassword").value(true));
    }

    @Test
    void defaultPasswordMustBeChangedBeforeSeeingData() throws Exception {
        account("SV2000", encoder.encode("SV2000"), "student");
        students.save(new Student("SV2000", "D", "2004-01-02", "Nam", "0900000004", "HN", "P1"));
        MockHttpSession session = login("SV2000", "SV2000");
        send(get("/api/student-portal/SV2000"), session, null).andExpect(status().isForbidden());
        send(get("/api/repairs?msv=SV2000"), session, null).andExpect(status().isForbidden());
        send(put("/api/students/SV2000"), session, "{}").andExpect(status().isForbidden());

        changePassword(null, "SV2000", "moi-123456").andExpect(status().isUnauthorized());
        changePassword(session, "sai", "moi-123456").andExpect(status().isBadRequest());
        changePassword(session, "SV2000", "sv2000").andExpect(status().isBadRequest());
        changePassword(session, "SV2000", "123").andExpect(status().isBadRequest());
        changePassword(session, "SV2000", "a".repeat(73)).andExpect(status().isBadRequest());
        changePassword(session, "SV2000", "moi-123456").andExpect(status().isOk());

        send(get("/api/student-portal/SV2000"), session, null).andExpect(status().isOk());
        tryLogin("SV2000", "SV2000").andExpect(status().isUnauthorized());
        tryLogin("SV2000", "moi-123456").andExpect(status().isOk())
                .andExpect(jsonPath("$.mustChangePassword").value(false));
    }

    @Test
    void oldPlainPasswordsAreHashedOnceAndStillWork() throws Exception {
        account("old", "plain-secret", "Admin");
        accountService.hashPlainPasswords();
        String hash = accounts.findById("old").orElseThrow().getPassword();
        assertTrue(hash.startsWith("$2"));
        accountService.hashPlainPasswords();
        assertEquals(hash, accounts.findById("old").orElseThrow().getPassword());
        send(get("/api/students"), login("old", "plain-secret"), null).andExpect(status().isOk());
    }

    @Test
    void shortPasswordColumnStopsMigrationWithoutTouchingData() {
        accounts.deleteAll();
        jdbc.execute("ALTER TABLE tai_khoan ALTER COLUMN password VARCHAR(30)");
        try {
            account("old", "plain-secret", "student");
            assertThrows(IllegalStateException.class, accountService::hashPlainPasswords);
            assertEquals("plain-secret", accounts.findById("old").orElseThrow().getPassword());
        } finally {
            jdbc.execute("ALTER TABLE tai_khoan ALTER COLUMN password VARCHAR(100)");
        }
    }

    @Test
    void repairRequestsAreStoredInTheDatabase() throws Exception {
        jdbc.update("DELETE FROM yeu_cau_sua_chua");
        MockHttpSession sv1 = login("SV1", "sv1-pass");
        send(post("/api/repairs"), sv1, "{\"msv\":\"SV1\",\"description\":\"Hỏng đèn\"}")
                .andExpect(status().isOk());
        Long id = jdbc.queryForObject("SELECT id FROM yeu_cau_sua_chua WHERE msv = 'SV1'", Long.class);
        send(put("/api/repairs/" + id + "/status"), login("admin", "admin-pass"), "{\"status\":\"dang xu ly\"}")
                .andExpect(status().isOk());
        assertEquals("Đang xử lý",
                jdbc.queryForObject("SELECT trang_thai FROM yeu_cau_sua_chua WHERE id = ?", String.class, id));
        send(get("/api/repairs?msv=SV1"), sv1, null).andExpect(jsonPath("$[0].description").value("Hỏng đèn"));
        send(post("/api/repairs"), sv1, "{\"msv\":\"SV1\",\"description\":\"" + "a".repeat(1001) + "\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Mô tả tối đa 1000 ký tự"));
    }

    @Test
    void demoAccountLogsInWithoutForcedPasswordChange() throws Exception {
        students.deleteAll();
        accounts.deleteAll();
        jdbc.update("DELETE FROM phong");
        ResourceDatabasePopulator data = new ResourceDatabasePopulator(
                new FileSystemResource("db/sample-data.sql"), new FileSystemResource("db/demo-data.sql"));
        data.setSqlScriptEncoding("UTF-8");
        data.execute(dataSource);
        accountService.hashPlainPasswords();
        tryLogin("DEMO01", "demo-ktx-2026").andExpect(status().isOk())
                .andExpect(jsonPath("$.mustChangePassword").value(false));
    }

    @Test
    void firstAdminComesFromConfiguredPassword() throws Exception {
        accounts.deleteAll();
        accountService.createAdminIfMissing("");
        assertEquals(0, accounts.count());
        accountService.createAdminIfMissing("first-pass");
        accountService.createAdminIfMissing("other-pass");
        assertEquals(1, accounts.count());
        login("admin", "first-pass");
    }
}
