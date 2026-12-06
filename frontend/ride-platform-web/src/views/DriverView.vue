<script setup>
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import {
  acceptDriverOrder,
  advanceDriverOrder,
  getCurrentDriverOrder,
  getDriverCities,
  getDriverOrderRoute,
  getDriverWorkspace,
  getPendingDriverOrders,
  reportDriverLocation,
  reportDriverSafetyEvent,
  setDriverCity,
  setDriverWorkStatus
} from '../api/http'
import { useAuthStore } from '../stores/auth'
import DriverMap from '../components/DriverMap.vue'

const router = useRouter()
const auth = useAuthStore()

const workspace = ref(null)
const cities = ref([])
const selectedCityId = ref('')
const currentOrder = ref(null)
const pendingOrders = ref([])
const loading = ref(true)
const updating = ref(false)
const errorMessage = ref('')
const safetyNotice = ref('')
const locationNotice = ref('正在等待浏览器定位')
const simulationRunning = ref(false)
const simulationProgress = ref(0)
let pollTimer = null
let locationWatchId = null
let lastLocationReportAt = 0
let reportingLocation = false
let simulationTimer = null
let transientFailures = 0

const isOnline = computed(() => workspace.value?.workStatus === 'ONLINE')

const nextAction = computed(() => {
  return {
    ACCEPTED: { action: 'ARRIVE_PICKUP', label: '我已到达上车点' },
    PICKUP_ARRIVED: { action: 'START_TRIP', label: '乘客已上车，开始行程' },
    IN_TRIP: { action: 'ARRIVE_DESTINATION', label: '已到达目的地' },
    DROPOFF_ARRIVED: { action: 'REQUEST_PAYMENT', label: '向乘客发起收款' }
  }[currentOrder.value?.status] || null
})

const statusText = computed(() => {
  return {
    ACCEPTED: '前往上车点',
    PICKUP_ARRIVED: '等待乘客上车',
    IN_TRIP: '行程进行中',
    DROPOFF_ARRIVED: '已送达，等待发起收款',
    PENDING_PAYMENT: '已发起收款，等待乘客支付'
  }[currentOrder.value?.status] || '暂无进行中的订单'
})

function money(value) {
  return Number(value || 0).toFixed(2)
}

function driverInitial(name) {
  return (name || '司').trim().slice(0, 1)
}

function startLocationReporting() {
  if (!navigator.geolocation) {
    locationNotice.value = '当前浏览器不支持定位'
    return
  }
  locationWatchId = navigator.geolocation.watchPosition(async (position) => {
    if (simulationRunning.value) {
      return
    }
    const now = Date.now()
    if (reportingLocation || now - lastLocationReportAt < 3000) {
      return
    }
    reportingLocation = true
    lastLocationReportAt = now
    try {
      const response = await reportDriverLocation(
        position.coords.latitude,
        position.coords.longitude
      )
      if (workspace.value) {
        workspace.value = {
          ...workspace.value,
          currentLatitude: response.data.latitude,
          currentLongitude: response.data.longitude
        }
      }
      locationNotice.value = `车辆位置已同步 · 精度约 ${Math.round(position.coords.accuracy)} 米`
    } catch {
      locationNotice.value = '车辆位置上报失败，系统将在稍后重试'
    } finally {
      reportingLocation = false
    }
  }, () => {
    locationNotice.value = '请允许司机端获取位置，以便乘客看到车辆实时位置'
  }, {
    enableHighAccuracy: true,
    timeout: 10000,
    maximumAge: 5000
  })
}

async function reportImmediateLocation() {
  if (!navigator.geolocation) {
    return
  }
  locationNotice.value = '正在同步司机位置到乘客端…'
  try {
    const position = await new Promise((resolve, reject) => {
      navigator.geolocation.getCurrentPosition(resolve, reject, {
        enableHighAccuracy: true,
        timeout: 6000,
        maximumAge: 3000
      })
    })
    const response = await reportDriverLocation(
      position.coords.latitude,
      position.coords.longitude
    )
    workspace.value = {
      ...workspace.value,
      currentLatitude: response.data.latitude,
      currentLongitude: response.data.longitude
    }
    lastLocationReportAt = Date.now()
    locationNotice.value = '接驾位置已同步到乘客端'
  } catch {
    locationNotice.value = '接单成功，但无法获取实时位置；可使用“演示接驾”'
  }
}

