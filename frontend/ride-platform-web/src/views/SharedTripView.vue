<script setup>
import { onMounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import { getSharedTrip } from '../api/http'

const route = useRoute()
const trip = ref(null)
const errorMessage = ref('')
const loading = ref(true)

const statusLabels = {
  ACCEPTED: '司机已接单',
  PICKUP_ARRIVED: '司机已到达上车点',
  IN_TRIP: '行程进行中',
  DROPOFF_ARRIVED: '已到达目的地',
  PENDING_PAYMENT: '等待支付',
  COMPLETED: '行程已完成'
}

function timeLabel(value) {
  return value ? String(value).replace('T', ' ').slice(0, 16) : '—'
}

onMounted(async () => {
  try {
    const response = await getSharedTrip(route.params.shareCode)
    trip.value = response.data
  } catch (error) {
    errorMessage.value = error.message
  } finally {
    loading.value = false
  }
})
</script>

<template>
  <section class="shared-trip-page">
    <div class="shared-trip-card">
      <p class="eyebrow">SAFETY TRIP SHARE</p>
      <template v-if="loading">
        <h1>正在读取行程</h1>
      </template>
      <template v-else-if="trip">
        <span class="share-live">LIVE · 限时分享</span>
        <h1>{{ statusLabels[trip.status] || trip.status }}</h1>
        <p class="shared-order-no">{{ trip.orderNo }}</p>

        <div class="shared-route">
          <div><i></i><span>起点</span><strong>{{ trip.originName }}</strong></div>
          <div><i></i><span>终点</span><strong>{{ trip.destinationName }}</strong></div>
        </div>

        <dl class="shared-facts">
          <div><dt>司机</dt><dd>{{ trip.driverName || '等待接单' }}</dd></div>
          <div><dt>车辆</dt><dd>{{ trip.vehiclePlate || '—' }}</dd></div>
          <div><dt>分享有效至</dt><dd>{{ timeLabel(trip.expiresAt) }}</dd></div>
        </dl>

        <p class="shared-privacy">此页面只展示路线、当前状态和车辆信息，不包含乘客手机号。</p>
      </template>
      <template v-else>
        <h1>分享已失效</h1>
        <p class="shared-error">{{ errorMessage }}</p>
      </template>
    </div>
  </section>
</template>
