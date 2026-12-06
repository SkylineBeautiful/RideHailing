<script setup>
import { computed } from 'vue'
import { useRoute } from 'vue-router'
import { useRouter } from 'vue-router'
import { useAuthStore } from './stores/auth'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()

const allNavItems = [
  { name: 'home', label: '项目总览', path: '/' },
  { name: 'passenger', label: '乘客端', path: '/passenger', role: 'PASSENGER' },
  { name: 'driver', label: '司机端', path: '/driver', role: 'DRIVER' },
  { name: 'admin', label: '管理端', path: '/admin', role: 'ADMIN' }
]

const activeName = computed(() => route.name)
const navItems = computed(() =>
  allNavItems.filter((item) => !item.role || auth.hasRole(item.role))
)

function logout() {
  auth.logout()
  router.push('/')
}
</script>

<template>
  <div class="app-shell">
    <header class="topbar">
      <router-link class="brand" to="/">
        <span class="brand-mark">安</span>
        <span>
          <strong>安心行</strong>
          <small>网约车调度平台</small>
        </span>
      </router-link>

      <nav class="main-nav" aria-label="主要导航">
        <router-link
          v-for="item in navItems"
          :key="item.name"
          :to="item.path"
          :class="{ active: activeName === item.name }"
        >
          {{ item.label }}
        </router-link>
      </nav>

      <div v-if="auth.user" class="user-area">
        <span>{{ auth.user.displayName }}</span>
        <button type="button" @click="logout">退出</button>
      </div>
      <router-link v-else class="login-link" to="/login">登录</router-link>
      <div class="build-tag">课程版 v1.1</div>
    </header>

    <main class="page-stage">
      <router-view />
    </main>

    <footer class="site-footer">
      <span>互联网系统综合应用开发课程项目</span>
      <span>可解释派单 · 安全行程 · 运营追溯</span>
    </footer>
  </div>
</template>

