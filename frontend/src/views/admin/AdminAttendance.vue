<template>
  <div class="hr-page">
    <div class="row between hr-head">
      <div>
        <h1>Chấm công &amp; Tính lương, Thưởng nhân sự</h1>
        <p class="muted small">Theo dõi giờ vào/ra ca hằng ngày, ngày công, tăng ca OT, thưởng chuyên cần · KPI · hoa hồng và quyết toán bảng lương tháng.</p>
      </div>
      <div class="row" style="gap:8px;flex-wrap:wrap;align-items:center">
        <label class="small muted">Kỳ lương</label>
        <input v-model="month" type="month" class="input" style="width:155px" @change="loadAll" />
        <button type="button" class="btn btn-outline btn-sm" :disabled="loading" @click="loadAll">Làm mới</button>
      </div>
    </div>

    <div class="hr-tabs">
      <button type="button" :class="['hr-tab', { active: tab === 'me' }]" @click="tab = 'me'">Bảng công &amp; Lương của tôi</button>
      <button v-if="auth.isAdmin" type="button" :class="['hr-tab', { active: tab === 'roster' }]" @click="tab = 'roster'; ensureManage()">Giám sát chấm công ({{ manage.checkedCount || 0 }}/{{ manage.staffCount || 0 }})</button>
      <button v-if="auth.isAdmin" type="button" :class="['hr-tab', { active: tab === 'bonus' }]" @click="tab = 'bonus'; ensureManage()">Thưởng nóng &amp; Kỷ luật</button>
      <button v-if="auth.isAdmin" type="button" :class="['hr-tab', { active: tab === 'payroll' }]" @click="tab = 'payroll'; ensureManage()">Bảng lương &amp; Quyết toán</button>
    </div>

    <!-- TAB 1: BẢNG CÔNG & LƯƠNG CỦA TÔI -->
    <div v-show="tab === 'me'" class="hr-section">
      <div class="card shift-banner">
        <div class="row between" style="gap:16px;flex-wrap:wrap">
          <div>
            <div class="row" style="gap:8px;align-items:center">
              <span :class="['badge', me.activeShift ? 'badge-ok' : me.checkedInToday ? 'badge-info' : 'badge-warn']">
                {{ me.activeShift ? 'Đang trong ca làm việc' : me.checkedInToday ? 'Đã hoàn thành ca hôm nay' : 'Chưa chấm công hôm nay' }}
              </span>
              <span class="small muted">{{ me.today }}</span>
            </div>
            <h3 v-if="me.activeShift" style="margin:8px 0 4px">
              {{ shiftLabel(me.activeShift.shiftType) }} · {{ me.activeShift.workMode }}
            </h3>
            <p v-if="me.activeShift" class="small muted">
              Check-in lúc <b>{{ fmtTime(me.activeShift.checkInAt) }}</b>
              <template v-if="me.activeShift.lateMinutes > 0"> · <span class="text-danger">Trễ {{ me.activeShift.lateMinutes }} phút</span></template>
              <template v-if="me.activeShift.note"> · {{ me.activeShift.note }}</template>
            </p>
            <p v-else class="small muted" style="margin-top:6px">Bạn có thể mở ca tăng ca / ca phụ nếu cần trực thêm trong ngày.</p>
          </div>

          <div v-if="me.activeShift" class="row" style="gap:8px;flex-wrap:wrap">
            <input v-model.trim="checkoutNote" class="input" style="width:240px" placeholder="Ghi chú bàn giao khi ra ca..." />
            <button type="button" class="btn btn-primary" :disabled="busy" @click="doCheckOut">
              {{ busy ? 'Đang chốt ca…' : 'Chấm công ra ca' }}
            </button>
          </div>
          <div v-else class="row" style="gap:8px;flex-wrap:wrap">
            <select v-model="checkInForm.shiftType" class="input" style="width:200px">
              <option v-for="s in me.shiftDefinitions" :key="s.code" :value="s.code">{{ s.label }}</option>
            </select>
            <select v-model="checkInForm.workMode" class="input" style="width:165px">
              <option value="SHOWROOM">Tại Showroom</option>
              <option value="WAREHOUSE">Tại Kho hàng</option>
              <option value="ONLINE_SUPPORT">Trực Online</option>
            </select>
            <button type="button" class="btn btn-primary" :disabled="busy" @click="doCheckIn">
              {{ busy ? 'Đang chấm công…' : (me.checkedInToday ? 'Mở thêm ca mới' : 'Chấm công vào ca') }}
            </button>
          </div>
        </div>
      </div>

      <!-- 6 thẻ KPI lương cá nhân -->
      <div v-if="me.monthSummary" class="hr-kpi-grid">
        <div class="card hr-kpi">
          <span class="small muted">Ngày công tháng {{ month }}</span>
          <b>{{ me.monthSummary.workedDays }} / {{ me.monthSummary.standardDays }} công</b>
          <small class="muted">{{ me.monthSummary.workedHours }} giờ làm · Trễ {{ me.monthSummary.lateCount }} lần</small>
        </div>
        <div class="card hr-kpi">
          <span class="small muted">Tăng ca (OT 1.5x)</span>
          <b>{{ me.monthSummary.overtimeHours }} giờ</b>
          <small class="text-ok">+{{ vnd(me.monthSummary.overtimePay) }}</small>
        </div>
        <div class="card hr-kpi">
          <span class="small muted">Lương theo công + Phụ cấp</span>
          <b>{{ vnd(me.monthSummary.proratedBaseSalary + me.monthSummary.allowanceAmount) }}</b>
          <small class="muted">Lương CB {{ vnd(me.monthSummary.baseSalaryConfig) }} · PC {{ vnd(me.monthSummary.allowanceAmount) }}</small>
        </div>
        <div class="card hr-kpi">
          <span class="small muted">Tổng Thưởng &amp; Hoa hồng</span>
          <b class="text-ok">+{{ vnd(totalBonus(me.monthSummary)) }}</b>
          <small class="muted">Chuyên cần {{ vnd(me.monthSummary.attendanceBonus) }} · KPI {{ vnd(me.monthSummary.kpiBonus) }} · HH {{ vnd(me.monthSummary.commissionAmount) }} · Khác {{ vnd(me.monthSummary.manualBonus) }}</small>
        </div>
        <div class="card hr-kpi">
          <span class="small muted">Phạt &amp; Dư nợ nội bộ</span>
          <b class="text-danger">-{{ vnd(me.monthSummary.latePenalty + me.monthSummary.manualPenalty) }}</b>
          <small class="muted">Phạt trễ {{ vnd(me.monthSummary.latePenalty) }} · Công nợ còn {{ vnd(me.monthSummary.remainingDebt) }}</small>
        </div>
        <div class="card hr-kpi highlight">
          <span class="small muted">Thực lĩnh tạm tính</span>
          <b style="color:var(--accent);font-size:1.35rem">{{ vnd(me.monthSummary.netSalary) }}</b>
          <small class="muted">Doanh số phụ trách: {{ vnd(me.monthSummary.monthlySales) }}</small>
        </div>
      </div>

      <!-- Lịch công trực quan theo ngày trong tháng -->
      <div class="card" style="margin-top:16px">
        <div class="row between" style="margin-bottom:10px;gap:8px;flex-wrap:wrap">
          <h3>Lịch công trực quan tháng {{ month }}</h3>
          <div class="row small muted" style="gap:12px;flex-wrap:wrap">
            <span><i class="cal-dot ok" /> Đủ công / Nghỉ phép</span>
            <span><i class="cal-dot warn" /> Đi trễ</span>
            <span><i class="cal-dot open" /> Đang trực</span>
            <span><i class="cal-dot miss" /> Vắng</span>
          </div>
        </div>
        <div class="hr-cal-grid">
          <div v-for="d in calendarDays" :key="d.dateStr" :class="['hr-cal-cell', d.cls, { today: d.isToday }]" :title="d.tooltip">
            <div class="row between" style="gap:4px">
              <b class="hr-cal-num">{{ d.dayNum }}</b>
              <small class="muted">{{ d.weekday }}</small>
            </div>
            <div class="hr-cal-info">
              <span v-if="d.units > 0">{{ d.units }} công</span>
              <span v-else-if="d.status === 'OPEN'">Đang trực</span>
              <span v-else-if="d.status === 'ABSENT'">Vắng</span>
              <span v-else class="muted">—</span>
            </div>
          </div>
        </div>
      </div>

      <!-- Lịch sử chấm công cá nhân -->
      <div class="card" style="margin-top:16px">
        <h3>Nhật ký chấm công tháng {{ month }}</h3>
        <div class="table-wrap" style="margin-top:10px">
          <table class="table">
            <thead>
              <tr>
                <th>Ngày</th>
                <th>Ca · Khu vực</th>
                <th>Vào ca</th>
                <th>Ra ca</th>
                <th>Công / OT</th>
                <th>Trễ</th>
                <th>Trạng thái</th>
                <th>Ghi chú</th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="a in me.attendances" :key="a.id">
                <td><b>{{ a.workDate }}</b></td>
                <td>{{ shiftLabel(a.shiftType) }}<div class="small muted">{{ a.workMode }}</div></td>
                <td>{{ fmtTime(a.checkInAt) }}</td>
                <td>{{ a.checkOutAt ? fmtTime(a.checkOutAt) : '—' }}</td>
                <td><b>{{ a.workUnits }} công</b><div class="small muted">{{ fmtMins(a.workedMinutes) }} · OT {{ a.overtimeMinutes || 0 }}p</div></td>
                <td :class="a.lateMinutes > 0 ? 'text-danger' : 'muted'">{{ a.lateMinutes || 0 }}p</td>
                <td><span :class="['badge', statusBadge(a.status)]">{{ statusLabel(a.status) }}</span></td>
                <td class="small">{{ a.note || a.checkoutNote || '—' }}</td>
              </tr>
              <tr v-if="!me.attendances?.length">
                <td colspan="8" class="muted" style="text-align:center;padding:20px">Chưa có dữ liệu chấm công trong tháng này.</td>
              </tr>
            </tbody>
          </table>
        </div>
      </div>

      <!-- Thưởng phạt & Phiếu lương cá nhân -->
      <div class="hr-two-col" style="margin-top:16px">
        <div class="card">
          <h3>Khoản thưởng / phạt cá nhân ({{ month }})</h3>
          <div class="table-wrap" style="margin-top:10px">
            <table class="table">
              <thead>
                <tr><th>Loại</th><th>Hạng mục</th><th style="text-align:right">Số tiền</th><th>Lý do</th></tr>
              </thead>
              <tbody>
                <tr v-for="bp in me.adjustments" :key="bp.id">
                  <td><span :class="['badge', bp.kind === 'BONUS' ? 'badge-ok' : 'badge-danger']">{{ bp.kind === 'BONUS' ? 'Thưởng' : 'Phạt' }}</span></td>
                  <td class="small">{{ catLabel(bp.category) }}</td>
                  <td style="text-align:right;font-weight:700" :class="bp.kind === 'BONUS' ? 'text-ok' : 'text-danger'">{{ bp.kind === 'BONUS' ? '+' : '-' }}{{ vnd(bp.amount) }}</td>
                  <td class="small">{{ bp.reason }}</td>
                </tr>
                <tr v-if="!me.adjustments?.length"><td colspan="4" class="muted" style="text-align:center;padding:16px">Chưa có khoản điều chỉnh thưởng/phạt.</td></tr>
              </tbody>
            </table>
          </div>
        </div>

        <div class="card">
          <h3>Phiếu lương đã chốt của tôi</h3>
          <div class="table-wrap" style="margin-top:10px">
            <table class="table">
              <thead>
                <tr><th>Mã phiếu</th><th>Kỳ</th><th style="text-align:right">Thực lĩnh</th><th>Trạng thái</th><th></th></tr>
              </thead>
              <tbody>
                <tr v-for="p in me.payrolls" :key="p.id">
                  <td><b>{{ p.code }}</b></td>
                  <td>{{ p.periodMonth }}</td>
                  <td style="text-align:right;font-weight:700;color:var(--accent)">{{ vnd(p.netSalary) }}</td>
                  <td><span :class="['badge', p.status === 'PAID' ? 'badge-ok' : 'badge-info']">{{ p.status === 'PAID' ? 'Đã chi trả' : 'Đã chốt' }}</span></td>
                  <td><button type="button" class="btn btn-sm btn-outline" @click="payslip = p">Xem phiếu</button></td>
                </tr>
                <tr v-if="!me.payrolls?.length"><td colspan="5" class="muted" style="text-align:center;padding:16px">Chưa có kỳ lương nào được chốt.</td></tr>
              </tbody>
            </table>
          </div>
        </div>
      </div>
    </div>

    <!-- TAB 2: GIÁM SÁT CHẤM CÔNG NHÂN SỰ (ADMIN) -->
    <div v-if="auth.isAdmin" v-show="tab === 'roster'" class="hr-section">
      <div class="hr-kpi-grid" style="margin-bottom:16px">
        <div class="card hr-kpi"><span class="small muted">Tổng nhân sự</span><b>{{ manage.staffCount || 0 }}</b></div>
        <div class="card hr-kpi"><span class="small muted">Đã chấm công hôm nay</span><b class="text-ok">{{ manage.checkedCount || 0 }}</b></div>
        <div class="card hr-kpi"><span class="small muted">Đang trực trong ca</span><b>{{ manage.workingCount || 0 }}</b></div>
        <div class="card hr-kpi"><span class="small muted">Đi trễ hôm nay</span><b class="text-danger">{{ manage.lateToday || 0 }}</b></div>
        <div class="card hr-kpi"><span class="small muted">Chưa chấm công</span><b :class="(manage.missingToday || 0) > 0 ? 'text-danger' : ''">{{ manage.missingToday || 0 }}</b></div>
      </div>

      <div class="card">
        <div class="row between" style="margin-bottom:10px">
          <h3>Trạng thái nhân sự ngày {{ manage.date }}</h3>
          <button type="button" class="btn btn-primary btn-sm" @click="openAttModal(null)">+ Chấm công hộ / Nghỉ phép</button>
        </div>
        <div class="table-wrap">
          <table class="table">
            <thead>
              <tr><th>Nhân sự</th><th>Bộ phận</th><th>Hôm nay</th><th>Vào / Ra</th><th>Trễ</th><th>Thao tác</th></tr>
            </thead>
            <tbody>
              <tr v-for="r in manage.todayRoster" :key="r.staffId">
                <td><b>{{ r.staffName }}</b><div class="small muted">{{ r.staffCode }} · {{ r.role }}</div></td>
                <td class="small">{{ r.department }}</td>
                <td>
                  <span v-if="r.working" class="badge badge-ok">Đang trực</span>
                  <span v-else-if="r.checkedIn" class="badge badge-info">Đã chấm công</span>
                  <span v-else class="badge badge-danger">Chưa chấm công</span>
                </td>
                <td class="small">
                  <template v-if="r.latestAttendance">{{ fmtTime(r.latestAttendance.checkInAt) }} → {{ r.latestAttendance.checkOutAt ? fmtTime(r.latestAttendance.checkOutAt) : 'Đang mở' }}</template>
                  <template v-else>—</template>
                </td>
                <td :class="r.latestAttendance?.lateMinutes > 0 ? 'text-danger' : 'muted'">{{ r.latestAttendance?.lateMinutes || 0 }}p</td>
                <td>
                  <button type="button" class="btn btn-sm btn-outline" @click="openAttModal({ staffId: r.staffId, workDate: manage.date })">+ Tạo/Sửa công</button>
                </td>
              </tr>
            </tbody>
          </table>
        </div>
      </div>

      <div class="card" style="margin-top:16px">
        <div class="row between" style="margin-bottom:10px">
          <h3>Lịch sử chấm công toàn nhân sự ({{ month }})</h3>
          <select v-model="filterStaffId" class="input" style="width:220px">
            <option value="">Tất cả nhân sự</option>
            <option v-for="p in manage.payrollPreviews" :key="p.staffId" :value="String(p.staffId)">{{ p.staffName }} ({{ p.staffCode }})</option>
          </select>
        </div>
        <div class="table-wrap">
          <table class="table">
            <thead>
              <tr><th>Ngày</th><th>Nhân sự</th><th>Ca</th><th>Vào / Ra</th><th>Công / OT</th><th>Trễ</th><th>Trạng thái</th><th></th></tr>
            </thead>
            <tbody>
              <tr v-for="a in filteredManageAttendances" :key="a.id">
                <td><b>{{ a.workDate }}</b></td>
                <td>{{ a.staffName }}<div class="small muted">{{ a.staffCode }}</div></td>
                <td class="small">{{ shiftLabel(a.shiftType) }}<div class="muted">{{ a.workMode }}</div></td>
                <td class="small">{{ fmtTime(a.checkInAt) }} → {{ a.checkOutAt ? fmtTime(a.checkOutAt) : 'Đang mở' }}</td>
                <td><b>{{ a.workUnits }}</b> công <div class="small muted">OT {{ a.overtimeMinutes || 0 }}p</div></td>
                <td :class="a.lateMinutes > 0 ? 'text-danger' : 'muted'">{{ a.lateMinutes || 0 }}p</td>
                <td><span :class="['badge', statusBadge(a.status)]">{{ statusLabel(a.status) }}</span></td>
                <td class="row" style="gap:6px">
                  <button type="button" class="btn btn-sm btn-outline" @click="openAttModal(a)">Sửa</button>
                  <button type="button" class="btn btn-sm btn-outline text-danger" @click="delAtt(a.id)">Xoá</button>
                </td>
              </tr>
            </tbody>
          </table>
        </div>
      </div>
    </div>

    <!-- TAB 3: THƯỞNG NÓNG & KỶ LUẬT (ADMIN) -->
    <div v-if="auth.isAdmin" v-show="tab === 'bonus'" class="hr-section">
      <div class="card">
        <h3>Ghi nhận Thưởng nóng · Phụ cấp · Kỷ luật ({{ month }})</h3>
        <form class="hr-bonus-form" @submit.prevent="submitBonusPenalty">
          <select v-model="adjForm.staffId" class="input" required>
            <option value="">-- Chọn nhân sự --</option>
            <option v-for="p in manage.payrollPreviews" :key="p.staffId" :value="p.staffId">{{ p.staffName }} ({{ p.staffCode }})</option>
          </select>
          <select v-model="adjForm.kind" class="input">
            <option value="BONUS">Khoản Thưởng / Phụ cấp (+)</option>
            <option value="PENALTY">Khoản Phạt / Khấu trừ (-)</option>
          </select>
          <select v-model="adjForm.category" class="input">
            <option v-if="adjForm.kind === 'BONUS'" value="SPOT_BONUS">Thưởng nóng / Đột xuất</option>
            <option v-if="adjForm.kind === 'BONUS'" value="KPI_BONUS">Thưởng vượt KPI doanh số</option>
            <option v-if="adjForm.kind === 'BONUS'" value="ALLOWANCE">Phụ cấp thêm / Trực lễ</option>
            <option v-if="adjForm.kind === 'BONUS'" value="HOLIDAY_BONUS">Thưởng ngày lễ / Tết</option>
            <option v-if="adjForm.kind === 'PENALTY'" value="LATE_PENALTY">Phạt đi muộn / Vắng ca</option>
            <option v-if="adjForm.kind === 'PENALTY'" value="RULE_PENALTY">Vi phạm nội quy</option>
            <option value="OTHER">Khác</option>
          </select>
          <input v-model.number="adjForm.amount" type="number" min="1000" step="1000" class="input" placeholder="Số tiền (VNĐ)" required />
          <input v-model.trim="adjForm.reason" class="input" placeholder="Lý do chi tiết..." required />
          <button type="submit" class="btn btn-primary" :disabled="busy">{{ busy ? 'Đang lưu…' : 'Lưu khoản điều chỉnh' }}</button>
        </form>
      </div>

      <div class="card" style="margin-top:16px">
        <h3>Danh sách thưởng / phạt kỳ {{ month }}</h3>
        <div class="table-wrap" style="margin-top:10px">
          <table class="table">
            <thead>
              <tr><th>Thời gian</th><th>Nhân sự</th><th>Loại</th><th>Hạng mục</th><th style="text-align:right">Số tiền</th><th>Lý do</th><th>Người lập</th><th></th></tr>
            </thead>
            <tbody>
              <tr v-for="bp in manage.adjustments" :key="bp.id">
                <td class="small">{{ fmtDateTime(bp.createdAt) }}</td>
                <td><b>{{ bp.staffName }}</b></td>
                <td><span :class="['badge', bp.kind === 'BONUS' ? 'badge-ok' : 'badge-danger']">{{ bp.kind === 'BONUS' ? 'Thưởng' : 'Phạt' }}</span></td>
                <td class="small">{{ catLabel(bp.category) }}</td>
                <td style="text-align:right;font-weight:700" :class="bp.kind === 'BONUS' ? 'text-ok' : 'text-danger'">{{ bp.kind === 'BONUS' ? '+' : '-' }}{{ vnd(bp.amount) }}</td>
                <td class="small">{{ bp.reason }}</td>
                <td class="small muted">{{ bp.createdBy }}</td>
                <td><button type="button" class="btn btn-sm btn-outline text-danger" @click="delAdj(bp.id)">Xoá</button></td>
              </tr>
              <tr v-if="!manage.adjustments?.length"><td colspan="8" class="muted" style="text-align:center;padding:18px">Chưa có khoản thưởng/phạt nào trong tháng này.</td></tr>
            </tbody>
          </table>
        </div>
      </div>
    </div>

    <!-- TAB 4: BẢNG LƯƠNG & QUYẾT TOÁN THÁNG (ADMIN) -->
    <div v-if="auth.isAdmin" v-show="tab === 'payroll'" class="hr-section">
      <div class="card row between" style="margin-bottom:16px;gap:12px;flex-wrap:wrap">
        <div>
          <h3>Bảng tổng hợp Lương · Thưởng · Hoa hồng · Khấu trừ ({{ month }})</h3>
          <p class="small muted">Tự động tính từ ngày công thực tế, tăng ca 1.5x, chuyên cần, KPI doanh số, hoa hồng đơn hàng và thưởng/phạt nhập tay.</p>
        </div>
        <div class="row" style="gap:8px;flex-wrap:wrap">
          <button type="button" class="btn btn-outline btn-sm" :disabled="!payrollRows.length" @click="exportCsv">Xuất CSV Bảng lương</button>
          <button type="button" class="btn btn-primary btn-sm" :disabled="busy" @click="generatePayrolls">
            {{ busy ? 'Đang tính lương…' : 'Tính & Chốt bảng lương tháng ' + month }}
          </button>
        </div>
      </div>

      <div class="card">
        <div class="table-wrap">
          <table class="table">
            <thead>
              <tr>
                <th>Nhân sự</th>
                <th>Công / OT</th>
                <th style="text-align:right">Lương công + PC</th>
                <th style="text-align:right">OT (1.5x)</th>
                <th style="text-align:right">Thưởng (CC/KPI/Khác)</th>
                <th style="text-align:right">Hoa hồng</th>
                <th style="text-align:right">Phạt / Trừ nợ</th>
                <th style="text-align:right">Thực lĩnh</th>
                <th>Trạng thái</th>
                <th>Thao tác</th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="row in payrollRows" :key="row.staffId">
                <td>
                  <b>{{ row.staffName }}</b>
                  <div class="small muted">{{ row.staffCode }} · {{ row.code || 'Tạm tính' }}</div>
                </td>
                <td class="small">
                  <b>{{ row.workedDays }}/{{ row.standardDays }}</b> công
                  <div class="muted">OT {{ row.overtimeHours }}h · Trễ {{ row.lateCount }}</div>
                </td>
                <td style="text-align:right">{{ vnd(row.proratedBaseSalary + row.allowanceAmount) }}</td>
                <td style="text-align:right">{{ vnd(row.overtimePay) }}</td>
                <td style="text-align:right" class="text-ok">+{{ vnd((row.attendanceBonus || 0) + (row.kpiBonus || 0) + (row.manualBonus || 0)) }}</td>
                <td style="text-align:right" class="text-ok">+{{ vnd(row.commissionAmount) }}</td>
                <td style="text-align:right" class="text-danger">-{{ vnd((row.latePenalty || 0) + (row.manualPenalty || 0) + (row.debtDeduction || 0)) }}</td>
                <td style="text-align:right;font-weight:800;color:var(--accent)">{{ vnd(row.netSalary) }}</td>
                <td>
                  <span v-if="row.status === 'PAID'" class="badge badge-ok">Đã chi trả</span>
                  <span v-else-if="row.status === 'CONFIRMED'" class="badge badge-info">Đã chốt</span>
                  <span v-else class="badge badge-warn">Tạm tính</span>
                </td>
                <td class="row" style="gap:6px;flex-wrap:nowrap">
                  <button type="button" class="btn btn-sm btn-outline" @click="payslip = row">Phiếu</button>
                  <button v-if="row.id && row.status !== 'PAID'" type="button" class="btn btn-sm btn-primary" @click="openPayModal(row)">Chi trả</button>
                </td>
              </tr>
            </tbody>
          </table>
        </div>
      </div>
    </div>

    <!-- MODAL CHẤM CÔNG HỘ / SỬA CÔNG / NGHỈ PHÉP -->
    <div v-if="attModal" class="modal-backdrop" @click.self="attModal = null">
      <div class="modal card">
        <div class="row between" style="margin-bottom:12px">
          <h3>{{ attModal.id ? 'Chỉnh sửa chấm công #' + attModal.id : 'Chấm công hộ / Nghỉ phép hưởng lương' }}</h3>
          <button type="button" class="btn btn-sm btn-outline" @click="attModal = null">&times;</button>
        </div>
        <form @submit.prevent="saveAttendanceModal" class="hr-modal-form">
          <label class="hr-field">
            <span>Nhân sự</span>
            <select v-model="attModal.staffId" class="input" required>
              <option v-for="p in manage.payrollPreviews" :key="p.staffId" :value="p.staffId">{{ p.staffName }} ({{ p.staffCode }})</option>
            </select>
          </label>
          <div class="hr-gate-grid">
            <label class="hr-field"><span>Ngày công</span><input v-model="attModal.workDate" type="date" class="input" required /></label>
            <label class="hr-field">
              <span>Trạng thái</span>
              <select v-model="attModal.status" class="input">
                <option value="COMPLETED">Đủ công / Hoàn thành</option>
                <option value="LATE">Đi trễ</option>
                <option value="PAID_LEAVE">Nghỉ phép hưởng lương (1.0 công)</option>
                <option value="ABSENT">Vắng không phép (0 công)</option>
              </select>
            </label>
          </div>
          <div v-if="!['PAID_LEAVE','ABSENT'].includes(attModal.status)" class="hr-gate-grid">
            <label class="hr-field"><span>Ca làm việc</span>
              <select v-model="attModal.shiftType" class="input">
                <option v-for="s in manage.shiftDefinitions" :key="s.code" :value="s.code">{{ s.label }}</option>
              </select>
            </label>
            <label class="hr-field"><span>Khu vực</span>
              <select v-model="attModal.workMode" class="input">
                <option value="SHOWROOM">Tại Showroom</option>
                <option value="WAREHOUSE">Tại Kho hàng</option>
                <option value="ONLINE_SUPPORT">Trực Online</option>
              </select>
            </label>
            <label class="hr-field"><span>Giờ vào (HH:mm)</span><input v-model="attModal.checkInTime" type="time" class="input" /></label>
            <label class="hr-field"><span>Giờ ra (HH:mm)</span><input v-model="attModal.checkOutTime" type="time" class="input" /></label>
          </div>
          <label class="hr-field"><span>Ghi chú</span><input v-model.trim="attModal.note" class="input" placeholder="Lý do điều chỉnh / nghỉ phép..." /></label>
          <div class="row" style="justify-content:flex-end;gap:8px;margin-top:8px">
            <button type="button" class="btn btn-outline" @click="attModal = null">Huỷ</button>
            <button type="submit" class="btn btn-primary" :disabled="busy">{{ busy ? 'Đang lưu…' : 'Lưu bản ghi công' }}</button>
          </div>
        </form>
      </div>
    </div>

    <!-- MODAL CHI TRẢ LƯƠNG -->
    <div v-if="payModal" class="modal-backdrop" @click.self="payModal = null">
      <div class="modal card">
        <div class="row between" style="margin-bottom:12px">
          <h3>Chi trả lương · {{ payModal.row.staffName }}</h3>
          <button type="button" class="btn btn-sm btn-outline" @click="payModal = null">&times;</button>
        </div>
        <form @submit.prevent="submitPayPayroll" class="hr-modal-form">
          <p class="small">Mã phiếu: <b>{{ payModal.row.code }}</b> · Lương trước trừ nợ: <b>{{ vnd(payModal.row.netSalary + (payModal.row.debtDeduction || 0)) }}</b></p>
          <p v-if="payModal.remainingDebt > 0" class="small" style="color:var(--danger)">Dư nợ nội bộ hiện có: <b>{{ vnd(payModal.remainingDebt) }}</b></p>
          <label class="hr-field">
            <span>Hình thức chi trả</span>
            <select v-model="payModal.paymentMethod" class="input">
              <option value="BANK_TRANSFER">Chuyển khoản ngân hàng</option>
              <option value="CASH">Tiền mặt tại quỹ Showroom</option>
            </select>
          </label>
          <label class="hr-field">
            <span>Cấn trừ công nợ nhân viên kỳ này (VNĐ)</span>
            <input v-model.number="payModal.debtDeduction" type="number" min="0" :max="payModal.maxDeduct" step="1" class="input" />
          </label>
          <label class="hr-field"><span>Ghi chú chi lương</span><input v-model.trim="payModal.note" class="input" /></label>
          <p class="small">Số tiền thực chi kỳ này: <b style="color:var(--accent);font-size:1.1rem">{{ vnd(Math.max(0, (payModal.row.netSalary + (payModal.row.debtDeduction || 0)) - (payModal.debtDeduction || 0))) }}</b></p>
          <div class="row" style="justify-content:flex-end;gap:8px">
            <button type="button" class="btn btn-outline" @click="payModal = null">Huỷ</button>
            <button type="submit" class="btn btn-primary" :disabled="busy">{{ busy ? 'Đang chi…' : 'Xác nhận chi trả' }}</button>
          </div>
        </form>
      </div>
    </div>

    <!-- MODAL XEM PHIẾU LƯƠNG CHI TIẾT -->
    <div v-if="payslip" class="modal-backdrop" role="dialog" aria-modal="true" @click.self="payslip = null">
      <div class="modal card">
        <div class="row between" style="margin-bottom:12px">
          <div>
            <h3>Phiếu lương tháng {{ payslip.periodMonth }}</h3>
            <small class="muted">{{ payslip.staffName }} ({{ payslip.staffCode }}) · {{ payslip.code || 'Bản tạm tính' }}</small>
          </div>
          <div class="row" style="gap:6px">
            <button type="button" class="btn btn-sm btn-primary" @click="printPayslip(payslip)">In phiếu lương</button>
            <button type="button" class="btn btn-sm btn-outline" @click="payslip = null">&times;</button>
          </div>
        </div>
        <div class="payslip-lines">
          <div class="row between"><span>Ngày công thực tế / chuẩn</span><b>{{ payslip.workedDays }} / {{ payslip.standardDays }} công (OT {{ payslip.overtimeHours }}h)</b></div>
          <div class="row between"><span>Lương cơ bản theo ngày công</span><b>{{ vnd(payslip.proratedBaseSalary) }}</b></div>
          <div class="row between"><span>Lương tăng ca (OT 1.5x)</span><b>{{ vnd(payslip.overtimePay) }}</b></div>
          <div class="row between"><span>Phụ cấp ăn trưa &amp; đi lại</span><b>{{ vnd(payslip.allowanceAmount) }}</b></div>
          <div class="row between"><span>Thưởng chuyên cần</span><b class="text-ok">+{{ vnd(payslip.attendanceBonus) }}</b></div>
          <div class="row between"><span>Thưởng KPI doanh số ({{ vnd(payslip.monthlySales) }})</span><b class="text-ok">+{{ vnd(payslip.kpiBonus) }}</b></div>
          <div class="row between"><span>Hoa hồng đơn hàng</span><b class="text-ok">+{{ vnd(payslip.commissionAmount) }}</b></div>
          <div class="row between"><span>Thưởng nóng &amp; phụ cấp khác</span><b class="text-ok">+{{ vnd(payslip.manualBonus) }}</b></div>
          <div class="row between"><span>Phạt đi trễ ({{ payslip.lateCount }} lần · {{ payslip.lateMinutes }}p)</span><b class="text-danger">-{{ vnd(payslip.latePenalty) }}</b></div>
          <div class="row between"><span>Phạt / Khấu trừ kỷ luật</span><b class="text-danger">-{{ vnd(payslip.manualPenalty) }}</b></div>
          <div class="row between"><span>Cấn trừ công nợ nội bộ</span><b class="text-danger">-{{ vnd(payslip.debtDeduction) }}</b></div>
          <div class="row between payslip-total"><span>THỰC LĨNH</span><b style="color:var(--accent)">{{ vnd(payslip.netSalary) }}</b></div>
          <div v-if="payslip.paidAt" class="small muted" style="padding-top:6px">
            Đã chi trả lúc {{ fmtDateTime(payslip.paidAt) }} · Hình thức: {{ payslip.paymentMethod || 'BANK_TRANSFER' }} · Người chi: {{ payslip.paidBy || 'ADMIN' }}
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useAuth } from '../../stores/auth'
import api, { errMsg } from '../../api'
import { toast } from '../../stores/prefs'

