<template>
  <fieldset class="gateway-methods" :disabled="disabled">
    <legend>Thanh toán qua VNPAY</legend>
    <div class="gateway-options">
      <label v-for="option in options" :key="option.value" :class="{ selected: modelValue === option.value }">
        <input type="radio" :name="name" :value="option.value" :checked="modelValue === option.value" @change="$emit('update:modelValue', option.value)" />
        <span><b>{{ option.label }}</b><small>{{ option.description }}</small></span>
      </label>
    </div>
    <p>Thông tin thẻ và mã OTP được nhập trên trang bảo mật của VNPAY.</p>
  </fieldset>
</template>
<script setup>
defineProps({ modelValue: { type: String, default: '' }, disabled: Boolean, name: { type: String, default: 'vnpay-channel' } })
defineEmits(['update:modelValue'])
const options = [
  { value: 'VNBANK', label: 'Thẻ ATM / tài khoản ngân hàng', description: 'Ngân hàng nội địa' },
  { value: 'INTCARD', label: 'Thẻ quốc tế', description: 'Visa, Mastercard, JCB theo hỗ trợ của cổng' },
  { value: 'VNPAYQR', label: 'Quét mã QR', description: 'Ứng dụng ngân hàng hỗ trợ VNPAY QR' },
  { value: '', label: 'Chọn tại VNPAY', description: 'Xem các phương thức được hỗ trợ' }
]
</script>
<style scoped>
.gateway-methods{border:0;padding:0;margin:18px 0;min-width:0}.gateway-methods legend{font-size:14px;font-weight:700;margin-bottom:10px}.gateway-options{display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:10px}.gateway-options label{display:flex;align-items:flex-start;gap:9px;padding:13px;border:1px solid var(--border,#ddd);border-radius:5px;cursor:pointer;background:var(--surface,#fff);transition:border-color .2s,background .2s}.gateway-options label.selected{border-color:var(--accent,#800d23);background:var(--bronze-soft,#faf3f4)}.gateway-options input{margin-top:3px;accent-color:var(--accent,#800d23);flex-shrink:0}.gateway-options span{min-width:0}.gateway-options b{display:block;font-size:13px;line-height:1.4}.gateway-options small{display:block;font-size:11px;line-height:1.5;color:var(--muted,#666);margin-top:4px}.gateway-methods p{font-size:12px;line-height:1.5;color:var(--muted,#666);margin-top:10px}@media(max-width:500px){.gateway-options{grid-template-columns:1fr}}
</style>