async function loadWorkspace() {
  const response = await getDriverWorkspace()
  workspace.value = response.data
  selectedCityId.value = response.data.cityId
}

async function loadCities() {
  const response = await getDriverCities()
  cities.value = response.data
}

async function loadOrders() {
  const [currentResponse, pendingResponse] = await Promise.all([
    getCurrentDriverOrder(),
    getPendingDriverOrders()
  ])
  currentOrder.value = currentResponse.data
  pendingOrders.value = pendingResponse.data
}

async function refresh(silent = false) {
  if (!silent) {
    loading.value = true
    errorMessage.value = ''
  }
  try {
    await Promise.all([loadWorkspace(), loadOrders()])
    transientFailures = 0
    errorMessage.value = ''
  } catch (error) {
    transientFailures += 1
    if (!silent || transientFailures >= 3) {
      errorMessage.value = error.message
    }
  } finally {
    if (!silent) {
      loading.value = false
    }
  }
}

async function toggleWorkStatus() {
  updating.value = true
  errorMessage.value = ''
  try {
    const response = await setDriverWorkStatus(isOnline.value ? 'OFFLINE' : 'ONLINE')
    workspace.value = response.data
    await loadOrders()
  } catch (error) {
    errorMessage.value = error.message
  } finally {
    updating.value = false
  }
}

async function switchCity() {
  if (!selectedCityId.value || selectedCityId.value === workspace.value?.cityId) {
    return
  }
  updating.value = true
  errorMessage.value = ''
  try {
    const response = await setDriverCity(Number(selectedCityId.value))
    workspace.value = response.data
    await loadOrders()
  } catch (error) {
    errorMessage.value = error.message
    selectedCityId.value = workspace.value?.cityId || ''
  } finally {
    updating.value = false
  }
}

async function acceptOrder(order) {
  updating.value = true
  errorMessage.value = ''
  try {
    const response = await acceptDriverOrder(order.id)
    currentOrder.value = response.data
    safetyNotice.value = ''
    pendingOrders.value = pendingOrders.value.filter((item) => item.id !== order.id)
    reportImmediateLocation()
    window.setTimeout(() => {
      if (currentOrder.value?.status === 'ACCEPTED' && !simulationRunning.value) {
        simulateDrive()
      }
    }, 700)
  } catch (error) {
    errorMessage.value = error.message
    await loadOrders()
  } finally {
    updating.value = false
  }
}

async function reportSafety() {
  if (!currentOrder.value) {
    return
  }
  updating.value = true
  errorMessage.value = ''
  try {
    const response = await reportDriverSafetyEvent(currentOrder.value.id)
    safetyNotice.value = `安全事件 #${response.data.id} 已发送到运营中心`
  } catch (error) {
    errorMessage.value = error.message
  } finally {
    updating.value = false
  }
}

function stopSimulation() {
  if (simulationTimer) {
    window.clearInterval(simulationTimer)
    simulationTimer = null
  }
  simulationRunning.value = false
}

function routePointAt(points, progress) {
  const scaled = Math.max(0, Math.min(1, progress)) * (points.length - 1)
  const index = Math.floor(scaled)
  const nextIndex = Math.min(index + 1, points.length - 1)
  const ratio = scaled - index
  const current = points[index]
  const next = points[nextIndex]
  return {
    latitude: Number(current.latitude) + (Number(next.latitude) - Number(current.latitude)) * ratio,
    longitude: Number(current.longitude) + (Number(next.longitude) - Number(current.longitude)) * ratio
  }
}