const auth = useAuth()
const now = new Date()
const month = ref(`${now.getFullYear()}-${String(now.getMonth() + 1).padStart(2, '0')}`)
const tab = ref('me')
const loading = ref(false), busy = ref(false)
const me = ref({ today: '', checkedInToday: false, activeShift: null, attendances: [], adjustments: [], payrolls: [], shiftDefinitions: [], monthSummary: null })
const manage = ref({ staffCount: 0, checkedCount: 0, workingCount: 0, lateToday: 0, missingToday: 0, todayRoster: [], attendances: [], adjustments: [], payrolls: [], payrollPreviews: [], shiftDefinitions: [] })
const checkInForm = ref({ shiftType: 'FULL_DAY', workMode: 'SHOWROOM', note: '' })
const checkoutNote = ref('')
const filterStaffId = ref('')
const attModal = ref(null), payModal = ref(null), payslip = ref(null)
const adjForm = ref({ staffId: '', kind: 'BONUS', category: 'SPOT_BONUS', amount: 200000, reason: '' })

const vnd = n => Number(n || 0).toLocaleString('vi-VN') + 'đ'
const SHIFT_LABELS = { FULL_DAY: 'Ca hành chính', MORNING: 'Ca sáng', AFTERNOON: 'Ca chiều', EVENING: 'Ca tối' }
const shiftLabel = c => SHIFT_LABELS[c] || c || 'Ca hành chính'
const statusLabel = s => ({ OPEN: 'Đang làm', COMPLETED: 'Đủ công', LATE: 'Đi trễ', PAID_LEAVE: 'Nghỉ phép', ABSENT: 'Vắng' }[s] || s)
const statusBadge = s => s === 'COMPLETED' || s === 'PAID_LEAVE' ? 'badge-ok' : s === 'OPEN' ? 'badge-info' : s === 'LATE' ? 'badge-warn' : 'badge-danger'
const catLabel = c => ({ SPOT_BONUS: 'Thưởng nóng', KPI_BONUS: 'Thưởng KPI', ATTENDANCE_BONUS: 'Chuyên cần', ALLOWANCE: 'Phụ cấp', HOLIDAY_BONUS: 'Thưởng lễ', LATE_PENALTY: 'Đi muộn', RULE_PENALTY: 'Nội quy', OTHER: 'Khác' }[c] || c)
const fmtTime = iso => { try { return iso ? new Date(iso).toLocaleTimeString('vi-VN', { hour: '2-digit', minute: '2-digit' }) : '--:--' } catch { return '--:--' } }
const fmtDateTime = iso => { try { return iso ? new Date(iso).toLocaleString('vi-VN', { day: '2-digit', month: '2-digit', hour: '2-digit', minute: '2-digit' }) : '--' } catch { return '--' } }
const fmtMins = m => { const v = Number(m || 0); return `${Math.floor(v / 60)}h ${v % 60}p` }
const totalBonus = s => (s?.attendanceBonus || 0) + (s?.kpiBonus || 0) + (s?.commissionAmount || 0) + (s?.manualBonus || 0)

