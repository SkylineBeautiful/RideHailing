<script setup>
import { onMounted, reactive, ref } from 'vue'
import {
  auditAdminDriver,
  bindAdminVehicle,
  createAdminVehicle,
  getAdminCities,
  getAdminDrivers,
  getAdminPriceRules,
  getAdminVehicles,
  openAdminCity,
  searchGeoCities,
  updateAdminCityStatus,
  updateAdminPriceRule
} from '../api/http'

const cities = ref([])
const drivers = ref([])
const vehicles = ref([])
const priceRules = ref([])
const loading = ref(true)
const errorMessage = ref('')
const notice = ref('')
const savingRuleId = ref(null)
const geoKeyword = ref('')
const geoResults = ref([])
const geoSearching = ref(false)
const openingCity = ref(false)
const selectedGeoCity = ref(null)
const newCityPrice = reactive({
  baseFare: 13,
  includedKm: 3,
  pricePerKm: 2.6,
  pricePerMinute: 0.5
})
const driverVehicleChoice = reactive({})
const newVehicle = reactive({
  plateNo: '',
  model: '',
  color: '白色',
  seats: 5
})

function money(value) {
  return Number(value || 0).toFixed(2)
}

async function loadData() {
  loading.value = true
  errorMessage.value = ''
  try {
    const [cityResponse, driverResponse, vehicleResponse, ruleResponse] = await Promise.all([
      getAdminCities(),
      getAdminDrivers(),
      getAdminVehicles(),
      getAdminPriceRules()
    ])
    cities.value = cityResponse.data
    drivers.value = driverResponse.data
    vehicles.value = vehicleResponse.data
    priceRules.value = ruleResponse.data.map((item) => ({ ...item }))
    drivers.value.forEach((driver) => {
      driverVehicleChoice[driver.userId] ||= vehicles.value[0]?.id || ''
    })
  } catch (error) {
    errorMessage.value = error.message
  } finally {
    loading.value = false
  }
}

async function searchCity() {
  if (geoKeyword.value.trim().length < 2) {
    errorMessage.value = '请输入至少两个字的城市名称'
    return
  }
  geoSearching.value = true
  errorMessage.value = ''
  notice.value = ''
  try {
    const response = await searchGeoCities(geoKeyword.value.trim())
    geoResults.value = response.data
    selectedGeoCity.value = null
    if (!geoResults.value.length) {
      notice.value = '没有找到匹配的地级市，请尝试输入完整城市名'
    }
  } catch (error) {
    errorMessage.value = error.message
  } finally {
    geoSearching.value = false
  }
}

function selectGeoCity(city) {
  selectedGeoCity.value = city
}

async function openCity() {
  if (!selectedGeoCity.value) {
    errorMessage.value = '请先搜索并选择城市'
    return
  }
  openingCity.value = true
  errorMessage.value = ''
  notice.value = ''
  try {
    await openAdminCity({
      name: selectedGeoCity.value.name,
      code: selectedGeoCity.value.adcode,
      baseFare: Number(newCityPrice.baseFare),
      includedKm: Number(newCityPrice.includedKm),
      pricePerKm: Number(newCityPrice.pricePerKm),
      pricePerMinute: Number(newCityPrice.pricePerMinute)
    })
    notice.value = `${selectedGeoCity.value.name} 已开城`
    selectedGeoCity.value = null
    geoResults.value = []
    geoKeyword.value = ''
    await loadData()
  } catch (error) {
    errorMessage.value = error.message
  } finally {
    openingCity.value = false
  }
}

async function toggleCity(city) {
  errorMessage.value = ''
  notice.value = ''
  try {
    const nextStatus = city.status === 'ACTIVE' ? 'INACTIVE' : 'ACTIVE'
    await updateAdminCityStatus(city.id, nextStatus)
    notice.value = `${city.name} 已${nextStatus === 'ACTIVE' ? '启用' : '停用'}`
    await loadData()
  } catch (error) {
    errorMessage.value = error.message
  }
}

async function auditDriver(driver, auditStatus) {
  errorMessage.value = ''
  notice.value = ''
  try {
    await auditAdminDriver(driver.userId, auditStatus)
    notice.value = `${driver.displayName} 审核结果已更新`
    await loadData()
  } catch (error) {
    errorMessage.value = error.message
  }
}

