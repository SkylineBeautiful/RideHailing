<script setup>
import { nextTick, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { getMapClientConfig } from '../api/http'

const props = defineProps({
  origin: {
    type: Object,
    default: null
  },
  destination: {
    type: Object,
    default: null
  },
  polyline: {
    type: Array,
    default: () => []
  },
  currentLocation: {
    type: Object,
    default: null
  },
  driverLocation: {
    type: Object,
    default: null
  }
})

const container = ref(null)
const enabled = ref(false)
const loadError = ref('')
let map = null
let markers = []
let routeLine = null

function loadScript() {
  return new Promise((resolve, reject) => {
    if (window.AMap) {
      resolve(window.AMap)
      return
    }
    const script = document.createElement('script')
    script.src = `https://webapi.amap.com/maps?v=2.0&key=${window.__RIDE_AMAP_KEY__}`
    script.async = true
    script.onload = () => resolve(window.AMap)
    script.onerror = () => reject(new Error('高德地图脚本加载失败'))
    document.head.appendChild(script)
  })
}

async function initialize() {
  try {
    const response = await getMapClientConfig()
    enabled.value = response.data.enabled

if (!enabled.value) {
  return
}

await nextTick()

if (!container.value) {
  return
}

    window._AMapSecurityConfig = {
      securityJsCode: response.data.securityCode
    }
    window.__RIDE_AMAP_KEY__ = response.data.jsKey
    const AMap = await loadScript()
    map = new AMap.Map(container.value, {
      zoom: 12,
      center: props.currentLocation
        ? [Number(props.currentLocation.longitude), Number(props.currentLocation.latitude)]
        : [121.4737, 31.2304],
      mapStyle: 'amap://styles/whitesmoke'
    })
    draw()
  } catch (error) {
    loadError.value = error.message
    enabled.value = false
  }
}

function draw() {
  if (!map || !window.AMap) {
    return
  }
  map.remove(markers)
  markers = []
  if (routeLine) {
    map.remove(routeLine)
    routeLine = null
  }

  if (props.origin) {
    markers.push(new window.AMap.Marker({
      position: [Number(props.origin.longitude), Number(props.origin.latitude)],
      title: props.origin.name,
      label: { content: props.origin.name, direction: 'top' }
    }))
  }
  if (props.currentLocation) {
    markers.push(new window.AMap.Marker({
      position: [
        Number(props.currentLocation.longitude),
        Number(props.currentLocation.latitude)
      ],
      title: '我的位置',
      label: { content: '我的位置', direction: 'top' },
      anchor: 'bottom-center'
    }))
  }
  if (props.driverLocation) {
    markers.push(new window.AMap.Marker({
      position: [
        Number(props.driverLocation.longitude),
        Number(props.driverLocation.latitude)
      ],
      title: `${props.driverLocation.driverName || '司机'}的车辆`,
      label: {
        content: `${props.driverLocation.driverName || '司机'} · ${props.driverLocation.vehiclePlate || '车辆'}`,
        direction: 'top'
      },
      anchor: 'bottom-center'
    }))
  }
  if (props.destination) {
    markers.push(new window.AMap.Marker({
      position: [Number(props.destination.longitude), Number(props.destination.latitude)],
      title: props.destination.name,
      label: { content: props.destination.name, direction: 'top' }
    }))
  }
  if (props.polyline?.length > 1) {
    routeLine = new window.AMap.Polyline({
      path: props.polyline.map((point) => [Number(point.longitude), Number(point.latitude)]),
      strokeColor: '#236b8e',
      strokeWeight: 6,
      strokeOpacity: 0.88,
      lineJoin: 'round'
    })
    map.add(routeLine)
  }
  if (markers.length) {
    map.add(markers)
    map.setFitView([...markers, routeLine].filter(Boolean), false, [50, 50, 50, 50])
  }
}

watch(
  () => [props.origin, props.destination, props.polyline, props.currentLocation, props.driverLocation],
  draw,
  { deep: true }
)

function locateMe() {
  if (map && props.currentLocation) {
    map.setZoomAndCenter(15, [
      Number(props.currentLocation.longitude),
      Number(props.currentLocation.latitude)
    ])
  }
}

onMounted(initialize)
onBeforeUnmount(() => {
  if (map) {
    map.destroy()
    map = null
  }
})
</script>

<template>
  <section class="map-stage" :class="{ 'amap-ready': enabled }" aria-label="行程地图">
    <div ref="container" class="amap-container" :class="{ 'is-hidden': !enabled }"></div>
    <template v-if="!enabled">
      <div class="map-grid"></div>
      <div class="map-road road-one"></div>
      <div class="map-road road-two"></div>
      <div class="map-point origin-point">
        <i></i><span>{{ origin?.name || '起点' }}</span>
      </div>
      <div class="map-point destination-point">
        <i></i><span>{{ destination?.name || '终点' }}</span>
      </div>
      <div class="route-line"></div>
      <span class="map-caption">{{ loadError ? 'MAP FALLBACK' : 'DEMO ROUTE' }} · 上海市</span>
    </template>
    <button v-if="enabled && currentLocation" class="locate-me-button" type="button" @click="locateMe">
      我的位置
    </button>
  </section>
</template>