const WEEKDAYS = ['CN', 'T2', 'T3', 'T4', 'T5', 'T6', 'T7']
const calendarDays = computed(() => {
  const [yr, mo] = (month.value || '2026-12').split('-').map(Number)
  if (!yr || !mo) return []
  const lastDay = new Date(yr, mo, 0).getDate()
  const byDate = new Map()
  for (const a of (me.value.attendances || [])) {
    const prev = byDate.get(a.workDate)
    if (!prev) byDate.set(a.workDate, { units: Number(a.workUnits || 0), status: a.status, late: Number(a.lateMinutes || 0) })
    else {
      prev.units = Math.round((prev.units + Number(a.workUnits || 0)) * 100) / 100
      prev.late += Number(a.lateMinutes || 0)
      if (a.status === 'OPEN') prev.status = 'OPEN'
    }
  }
  const out = []
  for (let d = 1; d <= lastDay; d++) {
    const dateStr = `${yr}-${String(mo).padStart(2, '0')}-${String(d).padStart(2, '0')}`
    const dt = new Date(yr, mo - 1, d)
    const rec = byDate.get(dateStr)
    const status = rec?.status || ''
    const cls = status === 'OPEN' ? 'cal-open'
      : (status === 'COMPLETED' || status === 'PAID_LEAVE') ? 'cal-ok'
      : status === 'LATE' ? 'cal-warn'
      : status === 'ABSENT' ? 'cal-miss' : ''
    out.push({
      dayNum: String(d).padStart(2, '0'),
      dateStr,
      weekday: WEEKDAYS[dt.getDay()],
      isToday: dateStr === me.value.today,
      units: rec?.units || 0,
      status,
      cls,
      tooltip: rec ? `${dateStr}: ${statusLabel(status)} (${rec.units} công)` : `${dateStr}: Chưa có chấm công`
    })
  }
  return out
})

