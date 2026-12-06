import { computed, ref } from 'vue'
import { defineStore } from 'pinia'
import { getCurrentUser, login as loginRequest, TOKEN_KEY } from '../api/http'

const USER_KEY = 'ride_platform_user'

function readStoredUser() {
  try {
    const value = localStorage.getItem(USER_KEY)
    return value ? JSON.parse(value) : null
  } catch {
    localStorage.removeItem(USER_KEY)
    return null
  }
}

export const useAuthStore = defineStore('auth', () => {
  const token = ref(localStorage.getItem(TOKEN_KEY) || '')
  const user = ref(readStoredUser())
  const isAuthenticated = computed(() => Boolean(token.value && user.value))

  function persist(nextToken, nextUser) {
    token.value = nextToken || ''
    user.value = nextUser || null

    if (token.value) {
      localStorage.setItem(TOKEN_KEY, token.value)
    } else {
      localStorage.removeItem(TOKEN_KEY)
    }

    if (user.value) {
      localStorage.setItem(USER_KEY, JSON.stringify(user.value))
    } else {
      localStorage.removeItem(USER_KEY)
    }
  }

  async function login(credentials) {
    const response = await loginRequest(credentials)
    persist(response.data.token, response.data.user)
    return response.data.user
  }

  async function ensureUser() {
    if (!token.value) {
      return null
    }

    try {
      const response = await getCurrentUser()
      persist(token.value, response.data)
      return user.value
    } catch (error) {
      logout()
      throw error
    }
  }

  function hasRole(roleCode) {
    return Boolean(user.value?.roles?.includes(roleCode))
  }

  function logout() {
    persist('', null)
  }

  return {
    token,
    user,
    isAuthenticated,
    login,
    ensureUser,
    hasRole,
    logout
  }
})

