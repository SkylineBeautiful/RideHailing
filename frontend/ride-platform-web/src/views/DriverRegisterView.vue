<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { getDriverRegistrationCities, registerDriver } from '../api/http'

const router = useRouter()
const cities = ref([])
const submitting = ref(false)
const errorMessage = ref('')
const result = ref(null)
const form = reactive({
  displayName: '',
  phone: '',
  password: '',
  cityId: '',
  plateNo: '',
  model: '',
  color: '白色',
  seats: 5
})

async function loadCities() {
  try {
    const response = await getDriverRegistrationCities()
    cities.value = response.data
    form.cityId = cities.value[0]?.id || ''
  } catch (error) {
    errorMessage.value = error.message
  }
}

async function submit() {
  submitting.value = true
  errorMessage.value = ''
  try {
    const response = await registerDriver({
      ...form,
      cityId: Number(form.cityId),
      seats: Number(form.seats)
    })
    result.value = response.data
  } catch (error) {
    errorMessage.value = error.message
  } finally {
    submitting.value = false
  }
}

onMounted(loadCities)
</script>

<template>
  <section class="driver-register-page">
    <div class="driver-register-intro">
      <p class="eyebrow">DRIVER ONBOARDING</p>
      <h1>申请成为<br />平台司机</h1>
      <p>
        填写司机和车辆基本信息。提交后进入管理员审核，审核通过后才能上线接单。
      </p>
      <router-link to="/login">已经申请过，返回登录 →</router-link>
    </div>

    <div class="driver-register-card">
      <template v-if="!result">
        <p class="panel-index">DRIVER APPLICATION</p>
        <h2>司机入驻申请</h2>

        <form @submit.prevent="submit">
          <div class="register-grid">
            <label><span>姓名</span><input v-model.trim="form.displayName" required /></label>
            <label><span>手机号</span><input v-model.trim="form.phone" inputmode="numeric" required /></label>
            <label><span>登录密码</span><input v-model="form.password" type="password" minlength="6" required /></label>
            <label>
              <span>运营城市</span>
              <select v-model="form.cityId" required>
                <option v-for="city in cities" :key="city.id" :value="city.id">{{ city.name }}</option>
              </select>
            </label>
            <label><span>车牌号</span><input v-model.trim="form.plateNo" required /></label>
            <label><span>车型</span><input v-model.trim="form.model" required /></label>
            <label><span>车辆颜色</span><input v-model.trim="form.color" required /></label>
            <label><span>座位数</span><input v-model.number="form.seats" type="number" min="2" max="8" required /></label>
          </div>

          <p v-if="errorMessage" class="login-error">{{ errorMessage }}</p>
          <button class="login-submit" type="submit" :disabled="submitting">
            {{ submitting ? '正在提交…' : '提交司机申请' }}
          </button>
        </form>
      </template>

      <template v-else>
        <div class="payment-success-mark">✓</div>
        <p class="eyebrow dark">APPLICATION SUBMITTED</p>
        <h2>申请已提交</h2>
        <p class="driver-register-result">
          {{ result.displayName }}，你申请的 {{ result.cityName }} 司机账号正在等待管理员审核。
        </p>
        <button class="login-submit" type="button" @click="router.push('/login')">返回登录</button>
      </template>
    </div>
  </section>
</template>