async function bindVehicle(driver) {
  const vehicleId = Number(driverVehicleChoice[driver.userId])
  if (!vehicleId) {
    errorMessage.value = '请先创建车辆'
    return
  }
  errorMessage.value = ''
  notice.value = ''
  try {
    await bindAdminVehicle(driver.userId, vehicleId)
    notice.value = `${driver.displayName} 的车辆已更新`
    await loadData()
  } catch (error) {
    errorMessage.value = error.message
  }
}

async function addVehicle() {
  errorMessage.value = ''
  notice.value = ''
  try {
    await createAdminVehicle({
      ...newVehicle,
      seats: Number(newVehicle.seats)
    })
    Object.assign(newVehicle, { plateNo: '', model: '', color: '白色', seats: 5 })
    notice.value = '车辆已创建'
    await loadData()
  } catch (error) {
    errorMessage.value = error.message
  }
}

async function savePriceRule(rule) {
  savingRuleId.value = rule.id
  errorMessage.value = ''
  notice.value = ''
  try {
    await updateAdminPriceRule(rule.id, {
      baseFare: Number(rule.baseFare),
      includedKm: Number(rule.includedKm),
      pricePerKm: Number(rule.pricePerKm),
      pricePerMinute: Number(rule.pricePerMinute)
    })
    notice.value = `${rule.cityName} 价格规则已保存`
  } catch (error) {
    errorMessage.value = error.message
  } finally {
    savingRuleId.value = null
  }
}

onMounted(loadData)
</script>

