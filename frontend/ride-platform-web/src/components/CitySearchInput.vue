<script setup>
import { ref, watch } from 'vue'
import { getCities } from '../api/http'

const props = defineProps({
  modelName: {
    type: String,
    default: ''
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
  timer = window.setTimeout(runSearch, 250)
}

async function runSearch() {
  loading.value = true
  try {
    const response = await getCities(query.value.trim())
    results.value = response.data
  } catch {
    results.value = []
  } finally {
    loading.value = false
  }
}

function choose(city) {
  query.value = city.name
  open.value = false
  results.value = []
  emit('select', city)
}
</script>

<template>
  <label class="city-search-input">
    <span>服务城市</span>
    <input
      v-model="query"
      placeholder="输入已开通城市"
      autocomplete="off"
      @input="scheduleSearch"
      @focus="scheduleSearch"
    />
    <div v-if="open" class="city-search-results">
      <p v-if="loading">正在查询已开通城市…</p>
      <button
        v-for="city in results"
        v-else
        :key="city.id"
        type="button"
        @click="choose(city)"
      >
        {{ city.name }}
      </button>
      <p v-if="!loading && !results.length">该城市暂未开通或暂无接单司机</p>
    </div>
  </label>
</template>