const filteredManageAttendances = computed(() => {
  const list = manage.value.attendances || []
  return filterStaffId.value ? list.filter(a => String(a.staffId) === filterStaffId.value) : list
})

const payrollRows = computed(() => {
  const savedMap = new Map((manage.value.payrolls || []).map(p => [p.staffId, p]))
  return (manage.value.payrollPreviews || []).map(prev => {
    const saved = savedMap.get(prev.staffId)
    return saved ? { ...prev, ...saved, remainingDebt: prev.remainingDebt } : { ...prev, status: 'PREVIEW' }
  })
})

async function loadMe() {
  loading.value = true
  try {
    const { data } = await api.get('/admin/hr/me', { params: { month: month.value } })
    me.value = data
  } catch (e) { toast(errMsg(e), 'error') }
  finally { loading.value = false }
}

async function loadManage() {
  if (!auth.isAdmin) return
  try {
    const { data } = await api.get('/admin/hr/manage/overview', { params: { month: month.value } })
    manage.value = data
  } catch (e) { toast(errMsg(e), 'error') }
}

function ensureManage() {
  if (auth.isAdmin && !manage.value.staffCount) loadManage()
}

async function loadAll() {
  await loadMe()
  if (auth.isAdmin) await loadManage()
}

async function doCheckIn() {
  busy.value = true
  try {
    await api.post('/admin/hr/me/check-in', checkInForm.value)
    toast('Đã chấm công vào ca')
    window.dispatchEvent(new CustomEvent('ares-attendance-updated'))
    await loadAll()
  } catch (e) { toast(errMsg(e), 'error') }
  finally { busy.value = false }
}

