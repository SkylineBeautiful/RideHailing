<script setup>
import { ref, watch } from 'vue'
import { searchMapPlaces } from '../api/http'

const props = defineProps({
  modelName: {
    type: String,
    default: ''
  },
  cityName: {
    type: String,
    default: '上海市'
  },
  placeholder: {
    type: String,
    default: '搜索地点'
  }
})

const emit = defineEmits(['select'])
const query = ref(props.modelName)
const results = ref([])
const loading = ref(false)
const open = ref(false)
let timer = null

watch(
  () => props.modelName,
  (value) => {
    query.value = value || ''
  }
)

function scheduleSearch() {
  open.value = true
  window.clearTimeout(timer)
  if (query.value.trim().length < 2) {
    results.value = []
    return
  }
  timer = window.setTimeout(runSearch, 350)
}

async function runSearch() {
  loading.value = true
  try {
    const response = await searchMapPlaces(query.value.trim(), props.cityName)
    results.value = response.data
  } catch {
    results.value = []
  } finally {
    loading.value = false
  }
}

function choose(place) {
  query.value = place.name
  results.value = []
  open.value = false
  emit('select', place)
}
</script>

<template>
  <label class="place-search-input">
    <span>地点</span>
    <input
      v-model="query"
      :placeholder="placeholder"
      autocomplete="off"
      @input="scheduleSearch"
      @focus="open = true"
    />
    <div v-if="open && (loading || results.length)" class="place-search-results">
      <p v-if="loading">正在搜索…</p>
      <button
        v-for="place in results"
        v-else
        :key="place.id"
        type="button"
        @click="choose(place)"
      >
        <strong>{{ place.name }}</strong>
        <small>{{ place.address || '暂无详细地址' }}</small>
      </button>
    </div>
  </label>
</template>

