<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import {
  getAdminOrderDetail,
  getAdminOrders,
  getAdminOverview,
  exportAdminOrders,
  refundAdminOrder,
  resolveAdminSafetyEvent
} from '../api/http'
import { useAuthStore } from '../stores/auth'

const router = useRouter()
const auth = useAuthStore()

const overview = ref(null)
const orders = ref([])
const activeFilter = ref('ALL')
const selectedOrder = ref(null)
const detail = ref(null)
const loading = ref(true)
const loadingDetail = ref(false)
const errorMessage = ref('')
const resolvingEventId = ref(null)
const refunding = ref(false)
const exporting = ref(false)

const filters = [
  { code: 'ALL', label: '全部订单' },
  { code: 'DISPATCHING', label: '派单中' },
  { code: 'IN_TRIP', label: '行程中' },
  { code: 'PENDING_PAYMENT', label: '待支付' },
  { code: 'COMPLETED', label: '已完成' },
  { code: 'REFUNDED', label: '已退款' }
]

const statusLabels = {
  DISPATCHING: '派单中',
  ACCEPTED: '已接单',
  PICKUP_ARRIVED: '已到上车点',
  IN_TRIP: '行程中',
  DROPOFF_ARRIVED: '已送达',
  PENDING_PAYMENT: '待支付',
  PAID: '已支付',
  COMPLETED: '已完成',
  CANCELED: '已取消',
  REFUNDED: '已退款'
}

const roleLabels = {
  PASSENGER: '乘客',
  DRIVER: '司机',
  ADMIN: '管理员',
  SYSTEM: '系统'
}

const completedOrderCount = computed(() => overview.value?.completedOrders || 0)

function money(value) {
  return Number(value || 0).toFixed(2)
}

function statusLabel(status) {
  return statusLabels[status] || status
}

function timeLabel(value) {
  if (!value) {
    return '—'
  }
  return String(value).replace('T', ' ').slice(0, 19)
}

async function loadData() {
  loading.value = true
  errorMessage.value = ''
  try {
    const [overviewResponse, ordersResponse] = await Promise.all([
      getAdminOverview(),
      getAdminOrders(activeFilter.value)
    ])
    overview.value = overviewResponse.data
    orders.value = ordersResponse.data
  } catch (error) {
    errorMessage.value = error.message
  } finally {
    loading.value = false
  }
}

async function switchFilter(code) {
  activeFilter.value = code
  selectedOrder.value = null
  detail.value = null
  await loadData()
}

async function openOrder(order) {
  selectedOrder.value = order
  detail.value = null
  loadingDetail.value = true
  errorMessage.value = ''
  try {
    const response = await getAdminOrderDetail(order.id)
    detail.value = response.data
  } catch (error) {
    errorMessage.value = error.message
  } finally {
    loadingDetail.value = false
  }
}

async function resolveSafetyEvent(event) {
  resolvingEventId.value = event.id
  errorMessage.value = ''
  try {
    await resolveAdminSafetyEvent(event.id)
    if (selectedOrder.value) {
      await openOrder(selectedOrder.value)
    }
    const overviewResponse = await getAdminOverview()
    overview.value = overviewResponse.data
  } catch (error) {
    errorMessage.value = error.message
  } finally {
    resolvingEventId.value = null
  }
}

async function refundCurrentOrder() {
  if (!detail.value || !window.confirm('确认对该订单执行全额模拟退款吗？')) {
    return
  }
  refunding.value = true
  errorMessage.value = ''
  try {
    await refundAdminOrder(detail.value.order.id)
    await openOrder(detail.value.order)
    const overviewResponse = await getAdminOverview()
    overview.value = overviewResponse.data
    await loadData()
  } catch (error) {
    errorMessage.value = error.message
  } finally {
    refunding.value = false
  }
}

async function exportOrders() {
  exporting.value = true
  errorMessage.value = ''
  try {
    const blob = await exportAdminOrders()
    const url = URL.createObjectURL(blob)
    const link = document.createElement('a')
    link.href = url
    link.download = `ride-orders-${new Date().toISOString().slice(0, 10)}.csv`
    link.click()
    URL.revokeObjectURL(url)
  } catch (error) {
    errorMessage.value = error.message
  } finally {
    exporting.value = false
  }
}

function closeDetail() {
  selectedOrder.value = null
  detail.value = null
}

function logout() {
  auth.logout()
  router.push('/login')
}

onMounted(loadData)
</script>

