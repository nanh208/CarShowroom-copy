<template>
  <AuthShell>
    <h2>Quên mật khẩu</h2>
    <p v-if="step === 1" class="muted recovery-intro">
      Nhập email đã đăng ký để nhận mã OTP 6 chữ số đặt lại mật khẩu (hiệu lực 15 phút).
    </p>
    <p v-else class="muted recovery-intro">
      Nhập mã OTP 6 chữ số vừa được tạo cho <b>{{ email }}</b> cùng mật khẩu mới bên dưới.
    </p>

    <div v-if="msg" :class="['alert', ok ? 'alert-success' : 'alert-error']" style="margin-bottom:14px">{{ msg }}</div>

    <form v-if="step === 1" @submit.prevent="sendOtp">
      <div class="field">
        <label>Email tài khoản</label>
        <input v-model.trim="email" type="email" required class="input" placeholder="you@example.com" />
      </div>
      <button class="btn btn-block" :disabled="busy">{{ busy ? 'Đang gửi...' : 'Gửi mã OTP đặt lại' }}</button>
      <button type="button" class="link smallbtn" @click="step = 2">Đã có mã OTP? Nhập mã ngay →</button>
    </form>

    <form v-else @submit.prevent="resetPw">
      <div class="field">
        <label>Email tài khoản</label>
        <input v-model.trim="email" type="email" required class="input" />
      </div>
      <div class="field">
        <label>Mã OTP 6 chữ số</label>
        <input v-model.trim="code" type="text" inputmode="numeric" maxlength="12" required class="input" placeholder="Nhập 6 chữ số" />
      </div>
      <div class="field">
        <label>Mật khẩu mới (tối thiểu 6 ký tự)</label>
        <input v-model="newPassword" type="password" minlength="6" required class="input" />
      </div>
      <div class="field">
        <label>Nhập lại mật khẩu mới</label>
        <input v-model="confirmPw" type="password" minlength="6" required class="input" />
      </div>
      <button class="btn btn-block" :disabled="busy">{{ busy ? 'Đang cập nhật...' : 'Xác nhận đặt lại mật khẩu' }}</button>
      <button type="button" class="link smallbtn" @click="step = 1; msg = ''">← Gửi lại mã OTP khác</button>
    </form>

    <div class="recovery-contact">
      <JournalIcon name="phone" :size="24" />
      <div>
        <strong>Cần hỗ trợ trực tiếp? Hotline 1900 6868</strong>
        <p class="muted small">8:00 – 21:00 mỗi ngày · Hoặc kiểm tra hộp thư ARES tại Tài khoản › Ví &amp; hộp thư</p>
      </div>
    </div>
    <router-link class="btn btn-outline btn-block recovery-back" to="/login">Quay lại đăng nhập</router-link>
  </AuthShell>
</template>

<script setup>
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import api, { errMsg } from '../api'
import { toast } from '../stores/prefs'
import AuthShell from '../components/AuthShell.vue'
import JournalIcon from '../components/JournalIcon.vue'

const router = useRouter()
const step = ref(1), email = ref(''), code = ref(''), newPassword = ref(''), confirmPw = ref('')
const busy = ref(false), msg = ref(''), ok = ref(false)

async function sendOtp() {
  busy.value = true; msg.value = ''
  try {
    const { data } = await api.post('/auth/forgot-password', { email: email.value })
    ok.value = true
    msg.value = data.message || 'Đã gửi mã OTP đặt lại mật khẩu.'
    step.value = 2
  } catch (e) {
    ok.value = false
    msg.value = errMsg(e)
  } finally {
    busy.value = false
  }
}

async function resetPw() {
  if (newPassword.value !== confirmPw.value) {
    ok.value = false
    msg.value = 'Mật khẩu xác nhận không khớp'
    return
  }
  busy.value = true; msg.value = ''
  try {
    const { data } = await api.post('/auth/reset-password', { email: email.value, code: code.value, newPassword: newPassword.value })
    ok.value = true
    msg.value = data.message || 'Đặt lại mật khẩu thành công!'
    toast('Đặt lại mật khẩu thành công! Vui lòng đăng nhập.')
    setTimeout(() => router.push('/login'), 1000)
  } catch (e) {
    ok.value = false
    msg.value = errMsg(e)
  } finally {
    busy.value = false
  }
}
</script>

<style scoped>
.recovery-intro { margin: 8px 0 18px; line-height: 1.55; }
.field { margin-bottom: 12px; }
.smallbtn { display: block; margin: 10px auto 0; font-size: .84rem; }
.recovery-contact { display: flex; align-items: center; gap: 12px; margin: 18px 0 12px; padding: 12px 14px; border: 1px solid var(--border); border-radius: 10px; }
.recovery-contact svg { color: var(--primary); flex-shrink: 0; }
.recovery-contact p { margin: 3px 0 0; }
.recovery-back { margin-top: 8px; }
</style>