async function doCheckOut() {
  busy.value = true
  try {
    await api.post('/admin/hr/me/check-out', { checkoutNote: checkoutNote.value })
    checkoutNote.value = ''
    toast('Đã chốt ca & tính giờ công')
    window.dispatchEvent(new CustomEvent('ares-attendance-updated'))
    await loadAll()
  } catch (e) { toast(errMsg(e), 'error') }
  finally { busy.value = false }
}

function openAttModal(rec) {
  const defStaff = rec?.staffId || manage.value.payrollPreviews?.[0]?.staffId || ''
  attModal.value = {
    id: rec?.id || null,
    staffId: defStaff,
    workDate: rec?.workDate || me.value.today || new Date().toISOString().slice(0, 10),
    shiftType: rec?.shiftType || 'FULL_DAY',
    workMode: rec?.workMode || 'SHOWROOM',
    status: rec?.status || 'COMPLETED',
    checkInTime: rec?.checkInAt ? new Date(rec.checkInAt).toTimeString().slice(0, 5) : '08:00',
    checkOutTime: rec?.checkOutAt ? new Date(rec.checkOutAt).toTimeString().slice(0, 5) : '17:30',
    note: rec?.note || ''
  }
}

async function saveAttendanceModal() {
  busy.value = true
  try {
    await api.post('/admin/hr/manage/attendance', attModal.value)
    toast('Đã lưu bản ghi chấm công')
    attModal.value = null
    window.dispatchEvent(new CustomEvent('ares-attendance-updated'))
    await loadAll()
  } catch (e) { toast(errMsg(e), 'error') }
  finally { busy.value = false }
}

