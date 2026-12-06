<script setup>
import { computed, onBeforeUnmount, onMounted, reactive, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import {
  createRideOrder,
  createTripShare,
  cancelRideOrder,
  detectCurrentCity,
  detectCurrentCityByIp,
  getCities,
  getLocations,
  getNearbyPlaces,
  getPassengerDriverLocation,
  getPassengerOrderTimeline,
  getPassengerOrderRoute,
  getOrderQuote,
  getPassengerDispatchExplanation,
  getRecentOrders,
  getSavedPlaces,
  payRideOrder,
  ratePassengerOrder,
  savePassengerPlace,
  deletePassengerPlace
} from '../api/http'
import { useAuthStore } from '../stores/auth'
import AmapRouteMap from '../components/AmapRouteMap.vue'
import CitySearchInput from '../components/CitySearchInput.vue'
import LocationSearchInput from '../components/LocationSearchInput.vue'

const router = useRouter()
const auth = useAuthStore()

const cities = ref([])
const locations = ref([])
const recentOrders = ref([])
const quote = ref(null)
const originPlace = ref(null)
const destinationPlace = ref(null)
const createdOrder = ref(null)
const paymentTarget = ref(null)
const paymentReceipt = ref(null)
const shareTarget = ref(null)
const shareInfo = ref(null)
const loadingCities = ref(true)
const loadingQuote = ref(false)
const creatingOrder = ref(false)
const paying = ref(false)
const loadingShare = ref(false)
const copiedShare = ref(false)
const errorMessage = ref('')
const locationNotice = ref('正在尝试定位当前城市')
const currentPosition = ref(null)
const locating = ref(false)
const nearbyPickups = ref([])
const loadingNearbyPickups = ref(false)
const pickupTouched = ref(false)
const dispatchExplanation = ref(null)
const dispatchOrder = ref(null)
const loadingDispatch = ref(false)
const showDispatchPanel = ref(false)
const liveDriverLocation = ref(null)
const activeRoutePolyline = ref([])
const savedPlaces = ref([])
const loadingSavedPlaces = ref(false)
const timelineOrder = ref(null)
const timelineData = ref(null)
const loadingTimeline = ref(false)
const ratingOrder = ref(null)
const ratingValue = ref(5)
const ratingComment = ref('')
const ratingSubmitting = ref(false)
const ratingReceipt = ref(null)
let pollTimer = null
const activeStatuses = ['DISPATCHING', 'ACCEPTED', 'PICKUP_ARRIVED', 'IN_TRIP', 'DROPOFF_ARRIVED', 'PENDING_PAYMENT']
const form = reactive({
  cityId: ''
})

const origin = computed(() => originPlace.value)
const destination = computed(() => destinationPlace.value)
const selectedCity = computed(() => cities.value.find((item) => item.id === form.cityId))
const activeRide = computed(() => recentOrders.value.find((item) => activeStatuses.includes(item.status)))
const activeDriver = computed(() => {
  if (!dispatchExplanation.value || !activeRide.value || dispatchOrder.value?.id !== activeRide.value.id) {
    return null
  }
  return dispatchExplanation.value.candidates.find((item) => item.selected)
    || dispatchExplanation.value.candidates.find((item) => item.recommended)
    || dispatchExplanation.value.candidates[0]
    || null
})
const assignedDriver = computed(() => activeDriver.value?.selected ? activeDriver.value : null)
const rideStage = computed(() => {
  return {
    DISPATCHING: 0,
    ACCEPTED: 1,
    PICKUP_ARRIVED: 1,
    IN_TRIP: 2,
    DROPOFF_ARRIVED: 2,
    PENDING_PAYMENT: 3
  }[activeRide.value?.status] ?? 0
})
const rideStages = ['寻找司机', '司机接驾', '行程中', '待支付']
const rideTitle = computed(() => {
  return {
    DISPATCHING: '正在为你寻找附近司机',
    ACCEPTED: '司机正在赶来',
    PICKUP_ARRIVED: '司机已到达上车点',
    IN_TRIP: '行程正在进行',
    DROPOFF_ARRIVED: '已到达目的地',
    PENDING_PAYMENT: '等待支付'
  }[activeRide.value?.status] || '当前行程'
})
const rideDescription = computed(() => {
  if (!activeRide.value) {
    return ''
  }
  if (activeDriver.value) {
    if (activeRide.value.status === 'DISPATCHING') {
      return `当前首选 ${activeDriver.value.driverName}，正在等待司机确认接单`
    }
    return `${activeDriver.value.driverName} · ${activeDriver.value.vehiclePlate}`
  }
  return '系统正在比较接驾距离、负载、服务分和车辆匹配情况'
})
const rideEta = computed(() => {
  if (!activeDriver.value || !['DISPATCHING', 'ACCEPTED', 'PICKUP_ARRIVED'].includes(activeRide.value?.status)) {
    return null
  }
  return activeDriver.value.etaMinutes
})
const canQuote = computed(
  () => Boolean(
    form.cityId
    && origin.value
    && destination.value
    && origin.value.name !== destination.value.name
  )
)

function money(value) {
  return Number(value || 0).toFixed(2)
}

function statusLabel(status) {
  return {
    DISPATCHING: '正在派单',
    ACCEPTED: '司机已接单',
    PICKUP_ARRIVED: '司机已到上车点',
    IN_TRIP: '行程中',
    DROPOFF_ARRIVED: '已到达目的地',
    PENDING_PAYMENT: '待支付',
    PAID: '已支付',
    COMPLETED: '已完成',
    CANCELED: '已取消',
    REFUNDED: '已退款'
  }[status] || status
}

function payload() {
  return {
    cityId: form.cityId,
    origin: {
      name: origin.value.name,
      latitude: origin.value.latitude,
      longitude: origin.value.longitude
    },
    destination: {
      name: destination.value.name,
      latitude: destination.value.latitude,
      longitude: destination.value.longitude
    }
  }
}

async function loadCities() {
  loadingCities.value = true
  errorMessage.value = ''
  try {
    const response = await getCities()
    cities.value = response.data
  } catch (error) {
    errorMessage.value = error.message
  } finally {
    loadingCities.value = false
  }
}

async function loadLocations() {
  if (!form.cityId) {
    locations.value = []
    return
  }

  errorMessage.value = ''
  quote.value = null
  createdOrder.value = null
  try {
    const response = await getLocations(form.cityId)
    locations.value = response.data
    originPlace.value = locations.value[0] || null
    destinationPlace.value = locations.value[1] || null
  } catch (error) {
    errorMessage.value = error.message
  }
}

function selectOrigin(place) {
  pickupTouched.value = true
  originPlace.value = place
}

function selectNearbyPickup(place) {
  pickupTouched.value = true
  originPlace.value = place
}

async function loadSavedPlaces() {
  loadingSavedPlaces.value = true
  try {
    const response = await getSavedPlaces()
    savedPlaces.value = response.data || []
  } catch {
    savedPlaces.value = []
  } finally {
    loadingSavedPlaces.value = false
  }
}

function useSavedPlace(place) {
  pickupTouched.value = true
  originPlace.value = {
    id: `saved-${place.id}`,
    name: place.name,
    address: place.address,
    latitude: place.latitude,
    longitude: place.longitude
  }
}

async function saveOriginAs(label) {
  if (!origin.value) {
    errorMessage.value = '请先定位或选择上车点'
    return
  }
  errorMessage.value = ''
  try {
    await savePassengerPlace({
      label,
      name: origin.value.name,
      address: origin.value.address || '',
      latitude: origin.value.latitude,
      longitude: origin.value.longitude
    })
    await loadSavedPlaces()
  } catch (error) {
    errorMessage.value = error.message
  }
}

async function removeSavedPlace(place) {
  try {
    await deletePassengerPlace(place.id)
    await loadSavedPlaces()
  } catch (error) {
    errorMessage.value = error.message
  }
}

function getBrowserLocation() {
  return new Promise((resolve, reject) => {
    if (!navigator.geolocation) {
      reject(new Error('浏览器不支持定位'))
      return
    }
    navigator.geolocation.getCurrentPosition(resolve, reject, {
      enableHighAccuracy: true,
      timeout: 6000,
      maximumAge: 60000
    })
  })
}

async function locateCurrentCity() {
  locating.value = true
  try {
    const position = await getBrowserLocation()
    if (position.coords.accuracy > 50000) {
      locationNotice.value = '当前定位精度较低，请手动确认服务城市'
      return
    }
    currentPosition.value = {
      longitude: position.coords.longitude,
      latitude: position.coords.latitude
    }
    try {
      const response = await detectCurrentCity(
        position.coords.longitude,
        position.coords.latitude
      )
      await applyDetectedCity(response.data)
    } catch {
      locationNotice.value = '已获取当前位置，但暂时无法识别服务城市，请手动选择'
    }
    await loadNearbyPickup(position.coords.longitude, position.coords.latitude)
  } catch {
    try {
      const response = await detectCurrentCityByIp()
      const detected = response.data.detectedCityName
      locationNotice.value = detected
        ? `浏览器精确定位失败，请允许网站获取位置；网络出口参考为${detected}`
        : '浏览器精确定位失败，请允许网站获取位置或手动选择城市'
    } catch {
      locationNotice.value = '浏览器精确定位失败，请允许网站获取位置或手动选择城市'
    }
  } finally {
    locating.value = false
  }
}

async function loadNearbyPickup(longitude, latitude) {
  loadingNearbyPickups.value = true
  try {
    const response = await getNearbyPlaces(longitude, latitude)
    nearbyPickups.value = response.data || []
    if (!pickupTouched.value && nearbyPickups.value.length) {
      originPlace.value = nearbyPickups.value[0]
    }
  } catch {
    nearbyPickups.value = []
  } finally {
    loadingNearbyPickups.value = false
  }
}

async function applyDetectedCity(result) {
  locationNotice.value = `${result.detectedCityName || '当前位置'}：${result.message}`
  if (!result.serviceable || !result.city) {
    return
  }
  if (!cities.value.some((city) => city.id === result.city.id)) {
    cities.value.push(result.city)
  }
  form.cityId = result.city.id
  await loadLocations()
}

async function selectCity(city) {
  pickupTouched.value = false
  nearbyPickups.value = []
  form.cityId = city.id
  await loadLocations()
}

function selectDestination(place) {
  destinationPlace.value = place
}

async function loadRecentOrders() {
  try {
    const response = await getRecentOrders()
    recentOrders.value = response.data
    if (createdOrder.value) {
      const latest = recentOrders.value.find((item) => item.id === createdOrder.value.id)
      if (latest) {
        createdOrder.value = {
          ...createdOrder.value,
          status: latest.status,
          totalFare: latest.totalFare
        }
      }
    }
    if (dispatchOrder.value && dispatchExplanation.value) {
      const latest = recentOrders.value.find((item) => item.id === dispatchOrder.value.id)
      if (latest) {
        dispatchOrder.value = { ...dispatchOrder.value, ...latest }
        if (latest.status !== dispatchExplanation.value.status) {
          const refreshed = await getPassengerDispatchExplanation(dispatchOrder.value.id)
          dispatchExplanation.value = refreshed.data
        }
      }
    }
    if (activeRide.value) {
      await Promise.all([
        refreshActiveRide(activeRide.value),
        refreshLiveDriverLocation(activeRide.value),
        refreshActiveRoute(activeRide.value)
      ])
    } else {
      liveDriverLocation.value = null
      activeRoutePolyline.value = []
    }
  } catch (error) {
    if (error.message !== '请先登录') {
      errorMessage.value = error.message
    }
  }
}

async function refreshActiveRoute(order) {
  const phase = ['ACCEPTED', 'PICKUP_ARRIVED'].includes(order.status)
    ? 'PICKUP'
    : ['IN_TRIP', 'DROPOFF_ARRIVED', 'PENDING_PAYMENT'].includes(order.status)
      ? 'TRIP'
      : null
  if (!phase) {
    activeRoutePolyline.value = []
    return
  }
  try {
    const response = await getPassengerOrderRoute(order.id, phase)
    if (activeRide.value?.id === order.id) {
      activeRoutePolyline.value = response.data.polyline || []
    }
  } catch {
    activeRoutePolyline.value = []
  }
}

async function refreshLiveDriverLocation(order) {
  if (!['ACCEPTED', 'PICKUP_ARRIVED', 'IN_TRIP', 'DROPOFF_ARRIVED', 'PENDING_PAYMENT'].includes(order.status)) {
    liveDriverLocation.value = null
    return
  }
  try {
    const response = await getPassengerDriverLocation(order.id)
    if (activeRide.value?.id === order.id) {
      liveDriverLocation.value = response.data
    }
  } catch {
    liveDriverLocation.value = null
  }
}

async function refreshActiveRide(order) {
  if (
    dispatchOrder.value?.id === order.id
    && dispatchExplanation.value?.status === order.status
  ) {
    return
  }
  try {
    const response = await getPassengerDispatchExplanation(order.id)
    if (activeRide.value?.id !== order.id) {
      return
    }
    dispatchOrder.value = order
    dispatchExplanation.value = response.data
  } catch {
    // The main page stays usable while an active order explanation is unavailable.
  }
}

async function requestQuote() {
  quote.value = null
  createdOrder.value = null
  errorMessage.value = ''

  if (!canQuote.value) {
    errorMessage.value = '起点和终点不能相同'
    return
  }

  loadingQuote.value = true
  try {
    const response = await getOrderQuote(payload())
    quote.value = response.data
  } catch (error) {
    errorMessage.value = error.message
  } finally {
    loadingQuote.value = false
  }
}

async function submitOrder() {
  if (!quote.value) {
    await requestQuote()
    return
  }

  creatingOrder.value = true
  errorMessage.value = ''
  try {
    const response = await createRideOrder(payload())
    createdOrder.value = response.data
    quote.value = null
    await loadRecentOrders()
    await openDispatch(response.data.id)
  } catch (error) {
    errorMessage.value = error.message
  } finally {
    creatingOrder.value = false
  }
}

async function openDispatch(orderOrId) {
  showDispatchPanel.value = true
  const orderId = typeof orderOrId === 'number' ? orderOrId : orderOrId.id
  dispatchOrder.value = typeof orderOrId === 'object'
    ? orderOrId
    : recentOrders.value.find((item) => item.id === orderId) || { id: orderId }
  loadingDispatch.value = true
  try {
    const response = await getPassengerDispatchExplanation(orderId)
    dispatchExplanation.value = response.data
    dispatchOrder.value = {
      ...dispatchOrder.value,
      status: response.data.status,
      orderNo: response.data.orderNo
    }
  } catch (error) {
    errorMessage.value = error.message
    showDispatchPanel.value = false
  } finally {
    loadingDispatch.value = false
  }
}

function closeDispatch() {
  showDispatchPanel.value = false
  dispatchExplanation.value = null
  dispatchOrder.value = null
}

async function openTimeline(order) {
  timelineOrder.value = order
  timelineData.value = null
  loadingTimeline.value = true
  errorMessage.value = ''
  try {
    const response = await getPassengerOrderTimeline(order.id)
    timelineData.value = response.data
  } catch (error) {
    errorMessage.value = error.message
    timelineOrder.value = null
  } finally {
    loadingTimeline.value = false
  }
}

function closeTimeline() {
  timelineOrder.value = null
  timelineData.value = null
}

function openRating(order) {
  ratingOrder.value = order
  ratingReceipt.value = null
  ratingValue.value = 5
  ratingComment.value = ''
}

function closeRating() {
  if (ratingSubmitting.value) {
    return
  }
  ratingOrder.value = null
  ratingReceipt.value = null
}

async function submitRating() {
  if (!ratingOrder.value) {
    return
  }
  ratingSubmitting.value = true
  errorMessage.value = ''
  try {
    const response = await ratePassengerOrder(ratingOrder.value.id, {
      rating: ratingValue.value,
      comment: ratingComment.value.trim()
    })
    ratingReceipt.value = response.data
    await loadRecentOrders()
  } catch (error) {
    errorMessage.value = error.message
  } finally {
    ratingSubmitting.value = false
  }
}

function timeLabel(value) {
  return value ? String(value).replace('T', ' ').slice(0, 19) : '—'
}

function savedPlaceLabel(label) {
  return {
    HOME: '家',
    WORK: '公司'
  }[label] || label
}

function eventStatusLabel(status) {
  return statusLabel(status)
}

function driverInitial(name) {
  return (name || '车').trim().slice(0, 1)
}

function score(value) {
  return Number(value || 0).toFixed(2)
}

function rankLabel(rank) {
  return `#${String(rank).padStart(2, '0')}`
}

function progress(value) {
  return `${Math.min(100, Math.max(0, Number(value || 0)))}%`
}

function factorPoints(candidate, factor) {
  const points = {
    eta: Number(candidate.etaScore) * 0.45,
    load: Number(candidate.loadScore) * 0.2,
    service: Number(candidate.serviceScore) * 0.2,
    vehicle: Number(candidate.vehicleMatchScore) * 0.15
  }
  return points[factor].toFixed(2)
}

function openPayment(order) {
  paymentReceipt.value = null
  paymentTarget.value = order
}

function closePayment() {
  if (paying.value) {
    return
  }
  paymentTarget.value = null
  paymentReceipt.value = null
}

async function payOrder() {
  if (!paymentTarget.value) {
    return
  }

  paying.value = true
  errorMessage.value = ''
  try {
    const response = await payRideOrder(paymentTarget.value.id)
    paymentReceipt.value = response.data
    paymentTarget.value = null
    await loadRecentOrders()
  } catch (error) {
    errorMessage.value = error.message
  } finally {
    paying.value = false
  }
}

async function openShare(order) {
  shareTarget.value = order
  shareInfo.value = null
  copiedShare.value = false
  loadingShare.value = true
  try {
    const response = await createTripShare(order.id)
    shareInfo.value = {
      ...response.data,
      fullUrl: `${window.location.origin}${response.data.shareUrl}`
    }
  } catch (error) {
    errorMessage.value = error.message
    shareTarget.value = null
  } finally {
    loadingShare.value = false
  }
}

async function cancelOrder(order) {
  if (!window.confirm('确认取消这条订单吗？司机接单后将不能自助取消。')) {
    return
  }
  errorMessage.value = ''
  try {
    await cancelRideOrder(order.id)
    await loadRecentOrders()
  } catch (error) {
    errorMessage.value = error.message
  }
}

async function copyShareLink() {
  if (!shareInfo.value) {
    return
  }
  try {
    await navigator.clipboard.writeText(shareInfo.value.fullUrl)
    copiedShare.value = true
  } catch {
    copiedShare.value = false
    errorMessage.value = '浏览器未允许复制，请手动选择分享链接'
  }
}

function closeShare() {
  shareTarget.value = null
  shareInfo.value = null
  copiedShare.value = false
}

function resetOrder() {
  createdOrder.value = null
}

function logout() {
  auth.logout()
  router.push('/login')
}

watch(
  () => [originPlace.value, destinationPlace.value],
  () => {
    quote.value = null
    createdOrder.value = null
    errorMessage.value = ''
  }
)

onMounted(async () => {
  await loadCities()
  await Promise.all([loadLocations(), loadRecentOrders(), loadSavedPlaces()])
  locateCurrentCity()
  pollTimer = window.setInterval(loadRecentOrders, 3000)
})

onBeforeUnmount(() => {
  window.clearInterval(pollTimer)
})
</script>

<template>
  <section class="ride-page">
    <header class="ride-header">
      <div>
        <p class="eyebrow dark">PASSENGER · NEW RIDE</p>
        <h1>现在去哪里</h1>
        <p>允许定位后自动识别城市与上车点，也可以搜索地点或使用常用地址发起行程。</p>
      </div>
      <div class="ride-user">
        <span>{{ auth.user?.displayName }} · 乘客</span>
        <button type="button" @click="logout">退出</button>
      </div>
    </header>

    <div v-if="errorMessage" class="ride-error">{{ errorMessage }}</div>

    <section v-if="activeRide" class="active-ride-panel">
      <div class="active-ride-topline">
        <span class="live-order-pill"><i></i> LIVE RIDE</span>
        <span>{{ activeRide.orderNo }}</span>
      </div>

      <div class="active-ride-main">
        <div class="active-driver-avatar" :class="{ searching: !assignedDriver }">
          {{ assignedDriver ? driverInitial(assignedDriver.driverName) : '寻' }}
        </div>
        <div class="active-ride-copy">
          <h2>{{ rideTitle }}</h2>
          <p>{{ rideDescription }}</p>
          <small>{{ activeRide.originName }} → {{ activeRide.destinationName }}</small>
          <small v-if="liveDriverLocation" class="live-location-note">
            车辆位置已同步 · {{ timeLabel(liveDriverLocation.updatedAt) }}
          </small>
        </div>
        <div v-if="rideEta" class="active-ride-eta">
          <strong>{{ rideEta }}</strong>
          <span>分钟</span>
        </div>
      </div>

      <div class="ride-progress-track">
        <div
          v-for="(stage, index) in rideStages"
          :key="stage"
          :class="{ done: index <= rideStage, current: index === rideStage }"
        >
          <i></i>
          <span>{{ stage }}</span>
        </div>
      </div>

      <div class="active-ride-actions">
        <button type="button" @click="openDispatch(activeRide)">查看派单依据</button>
        <button type="button" @click="openTimeline(activeRide)">查看行程进度</button>
      </div>
    </section>

    <div class="ride-layout">
      <section class="route-card">
        <div class="route-card-heading">
          <span>行程信息</span>
          <span>{{ selectedCity?.name || '请选择城市' }}</span>
        </div>

        <CitySearchInput
          :model-name="selectedCity?.name"
          @select="selectCity"
        />
        <div v-if="locationNotice" class="location-notice-row">
          <p class="location-notice">{{ locationNotice }}</p>
          <button type="button" :disabled="locating" @click="locateCurrentCity">
            {{ locating ? '定位中…' : '重新定位' }}
          </button>
        </div>

        <div class="place-flow">
          <div class="place-marker origin-marker"></div>
          <div class="place-line"></div>
          <div class="place-marker destination-marker"></div>
        </div>

        <div class="place-fields">
          <div class="place-search-field">
            <LocationSearchInput
              :model-name="origin?.name"
              :city-name="selectedCity?.name || '上海市'"
              placeholder="搜索上车地点"
              @select="selectOrigin"
            />
            <small>{{ origin?.address }}</small>
            <div v-if="loadingNearbyPickups || nearbyPickups.length" class="nearby-pickups">
              <div class="nearby-pickups-heading">
                <span>附近推荐上车点</span>
                <small>{{ loadingNearbyPickups ? '正在读取高德地标…' : '点击可替换上车点' }}</small>
              </div>
              <div class="nearby-pickups-list">
                <button
                  v-for="pickup in nearbyPickups.slice(0, 4)"
                  :key="pickup.id || `${pickup.name}-${pickup.latitude}`"
                  type="button"
                  :class="{ selected: origin?.name === pickup.name }"
                  @click="selectNearbyPickup(pickup)"
                >
                  <strong>{{ pickup.name }}</strong>
                  <span>{{ pickup.recommendationReason }}</span>
                </button>
              </div>
            </div>
            <div class="saved-place-strip">
              <div class="saved-place-heading">
                <span>常用地点</span>
                <small>{{ loadingSavedPlaces ? '读取中…' : '一键设为上车点' }}</small>
              </div>
              <div class="saved-place-list">
                <div
                  v-for="place in savedPlaces"
                  :key="place.id"
                  class="saved-place-chip"
                >
                  <button type="button" class="saved-place-main" @click="useSavedPlace(place)">
                    <strong>{{ savedPlaceLabel(place.label) }}</strong>
                    <span>{{ place.name }}</span>
                  </button>
                  <button
                    type="button"
                    class="saved-place-remove"
                    aria-label="删除常用地点"
                    @click="removeSavedPlace(place)"
                  >
                    ×
                  </button>
                </div>
                <button
                  type="button"
                  class="save-place-action"
                  :disabled="!origin"
                  @click="saveOriginAs('HOME')"
                >
                  + 保存为家
                </button>
                <button
                  type="button"
                  class="save-place-action"
                  :disabled="!origin"
                  @click="saveOriginAs('WORK')"
                >
                  + 保存为公司
                </button>
              </div>
            </div>
          </div>

          <div class="place-search-field">
            <LocationSearchInput
              :model-name="destination?.name"
              :city-name="selectedCity?.name || '上海市'"
              placeholder="搜索目的地"
              @select="selectDestination"
            />
            <small>{{ destination?.address }}</small>
          </div>
        </div>

        <button class="quote-button" type="button" :disabled="!canQuote || loadingQuote" @click="requestQuote">
          {{ loadingQuote ? '正在计算…' : '查看预估价格' }}
        </button>

        <p class="route-footnote">
          {{ quote?.routeProvider === 'AMAP'
            ? '当前路线来自高德地图实时驾车规划。'
            : '尚未配置高德服务时，系统使用演示地点和本地距离回退。' }}
        </p>
      </section>

      <AmapRouteMap
        :origin="origin"
        :destination="destination"
        :polyline="activeRoutePolyline.length ? activeRoutePolyline : (quote?.polyline || [])"
        :current-location="currentPosition"
        :driver-location="liveDriverLocation"
      />
    </div>

    <div v-if="quote" class="quote-panel">
      <div class="quote-summary">
        <p>预估费用</p>
        <strong><small>¥</small>{{ money(quote.totalFare) }}</strong>
        <span>
          约 {{ quote.distanceKm }} 公里 · {{ quote.durationMinutes }} 分钟
          · {{ quote.routeProvider === 'AMAP' ? '高德路线' : '本地回退' }}
        </span>
      </div>
      <dl class="fare-breakdown">
        <div><dt>起步价</dt><dd>¥{{ money(quote.baseFare) }}</dd></div>
        <div><dt>里程费</dt><dd>¥{{ money(quote.distanceFare) }}</dd></div>
        <div><dt>时长费</dt><dd>¥{{ money(quote.timeFare) }}</dd></div>
      </dl>
      <button class="create-order-button" type="button" :disabled="creatingOrder" @click="submitOrder">
        {{ creatingOrder ? '正在创建…' : '确认呼叫司机' }}
      </button>
    </div>

    <section v-if="dispatchExplanation && showDispatchPanel" class="dispatch-panel">
      <header class="dispatch-heading">
        <div>
          <p class="eyebrow dark">EXPLAINABLE DISPATCH · 派单依据</p>
          <h2>这单为什么这样派？</h2>
          <p class="dispatch-order-no">{{ dispatchExplanation.orderNo }} · 当前状态：{{ statusLabel(dispatchExplanation.status) }}</p>
        </div>
        <button class="dispatch-close" type="button" @click="closeDispatch">收起</button>
      </header>

      <p class="dispatch-summary">{{ dispatchExplanation.decisionSummary }}</p>

      <div class="dispatch-weights">
        <article v-for="weight in dispatchExplanation.weights" :key="weight.code">
          <strong>{{ weight.percent }}%</strong>
          <span>{{ weight.label }}</span>
          <small>{{ weight.explanation }}</small>
        </article>
      </div>

      <div class="dispatch-candidates">
        <article
          v-for="candidate in dispatchExplanation.candidates"
          :key="candidate.driverUserId"
          class="dispatch-candidate"
          :class="{ recommended: candidate.recommended, selected: candidate.selected }"
        >
          <div class="candidate-heading">
            <div>
              <span class="candidate-rank">{{ rankLabel(candidate.rank) }}</span>
              <strong>{{ candidate.driverName }}</strong>
              <small>{{ candidate.vehiclePlate }}</small>
            </div>
            <div class="candidate-state">
              <span v-if="candidate.selected" class="state-selected">已接单</span>
              <span v-else-if="candidate.recommended" class="state-recommended">系统首选</span>
              <span v-if="!candidate.available" class="state-unavailable">当前不可接单</span>
            </div>
            <strong class="candidate-total">{{ score(candidate.totalScore) }}<small>分</small></strong>
          </div>

          <div class="candidate-facts">
            <span><b>{{ candidate.etaMinutes }}</b> 分钟接驾</span>
            <span><b>{{ candidate.currentLoad }}</b> 个进行中订单</span>
            <span>服务分 <b>{{ score(candidate.serviceScore) }}</b></span>
          </div>

          <div class="candidate-breakdown">
            <div>
              <span>接驾时长 45%</span>
              <b>{{ factorPoints(candidate, 'eta') }} 分</b>
              <i><em :style="{ width: progress(candidate.etaScore) }"></em></i>
            </div>
            <div>
              <span>当前负载 20%</span>
              <b>{{ factorPoints(candidate, 'load') }} 分</b>
              <i><em :style="{ width: progress(candidate.loadScore) }"></em></i>
            </div>
            <div>
              <span>服务分 20%</span>
              <b>{{ factorPoints(candidate, 'service') }} 分</b>
              <i><em :style="{ width: progress(candidate.serviceScore) }"></em></i>
            </div>
            <div>
              <span>车辆匹配 15%</span>
              <b>{{ factorPoints(candidate, 'vehicle') }} 分</b>
              <i><em :style="{ width: progress(candidate.vehicleMatchScore) }"></em></i>
            </div>
          </div>

          <div class="candidate-reasons">
            <span v-for="reason in candidate.reasons" :key="reason">{{ reason }}</span>
            <strong>{{ candidate.conclusion }}</strong>
          </div>
        </article>
      </div>

      <p v-if="loadingDispatch" class="dispatch-loading">正在读取最新派单结果…</p>
      <p v-else-if="!dispatchExplanation.candidates.length" class="dispatch-empty">暂时没有候选司机，系统会继续等待。</p>
    </section>

    <section class="recent-section">
      <div class="recent-heading">
        <div>
          <p class="eyebrow dark">RECENT ORDERS</p>
          <h2>最近订单</h2>
        </div>
        <span>{{ recentOrders.length }} 条记录</span>
      </div>

      <div v-if="recentOrders.length" class="order-list">
        <article v-for="order in recentOrders" :key="order.id" class="order-row">
          <div>
            <span class="order-number">{{ order.orderNo }}</span>
            <p>{{ order.originName }} → {{ order.destinationName }}</p>
          </div>
          <div class="order-meta">
            <strong>¥{{ money(order.totalFare) }}</strong>
            <span>{{ statusLabel(order.status) }}</span>
            <button class="share-order-button" type="button" @click="openDispatch(order)">
              派单依据
            </button>
            <button class="share-order-button" type="button" @click="openTimeline(order)">
              行程进度
            </button>
            <button
              v-if="order.status === 'COMPLETED' && !order.rated"
              class="rate-order-button"
              type="button"
              @click="openRating(order)"
            >
              评价司机
            </button>
            <button
              v-if="!['DISPATCHING', 'COMPLETED', 'CANCELED'].includes(order.status)"
              class="share-order-button"
              type="button"
              @click="openShare(order)"
            >
              分享行程
            </button>
            <button
              v-if="order.status === 'PENDING_PAYMENT'"
              class="pay-order-button"
              type="button"
              @click="openPayment(order)"
            >
              去支付
            </button>
            <button
              v-if="order.status === 'DISPATCHING'"
              class="cancel-order-button"
              type="button"
              @click="cancelOrder(order)"
            >
              取消
            </button>
          </div>
        </article>
      </div>
      <p v-else class="empty-orders">还没有订单。选择起终点后创建第一条真实订单。</p>
    </section>

    <div v-if="paymentTarget || paymentReceipt" class="payment-overlay" @click.self="closePayment">
      <section class="payment-dialog">
        <button class="payment-close" type="button" aria-label="关闭" @click="closePayment">×</button>

        <template v-if="paymentTarget">
          <p class="eyebrow dark">SIMULATED PAYMENT</p>
          <h2>确认支付</h2>
          <p class="payment-route">{{ paymentTarget.originName }} → {{ paymentTarget.destinationName }}</p>
          <strong class="payment-amount"><small>¥</small>{{ money(paymentTarget.totalFare) }}</strong>

          <div class="payment-method selected">
            <span class="payment-method-icon">模</span>
            <div>
              <strong>模拟支付</strong>
              <p>仅用于课程演示，不会产生真实扣款</p>
            </div>
            <i>✓</i>
          </div>

          <button class="confirm-pay-button" type="button" :disabled="paying" @click="payOrder">
            {{ paying ? '正在支付…' : `确认支付 ¥${money(paymentTarget.totalFare)}` }}
          </button>
        </template>

        <template v-else>
          <div class="payment-success-mark">✓</div>
          <p class="eyebrow dark">PAYMENT SUCCESS</p>
          <h2>支付成功</h2>
          <p class="payment-success-copy">订单已完成，行程记录已同步到最近订单。</p>
          <dl class="receipt-list">
            <div><dt>支付单号</dt><dd>{{ paymentReceipt.paymentNo }}</dd></div>
            <div><dt>支付金额</dt><dd>¥{{ money(paymentReceipt.amount) }}</dd></div>
            <div><dt>订单状态</dt><dd>{{ statusLabel(paymentReceipt.orderStatus) }}</dd></div>
          </dl>
          <button class="confirm-pay-button" type="button" @click="closePayment">完成</button>
        </template>
      </section>
    </div>

    <div v-if="shareTarget" class="payment-overlay" @click.self="closeShare">
      <section class="payment-dialog share-dialog">
        <button class="payment-close" type="button" aria-label="关闭" @click="closeShare">×</button>
        <p class="eyebrow dark">TRIP SHARING</p>
        <h2>安全分享行程</h2>
        <p class="payment-route">{{ shareTarget.originName }} → {{ shareTarget.destinationName }}</p>

        <div v-if="loadingShare" class="share-loading">正在生成限时分享码…</div>
        <template v-else-if="shareInfo">
          <strong class="share-code">{{ shareInfo.shareCode }}</strong>
          <p class="share-hint">分享码 4 小时后失效，只展示路线、状态和车辆，不包含手机号。</p>
          <div class="share-link-box">{{ shareInfo.fullUrl }}</div>
          <button class="confirm-pay-button" type="button" @click="copyShareLink">
            {{ copiedShare ? '已复制链接' : '复制分享链接' }}
          </button>
        </template>
      </section>
    </div>

    <div v-if="timelineOrder" class="payment-overlay" @click.self="closeTimeline">
      <section class="payment-dialog timeline-dialog">
        <button class="payment-close" type="button" aria-label="关闭" @click="closeTimeline">×</button>
        <p class="eyebrow dark">TRIP TIMELINE</p>
        <h2>行程进度</h2>
        <p class="payment-route">{{ timelineOrder.originName }} → {{ timelineOrder.destinationName }}</p>

        <p v-if="loadingTimeline" class="timeline-loading">正在读取状态记录…</p>
        <div v-else-if="timelineData" class="trip-timeline">
          <article v-for="(event, index) in timelineData.events" :key="`${event.createdAt}-${index}`">
            <i></i>
            <div>
              <strong>{{ eventStatusLabel(event.toStatus) }}</strong>
              <p>{{ event.reason || '订单状态已更新' }}</p>
              <span>{{ timeLabel(event.createdAt) }} · {{ event.actorRole === 'DRIVER' ? '司机' : '乘客' }}</span>
            </div>
          </article>
        </div>
        <p v-else class="timeline-loading">暂无状态记录。</p>
      </section>
    </div>

    <div v-if="ratingOrder" class="payment-overlay" @click.self="closeRating">
      <section class="payment-dialog rating-dialog">
        <button class="payment-close" type="button" aria-label="关闭" @click="closeRating">×</button>

        <template v-if="ratingReceipt">
          <div class="payment-success-mark">✓</div>
          <p class="eyebrow dark">RATING SUBMITTED</p>
          <h2>感谢你的评价</h2>
          <p class="payment-success-copy">
            司机服务分已更新为 {{ score(ratingReceipt.driverServiceScore) }}，
            当前平均评分为 {{ score(ratingReceipt.driverRating) }} 分。
          </p>
          <button class="confirm-pay-button" type="button" @click="closeRating">完成</button>
        </template>

        <template v-else>
          <p class="eyebrow dark">RATE YOUR DRIVER</p>
          <h2>这次行程怎么样？</h2>
          <p class="payment-route">{{ ratingOrder.originName }} → {{ ratingOrder.destinationName }}</p>
          <div class="rating-stars" aria-label="选择评分">
            <button
              v-for="value in 5"
              :key="value"
              type="button"
              :class="{ active: value <= ratingValue }"
              @click="ratingValue = value"
            >
              ★
            </button>
          </div>
          <p class="rating-caption">{{ ratingValue }} 分 · {{ ratingValue >= 4 ? '体验不错' : '会继续改进' }}</p>
          <textarea
            v-model="ratingComment"
            class="rating-comment"
            maxlength="300"
            placeholder="可以补充对司机、车辆或行程的评价（选填）"
          ></textarea>
          <button
            class="confirm-pay-button"
            type="button"
            :disabled="ratingSubmitting"
            @click="submitRating"
          >
            {{ ratingSubmitting ? '正在提交…' : '提交评价' }}
          </button>
        </template>
      </section>
    </div>
  </section>
</template>

