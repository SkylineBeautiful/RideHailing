<script setup>
import { onMounted, ref } from 'vue'
import { getSystemHealth } from '../api/http'

const backend = ref({
  state: 'loading',
  message: '正在检查后端服务',
  detail: '等待系统健康检查返回',
  version: ''
})

const roles = [
  {
    title: '乘客端',
    english: 'PASSENGER',
    path: '/passenger',
    description: '选择行程起终点、查看价格明细并完成模拟支付。',
    color: '#236b8e'
  },
  {
    title: '司机端',
    english: 'DRIVER',
    path: '/driver',
    description: '上线接单，推进接驾、行程、送达和收款状态。',
    color: '#32705b'
  },
  {
    title: '管理端',
    english: 'ADMIN',
    path: '/admin',
    description: '追溯派单候选、订单时间线和安全事件。',
    color: '#8a5b2d'
  }
]

async function checkBackend() {
  backend.value = {
    state: 'loading',
    message: '正在检查后端服务',
    detail: '等待系统健康检查返回',
    version: ''
  }

  try {
    const response = await getSystemHealth()
    backend.value = {
      state: 'online',
      message: '后端已连接',
      detail: response.data?.nextMilestone || '服务运行正常',
      version: response.data?.version || ''
    }
  } catch (error) {
    backend.value = {
      state: 'offline',
      message: '后端尚未启动',
      detail: `${error.message}，请先运行 server 目录中的 Spring Boot`,
      version: ''
    }
  }
}

onMounted(checkBackend)
</script>

<template>
  <section class="hero">
    <div class="hero-copy">
      <p class="eyebrow">EXPLAINABLE · TRACEABLE · SAFE</p>
      <h1>让每一次派单<br />都有据可循</h1>
      <p class="hero-lead">
        安心行是一套面向课程实践的网约车调度与安全运营平台。它打通乘客下单、
        可解释派单、司机履约、模拟支付、行程分享和运营处置。
      </p>

      <div class="hero-actions">
        <router-link class="primary-action" to="/passenger">进入乘客端</router-link>
        <button class="text-action" type="button" @click="checkBackend">重新检查后端</button>
      </div>
    </div>

    <aside class="system-panel">
      <div class="panel-heading">
        <span>系统连通性</span>
        <span class="panel-index">01</span>
      </div>

      <div class="status-block" :class="backend.state">
        <span class="status-dot"></span>
        <div>
          <strong>{{ backend.message }}</strong>
          <p>{{ backend.detail }}</p>
        </div>
      </div>

      <dl class="system-facts">
        <div>
          <dt>前端</dt>
          <dd>Vue 3 · Vite</dd>
        </div>
        <div>
          <dt>服务版本</dt>
          <dd>ride-platform {{ backend.version || '0.1.0' }}</dd>
        </div>
        <div>
          <dt>接口</dt>
          <dd>/api/system/health</dd>
        </div>
      </dl>
    </aside>
  </section>

  <section class="role-section">
    <div class="section-heading">
      <div>
        <p class="eyebrow dark">THREE ROLES</p>
        <h2>三种角色，一条真实业务链</h2>
      </div>
      <p>登录后体验从创建行程到运营追溯的完整网约车业务。</p>
    </div>

    <div class="role-grid">
      <router-link
        v-for="(role, index) in roles"
        :key="role.english"
        class="role-card"
        :to="role.path"
        :style="{ '--accent': role.color }"
      >
        <span class="role-number">0{{ index + 1 }}</span>
        <p class="role-english">{{ role.english }}</p>
        <h3>{{ role.title }}</h3>
        <p>{{ role.description }}</p>
        <span class="role-link">进入工作区 <span>→</span></span>
      </router-link>
    </div>
  </section>

  <section class="milestone-strip">
    <div>
      <span class="milestone-label">当前版本</span>
      <strong>v1.0 · 完整业务闭环</strong>
    </div>
    <p>乘客、司机、管理员三端已联通，订单、支付、安全事件和运营记录均可追溯。</p>
    <span class="milestone-state">可演示</span>
  </section>
</template>