<template>
  <section class="admin-config-page">
    <header class="config-header">
      <div>
        <p class="eyebrow dark">OPERATIONS · CONFIGURATION</p>
        <h1>运营配置</h1>
        <p>审核司机、管理车辆并维护城市计价规则。所有修改都会写入操作审计。</p>
      </div>
      <router-link to="/admin">← 返回订单运营</router-link>
    </header>

    <div v-if="errorMessage" class="ride-error">{{ errorMessage }}</div>
    <div v-if="notice" class="config-notice">{{ notice }}</div>
    <p v-if="loading" class="admin-loading">正在加载运营配置…</p>

    <template v-else>
      <section class="config-section city-opening-section">
        <div class="config-section-head">
          <div>
            <p class="eyebrow dark">CITY OPERATIONS</p>
            <h2>开城管理</h2>
          </div>
          <span class="config-subtle">全国城市可配置，只有已开城且有审核司机的城市可供乘客下单</span>
        </div>

        <div class="city-open-search">
          <input
            v-model.trim="geoKeyword"
            placeholder="搜索全国地级市，例如：杭州、成都、武汉"
            @keyup.enter="searchCity"
          />
          <button type="button" :disabled="geoSearching" @click="searchCity">
            {{ geoSearching ? '查询中…' : '搜索城市' }}
          </button>
        </div>

        <div v-if="geoResults.length" class="geo-city-results">
          <button
            v-for="city in geoResults"
            :key="city.adcode"
            type="button"
            :class="{ selected: selectedGeoCity?.adcode === city.adcode }"
            @click="selectGeoCity(city)"
          >
            <strong>{{ city.name }}</strong>
            <span>{{ city.province || '全国' }} · {{ city.adcode }}</span>
          </button>
        </div>

        <div v-if="selectedGeoCity" class="open-city-form">
          <div class="open-city-title">
            <strong>准备开通：{{ selectedGeoCity.name }}</strong>
            <span>行政区代码 {{ selectedGeoCity.adcode }}</span>
          </div>
          <div class="price-rule-fields">
            <label><span>起步价</span><input v-model.number="newCityPrice.baseFare" type="number" step="0.01" /></label>
            <label><span>包含公里</span><input v-model.number="newCityPrice.includedKm" type="number" step="0.1" /></label>
            <label><span>每公里</span><input v-model.number="newCityPrice.pricePerKm" type="number" step="0.01" /></label>
            <label><span>每分钟</span><input v-model.number="newCityPrice.pricePerMinute" type="number" step="0.01" /></label>
          </div>
          <button class="open-city-button" type="button" :disabled="openingCity" @click="openCity">
            {{ openingCity ? '开通中…' : '确认开通城市' }}
          </button>
        </div>

        <div class="city-coverage-list">
          <article v-for="city in cities" :key="city.id">
            <div>
              <strong>{{ city.name }}</strong>
              <span>{{ city.code }}</span>
            </div>
            <span :class="city.status.toLowerCase()">
              {{ city.status === 'ACTIVE'
                ? (city.driverCount > 0 ? '运营中' : '等待司机')
                : '已停用' }}
            </span>
            <small>{{ city.driverCount }} 名审核司机 · 起步 ¥{{ money(city.baseFare) }}</small>
            <button type="button" @click="toggleCity(city)">
              {{ city.status === 'ACTIVE' ? '停用' : '重新启用' }}
            </button>
          </article>
        </div>
      </section>

      <section class="config-section">
        <div class="config-section-head">
          <div>
            <p class="eyebrow dark">DRIVER AUDIT</p>
            <h2>司机审核与车辆绑定</h2>
          </div>
        </div>

        <div class="driver-config-list">
          <article v-for="driver in drivers" :key="driver.userId" class="driver-config-row">
            <div>
              <strong>{{ driver.displayName }}</strong>
              <span>{{ driver.maskedPhone }} · {{ driver.cityName }}</span>
            </div>
            <div class="driver-status-facts">
              <span :class="driver.auditStatus.toLowerCase()">{{ driver.auditStatus }}</span>
              <span>{{ driver.workStatus }}</span>
              <small>服务分 {{ driver.serviceScore }}</small>
            </div>
            <div class="driver-vehicle-control">
              <select v-model="driverVehicleChoice[driver.userId]">
                <option v-for="vehicle in vehicles" :key="vehicle.id" :value="vehicle.id">
                  {{ vehicle.plateNo }} · {{ vehicle.model }}
                </option>
              </select>
              <button type="button" @click="bindVehicle(driver)">绑定</button>
            </div>
            <div class="audit-actions">
              <button type="button" @click="auditDriver(driver, 'APPROVED')">通过</button>
              <button type="button" class="reject" @click="auditDriver(driver, 'REJECTED')">驳回</button>
            </div>
          </article>
        </div>
      </section>

      <div class="config-two-column">
        <section class="config-section">
          <div class="config-section-head">
            <div>
              <p class="eyebrow dark">VEHICLE FLEET</p>
              <h2>车辆管理</h2>
            </div>
          </div>

          <div class="vehicle-table">
            <div v-for="vehicle in vehicles" :key="vehicle.id">
              <strong>{{ vehicle.plateNo }}</strong>
              <span>{{ vehicle.model }} · {{ vehicle.color }} · {{ vehicle.seats }} 座</span>
              <small>{{ vehicle.status }}</small>
            </div>
          </div>

          <form class="vehicle-form" @submit.prevent="addVehicle">
            <h3>新增车辆</h3>
            <div>
              <input v-model.trim="newVehicle.plateNo" placeholder="车牌号" required />
              <input v-model.trim="newVehicle.model" placeholder="车型" required />
              <input v-model.trim="newVehicle.color" placeholder="颜色" required />
              <input v-model.number="newVehicle.seats" type="number" min="2" max="8" required />
            </div>
            <button type="submit">创建车辆</button>
          </form>
        </section>

        <section class="config-section">
          <div class="config-section-head">
            <div>
              <p class="eyebrow dark">PRICE POLICY</p>
              <h2>城市价格规则</h2>
            </div>
          </div>

          <article v-for="rule in priceRules" :key="rule.id" class="price-rule-card">
            <div class="price-rule-title">
              <strong>{{ rule.cityName }}</strong>
              <span>规则 #{{ rule.id }}</span>
            </div>
            <div class="price-rule-fields">
              <label>
                <span>起步价</span>
                <input v-model.number="rule.baseFare" type="number" min="0.01" step="0.01" />
              </label>
              <label>
                <span>包含公里</span>
                <input v-model.number="rule.includedKm" type="number" min="0" step="0.1" />
              </label>
              <label>
                <span>每公里</span>
                <input v-model.number="rule.pricePerKm" type="number" min="0.01" step="0.01" />
              </label>
              <label>
                <span>每分钟</span>
                <input v-model.number="rule.pricePerMinute" type="number" min="0" step="0.01" />
              </label>
            </div>
            <div class="price-preview">
              当前预估：起步 ¥{{ money(rule.baseFare) }}，超出 {{ rule.includedKm }} 公里后
              ¥{{ money(rule.pricePerKm) }}/公里
            </div>
            <button
              type="button"
              :disabled="savingRuleId === rule.id"
              @click="savePriceRule(rule)"
            >
              {{ savingRuleId === rule.id ? '保存中…' : '保存价格规则' }}
            </button>
          </article>
        </section>
      </div>
    </template>
  </section>
</template>

