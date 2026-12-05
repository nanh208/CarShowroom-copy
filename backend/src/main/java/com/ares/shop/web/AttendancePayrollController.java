package com.ares.shop.web;

import com.ares.shop.model.*;
import com.ares.shop.repo.*;
import com.ares.shop.service.AttendancePayrollService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.*;

@RestController
@RequestMapping("/api/admin/hr")
public class AttendancePayrollController {
    private final AttendancePayrollService hrService;
    private final StaffAttendanceRepo attendanceRepo;
    private final StaffBonusPenaltyRepo bonusPenaltyRepo;
    private final StaffPayrollRepo payrollRepo;
    private final UserRepo users;

    public AttendancePayrollController(AttendancePayrollService hrService,
                                       StaffAttendanceRepo attendanceRepo,
                                       StaffBonusPenaltyRepo bonusPenaltyRepo,
                                       StaffPayrollRepo payrollRepo,
                                       UserRepo users) {
        this.hrService = hrService;
        this.attendanceRepo = attendanceRepo;
        this.bonusPenaltyRepo = bonusPenaltyRepo;
        this.payrollRepo = payrollRepo;
        this.users = users;
    }

    @GetMapping("/me")
    public Map<String, Object> myOverview(@RequestParam(required = false) String month) {
        User u = Current.user();
        YearMonth ym = AttendancePayrollService.parseMonth(month);
        LocalDate today = AttendancePayrollService.todayVn();
        LocalDate from = ym.atDay(1);
        LocalDate to = ym.atEndOfMonth();

        List<StaffAttendance> todayShifts = attendanceRepo.findByStaffIdAndWorkDateOrderByCheckInAtDesc(u.id, today);
        StaffAttendance active = hrService.activeShift(u.id).orElse(null);

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("today", today.toString());
        out.put("month", ym.toString());
        out.put("checkedInToday", !todayShifts.isEmpty());
        out.put("activeShift", active);
        out.put("todayShifts", todayShifts);
        out.put("monthSummary", hrService.computePayrollPreview(u, ym, null));
        out.put("attendances", attendanceRepo.findByStaffIdAndWorkDateBetweenOrderByWorkDateDescCheckInAtDesc(u.id, from, to));
        out.put("adjustments", bonusPenaltyRepo.findByStaffIdAndPeriodMonthOrderByCreatedAtDesc(u.id, ym.toString()));
        out.put("payrolls", payrollRepo.findByStaffIdOrderByPeriodMonthDesc(u.id));
        out.put("shiftDefinitions", AttendancePayrollService.shiftDefinitions());
        return out;
    }

    @PostMapping("/me/check-in")
    public StaffAttendance checkIn(@RequestBody(required = false) Map<String, String> body, HttpServletRequest req) {
        User u = Current.user();
        String shiftType = body != null ? body.get("shiftType") : null;
        String workMode = body != null ? body.get("workMode") : null;
        String note = body != null ? body.get("note") : null;
        String ip = req.getHeader("X-Forwarded-For");
        if (ip == null || ip.isBlank()) ip = req.getRemoteAddr();
        return hrService.checkIn(u, shiftType, workMode, note, ip);
    }

    @PostMapping("/me/check-out")
    public StaffAttendance checkOut(@RequestBody(required = false) Map<String, String> body) {
        User u = Current.user();
        String note = body != null ? body.get("checkoutNote") : null;
        return hrService.checkOut(u, note);
    }

    @GetMapping("/manage/overview")
    public Map<String, Object> manageOverview(@RequestParam(required = false) String month,
                                              @RequestParam(required = false) String date) {
        YearMonth ym = AttendancePayrollService.parseMonth(month);
        LocalDate targetDate = (date == null || date.isBlank())
                ? AttendancePayrollService.todayVn()
                : LocalDate.parse(date.trim());

        List<User> staffList = users.findAll().stream()
                .filter(u -> u.role == Enums.Role.ADMIN || u.role == Enums.Role.STAFF)
                .sorted(Comparator.comparing(u -> u.id))
                .toList();

        List<StaffAttendance> dateShifts = attendanceRepo.findByWorkDateOrderByCheckInAtDesc(targetDate);
        List<Map<String, Object>> todayRoster = new ArrayList<>();
        int checkedCount = 0;
        int workingCount = 0;
        int lateToday = 0;

        for (User u : staffList) {
            List<StaffAttendance> mine = dateShifts.stream().filter(a -> u.id.equals(a.staffId)).toList();
            StaffAttendance latest = mine.isEmpty() ? null : mine.get(0);
            boolean hasChecked = !mine.isEmpty();
            boolean isWorking = mine.stream().anyMatch(a -> "OPEN".equalsIgnoreCase(a.status) && a.checkOutAt == null);
            boolean isLate = mine.stream().anyMatch(a -> a.lateMinutes != null && a.lateMinutes > 0);
            if (hasChecked) checkedCount++;
            if (isWorking) workingCount++;
            if (isLate) lateToday++;

            Map<String, Object> row = new LinkedHashMap<>();
            row.put("staffId", u.id);
            row.put("staffName", u.fullName);
            row.put("staffCode", u.staffCode != null && !u.staffCode.isBlank() ? u.staffCode : ("NV-" + u.id));
            row.put("department", u.department != null ? u.department : "Showroom");
            row.put("role", u.role != null ? u.role.name() : "STAFF");
            row.put("checkedIn", hasChecked);
            row.put("working", isWorking);
            row.put("latestAttendance", latest);
            todayRoster.add(row);
        }

        List<Map<String, Object>> payrollPreviews = staffList.stream()
                .map(u -> hrService.computePayrollPreview(u, ym, null))
                .toList();

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("month", ym.toString());
        out.put("date", targetDate.toString());
        out.put("staffCount", staffList.size());
        out.put("checkedCount", checkedCount);
        out.put("workingCount", workingCount);
        out.put("lateToday", lateToday);
        out.put("missingToday", Math.max(0, staffList.size() - checkedCount));
        out.put("todayRoster", todayRoster);
        out.put("attendances", attendanceRepo.findByWorkDateBetweenOrderByWorkDateDescCheckInAtDesc(ym.atDay(1), ym.atEndOfMonth()));
        out.put("adjustments", bonusPenaltyRepo.findByPeriodMonthOrderByCreatedAtDesc(ym.toString()));
        out.put("payrolls", payrollRepo.findByPeriodMonthOrderByStaffIdAsc(ym.toString()));
        out.put("payrollPreviews", payrollPreviews);
        out.put("shiftDefinitions", AttendancePayrollService.shiftDefinitions());
        return out;
    }