async function simulateDrive() {
  if (!currentOrder.value || !['ACCEPTED', 'IN_TRIP'].includes(currentOrder.value.status)) {
    return
  }
  if (simulationRunning.value) {
    stopSimulation()
    return
  }

  const isPickup = currentOrder.value.status === 'ACCEPTED'
  const fallbackStart = isPickup && workspace.value?.currentLatitude
    ? {
        latitude: workspace.value.currentLatitude,
        longitude: workspace.value.currentLongitude
      }
    : {
        latitude: currentOrder.value.originLatitude,
        longitude: currentOrder.value.originLongitude
      }
  const phase = isPickup ? 'PICKUP' : 'TRIP'
  let routePoints = [
    fallbackStart,
    isPickup
      ? {
          latitude: currentOrder.value.originLatitude,
          longitude: currentOrder.value.originLongitude
        }
      : {
          latitude: currentOrder.value.destinationLatitude,
          longitude: currentOrder.value.destinationLongitude
        }
  ]
  try {
    const response = await getDriverOrderRoute(currentOrder.value.id, phase)
    if (response.data.polyline?.length > 1) {
      routePoints = response.data.polyline
    }
  } catch {
    // Fall back to the two order endpoints if the routing service is unavailable.
  }
  const totalSteps = 30
  let step = 0
  simulationRunning.value = true
  simulationProgress.value = 0

  simulationTimer = window.setInterval(async () => {
    if (!currentOrder.value || currentOrder.value.status !== 'IN_TRIP') {
      stopSimulation()
      return
    }
    step += 1
    const progress = Math.min(step / totalSteps, 1)
    const point = routePointAt(routePoints, progress)
    try {
      const response = await reportDriverLocation(point.latitude, point.longitude)
      workspace.value = {
        ...workspace.value,
        currentLatitude: response.data.latitude,
        currentLongitude: response.data.longitude
      }
      simulationProgress.value = Math.round(progress * 100)
      locationNotice.value = `${isPickup ? '演示接驾中' : '演示行驶中'} · 已前进 ${simulationProgress.value}%`
      if (progress >= 1) {
        stopSimulation()
        locationNotice.value = isPickup
          ? '演示接驾完成，请点击“我已到达上车点”'
          : '演示行驶完成，请点击“已到达目的地”结束行程'
      }
    } catch {
      stopSimulation()
      locationNotice.value = '演示行驶中断，请检查司机定位服务'
    }
  }, 1000)
}

async function advance() {
  if (!currentOrder.value || !nextAction.value) {
    return
  }

  updating.value = true
  stopSimulation()
  errorMessage.value = ''
  try {
    const response = await advanceDriverOrder(
      currentOrder.value.id,
      nextAction.value.action
    )
    currentOrder.value = response.data
  } catch (error) {
    errorMessage.value = error.message
    await loadOrders()
  } finally {
    updating.value = false
  }
}

function logout() {
  auth.logout()
  router.push('/login')
}

onMounted(async () => {
  await loadCities()
  await refresh()
  startLocationReporting()
  pollTimer = window.setInterval(() => {
    refresh(true)
  }, 3000)
})

onBeforeUnmount(() => {
  window.clearInterval(pollTimer)
  stopSimulation()
  if (locationWatchId !== null) {
    navigator.geolocation.clearWatch(locationWatchId)
  }
})
</script>

