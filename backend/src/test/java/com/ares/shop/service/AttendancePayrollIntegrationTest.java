package com.ares.shop.service;

import com.ares.shop.model.*;
import com.ares.shop.repo.*;
import com.ares.shop.security.JwtService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = "app.hr.mandatory-checkin.api-enforce=true")
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AttendancePayrollIntegrationTest {
    @Autowired MockMvc mvc;
    @Autowired JwtService jwt;
    @Autowired PasswordEncoder enc;
    @Autowired UserRepo users;
    @Autowired StaffAttendanceRepo attendanceRepo;
    @Autowired StaffBonusPenaltyRepo bonusPenaltyRepo;
    @Autowired StaffPayrollRepo payrollRepo;
    @Autowired StaffDebtRepository debtRepo;

    private final ObjectMapper json = new ObjectMapper();

    private User ensureUser(String email, Enums.Role role) {
        return users.findByEmailIgnoreCase(email).orElseGet(() -> {
            User u = new User();
            u.email = email;
            u.fullName = role == Enums.Role.ADMIN ? "HR Admin Test" : "HR Staff Test";
            u.password = enc.encode("pass1234");
            u.role = role;
            u.staffCode = role == Enums.Role.ADMIN ? "QL-HR" : "NV-HR";
            u.baseSalary = 10_400_000L;
            u.standardWorkDays = 26;
            u.hourlyRate = 50_000L;
            u.mealAllowance = 780_000L;
            return users.save(u);
        });
    }

    @Test
    void mandatoryCheckinGateAndMonthlyPayrollFlow() throws Exception {
        User admin = ensureUser("hr.admin@ares.test", Enums.Role.ADMIN);
        User staff = ensureUser("hr.staff@ares.test", Enums.Role.STAFF);
        String adminToken = "Bearer " + jwt.generate(admin);
        String staffToken = "Bearer " + jwt.generate(staff);

        LocalDate today = AttendancePayrollService.todayVn();
        attendanceRepo.findByStaffIdAndWorkDateOrderByCheckInAtDesc(staff.id, today)
                .forEach(attendanceRepo::delete);

        // 1. STAFF chưa chấm công hôm nay -> gọi /api/admin/orders bị chặn 428 Precondition Required
        mvc.perform(get("/api/admin/orders").header("Authorization", staffToken))
                .andExpect(status().isPreconditionRequired());

        // 2. STAFF vẫn gọi được /api/admin/hr/me và /api/admin/hr/me/check-in
        mvc.perform(get("/api/admin/hr/me").header("Authorization", staffToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.checkedInToday").value(false));

        mvc.perform(post("/api/admin/hr/me/check-in")
                        .header("Authorization", staffToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"shiftType\":\"FULL_DAY\",\"workMode\":\"SHOWROOM\",\"note\":\"Bắt đầu ca\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("OPEN"));

        // 3. Sau khi chấm công -> STAFF vào /api/admin/orders bình thường (200 OK)
        mvc.perform(get("/api/admin/orders").header("Authorization", staffToken))
                .andExpect(status().isOk());

        // 4. Chấm công ra ca
        mvc.perform(post("/api/admin/hr/me/check-out")
                        .header("Authorization", staffToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"checkoutNote\":\"Hoàn thành ca\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.workUnits").isNumber());

        // 5. Tạo công nợ tạm ứng và thưởng nóng cho STAFF, sau đó chốt bảng lương và chi trả cấn trừ nợ
        StaffDebt debt = new StaffDebt();
        debt.staffId = staff.id;
        debt.staffName = staff.fullName;
        debt.staffEmail = staff.email;
        debt.amount = 300_000L;
        debt.paidAmount = 0L;
        debt.remainingAmount = 300_000L;
        debt.status = "UNPAID";
        debt.reason = "Tạm ứng test bảng lương";
        debtRepo.save(debt);

        String period = YearMonth.from(today).toString();
        mvc.perform(post("/api/admin/hr/manage/adjustments")
                        .header("Authorization", adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of(
                                "staffId", staff.id,
                                "periodMonth", period,
                                "kind", "BONUS",
                                "category", "SPOT_BONUS",
                                "amount", 1_000_000L,
                                "reason", "Thưởng nóng đạt chỉ tiêu"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.amount").value(1_000_000L));

        MvcResult genRes = mvc.perform(post("/api/admin/hr/manage/payrolls/generate")
                        .header("Authorization", adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"month\":\"" + period + "\"}"))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode arr = json.readTree(genRes.getResponse().getContentAsString());
        Long payrollId = null;
        for (JsonNode item : arr) {
            if (item.path("staffId").asLong() == staff.id) {
                payrollId = item.path("id").asLong();
                assertTrue(item.path("netSalary").asLong() > 0L);
            }
        }
        assertNotNull(payrollId);

        mvc.perform(post("/api/admin/hr/manage/payrolls/" + payrollId + "/pay")
                        .header("Authorization", adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"paymentMethod\":\"BANK_TRANSFER\",\"debtDeduction\":200000,\"note\":\"Chi lương đợt 1\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PAID"))
                .andExpect(jsonPath("$.debtDeduction").value(200000));

        StaffDebt updatedDebt = debtRepo.findById(debt.id).orElseThrow();
        assertEquals(100_000L, updatedDebt.remainingAmount);
        assertEquals("PARTIAL", updatedDebt.status);
    }
}