<template>
  <section class="admin-page">
    <header class="admin-header">
      <div>
        <p class="eyebrow dark">OPERATIONS · ORDER INTELLIGENCE</p>
        <h1>运营中心</h1>
        <p>查看订单全生命周期，追溯派单候选、状态事件和支付结果。</p>
      </div>
      <div class="admin-user">
        <router-link to="/admin/config">运营配置</router-link>
        <span>{{ auth.user?.displayName }}</span>
        <button type="button" @click="logout">退出</button>
      </div>
    </header>

    <div v-if="errorMessage" class="ride-error">{{ errorMessage }}</div>

    <section class="admin-metrics">
      <article>
        <span>订单总量</span>
        <strong>{{ overview?.totalOrders || 0 }}</strong>
        <small>平台累计订单</small>
      </article>
      <article>
        <span>派单中</span>
        <strong>{{ overview?.dispatchingOrders || 0 }}</strong>
        <small>等待司机接单</small>
      </article>
      <article>
        <span>进行中</span>
        <strong>{{ overview?.activeOrders || 0 }}</strong>
        <small>接单后至支付前</small>
      </article>
      <article class="metric-highlight">
        <span>完成订单</span>
        <strong>{{ completedOrderCount }}</strong>
        <small>累计收入 ¥{{ money(overview?.completedRevenue) }}</small>
      </article>
      <article>
        <span>在线司机</span>
        <strong>{{ overview?.onlineDrivers || 0 }}</strong>
        <small>已审核且在线</small>
      </article>
      <article :class="{ 'metric-alert': overview?.openSafetyEvents > 0 }">
        <span>待处置安全事件</span>
        <strong>{{ overview?.openSafetyEvents || 0 }}</strong>
        <small>等待运营人员响应</small>
      </article>
    </section>

    <section class="admin-workbench">
      <div class="orders-panel">
        <div class="orders-panel-head">
          <div>
            <p class="eyebrow dark">ORDER STREAM</p>
            <h2>订单列表</h2>
          </div>
          <div class="orders-panel-actions">
            <button type="button" :disabled="exporting" @click="exportOrders">
              {{ exporting ? '导出中…' : '导出 CSV' }}
            </button>
            <button type="button" @click="loadData">刷新</button>
          </div>
        </div>

        <div class="status-filters">
          <button
            v-for="filter in filters"
            :key="filter.code"
            type="button"
            :class="{ active: activeFilter === filter.code }"
            @click="switchFilter(filter.code)"
          >
            {{ filter.label }}
          </button>
        </div>

        <p v-if="loading" class="admin-loading">正在加载订单…</p>
        <div v-else-if="orders.length" class="admin-order-list">
          <button
            v-for="order in orders"
            :key="order.id"
            class="admin-order-row"
            :class="{ selected: selectedOrder?.id === order.id }"
            type="button"
            @click="openOrder(order)"
          >
            <div class="admin-order-main">
              <span>{{ order.orderNo }}</span>
              <strong>{{ order.originName }} → {{ order.destinationName }}</strong>
              <small>{{ order.passengerName }} · {{ timeLabel(order.createdAt) }}</small>
            </div>
            <div class="admin-order-driver">
              <span>{{ order.driverName || '尚未接单' }}</span>
              <small>{{ order.driverPlate || '—' }}</small>
            </div>
            <div class="admin-order-value">
              <strong>¥{{ money(order.totalFare) }}</strong>
              <span :class="`status-${order.status.toLowerCase()}`">{{ statusLabel(order.status) }}</span>
            </div>
          </button>
        </div>
        <p v-else class="admin-empty">当前筛选条件下没有订单。</p>
      </div>

      <aside class="order-detail-panel">
        <button v-if="selectedOrder" class="detail-close" type="button" @click="closeDetail">×</button>
        <p v-if="!selectedOrder" class="detail-placeholder">
          从左侧选择一条订单，查看状态时间线和派单评分。
        </p>
        <p v-else-if="loadingDetail" class="admin-loading">正在加载订单详情…</p>

        <template v-else-if="detail">
          <div class="detail-heading">
            <p class="eyebrow">ORDER TRACE</p>
            <h2>{{ statusLabel(detail.order.status) }}</h2>
            <span>{{ detail.order.orderNo }}</span>
            <button
              v-if="detail.order.status === 'COMPLETED'"
              class="refund-button"
              type="button"
              :disabled="refunding"
              @click="refundCurrentOrder"
            >
              {{ refunding ? '退款处理中…' : '模拟全额退款' }}
            </button>
          </div>

          <div class="detail-route">
            <div><i class="origin"></i>{{ detail.order.originName }}</div>
            <div><i class="destination"></i>{{ detail.order.destinationName }}</div>
          </div>

          <div class="detail-facts">
            <div><span>乘客</span><strong>{{ detail.order.passengerName }}</strong></div>
            <div><span>司机</span><strong>{{ detail.order.driverName || '未接单' }}</strong></div>
            <div><span>金额</span><strong>¥{{ money(detail.order.totalFare) }}</strong></div>
            <div><span>距离</span><strong>{{ detail.order.distanceKm }} km</strong></div>
          </div>

          <section v-if="detail.rating" class="admin-rating">
            <p class="eyebrow">PASSENGER REVIEW</p>
            <h3>乘客评价 {{ '★'.repeat(detail.rating.rating) }}</h3>
            <p>{{ detail.rating.comment || '乘客未填写文字评价' }}</p>
            <small>{{ timeLabel(detail.rating.createdAt) }}</small>
          </section>

          <section class="trace-section">
            <h3>状态时间线</h3>
            <div class="trace-list">
              <article v-for="(event, index) in detail.events" :key="`${event.createdAt}-${index}`">
                <i></i>
                <div>
                  <strong>{{ statusLabel(event.toStatus) }}</strong>
                  <p>{{ event.reason }}</p>
                  <span>{{ roleLabels[event.actorRole] || event.actorRole }} · {{ timeLabel(event.createdAt) }}</span>
                </div>
              </article>
            </div>
          </section>

          <section class="candidate-section">
            <h3>派单决策快照</h3>
            <p v-if="!detail.candidates.length" class="candidate-empty">该历史订单没有候选司机快照。</p>
            <article
              v-for="(candidate, index) in detail.candidates"
              :key="candidate.driverName"
              class="candidate-row"
            >
              <div class="candidate-rank">0{{ index + 1 }}</div>
              <div class="candidate-main">
                <div>
                  <strong>{{ candidate.driverName }}</strong>
                  <span>{{ candidate.vehiclePlate }}</span>
                </div>
                <div class="candidate-tags">
                  <span v-if="candidate.recommended">系统推荐</span>
                  <span v-if="candidate.selected">实际接单</span>
                  <span v-if="!candidate.available">当前不可用</span>
                </div>
                <div class="score-bar">
                  <i :style="{ width: `${Math.min(100, Number(candidate.totalScore))}%` }"></i>
                </div>
                <small>
                  接驾 {{ candidate.etaMinutes }} 分钟 · 负载 {{ candidate.currentLoad }} ·
                  服务分 {{ candidate.serviceScore }}
                </small>
              </div>
              <strong class="candidate-score">{{ candidate.totalScore }}</strong>
            </article>
          </section>

          <section v-if="detail.payment" class="payment-record">
            <h3>支付记录</h3>
            <div><span>支付单号</span><strong>{{ detail.payment.paymentNo }}</strong></div>
            <div><span>支付方式</span><strong>模拟支付</strong></div>
            <div><span>支付时间</span><strong>{{ timeLabel(detail.payment.paidAt) }}</strong></div>
          </section>

          <section v-if="detail.refund" class="refund-record">
            <h3>退款记录</h3>
            <div><span>退款单号</span><strong>{{ detail.refund.refundNo }}</strong></div>
            <div><span>退款金额</span><strong>¥{{ money(detail.refund.amount) }}</strong></div>
            <div><span>退款原因</span><strong>{{ detail.refund.reason }}</strong></div>
            <div><span>退款时间</span><strong>{{ timeLabel(detail.refund.refundedAt) }}</strong></div>
          </section>

          <section v-if="detail.safetyEvents.length" class="safety-record">
            <h3>安全事件</h3>
            <article
              v-for="event in detail.safetyEvents"
              :key="event.id"
              :class="{ resolved: event.status === 'RESOLVED' }"
            >
              <div class="safety-record-head">
                <div>
                  <strong>{{ event.eventType === 'LONG_STOP' ? '长时间停留' : event.eventType }}</strong>
                  <span>{{ event.status === 'OPEN' ? '待处置' : '已处置' }}</span>
                </div>
                <button
                  v-if="event.status === 'OPEN'"
                  type="button"
                  :disabled="resolvingEventId === event.id"
                  @click="resolveSafetyEvent(event)"
                >
                  {{ resolvingEventId === event.id ? '处理中…' : '确认已处置' }}
                </button>
              </div>
              <p>{{ event.description }}</p>
              <small>{{ timeLabel(event.detectedAt) }}</small>
              <p v-if="event.resolution" class="resolution">{{ event.resolution }}</p>
            </article>
          </section>
        </template>
      </aside>
    </section>
  </section>
</template>