async function delAtt(id) {
  if (!confirm('Xoá bản ghi chấm công này?')) return
  try {
    await api.delete(`/admin/hr/manage/attendance/${id}`)
    await loadAll()
  } catch (e) { toast(errMsg(e), 'error') }
}

async function submitBonusPenalty() {
  busy.value = true
  try {
    await api.post('/admin/hr/manage/adjustments', { ...adjForm.value, periodMonth: month.value })
    adjForm.value.reason = ''
    toast('Đã lưu khoản thưởng/phạt')
    await loadAll()
  } catch (e) { toast(errMsg(e), 'error') }
  finally { busy.value = false }
}

async function delAdj(id) {
  if (!confirm('Xoá khoản thưởng/phạt này?')) return
  try {
    await api.delete(`/admin/hr/manage/adjustments/${id}`)
    await loadAll()
  } catch (e) { toast(errMsg(e), 'error') }
}

async function generatePayrolls() {
  busy.value = true
  try {
    await api.post('/admin/hr/manage/payrolls/generate', { month: month.value })
    toast(`Đã tính & chốt bảng lương tháng ${month.value}`)
    await loadAll()
  } catch (e) { toast(errMsg(e), 'error') }
  finally { busy.value = false }
}

function openPayModal(row) {
  const grossAfterPen = row.netSalary + (row.debtDeduction || 0)
  const rem = row.remainingDebt || 0
  const maxDeduct = Math.min(rem, grossAfterPen)
  payModal.value = {
    row,
    remainingDebt: rem,
    maxDeduct,
    paymentMethod: 'BANK_TRANSFER',
    debtDeduction: row.debtDeduction || 0,
    note: `Chi trả lương tháng ${row.periodMonth}`
  }
}

