import axios from 'axios'

const TOKEN_KEY = 'ride_platform_token'

const http = axios.create({
  baseURL: '/api',
  timeout: 8000
})

http.interceptors.request.use((config) => {
  const token = localStorage.getItem(TOKEN_KEY)
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

http.interceptors.response.use(
  (response) => response.data,
  (error) => {
    if (error.response?.status === 401) {
      localStorage.removeItem(TOKEN_KEY)
      localStorage.removeItem('ride_platform_user')
    }
    const message = error.response?.data?.message || '无法连接后端服务'
    return Promise.reject(new Error(message))
  }
)

export function getSystemHealth() {
  return http.get('/system/health')
}

export function login(payload) {
  return http.post('/auth/login', payload)
}

export function getCurrentUser() {
  return http.get('/auth/me')
}

export function getDriverRegistrationCities() {
  return http.get('/auth/register/cities')
}

export function registerDriver(payload) {
  return http.post('/auth/register/driver', payload)
}

export function getRoleWorkspace(roleCode) {
  const path = {
    PASSENGER: '/passenger/workspace',
    DRIVER: '/driver/workspace',
    ADMIN: '/admin/workspace'
  }[roleCode]

  if (!path) {
    return Promise.reject(new Error('未知角色'))
  }
  return http.get(path)
}

export function getCities(keywords = '') {
  return http.get('/passenger/cities', { params: { keywords } })
}

export function getLocations(cityId) {
  return http.get('/passenger/locations', { params: { cityId } })
}

export function getMapClientConfig() {
  return http.get('/system/client-config')
}

export function searchMapPlaces(keywords, city = '上海市') {
  return http.get('/passenger/map/places', {
    params: { keywords, city }
  })
}

export function detectCurrentCity(longitude, latitude) {
  return http.get('/passenger/map/current-city', {
    params: { longitude, latitude }
  })
}

export function detectCurrentCityByIp() {
  return http.get('/passenger/map/current-city-by-ip')
}

export function getNearbyPlaces(longitude, latitude) {
  return http.get('/passenger/map/nearby', {
    params: { longitude, latitude }
  })
}

export function getOrderQuote(payload) {
  return http.post('/passenger/orders/quote', payload)
}

export function createRideOrder(payload) {
  return http.post('/passenger/orders', payload)
}

export function getRecentOrders() {
  return http.get('/passenger/orders/recent')
}

export function getPassengerDispatchExplanation(orderId) {
  return http.get(`/passenger/orders/${orderId}/dispatch-explanation`)
}

export function getPassengerOrderTimeline(orderId) {
  return http.get(`/passenger/orders/${orderId}/timeline`)
}

export function getPassengerDriverLocation(orderId) {
  return http.get(`/passenger/orders/${orderId}/driver-location`)
}

export function getPassengerOrderRoute(orderId, phase = 'TRIP') {
  return http.get(`/passenger/orders/${orderId}/route`, { params: { phase } })
}

export function ratePassengerOrder(orderId, payload) {
  return http.post(`/passenger/orders/${orderId}/rating`, payload)
}

export function getSavedPlaces() {
  return http.get('/passenger/saved-places')
}

export function savePassengerPlace(payload) {
  return http.post('/passenger/saved-places', payload)
}

export function deletePassengerPlace(id) {
  return http.delete(`/passenger/saved-places/${id}`)
}

export function payRideOrder(orderId) {
  return http.post(`/passenger/orders/${orderId}/pay`, { paymentMethod: 'SIMULATED' })
}

export function createTripShare(orderId) {
  return http.post(`/passenger/orders/${orderId}/share`)
}

export function cancelRideOrder(orderId) {
  return http.post(`/passenger/orders/${orderId}/cancel`, {
    reason: '乘客主动取消行程'
  })
}

export function getSharedTrip(shareCode) {
  return http.get(`/public/trips/${shareCode}`)
}

export function getDriverWorkspace() {
  return http.get('/driver/workspace')
}

export function getDriverOrderRoute(orderId, phase = 'TRIP') {
  return http.get(`/driver/orders/${orderId}/route`, { params: { phase } })
}

export function setDriverWorkStatus(workStatus) {
  return http.put('/driver/work-status', { workStatus })
}

export function reportDriverLocation(latitude, longitude) {
  return http.put('/driver/location', { latitude, longitude })
}

export function getDriverCities() {
  return http.get('/driver/cities')
}

export function setDriverCity(cityId) {
  return http.put('/driver/city', { cityId })
}

export function getPendingDriverOrders() {
  return http.get('/driver/orders/pending')
}

export function acceptDriverOrder(orderId) {
  return http.post(`/driver/orders/${orderId}/accept`)
}

export function getCurrentDriverOrder() {
  return http.get('/driver/orders/current')
}

export function advanceDriverOrder(orderId, action) {
  return http.put(`/driver/orders/${orderId}/status`, { action })
}

export function reportDriverSafetyEvent(orderId) {
  return http.post(`/driver/orders/${orderId}/safety-events`, {
    eventType: 'LONG_STOP',
    description: '演示模式：车辆在非终点区域持续停留超过 10 分钟'
  })
}

export function getAdminOverview() {
  return http.get('/admin/overview')
}

export function getAdminOrders(status = 'ALL') {
  return http.get('/admin/orders', { params: { status } })
}

export function getAdminOrderDetail(orderId) {
  return http.get(`/admin/orders/${orderId}`)
}

export function exportAdminOrders() {
  return http.get('/admin/orders/export', { responseType: 'blob' })
}

export function resolveAdminSafetyEvent(eventId) {
  return http.put(`/admin/safety-events/${eventId}/resolve`, {
    status: 'RESOLVED',
    resolution: '管理员已联系司乘双方，确认人员安全，行程继续'
  })
}

export function refundAdminOrder(orderId) {
  return http.post(`/admin/orders/${orderId}/refund`, {
    reason: '运营复核：服务异常，执行全额模拟退款'
  })
}

export function getAdminDrivers() {
  return http.get('/admin/drivers')
}

export function auditAdminDriver(userId, auditStatus) {
  return http.put(`/admin/drivers/${userId}/audit`, {
    auditStatus,
    reason: auditStatus === 'APPROVED' ? '资质材料审核通过' : '资质材料不符合平台要求'
  })
}

export function getAdminVehicles() {
  return http.get('/admin/vehicles')
}

export function createAdminVehicle(payload) {
  return http.post('/admin/vehicles', payload)
}

export function bindAdminVehicle(userId, vehicleId) {
  return http.put(`/admin/drivers/${userId}/vehicle`, { vehicleId })
}

export function getAdminPriceRules() {
  return http.get('/admin/price-rules')
}

export function updateAdminPriceRule(ruleId, payload) {
  return http.put(`/admin/price-rules/${ruleId}`, payload)
}

export function getAdminCities() {
  return http.get('/admin/cities')
}

export function searchGeoCities(keywords) {
  return http.get('/admin/geo/cities', { params: { keywords } })
}

export function openAdminCity(payload) {
  return http.post('/admin/cities', payload)
}

export function updateAdminCityStatus(cityId, status) {
  return http.put(`/admin/cities/${cityId}/status`, { status })
}

export { TOKEN_KEY }
export default http

