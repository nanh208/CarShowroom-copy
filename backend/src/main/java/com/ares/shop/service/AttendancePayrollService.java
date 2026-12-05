package com.ares.shop.service;

import com.ares.shop.model.*;
import com.ares.shop.repo.*;
import com.ares.shop.web.ApiException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Service
public class AttendancePayrollService {
    public static final ZoneId VN_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");

    public record ShiftSpec(String code, String label, LocalTime start, LocalTime end, int standardMinutes, double maxUnits) {}

    public static final Map<String, ShiftSpec> SHIFTS = new LinkedHashMap<>();
    static {
        SHIFTS.put("FULL_DAY", new ShiftSpec("FULL_DAY", "Ca hành chính (08:00 - 17:30)", LocalTime.of(8, 0), LocalTime.of(17, 30), 480, 1.0));
        SHIFTS.put("MORNING", new ShiftSpec("MORNING", "Ca sáng (08:00 - 12:00)", LocalTime.of(8, 0), LocalTime.of(12, 0), 240, 0.5));
        SHIFTS.put("AFTERNOON", new ShiftSpec("AFTERNOON", "Ca chiều (13:00 - 17:30)", LocalTime.of(13, 0), LocalTime.of(17, 30), 270, 0.5));
        SHIFTS.put("EVENING", new ShiftSpec("EVENING", "Ca tối (17:30 - 22:00)", LocalTime.of(17, 30), LocalTime.of(22, 0), 270, 0.5));
    }

    private final StaffAttendanceRepo attendanceRepo;
    private final StaffBonusPenaltyRepo bonusPenaltyRepo;
    private final StaffPayrollRepo payrollRepo;
    private final UserRepo users;
    private final OrderRepo orders;
    private final StaffCommissionTxRepo commissionTxRepo;
    private final StaffDebtRepository staffDebts;
    private final NotifyService notify;

    public AttendancePayrollService(StaffAttendanceRepo attendanceRepo,
                                    StaffBonusPenaltyRepo bonusPenaltyRepo,
                                    StaffPayrollRepo payrollRepo,
                                    UserRepo users,
                                    OrderRepo orders,
                                    StaffCommissionTxRepo commissionTxRepo,
                                    StaffDebtRepository staffDebts,
                                    NotifyService notify) {
        this.attendanceRepo = attendanceRepo;
        this.bonusPenaltyRepo = bonusPenaltyRepo;
        this.payrollRepo = payrollRepo;
        this.users = users;
        this.orders = orders;
        this.commissionTxRepo = commissionTxRepo;
        this.staffDebts = staffDebts;
        this.notify = notify;
    }

    public static LocalDate todayVn() {
        return LocalDate.now(VN_ZONE);
    }

    public static LocalDateTime nowVn() {
        return LocalDateTime.now(VN_ZONE);
    }

    public static YearMonth parseMonth(String raw) {
        if (raw == null || raw.isBlank()) return YearMonth.now(VN_ZONE);
        try {
            return YearMonth.parse(raw.trim());
        } catch (Exception e) {
            throw ApiException.bad("Định dạng tháng không hợp lệ (cần YYYY-MM)");
        }
    }

    public static ShiftSpec shiftSpec(String shiftType) {
        if (shiftType == null || shiftType.isBlank()) return SHIFTS.get("FULL_DAY");
        return SHIFTS.getOrDefault(shiftType.trim().toUpperCase(Locale.ROOT), SHIFTS.get("FULL_DAY"));
    }