<template>
  <section class="driver-page">
    <header class="driver-header">
      <div>
        <p class="eyebrow dark">DRIVER · LIVE WORKSPACE</p>
        <h1>司机工作台</h1>
        <p>上线后查看待接订单，接单并推进真实行程状态。</p>
      </div>
      <div class="driver-user">
        <span>{{ auth.user?.displayName }}</span>
        <button type="button" @click="logout">退出</button>
      </div>
    </header>

    <div v-if="errorMessage" class="ride-error">{{ errorMessage }}</div>
    <p v-if="loading" class="driver-loading">正在加载司机工作区…</p>

    <template v-else>
      <section class="driver-status-card">
        <div class="driver-identity">
          <span class="driver-avatar">{{ driverInitial(workspace?.displayName) }}</span>
          <div>
            <h2>{{ workspace?.displayName }}</h2>
            <p>{{ workspace?.cityName }} · {{ workspace?.vehiclePlate }} · {{ workspace?.vehicleModel }}</p>
            <small class="driver-location-notice">{{ locationNotice }}</small>
            <div class="driver-city-switch">
              <select v-model="selectedCityId">
                <option v-for="city in cities" :key="city.id" :value="city.id">
                  {{ city.name }}
                </option>
              </select>
              <button
                type="button"
                :disabled="updating || selectedCityId === workspace?.cityId"
                @click="switchCity"
              >
                切换运营城市
              </button>
            </div>
          </div>
        </div>

        <div class="driver-score">
          <div><span>服务分</span><strong>{{ workspace?.serviceScore }}</strong></div>
          <div><span>评分</span><strong>{{ workspace?.rating }}</strong></div>
          <div><span>资质</span><strong>已审核</strong></div>
        </div>

        <button
          class="work-toggle"
          :class="{ online: isOnline }"
          type="button"
          :disabled="updating"
          @click="toggleWorkStatus"
        >
          <i></i>
          {{ isOnline ? '正在接单 · 点击下线' : '已下线 · 点击上线' }}
        </button>
      </section>

      <DriverMap
        :driver-location="workspace?.currentLatitude && workspace?.currentLongitude
          ? { latitude: workspace.currentLatitude, longitude: workspace.currentLongitude }
          : null"
        :order="currentOrder"
      />

      <section v-if="currentOrder" class="active-driver-order">
        <div class="active-order-heading">
          <div>
            <p class="eyebrow">CURRENT RIDE</p>
            <h2>{{ statusText }}</h2>
            <span>{{ currentOrder.orderNo }}</span>
          </div>
          <strong><small>¥</small>{{ money(currentOrder.totalFare) }}</strong>
        </div>

        <div class="driver-route">
          <div>
            <span class="route-dot origin"></span>
            <p><small>上车点</small>{{ currentOrder.originName }}</p>
          </div>
          <div>
            <span class="route-dot destination"></span>
            <p><small>目的地</small>{{ currentOrder.destinationName }}</p>
          </div>
          <div>
            <span class="route-dot passenger"></span>
            <p><small>乘客</small>{{ currentOrder.passengerName }}</p>
          </div>
        </div>

        <div class="driver-order-footer">
          <span>{{ currentOrder.distanceKm }} 公里 · 预计 {{ currentOrder.durationMinutes }} 分钟</span>
          <span v-if="['ACCEPTED', 'IN_TRIP'].includes(currentOrder.status)" class="simulation-progress">
            {{ simulationRunning
              ? `${currentOrder.status === 'ACCEPTED' ? '演示接驾' : '演示行驶'} ${simulationProgress}%`
              : currentOrder.status === 'ACCEPTED' ? '可演示车辆驶向上车点' : '可演示车辆驶向目的地' }}
          </span>
          <button
            v-if="['ACCEPTED', 'IN_TRIP'].includes(currentOrder.status)"
            class="simulation-button"
            type="button"
            :disabled="updating"
            @click="simulateDrive"
          >
            {{ simulationRunning ? '停止模拟' : currentOrder.status === 'ACCEPTED' ? '演示接驾' : '演示行驶' }}
          </button>
          <button
            v-if="currentOrder.status === 'IN_TRIP'"
            class="safety-demo-button"
            type="button"
            :disabled="updating"
            @click="reportSafety"
          >
            模拟异常停留
          </button>
          <button
            v-if="nextAction"
            type="button"
            :disabled="updating"
            @click="advance"
          >
            {{ updating ? '正在更新…' : nextAction.label }}
          </button>
          <b v-else>等待乘客支付</b>
        </div>
        <p v-if="safetyNotice" class="safety-notice">{{ safetyNotice }}</p>
      </section>

      <section v-else class="pending-section">
        <div class="pending-heading">
          <div>
            <p class="eyebrow dark">PENDING REQUESTS</p>
            <h2>{{ isOnline ? '附近待接订单' : '上线后查看待接订单' }}</h2>
          </div>
          <button type="button" @click="refresh()">刷新</button>
        </div>

        <div v-if="pendingOrders.length" class="pending-grid">
          <article v-for="order in pendingOrders" :key="order.id" class="pending-card">
            <span class="pending-order-no">{{ order.orderNo }}</span>
            <h3>{{ order.originName }} <span>→</span> {{ order.destinationName }}</h3>
            <p>{{ order.passengerName }} · {{ order.distanceKm }} 公里 · {{ order.durationMinutes }} 分钟</p>
            <div>
              <strong>¥{{ money(order.totalFare) }}</strong>
              <button type="button" :disabled="updating" @click="acceptOrder(order)">接单并去接乘客</button>
            </div>
          </article>
        </div>
        <div v-else class="no-pending">
          <strong>{{ isOnline ? '暂时没有待接订单' : '当前处于下线状态' }}</strong>
          <p>{{ isOnline ? '页面每 3 秒自动刷新一次。' : '点击上方“点击上线”开始接收订单。' }}</p>
        </div>
      </section>
    </template>
  </section>
</template>