    @PostMapping("/manage/attendance")
    public StaffAttendance upsertAttendance(@RequestBody Map<String, Object> body) {
        User cur = Current.user();
        return hrService.adminUpsertAttendance(body, cur != null ? cur.fullName : "ADMIN");
    }

    @DeleteMapping("/manage/attendance/{id}")
    public void deleteAttendance(@PathVariable Long id) {
        attendanceRepo.deleteById(id);
    }

    @PostMapping("/manage/adjustments")
    public StaffBonusPenalty createAdjustment(@RequestBody Map<String, Object> body) {
        Long staffId = body.get("staffId") != null ? Long.valueOf(body.get("staffId").toString()) : null;
        if (staffId == null) throw ApiException.bad("Vui lòng chọn nhân viên");
        User target = users.findById(staffId).orElseThrow(() -> ApiException.notFound("Không tìm thấy nhân viên"));

        long amount = body.get("amount") != null ? Long.parseLong(body.get("amount").toString()) : 0L;
        if (amount <= 0) throw ApiException.bad("Số tiền thưởng/phạt phải lớn hơn 0");

        String kind = Objects.toString(body.get("kind"), "BONUS").trim().toUpperCase(Locale.ROOT);
        if (!"BONUS".equals(kind) && !"PENALTY".equals(kind)) {
            throw ApiException.bad("Loại điều chỉnh phải là BONUS hoặc PENALTY");
        }
        String category = Objects.toString(body.get("category"), "BONUS".equals(kind) ? "SPOT_BONUS" : "RULE_PENALTY").trim().toUpperCase(Locale.ROOT);
        YearMonth ym = AttendancePayrollService.parseMonth(Objects.toString(body.get("periodMonth"), ""));
        String reason = Objects.toString(body.get("reason"), "").trim();
        if (reason.isBlank()) throw ApiException.bad("Vui lòng nhập lý do thưởng/phạt");

        User cur = Current.user();
        StaffBonusPenalty adj = new StaffBonusPenalty();
        adj.staffId = target.id;
        adj.staffName = target.fullName;
        adj.periodMonth = ym.toString();
        adj.kind = kind;
        adj.category = category;
        adj.amount = amount;
        adj.reason = reason;
        adj.createdBy = cur != null ? cur.fullName : "ADMIN";
        return bonusPenaltyRepo.save(adj);
    }

    @DeleteMapping("/manage/adjustments/{id}")
    public void deleteAdjustment(@PathVariable Long id) {
        bonusPenaltyRepo.deleteById(id);
    }

    @PostMapping("/manage/payrolls/generate")
    public List<StaffPayroll> generatePayrolls(@RequestBody(required = false) Map<String, String> body) {
        YearMonth ym = AttendancePayrollService.parseMonth(body != null ? body.get("month") : null);
        User cur = Current.user();
        return hrService.generateMonthlyPayrolls(ym, cur != null ? cur.fullName : "ADMIN");
    }

    @PostMapping("/manage/payrolls/{id}/pay")
    public StaffPayroll payPayroll(@PathVariable Long id, @RequestBody(required = false) Map<String, Object> body) {
        String method = body != null && body.get("paymentMethod") != null ? body.get("paymentMethod").toString() : "BANK_TRANSFER";
        Long debtDeduct = body != null && body.get("debtDeduction") != null && !body.get("debtDeduction").toString().isBlank()
                ? Long.valueOf(body.get("debtDeduction").toString()) : 0L;
        String note = body != null && body.get("note") != null ? body.get("note").toString() : null;
        User cur = Current.user();
        return hrService.payPayroll(id, method, debtDeduct, note, cur != null ? cur.fullName : "ADMIN");
    }
}
