package com.example.TTCS;

import com.example.TTCS.model.HoaDon;
import com.example.TTCS.model.PhanHoaDon;
import com.example.TTCS.model.Student;
import com.example.TTCS.repository.HoaDonRepository;
import com.example.TTCS.repository.StudentRepository;
import com.example.TTCS.service.InvoiceService;
import com.example.TTCS.service.StudentPortalService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class InvoiceShareTests {

    @Autowired InvoiceService service;
    @Autowired StudentPortalService portal;
    @Autowired HoaDonRepository invoices;
    @Autowired StudentRepository students;
    @Autowired JdbcTemplate jdbc;

    @BeforeEach
    void seed() {
        invoices.deleteAll();
        students.deleteAll();
        jdbc.update("DELETE FROM phong");
        jdbc.update("INSERT INTO phong VALUES ('P1','B1','101','4',4,4,1.0,'Đã đầy','Nam')");
        jdbc.update("INSERT INTO phong VALUES ('P2','B1','102','4',4,0,1.0,'Còn chỗ','Nam')");
        for (int i = 1; i <= 4; i++) {
            students.save(new Student("SV" + i, "Ten" + i, "2004-01-0" + i, "Nam", "090000000" + i, "HN", "P1"));
        }
    }

    /** Tiền điện = soDien * 3500. */
    private HoaDon create(String room, int soDien) {
        return service.createInvoice(Map.of("idPhong", room, "thangNam", "10/2026",
                "chiSoDienCu", 0, "chiSoDienMoi", soDien, "chiSoNuocCu", 0, "chiSoNuocMoi", 0));
    }

    private HoaDon reload(HoaDon invoice) {
        return invoices.findById(invoice.getIdHoaDon()).orElseThrow();
    }

    private List<Long> amounts(HoaDon invoice) {
        return reload(invoice).getShares().stream().map(PhanHoaDon::getSoTien).toList();
    }

    @Test
    void newInvoiceIsSplitBetweenStudentsInTheRoom() {
        assertEquals(List.of(8750L, 8750L, 8750L, 8750L), amounts(create("P1", 10)));
    }

    @Test
    void remainderIsSpreadSoSharesAddUpToTotal() {
        students.deleteById("SV4");
        // 10 * 3500 = 35000, chia 3 dư 2 đồng.
        assertEquals(List.of(11667L, 11667L, 11666L), amounts(create("P1", 10)));
    }

    @Test
    void negativeReadingsAreRejected() {
        assertThrows(RuntimeException.class, () -> service.createInvoice(Map.of("idPhong", "P1", "thangNam", "10/2026",
                "chiSoDienCu", -100, "chiSoDienMoi", 0, "chiSoNuocCu", 0, "chiSoNuocMoi", 0)));
        assertEquals(0, invoices.count());
    }

    @Test
    void hugeReadingDoesNotOverflowIntoNegativeMoney() {
        assertEquals(3_500_000_000.0, create("P1", 1_000_000).getTongTien());
    }

    @Test
    void emptyRoomCannotBeBilled() {
        assertThrows(RuntimeException.class, () -> create("P2", 10));
        assertEquals(0, invoices.count());
    }

    @Test
    void invoiceIsPaidOnlyAfterEveryShare() {
        HoaDon invoice = create("P1", 10);
        for (int i = 1; i <= 3; i++) {
            service.markSharePaid(invoice.getIdHoaDon(), "SV" + i);
            assertEquals("Chưa thanh toán", reload(invoice).getTrangThai());
        }
        assertThrows(RuntimeException.class, () -> service.markSharePaid(invoice.getIdHoaDon(), "SV1"));
        assertThrows(RuntimeException.class, () -> service.markSharePaid(invoice.getIdHoaDon(), "SV9"));
        service.markSharePaid(invoice.getIdHoaDon(), "SV4");
        assertEquals("Đã đóng", reload(invoice).getTrangThai());
    }

    @Test
    void markingWholeInvoicePaidPaysEveryShare() {
        HoaDon invoice = create("P1", 10);
        service.markAsPaid(invoice.getIdHoaDon());
        assertTrue(reload(invoice).getShares().stream().allMatch(PhanHoaDon::isDaDong));
    }

    @Test
    void invoiceWithAPaymentCannotBeEditedOrDeleted() {
        HoaDon invoice = create("P1", 10);
        Map<String, Object> change = Map.of("chiSoDienCu", 0, "chiSoDienMoi", 20,
                "chiSoNuocCu", 0, "chiSoNuocMoi", 0);
        service.updateInvoice(invoice.getIdHoaDon(), change);
        assertEquals(List.of(17500L, 17500L, 17500L, 17500L), amounts(invoice));
        service.markSharePaid(invoice.getIdHoaDon(), "SV1");
        assertThrows(RuntimeException.class, () -> service.updateInvoice(invoice.getIdHoaDon(), change));
        assertThrows(RuntimeException.class, () -> service.deleteInvoice(invoice.getIdHoaDon()));
    }

    @Test
    void shareFollowsStudentAndNewcomerDoesNotSeeIt() {
        HoaDon invoice = create("P1", 10);
        Student moved = students.findById("SV1").orElseThrow();
        moved.setIdPhong("P2");
        students.save(moved);
        students.save(new Student("SV5", "Ten5", "2004-01-05", "Nam", "0900000005", "HN", "P1"));
        assertEquals(1, portal.getPortalData("SV1").getInvoices().size());
        assertEquals(0, portal.getPortalData("SV5").getInvoices().size());
        assertEquals(4, reload(invoice).getShares().size());
    }

    @Test
    void oldInvoiceWithoutSharesStillShowsForTheRoom() {
        HoaDon old = new HoaDon();
        old.setIdPhong("P1");
        old.setThangNam("09/2026");
        old.setTrangThai("Chưa thanh toán");
        invoices.save(old);
        assertEquals(1, portal.getPortalData("SV2").getInvoices().size());
        service.markAsPaid(old.getIdHoaDon());
        assertEquals("Đã đóng", reload(old).getTrangThai());
    }

    @Test
    void oldUnaccentedPaidStatusStillCountsAsPaid() {
        HoaDon old = new HoaDon();
        old.setIdPhong("P1");
        old.setThangNam("08/2026");
        old.setTrangThai("Da dong");
        Integer id = invoices.save(old).getIdHoaDon();
        assertTrue(reload(old).isPaid());
        assertThrows(RuntimeException.class, () -> service.markAsPaid(id));
        assertThrows(RuntimeException.class, () -> service.deleteInvoice(id));
    }
}
