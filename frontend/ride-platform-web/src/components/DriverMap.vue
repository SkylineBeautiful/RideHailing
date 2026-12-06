<script setup>
import { onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { getMapClientConfig } from '../api/http'

const props = defineProps({
  driverLocation: {
    type: Object,
    default: null
  },
  order: {
    type: Object,
    default: null
  }
})

const container = ref(null)
const enabled = ref(false)
const errorMessage = ref('')
let map = null
let driving = null
let markers = []

function loadScript() {
  return new Promise((resolve, reject) => {
    if (window.AMap) {
      resolve(window.AMap)
      return
    }
    const script = document.createElement('script')
    script.src = `https://webapi.amap.com/maps?v=2.0&key=${window.__DRIVER_AMAP_KEY__}&plugin=AMap.Driving`
    script.async = true
    script.onload = () => resolve(window.AMap)
    script.onerror = () => reject(new Error('司机地图加载失败'))
    document.head.appendChild(script)
  })
}

function point(latitude, longitude) {
  return [Number(longitude), Number(latitude)]
}

async function initialize() {
  try {
    const response = await getMapClientConfig()
    if (!response.data.enabled || !container.value) {
      return
    }
    window._AMapSecurityConfig = { securityJsCode: response.data.securityCode }
    window.__DRIVER_AMAP_KEY__ = response.data.jsKey
    const AMap = await loadScript()
    map = new AMap.Map(container.value, {
      zoom: 12,
      center: [121.4737, 31.2304],
      mapStyle: 'amap://styles/whitesmoke'
    })
    enabled.value = true
    renderMap()
  } catch (error) {
    errorMessage.value = error.message
  }
}

function renderMap() {
  if (!map || !window.AMap) {
    return
  }
  map.remove(markers)
  markers = []
  if (driving) {
    driving.clear()
  }

  if (props.driverLocation) {
    markers.push(new window.AMap.Marker({
      position: point(props.driverLocation.latitude, props.driverLocation.longitude),
      label: { content: '司机当前位置', direction: 'top' },
      anchor: 'bottom-center'
    }))
  }
  if (props.order) {
    markers.push(new window.AMap.Marker({
      position: point(props.order.originLatitude, props.order.originLongitude),
      label: { content: '上车点', direction: 'top' },
      anchor: 'bottom-center'
    }))
    markers.push(new window.AMap.Marker({
      position: point(props.order.destinationLatitude, props.order.destinationLongitude),
      label: { content: '目的地', direction: 'top' },
      anchor: 'bottom-center'
    }))
  }
  if (markers.length) {
    map.add(markers)
    map.setFitView(markers, false, [50, 50, 50, 50])
  }

  if (!props.driverLocation || !props.order) {
    return
  }

  const status = props.order.status
  let navigationStart
  let navigationEnd
  if (status === 'ACCEPTED' || status === 'PICKUP_ARRIVED') {
    navigationStart = point(props.driverLocation.latitude, props.driverLocation.longitude)
    navigationEnd = point(props.order.originLatitude, props.order.originLongitude)
  } else if (['IN_TRIP', 'DROPOFF_ARRIVED', 'PENDING_PAYMENT'].includes(status)) {
    navigationStart = point(props.order.originLatitude, props.order.originLongitude)
    navigationEnd = point(props.order.destinationLatitude, props.order.destinationLongitude)
  }

  if (navigationStart && navigationEnd) {
    const searchRoute = () => {
      if (!window.AMap.Driving) {
        return
      }
      driving = new window.AMap.Driving({
        map,
        hideMarkers: true,
        showTraffic: false
      })
      driving.search(navigationStart, navigationEnd, (resultStatus, result) => {
        if (resultStatus === 'complete' && result?.routes?.length) {
          map.setFitView(markers, false, [60, 60, 60, 60])
        }
      })
    }
    if (window.AMap.Driving) {
      searchRoute()
    } else {
      window.AMap.plugin('AMap.Driving', searchRoute)
    }
  }
}

watch(
  () => [props.driverLocation, props.order],
  renderMap,
  { deep: true }
)

onMounted(initialize)
onBeforeUnmount(() => {
  driving?.clear()
  map?.destroy()
})
</script>

<template>
  <section class="driver-map-panel">
    <div ref="container" class="driver-amap" :class="{ 'is-hidden': !enabled }"></div>
    <div v-if="!enabled" class="driver-map-placeholder">
      {{ errorMessage || '地图正在加载，当前司机位置和行程会显示在这里。' }}
    </div>
  </section>
</template>