async function submitPayPayroll() {
  busy.value = true
  try {
    await api.post(`/admin/hr/manage/payrolls/${payModal.value.row.id}/pay`, {
      paymentMethod: payModal.value.paymentMethod,
      debtDeduction: payModal.value.debtDeduction,
      note: payModal.value.note
    })
    toast('Đã xác nhận chi trả lương & thông báo nhân viên')
    payModal.value = null
    await loadAll()
  } catch (e) { toast(errMsg(e), 'error') }
  finally { busy.value = false }
}

function printPayslip(p) {
  if (!p) return
  const esc = s => String(s ?? '').replace(/[&<>"']/g, ch => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[ch]))
  const w = window.open('', '_blank', 'width=760,height=820')
  if (!w) { toast('Trình duyệt đã chặn cửa sổ in, vui lòng cho phép popup', 'error'); return }
  const html = `<!doctype html><html lang="vi"><head><meta charset="utf-8"><title>Phiếu lương ${esc(p.periodMonth)} - ${esc(p.staffName)}</title>
  <style>
    body{font-family:'Segoe UI',Roboto,Arial,sans-serif;color:#111;padding:28px 36px;max-width:720px;margin:0 auto;line-height:1.5}
    .head{display:flex;justify-content:space-between;border-bottom:2px solid #6e1c24;padding-bottom:12px;margin-bottom:18px}
    h1{font-size:20px;margin:4px 0;color:#6e1c24} .muted{color:#555;font-size:13px}
    table{width:100%;border-collapse:collapse;margin-top:12px}
    th,td{border:1px solid #ddd;padding:8px 12px;font-size:14px}
    th{background:#f7f4f4;text-align:left} td.r{text-align:right;font-weight:600}
    .tot td{font-size:16px;font-weight:800;background:#fcf4f4;color:#6e1c24}
    .sig{display:flex;justify-content:space-between;margin-top:36px;text-align:center;font-size:13px}
    @media print { button{display:none} body{padding:10px} }
  </style></head><body>
  <div class="head">
    <div><b>ARES TOYS SHOWROOM</b><div class="muted">Hệ thống Quản trị Nhân sự &amp; Tiền lương</div></div>
    <div style="text-align:right"><b>Mã phiếu: ${esc(p.code || 'TẠM TÍNH')}</b><div class="muted">Kỳ lương: ${esc(p.periodMonth)}</div></div>
  </div>
  <h1>PHIẾU LƯƠNG NHÂN SỰ</h1>
  <div class="muted">Họ tên: <b>${esc(p.staffName)}</b> (${esc(p.staffCode)}) · Bộ phận: ${esc(p.department || 'Showroom')} · Ngày công: <b>${esc(p.workedDays)}/${esc(p.standardDays)}</b> (OT ${esc(p.overtimeHours)}h)</div>
  <table>
    <thead><tr><th>Khoản mục thu nhập / khấu trừ</th><th style="text-align:right">Số tiền (VNĐ)</th></tr></thead>
    <tbody>
      <tr><td>Lương cơ bản tính theo ngày công thực tế</td><td class="r">${esc(vnd(p.proratedBaseSalary))}</td></tr>
      <tr><td>Lương làm thêm giờ (OT 1.5x)</td><td class="r">+${esc(vnd(p.overtimePay))}</td></tr>
      <tr><td>Phụ cấp ăn trưa &amp; đi lại</td><td class="r">+${esc(vnd(p.allowanceAmount))}</td></tr>
      <tr><td>Thưởng chuyên cần</td><td class="r">+${esc(vnd(p.attendanceBonus))}</td></tr>
      <tr><td>Thưởng đạt KPI doanh số (${esc(vnd(p.monthlySales))})</td><td class="r">+${esc(vnd(p.kpiBonus))}</td></tr>
      <tr><td>Hoa hồng đơn hàng</td><td class="r">+${esc(vnd(p.commissionAmount))}</td></tr>
      <tr><td>Thưởng nóng &amp; phụ cấp khác</td><td class="r">+${esc(vnd(p.manualBonus))}</td></tr>
      <tr><td>Phạt đi trễ (${esc(p.lateCount)} lần · ${esc(p.lateMinutes)} phút)</td><td class="r">-${esc(vnd(p.latePenalty))}</td></tr>
      <tr><td>Khấu trừ kỷ luật / nội quy</td><td class="r">-${esc(vnd(p.manualPenalty))}</td></tr>
      <tr><td>Cấn trừ công nợ nội bộ</td><td class="r">-${esc(vnd(p.debtDeduction))}</td></tr>
      <tr class="tot"><td>THỰC LĨNH KỲ NÀY</td><td class="r">${esc(vnd(p.netSalary))}</td></tr>
    </tbody>
  </table>
  <div class="sig">
    <div><b>Người lập bảng lương</b><br/><span class="muted">(Ký, ghi rõ họ tên)</span><br/><br/><br/>${esc(p.paidBy || 'Phòng Nhân sự')}</div>
    <div><b>Nhân sự xác nhận</b><br/><span class="muted">(Ký, ghi rõ họ tên)</span><br/><br/><br/>${esc(p.staffName)}</div>
  </div>
  <div style="margin-top:24px;text-align:right"><button onclick="window.print()" style="padding:8px 18px;background:#6e1c24;color:#fff;border:none;cursor:pointer;font-weight:700">In ngay</button></div>
  </body></html>`
  w.document.open(); w.document.write(html); w.document.close()
}

function exportCsv() {
  const headers = ['MaPhieu', 'Ky', 'MaNV', 'HoTen', 'Cong', 'CongChuan', 'OT_Gio', 'LuongCong', 'PhuCap', 'LuongOT', 'ThuongChuyenCan', 'ThuongKPI', 'HoaHong', 'ThuongKhac', 'PhatTre', 'PhatKhac', 'TruNo', 'ThucLinh', 'TrangThai']
  const rows = payrollRows.value.map(r => [
    r.code || 'PREVIEW', month.value, r.staffCode, `"${(r.staffName || '').replace(/"/g, '""')}"`,
    r.workedDays, r.standardDays, r.overtimeHours, r.proratedBaseSalary, r.allowanceAmount, r.overtimePay,
    r.attendanceBonus, r.kpiBonus, r.commissionAmount, r.manualBonus, r.latePenalty, r.manualPenalty,
    r.debtDeduction || 0, r.netSalary, r.status
  ].join(','))
  const csv = '\uFEFF' + [headers.join(','), ...rows].join('\n')
  const blob = new Blob([csv], { type: 'text/csv;charset=utf-8;' })
  const a = document.createElement('a')
  a.href = URL.createObjectURL(blob)
  a.download = `bang-luong-${month.value}.csv`
  a.click()
}

onMounted(loadAll)
</script>

<style scoped>
.hr-head { margin-bottom: 18px; gap: 12px; flex-wrap: wrap; }
.hr-tabs { display: flex; gap: 8px; flex-wrap: wrap; margin-bottom: 18px; border-bottom: 1px solid var(--border); padding-bottom: 10px; }
.hr-tab { padding: 8px 14px; border: 1px solid var(--border); border-radius: 8px; background: var(--surface); color: var(--text); font-weight: 600; font-size: .88rem; cursor: pointer; }
.hr-tab.active { background: var(--accent); color: #fff; border-color: var(--accent); }
.shift-banner { margin-bottom: 16px; border: 1px solid var(--bronze); }
.hr-kpi-grid { display: grid; grid-template-columns: repeat(auto-fit, minmax(195px, 1fr)); gap: 12px; }
.hr-kpi { display: flex; flex-direction: column; gap: 4px; }
.hr-kpi b { font-size: 1.15rem; }
.hr-kpi.highlight { border: 1px solid var(--accent); }
.hr-two-col { display: grid; grid-template-columns: repeat(auto-fit, minmax(340px, 1fr)); gap: 16px; }
.hr-bonus-form { display: grid; grid-template-columns: repeat(auto-fit, minmax(180px, 1fr)); gap: 10px; margin-top: 12px; }
.hr-modal-form { display: flex; flex-direction: column; gap: 12px; }
.hr-gate-grid { display: grid; grid-template-columns: repeat(auto-fit, minmax(180px, 1fr)); gap: 10px; }
.hr-field { display: flex; flex-direction: column; gap: 4px; font-size: .85rem; font-weight: 600; }
.badge-ok { background: rgba(34, 197, 94, .16); color: #16a34a; }
.badge-info { background: rgba(37, 99, 235, .14); color: #1d4ed8; }
:global(.dark) .badge-info, :global([data-theme="dark"]) .badge-info { background: rgba(59, 130, 246, .22); color: #60a5fa; }
:global(.dark) .badge-ok, :global([data-theme="dark"]) .badge-ok { color: #22c55e; }
.badge-warn { background: rgba(245, 158, 11, .18); color: #b45309; }
:global(.dark) .badge-warn, :global([data-theme="dark"]) .badge-warn { color: #fbbf24; }
.badge-danger { background: rgba(239, 68, 68, .16); color: #dc2626; }
:global(.dark) .badge-danger, :global([data-theme="dark"]) .badge-danger { color: #f87171; }
.hr-cal-grid { display: grid; grid-template-columns: repeat(auto-fill, minmax(84px, 1fr)); gap: 8px; }
.hr-cal-cell { padding: 8px 10px; border: 1px solid var(--border); background: var(--bg-2); display: flex; flex-direction: column; gap: 4px; font-size: .78rem; }
.hr-cal-cell.today { outline: 2px solid var(--accent); outline-offset: -2px; }
.hr-cal-cell.cal-ok { background: rgba(34, 197, 94, .12); border-color: rgba(34, 197, 94, .38); }
.hr-cal-cell.cal-warn { background: rgba(245, 158, 11, .14); border-color: rgba(245, 158, 11, .42); }
.hr-cal-cell.cal-open { background: rgba(59, 130, 246, .14); border-color: rgba(59, 130, 246, .42); }
.hr-cal-cell.cal-miss { background: rgba(239, 68, 68, .12); border-color: rgba(239, 68, 68, .38); }
.hr-cal-num { font-size: .88rem; }
.hr-cal-info { font-weight: 600; font-size: .75rem; }
.cal-dot { display: inline-block; width: 9px; height: 9px; border-radius: 50%; margin-right: 4px; vertical-align: middle; }
.cal-dot.ok { background: #22c55e; }
.cal-dot.warn { background: #f59e0b; }
.cal-dot.open { background: #3b82f6; }
.cal-dot.miss { background: #ef4444; }
.text-ok { color: #22c55e; }
.text-danger { color: #ef4444; }
.modal-backdrop { position: fixed; inset: 0; z-index: 800; background: rgba(0, 0, 0, .6); display: flex; align-items: center; justify-content: center; padding: 16px; }
.modal { width: min(560px, 100%); max-height: 90vh; overflow-y: auto; }
.payslip-lines { display: flex; flex-direction: column; gap: 8px; font-size: .9rem; }
.payslip-total { padding-top: 10px; margin-top: 6px; border-top: 2px solid var(--border); font-size: 1.08rem; }
</style>
