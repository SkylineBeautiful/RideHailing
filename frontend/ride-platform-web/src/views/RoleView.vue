<script setup>
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { getRoleWorkspace } from '../api/http'
import { useAuthStore } from '../stores/auth'

const props = defineProps({
  roleCode: {
    type: String,
    required: true
  },
  roleName: {
    type: String,
    required: true
  },
  accent: {
    type: String,
    required: true
  },
  description: {
    type: String,
    required: true
  },
  nextTasks: {
    type: Array,
    required: true
  }
})

const router = useRouter()
const auth = useAuthStore()
const permissionState = ref('loading')
const permissionMessage = ref('正在验证角色权限')

async function verifyWorkspace() {
  permissionState.value = 'loading'
  try {
    const response = await getRoleWorkspace(props.roleCode)
    permissionMessage.value = response.data.message
    permissionState.value = 'ready'
  } catch (error) {
    permissionState.value = 'error'
    permissionMessage.value = error.message
  }
}

function logout() {
  auth.logout()
  router.push('/login')
}

onMounted(verifyWorkspace)
</script>

<template>
  <section class="role-workspace" :style="{ '--accent': accent }">
    <div class="workspace-header">
      <div>
        <p class="eyebrow dark">{{ roleCode }} WORKSPACE</p>
        <h1>{{ roleName }}</h1>
        <p class="workspace-description">{{ description }}</p>
      </div>
      <div class="role-actions">
        <div class="role-badge">{{ auth.user?.displayName }} · 已登录</div>
        <button class="logout-button" type="button" @click="logout">退出登录</button>
      </div>
    </div>

    <div class="workspace-grid">
      <section class="ready-card">
        <span class="ready-index">STEP 01</span>
        <h2>这个页面已经通过 Vue 路由加载</h2>
        <p>
          现在它还是一张清晰的工作区骨架。我们会从真实登录开始，把数据、接口和业务动作
          逐步接入这个页面，而不是继续堆静态占位内容。
        </p>
        <div class="ready-checks">
          <span><i>✓</i> 路由可访问</span>
          <span :class="permissionState">
            <i>{{ permissionState === 'ready' ? '✓' : permissionState === 'error' ? '!' : '…' }}</i>
            {{ permissionMessage }}
          </span>
        </div>
      </section>

      <aside class="next-card">
        <p class="next-label">NEXT TASKS</p>
        <h2>接下来会接入</h2>
        <ol>
          <li v-for="(task, index) in nextTasks" :key="task">
            <span>0{{ index + 1 }}</span>
            {{ task }}
          </li>
        </ol>
      </aside>
    </div>

    <router-link class="back-link" to="/">← 返回项目总览</router-link>
  </section>
</template>