    public static List<Map<String, Object>> shiftDefinitions() {
        List<Map<String, Object>> list = new ArrayList<>();
        for (ShiftSpec s : SHIFTS.values()) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("code", s.code());
            m.put("label", s.label());
            m.put("start", s.start().toString());
            m.put("end", s.end().toString());
            m.put("standardMinutes", s.standardMinutes());
            m.put("maxUnits", s.maxUnits());
            list.add(m);
        }
        return list;
    }

    public boolean hasCheckedInToday(Long staffId) {
        if (staffId == null) return false;
        return attendanceRepo.existsByStaffIdAndWorkDate(staffId, todayVn());
    }

    public Optional<StaffAttendance> activeShift(Long staffId) {
        if (staffId == null) return Optional.empty();
        List<StaffAttendance> today = attendanceRepo.findByStaffIdAndWorkDateOrderByCheckInAtDesc(staffId, todayVn());
        return today.stream().filter(a -> "OPEN".equalsIgnoreCase(a.status) && a.checkOutAt == null).findFirst();
    }

    @Transactional
    public StaffAttendance checkIn(User u, String shiftType, String workMode, String note, String ip) {
        if (u == null) throw ApiException.bad("Chưa đăng nhập");
        if (activeShift(u.id).isPresent()) {
            throw ApiException.bad("Bạn đang có một ca làm việc chưa check-out hôm nay");
        }
        LocalDate today = todayVn();
        LocalDateTime now = nowVn();
        ShiftSpec spec = shiftSpec(shiftType != null && !shiftType.isBlank() ? shiftType : u.defaultShift);
        String cleanMode = (workMode == null || workMode.isBlank()) ? "SHOWROOM" : workMode.trim().toUpperCase(Locale.ROOT);

        List<StaffAttendance> existingToday = attendanceRepo.findByStaffIdAndWorkDateOrderByCheckInAtDesc(u.id, today);
        int lateMins = 0;
        if (existingToday.isEmpty() && now.toLocalTime().isAfter(spec.start().plusMinutes(10))) {
            lateMins = (int) Duration.between(spec.start(), now.toLocalTime()).toMinutes();
        }

        StaffAttendance att = new StaffAttendance();
        att.staffId = u.id;
        att.staffName = u.fullName;
        att.staffCode = u.staffCode != null && !u.staffCode.isBlank() ? u.staffCode : ("NV-" + u.id);
        att.role = u.role != null ? u.role.name() : "STAFF";
        att.workDate = today;
        att.shiftType = spec.code();
        att.workMode = cleanMode;
        att.checkInAt = now;
        att.lateMinutes = Math.max(0, lateMins);
        att.status = "OPEN";
        att.checkInIp = ip;
        att.note = note == null ? "" : note.trim();
        return attendanceRepo.save(att);
    }

    @Transactional
    public StaffAttendance checkOut(User u, String checkoutNote) {
        if (u == null) throw ApiException.bad("Chưa đăng nhập");
        StaffAttendance att = activeShift(u.id)
                .orElseGet(() -> attendanceRepo
                        .findByStaffIdAndWorkDateBetweenOrderByWorkDateDescCheckInAtDesc(u.id, todayVn().minusDays(3), todayVn())
                        .stream()
                        .filter(a -> "OPEN".equalsIgnoreCase(a.status) && a.checkOutAt == null)
                        .findFirst()
                        .orElseThrow(() -> ApiException.bad("Bạn hiện không có ca làm việc nào đang mở")));

        LocalDateTime now = nowVn();
        att.checkOutAt = now;
        if (checkoutNote != null && !checkoutNote.isBlank()) {
            att.checkoutNote = checkoutNote.trim();
        }
        recalculateAttendanceDurations(att);
        return attendanceRepo.save(att);
    }

    @Transactional
    public StaffAttendance adminUpsertAttendance(Map<String, Object> body, String actorName) {
        Long id = body.get("id") != null && !body.get("id").toString().isBlank()
                ? Long.valueOf(body.get("id").toString()) : null;
        Long staffId = body.get("staffId") != null ? Long.valueOf(body.get("staffId").toString()) : null;
        if (id == null && staffId == null) throw ApiException.bad("Vui lòng chọn nhân viên");

        StaffAttendance att = id != null
                ? attendanceRepo.findById(id).orElseThrow(() -> ApiException.notFound("Không tìm thấy bản ghi chấm công"))
                : new StaffAttendance();

        if (staffId != null) {
            User u = users.findById(staffId).orElseThrow(() -> ApiException.notFound("Không tìm thấy nhân viên"));
            att.staffId = u.id;
            att.staffName = u.fullName;
            att.staffCode = u.staffCode != null && !u.staffCode.isBlank() ? u.staffCode : ("NV-" + u.id);
            att.role = u.role != null ? u.role.name() : "STAFF";
        }

        LocalDate workDate = body.get("workDate") != null && !body.get("workDate").toString().isBlank()
                ? LocalDate.parse(body.get("workDate").toString().trim())
                : (att.workDate != null ? att.workDate : todayVn());
        att.workDate = workDate;
        att.shiftType = shiftSpec(body.get("shiftType") != null ? body.get("shiftType").toString() : att.shiftType).code();
        if (body.get("workMode") != null && !body.get("workMode").toString().isBlank()) {
            att.workMode = body.get("workMode").toString().trim().toUpperCase(Locale.ROOT);
        }
        if (body.containsKey("note")) att.note = Objects.toString(body.get("note"), "");
        if (body.containsKey("checkoutNote")) att.checkoutNote = Objects.toString(body.get("checkoutNote"), "");
        att.adjustedBy = actorName;

        String requestedStatus = body.get("status") != null ? body.get("status").toString().trim().toUpperCase(Locale.ROOT) : "";
        if ("PAID_LEAVE".equals(requestedStatus)) {
            att.status = "PAID_LEAVE";
            att.workedMinutes = 480;
            att.overtimeMinutes = 0;
            att.lateMinutes = 0;
            att.earlyLeaveMinutes = 0;
            att.workUnits = 1.0;
            att.checkInAt = workDate.atTime(8, 0);
            att.checkOutAt = workDate.atTime(17, 30);
            return attendanceRepo.save(att);
        }
        if ("ABSENT".equals(requestedStatus)) {
            att.status = "ABSENT";
            att.workedMinutes = 0;
            att.overtimeMinutes = 0;
            att.lateMinutes = 0;
            att.earlyLeaveMinutes = 0;
            att.workUnits = 0.0;
            att.checkInAt = workDate.atTime(8, 0);
            att.checkOutAt = workDate.atTime(8, 0);
            return attendanceRepo.save(att);
        }

        LocalTime inTime = parseLocalTime(body.get("checkInTime"), att.checkInAt != null ? att.checkInAt.toLocalTime() : LocalTime.of(8, 0));
        LocalTime outTime = parseLocalTime(body.get("checkOutTime"), att.checkOutAt != null ? att.checkOutAt.toLocalTime() : null);
        att.checkInAt = workDate.atTime(inTime);

        if (body.get("lateMinutes") != null && !body.get("lateMinutes").toString().isBlank()) {
            att.lateMinutes = Math.max(0, Integer.parseInt(body.get("lateMinutes").toString()));
        } else {
            ShiftSpec spec = shiftSpec(att.shiftType);
            att.lateMinutes = inTime.isAfter(spec.start().plusMinutes(10))
                    ? (int) Duration.between(spec.start(), inTime).toMinutes() : 0;
        }

        if (outTime != null) {
            LocalDateTime outDt = workDate.atTime(outTime);
            if (!outDt.isAfter(att.checkInAt)) outDt = outDt.plusDays(1);
            att.checkOutAt = outDt;
            recalculateAttendanceDurations(att);
            if (!requestedStatus.isBlank() && List.of("COMPLETED", "LATE").contains(requestedStatus)) {
                att.status = requestedStatus;
            }
        } else {
            att.checkOutAt = null;
            att.workedMinutes = 0;
            att.overtimeMinutes = 0;
            att.earlyLeaveMinutes = 0;
            att.workUnits = 0.0;
            att.status = "OPEN";
        }
        return attendanceRepo.save(att);
    }

    private void recalculateAttendanceDurations(StaffAttendance att) {
        if (att.checkInAt == null || att.checkOutAt == null) return;
        ShiftSpec spec = shiftSpec(att.shiftType);
        long rawMins = Math.max(1L, Duration.between(att.checkInAt, att.checkOutAt).toMinutes());
        long effectiveMins = ("FULL_DAY".equals(spec.code()) && rawMins > 300) ? (rawMins - 60) : rawMins;
        att.workedMinutes = (int) Math.max(1L, effectiveMins);
        att.overtimeMinutes = (int) Math.max(0L, effectiveMins - spec.standardMinutes());

        if (att.workDate != null && att.checkOutAt.toLocalDate().equals(att.workDate)
                && att.checkOutAt.toLocalTime().isBefore(spec.end().minusMinutes(10))) {
            att.earlyLeaveMinutes = (int) Duration.between(att.checkOutAt.toLocalTime(), spec.end()).toMinutes();
        } else {
            att.earlyLeaveMinutes = 0;
        }
        double ratio = (double) effectiveMins / spec.standardMinutes() * spec.maxUnits();
        double units = Math.min(spec.maxUnits(), Math.max(0.1, ratio));
        att.workUnits = Math.round(units * 100.0) / 100.0;
        att.status = (att.lateMinutes != null && att.lateMinutes > 0) ? "LATE" : "COMPLETED";
    }

    private static LocalTime parseLocalTime(Object val, LocalTime fallback) {
        if (val == null || val.toString().isBlank()) return fallback;
        String s = val.toString().trim();
        if (s.length() == 5) return LocalTime.parse(s);
        if (s.contains("T")) return LocalDateTime.parse(s).toLocalTime();
        return LocalTime.parse(s);
    }

    public Map<String, Object> computePayrollPreview(User u, YearMonth ym, Long customDebtDeduction) {
        LocalDate from = ym.atDay(1);
        LocalDate to = ym.atEndOfMonth();
        LocalDateTime monthStart = from.atStartOfDay();
        LocalDateTime monthEnd = to.atTime(23, 59, 59);

        List<StaffAttendance> logs = attendanceRepo.findByStaffIdAndWorkDateBetweenOrderByWorkDateDescCheckInAtDesc(u.id, from, to);
        double workedDays = 0.0;
        long totalWorkedMins = 0L;
        long totalOtMins = 0L;
        int lateCount = 0;
        int totalLateMins = 0;

        LocalDateTime now = nowVn();
        for (StaffAttendance a : logs) {
            if ("OPEN".equalsIgnoreCase(a.status) && a.checkInAt != null && a.checkOutAt == null) {
                long liveMins = Math.max(0L, Duration.between(a.checkInAt, now).toMinutes());
                ShiftSpec spec = shiftSpec(a.shiftType);
                long effective = ("FULL_DAY".equals(spec.code()) && liveMins > 300) ? (liveMins - 60) : liveMins;
                totalWorkedMins += effective;
                totalOtMins += Math.max(0L, effective - spec.standardMinutes());
                workedDays += Math.min(spec.maxUnits(), Math.round(((double) effective / spec.standardMinutes() * spec.maxUnits()) * 100.0) / 100.0);
            } else {
                totalWorkedMins += a.workedMinutes != null ? a.workedMinutes : 0;
                totalOtMins += a.overtimeMinutes != null ? a.overtimeMinutes : 0;
                workedDays += a.workUnits != null ? a.workUnits : 0.0;
            }
            if (a.lateMinutes != null && a.lateMinutes > 0) {
                lateCount++;
                totalLateMins += a.lateMinutes;
            }
        }
        workedDays = Math.round(workedDays * 100.0) / 100.0;
        double workedHours = Math.round((totalWorkedMins / 60.0) * 10.0) / 10.0;
        double overtimeHours = Math.round((totalOtMins / 60.0) * 10.0) / 10.0;

        int standardDays = (u.standardWorkDays != null && u.standardWorkDays > 0) ? u.standardWorkDays : 26;
        long baseCfg = (u.baseSalary != null && u.baseSalary >= 0) ? u.baseSalary : (u.role == Enums.Role.ADMIN ? 15_000_000L : 8_000_000L);
        long hourlyCfg = (u.hourlyRate != null && u.hourlyRate > 0) ? u.hourlyRate : Math.round((double) baseCfg / standardDays / 8.0);
        long allowanceCfg = (u.mealAllowance != null && u.mealAllowance >= 0) ? u.mealAllowance : 750_000L;
        long salesTarget = (u.monthlySalesTarget != null && u.monthlySalesTarget > 0) ? u.monthlySalesTarget : 50_000_000L;

        long proratedBase = workedDays >= standardDays
                ? baseCfg
                : Math.round((double) baseCfg * workedDays / standardDays);
        long overtimePay = Math.round((totalOtMins / 60.0) * hourlyCfg * 1.5);
        long allowanceAmount = workedDays > 0 ? Math.min(allowanceCfg, Math.round((double) allowanceCfg * Math.min(1.0, workedDays / Math.max(1, standardDays - 2)))) : 0L;

        long attendanceBonus = 0L;
        if (workedDays >= Math.max(1, standardDays - 1) && lateCount <= 1) {
            attendanceBonus = 500_000L;
        } else if (workedDays >= Math.max(1, standardDays - 3) && lateCount <= 2) {
            attendanceBonus = 250_000L;
        }

        long monthlySales = orders.findAll().stream()
                .filter(o -> o.staffId != null && o.staffId.equals(u.id))
                .filter(o -> o.status != Enums.OrderStatus.CANCELLED && o.status != Enums.OrderStatus.RETURNED)
                .filter(o -> o.createdAt != null && !o.createdAt.isBefore(monthStart) && !o.createdAt.isAfter(monthEnd))
                .mapToLong(o -> o.total)
                .sum();

        long commissionAmount = 0L;
        if (commissionTxRepo != null) {
            commissionAmount = commissionTxRepo.findByStaffIdOrderByCreatedAtDesc(u.id).stream()
                    .filter(t -> "EARN".equalsIgnoreCase(t.txType))
                    .filter(t -> t.createdAt != null && !t.createdAt.isBefore(monthStart) && !t.createdAt.isAfter(monthEnd))
                    .mapToLong(t -> t.amount)
                    .sum();
        }

        long kpiBonus = 0L;
        if (salesTarget > 0) {
            double pct = (double) monthlySales / salesTarget;
            if (pct >= 1.5) kpiBonus = 2_500_000L;
            else if (pct >= 1.0) kpiBonus = 1_000_000L;
            else if (pct >= 0.8) kpiBonus = 400_000L;
        }

        List<StaffBonusPenalty> adjs = bonusPenaltyRepo.findByStaffIdAndPeriodMonthOrderByCreatedAtDesc(u.id, ym.toString());
        long manualBonus = adjs.stream().filter(a -> "BONUS".equalsIgnoreCase(a.kind)).mapToLong(a -> a.amount).sum();
        long manualPenalty = adjs.stream().filter(a -> "PENALTY".equalsIgnoreCase(a.kind)).mapToLong(a -> a.amount).sum();
        long latePenalty = Math.min(500_000L, totalLateMins * 2_000L);

        long remainingDebt = staffDebts.findByStaffIdOrderByCreatedAtDesc(u.id).stream()
                .mapToLong(d -> Math.max(0L, d.remainingAmount))
                .sum();

        long gross = proratedBase + overtimePay + allowanceAmount + attendanceBonus + kpiBonus + commissionAmount + manualBonus;
        long deductions = latePenalty + manualPenalty;
        long debtDeduction = customDebtDeduction != null ? Math.max(0L, Math.min(customDebtDeduction, Math.min(remainingDebt, Math.max(0L, gross - deductions)))) : 0L;
        long netSalary = Math.max(0L, gross - deductions - debtDeduction);

        Map<String, Object> m = new LinkedHashMap<>();
        m.put("periodMonth", ym.toString());
        m.put("staffId", u.id);
        m.put("staffName", u.fullName);
        m.put("staffCode", u.staffCode != null && !u.staffCode.isBlank() ? u.staffCode : ("NV-" + u.id));
        m.put("department", u.department != null ? u.department : "Tư vấn bán hàng");
        m.put("role", u.role != null ? u.role.name() : "STAFF");
        m.put("standardDays", standardDays);
        m.put("workedDays", workedDays);
        m.put("workedHours", workedHours);
        m.put("overtimeHours", overtimeHours);
        m.put("lateCount", lateCount);
        m.put("lateMinutes", totalLateMins);
        m.put("monthlySales", monthlySales);
        m.put("salesTarget", salesTarget);
        m.put("baseSalaryConfig", baseCfg);
        m.put("hourlyRateConfig", hourlyCfg);
        m.put("proratedBaseSalary", proratedBase);
        m.put("overtimePay", overtimePay);
        m.put("allowanceAmount", allowanceAmount);
        m.put("attendanceBonus", attendanceBonus);
        m.put("kpiBonus", kpiBonus);
        m.put("commissionAmount", commissionAmount);
        m.put("manualBonus", manualBonus);
        m.put("latePenalty", latePenalty);
        m.put("manualPenalty", manualPenalty);
        m.put("remainingDebt", remainingDebt);
        m.put("debtDeduction", debtDeduction);
        m.put("grossSalary", gross);
        m.put("netSalary", netSalary);
        return m;
    }

    @Transactional
    public List<StaffPayroll> generateMonthlyPayrolls(YearMonth ym, String actorName) {
        String period = ym.toString();
        String codePrefix = "BL-" + ym.format(DateTimeFormatter.ofPattern("yyyyMM")) + "-";
        List<User> staffMembers = users.findAll().stream()
                .filter(u -> u.role == Enums.Role.ADMIN || u.role == Enums.Role.STAFF)
                .sorted(Comparator.comparing(u -> u.id))
                .toList();

        List<StaffPayroll> out = new ArrayList<>();
        for (User u : staffMembers) {
            StaffPayroll existing = payrollRepo.findByStaffIdAndPeriodMonth(u.id, period).orElse(null);
            if (existing != null && "PAID".equalsIgnoreCase(existing.status)) {
                out.add(existing);
                continue;
            }
            Map<String, Object> calc = computePayrollPreview(u, ym, existing != null ? existing.debtDeduction : 0L);
            StaffPayroll p = existing != null ? existing : new StaffPayroll();
            if (p.code == null || p.code.isBlank()) {
                p.code = codePrefix + String.format("%03d", u.id);
            }
            p.periodMonth = period;
            p.staffId = u.id;
            p.staffName = u.fullName;
            p.staffCode = Objects.toString(calc.get("staffCode"), "NV-" + u.id);
            p.department = Objects.toString(calc.get("department"), "Showroom");
            p.role = Objects.toString(calc.get("role"), "STAFF");
            p.standardDays = ((Number) calc.get("standardDays")).intValue();
            p.workedDays = ((Number) calc.get("workedDays")).doubleValue();
            p.workedHours = ((Number) calc.get("workedHours")).doubleValue();
            p.overtimeHours = ((Number) calc.get("overtimeHours")).doubleValue();
            p.lateCount = ((Number) calc.get("lateCount")).intValue();
            p.lateMinutes = ((Number) calc.get("lateMinutes")).intValue();
            p.monthlySales = ((Number) calc.get("monthlySales")).longValue();
            p.salesTarget = ((Number) calc.get("salesTarget")).longValue();
            p.baseSalaryConfig = ((Number) calc.get("baseSalaryConfig")).longValue();
            p.proratedBaseSalary = ((Number) calc.get("proratedBaseSalary")).longValue();
            p.overtimePay = ((Number) calc.get("overtimePay")).longValue();
            p.allowanceAmount = ((Number) calc.get("allowanceAmount")).longValue();
            p.attendanceBonus = ((Number) calc.get("attendanceBonus")).longValue();
            p.kpiBonus = ((Number) calc.get("kpiBonus")).longValue();
            p.commissionAmount = ((Number) calc.get("commissionAmount")).longValue();
            p.manualBonus = ((Number) calc.get("manualBonus")).longValue();
            p.latePenalty = ((Number) calc.get("latePenalty")).longValue();
            p.manualPenalty = ((Number) calc.get("manualPenalty")).longValue();
            p.debtDeduction = ((Number) calc.get("debtDeduction")).longValue();
            p.netSalary = ((Number) calc.get("netSalary")).longValue();
            p.status = "CONFIRMED";
            if (p.note == null || p.note.isBlank()) {
                p.note = "Tổng hợp tự động bởi " + actorName;
            }
            out.add(payrollRepo.save(p));
        }
        return out;
    }

    @Transactional
    public StaffPayroll payPayroll(Long payrollId, String paymentMethod, Long requestedDebtDeduction, String note, String actorName) {
        StaffPayroll p = payrollRepo.findById(payrollId)
                .orElseThrow(() -> ApiException.notFound("Không tìm thấy phiếu lương"));
        if ("PAID".equalsIgnoreCase(p.status)) {
            throw ApiException.bad("Phiếu lương này đã được chi trả trước đó");
        }

        long gross = p.proratedBaseSalary + p.overtimePay + p.allowanceAmount
                + p.attendanceBonus + p.kpiBonus + p.commissionAmount + p.manualBonus;
        long totalPenalties = p.latePenalty + p.manualPenalty;
        long maxDeductible = Math.max(0L, gross - totalPenalties);

        long debtDeduct = 0L;
        if (requestedDebtDeduction != null && requestedDebtDeduction > 0) {
            List<StaffDebt> debts = staffDebts.findByStaffIdOrderByCreatedAtDesc(p.staffId).stream()
                    .filter(d -> d.remainingAmount > 0)
                    .sorted(Comparator.comparing(d -> d.createdAt))
                    .toList();
            long leftToDeduct = Math.min(requestedDebtDeduction, maxDeductible);
            for (StaffDebt d : debts) {
                if (leftToDeduct <= 0) break;
                long take = Math.min(d.remainingAmount, leftToDeduct);
                d.paidAmount += take;
                d.remainingAmount = Math.max(0L, d.amount - d.paidAmount);
                d.status = d.remainingAmount == 0 ? "PAID" : "PARTIAL";
                d.updatedAt = nowVn();
                String noteEntry = "Cấn trừ lương " + p.periodMonth + ": -" + take + "đ";
                String nextReason = (d.reason == null || d.reason.isBlank()) ? noteEntry : (d.reason + " | " + noteEntry);
                d.reason = nextReason.length() > 1950 ? nextReason.substring(0, 1950) : nextReason;
                staffDebts.save(d);
                leftToDeduct -= take;
                debtDeduct += take;
            }
        }

        p.debtDeduction = debtDeduct;
        p.netSalary = Math.max(0L, gross - totalPenalties - debtDeduct);
        p.status = "PAID";
        p.paymentMethod = (paymentMethod == null || paymentMethod.isBlank()) ? "BANK_TRANSFER" : paymentMethod.trim().toUpperCase(Locale.ROOT);
        p.paidAt = nowVn();
        p.paidBy = actorName;
        if (note != null && !note.isBlank()) p.note = note.trim();
        StaffPayroll saved = payrollRepo.save(p);

        users.findById(p.staffId).ifPresent(targetUser -> notify.send(
                targetUser,
                "PAYROLL",
                "Đã chi trả lương tháng " + p.periodMonth,
                "Phiếu lương " + p.code + " thực lĩnh " + String.format("%,d", p.netSalary) + "đ đã được chi trả.",
                "/admin/attendance"
        ));
        return saved;
    }
}
