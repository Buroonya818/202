import { ref } from 'vue'
import { defineStore } from 'pinia'

const TOKEN_KEY = 'user-token'
const USER_INFO_KEY = 'user-info'

function readStoredUserInfo() {
  const raw = localStorage.getItem(USER_INFO_KEY)

  if (!raw) {
    return {
      accountId: null,
      identity: '',
      username: ''
    }
  }

  try {
    return JSON.parse(raw)
  } catch {
    localStorage.removeItem(USER_INFO_KEY)
    return {
      accountId: null,
      identity: '',
      username: ''
    }
  }
}

export const useUserStore = defineStore('user', () => {
  const storedUser = readStoredUserInfo()

  const token = ref(localStorage.getItem(TOKEN_KEY) || '')
  const accountId = ref(storedUser.accountId)
  const identity = ref(storedUser.identity || '')
  const username = ref(storedUser.username || '')
  const isProfileComplete = ref(false)

  function persistUserInfo() {
    localStorage.setItem(
      USER_INFO_KEY,
      JSON.stringify({
        accountId: accountId.value,
        identity: identity.value,
        username: username.value
      })
    )
  }

  function setToken(value) {
    token.value = value || ''

    if (token.value) {
      localStorage.setItem(TOKEN_KEY, token.value)
      return
    }

    localStorage.removeItem(TOKEN_KEY)
  }

  function setIsProfileComplete(value) {
    isProfileComplete.value = !!value
  }

  function setUserInfo(info = {}) {
    accountId.value = info.accountId ?? null
    identity.value = info.identity ?? ''
    username.value = info.username ?? info.displayName ?? ''

    // 逻辑：检查关键字段是否已填写
    if (info.identity === 'STUDENT') {
      isProfileComplete.value = !!(info.name && info.department && info.major)
    } else if (info.identity === 'TEACHER') {
      isProfileComplete.value = !!(info.name && info.department)
    } else {
      isProfileComplete.value = true // ADMIN 默认完成
    }

    persistUserInfo()
  }

  function logout() {
    token.value = ''
    accountId.value = null
    identity.value = ''
    username.value = ''
    isProfileComplete.value = false
    localStorage.removeItem(TOKEN_KEY)
    localStorage.removeItem(USER_INFO_KEY)
  }

  return {
    token,
    accountId,
    identity,
    username,
    isProfileComplete,
    setToken,
    setUserInfo,
    setIsProfileComplete,
    logout
  }
})
