import { ref } from 'vue'
import { defineStore } from 'pinia'

const TOKEN_KEY = 'user-token'
const USER_INFO_KEY = 'user-info'

function getDefaultUserInfo() {
  return {
    accountId: null,
    identity: '',
    username: '',
    isProfileComplete: false,
    preferredLanguage: 'ENGLISH',
    avatarUrl: '',
    name: ''
  }
}

function readStoredUserInfo() {
  const raw = localStorage.getItem(USER_INFO_KEY)

  if (!raw) {
    return getDefaultUserInfo()
  }

  try {
    return JSON.parse(raw)
  } catch {
    localStorage.removeItem(USER_INFO_KEY)
    return getDefaultUserInfo()
  }
}

function checkStudentProfileComplete(info = {}) {
  return !!(info.name && info.studentNo && info.department && info.major && info.grade)
}

export const useUserStore = defineStore('user', () => {
  const storedUser = readStoredUserInfo()

  const token = ref(localStorage.getItem(TOKEN_KEY) || '')
  const accountId = ref(storedUser.accountId)
  const identity = ref(storedUser.identity || '')
  const username = ref(storedUser.username || '')
  const name = ref(storedUser.name || '')
  const avatarUrl = ref(storedUser.avatarUrl || '')
  const isProfileComplete = ref(!!storedUser.isProfileComplete)
  const preferredLanguage = ref(storedUser.preferredLanguage || 'ENGLISH')

  function persistUserInfo() {
    localStorage.setItem(
      USER_INFO_KEY,
      JSON.stringify({
        accountId: accountId.value,
        identity: identity.value,
        username: username.value,
        name: name.value,
        avatarUrl: avatarUrl.value,
        isProfileComplete: isProfileComplete.value,
        preferredLanguage: preferredLanguage.value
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
    persistUserInfo()
  }

  function setUserInfo(info = {}) {
    if (info.accountId !== undefined) accountId.value = info.accountId
    if (info.identity !== undefined) identity.value = info.identity
    if (info.username !== undefined) username.value = info.username
    else if (info.displayName !== undefined && !username.value) username.value = info.displayName

    if (info.name !== undefined) name.value = info.name
    else if (info.displayName !== undefined) name.value = info.displayName

    if (info.avatarUrl !== undefined) avatarUrl.value = info.avatarUrl
    if (info.preferredLanguage !== undefined) preferredLanguage.value = info.preferredLanguage

    const currentInfo = {
      name: name.value,
      identity: identity.value,
      studentNo: info.studentNo ?? storedUser.studentNo,
      department: info.department ?? storedUser.department,
      major: info.major ?? storedUser.major,
      grade: info.grade ?? storedUser.grade
    }

    if (identity.value === 'STUDENT') {
      isProfileComplete.value = checkStudentProfileComplete({ ...info, ...currentInfo })
    } else if (identity.value === 'TEACHER') {
      isProfileComplete.value = !!(name.value && (info.department || storedUser.department))
    } else {
      isProfileComplete.value = true
    }

    persistUserInfo()
  }

  function logout() {
    token.value = ''
    accountId.value = null
    identity.value = ''
    username.value = ''
    name.value = ''
    avatarUrl.value = ''
    isProfileComplete.value = false
    preferredLanguage.value = 'ENGLISH'
    localStorage.removeItem(TOKEN_KEY)
    localStorage.removeItem(USER_INFO_KEY)
  }

  return {
    token,
    accountId,
    identity,
    username,
    name,
    avatarUrl,
    isProfileComplete,
    preferredLanguage,
    setToken,
    setUserInfo,
    setIsProfileComplete,
    logout
  }
})
