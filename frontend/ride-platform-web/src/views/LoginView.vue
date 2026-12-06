<script setup>
import { computed, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useAuthStore } from '../stores/auth'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()

const roles = [
  {
    code: 'PASSENGER',
    name: '乘客',
    subtitle: '发起并支付行程',
    phone: '13800000001',
    target: '/passenger'
  },
  {
    code: 'DRIVER',
    name: '司机',
    subtitle: '接单并执行行程',
    phone: '13800000002',
    target: '/driver'
  },
  {
    code: 'ADMIN',
    name: '管理员',
    subtitle: '审核与运营处置',
    phone: '13800000000',
    target: '/admin'
  }
]

const selectedRole = ref(roles[0])
const submitting = ref(false)
const errorMessage = ref('')
const form = reactive({
  phone: roles[0].phone,
  password: '123456'
})

const selectedName = computed(() => selectedRole.value.name)

function chooseRole(role) {
  selectedRole.value = role
  form.phone = role.phone
  form.password = '123456'
  errorMessage.value = ''
}

async function submit() {
  errorMessage.value = ''
  submitting.value = true
  try {
    await auth.login({
      phone: form.phone,
      password: form.password
    })

    const redirect = typeof route.query.redirect === 'string' ? route.query.redirect : ''
    const requestedRole = redirect.includes('driver')
      ? 'DRIVER'
      : redirect.includes('admin')
        ? 'ADMIN'
        : redirect.includes('passenger')
          ? 'PASSENGER'
          : ''

    await router.push(
      requestedRole && auth.hasRole(requestedRole) ? redirect : selectedRole.value.target
    )
  } catch (error) {
    errorMessage.value = error.message
  } finally {
    submitting.value = false
  }
}
</script>

<template>
  <section class="login-page">
    <div class="login-intro">
      <p class="eyebrow">ROLE-BASED ACCESS</p>
      <h1>进入你的<br />角色工作区</h1>
      <p>
        三个演示账号分别拥有乘客、司机和管理员权限。登录后，后端会校验 JWT
        和角色，越权访问会返回 403。
      </p>

      <div class="login-note">
        <strong>演示密码</strong>
        <span>三个账号统一为 123456</span>
      </div>
    </div>

    <div class="login-card">
      <p class="panel-index">ACCOUNT ACCESS</p>
      <h2>选择身份</h2>

      <div class="role-selector">
        <button
          v-for="role in roles"
          :key="role.code"
          type="button"
          :class="{ selected: selectedRole.code === role.code }"
          @click="chooseRole(role)"
        >
          <strong>{{ role.name }}</strong>
          <span>{{ role.subtitle }}</span>
        </button>
      </div>

      <form @submit.prevent="submit">
        <label>
          <span>手机号</span>
          <input v-model.trim="form.phone" inputmode="numeric" autocomplete="username" />
        </label>
        <label>
          <span>密码</span>
          <input
            v-model="form.password"
            type="password"
            autocomplete="current-password"
            placeholder="请输入密码"
          />
        </label>

        <p v-if="errorMessage" class="login-error">{{ errorMessage }}</p>

        <button class="login-submit" type="submit" :disabled="submitting">
          {{ submitting ? '正在验证…' : `进入${selectedName}端` }}
        </button>
      </form>

      <router-link class="driver-apply-link" to="/driver/register">
        还没有司机账号？申请成为司机 →
      </router-link>
    </div>
  </section>
</template>

