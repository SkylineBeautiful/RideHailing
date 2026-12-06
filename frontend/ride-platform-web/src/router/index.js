import { createRouter, createWebHistory } from 'vue-router'
import AdminView from '../views/AdminView.vue'
import AdminConfigView from '../views/AdminConfigView.vue'
import HomeView from '../views/HomeView.vue'
import LoginView from '../views/LoginView.vue'
import DriverView from '../views/DriverView.vue'
import DriverRegisterView from '../views/DriverRegisterView.vue'
import PassengerView from '../views/PassengerView.vue'
import RoleView from '../views/RoleView.vue'
import SharedTripView from '../views/SharedTripView.vue'
import { useAuthStore } from '../stores/auth'

const roleHome = {
  PASSENGER: '/passenger',
  DRIVER: '/driver',
  ADMIN: '/admin'
}

const routes = [
  {
    path: '/',
    name: 'home',
    component: HomeView,
    meta: { title: '项目总览' }
  },
  {
    path: '/passenger',
    name: 'passenger',
    component: PassengerView,
    meta: { title: '乘客端', requiresAuth: true, role: 'PASSENGER' }
  },
  {
    path: '/driver',
    name: 'driver',
    component: DriverView,
    meta: { title: '司机端', requiresAuth: true, role: 'DRIVER' }
  },
  {
    path: '/admin',
    name: 'admin',
    component: AdminView,
    meta: { title: '管理端', requiresAuth: true, role: 'ADMIN' }
  },
  {
    path: '/admin/config',
    name: 'admin-config',
    component: AdminConfigView,
    meta: { title: '运营配置', requiresAuth: true, role: 'ADMIN' }
  },
  {
    path: '/login',
    name: 'login',
    component: LoginView,
    meta: { title: '登录' }
  },
  {
    path: '/driver/register',
    name: 'driver-register',
    component: DriverRegisterView,
    meta: { title: '司机申请' }
  },
  {
    path: '/share/:shareCode',
    name: 'shared-trip',
    component: SharedTripView,
    meta: { title: '行程分享' }
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

router.beforeEach(async (to) => {
  const auth = useAuthStore()

  if (to.meta.requiresAuth) {
    if (!auth.token) {
      return { name: 'login', query: { redirect: to.fullPath } }
    }

    try {
      await auth.ensureUser()
    } catch {
      return { name: 'login', query: { redirect: to.fullPath } }
    }

    if (to.meta.role && !auth.hasRole(to.meta.role)) {
      const ownRole = auth.user?.roles?.find((role) => roleHome[role])
      return ownRole ? roleHome[ownRole] : '/'
    }
  }

  if (to.name === 'login' && auth.token && auth.user) {
    const ownRole = auth.user.roles?.find((role) => roleHome[role])
    return ownRole ? roleHome[ownRole] : '/'
  }

  return true
})

router.afterEach((to) => {
  document.title = `${to.meta.title || '工作台'} · 安心行`
})

export default router

