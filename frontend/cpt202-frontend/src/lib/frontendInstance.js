const INSTANCE_QUERY_KEY = 'instance'
const DEFAULT_INSTANCE_ID = 'default'

export function getFrontendInstanceId() {
  if (typeof window === 'undefined') {
    return DEFAULT_INSTANCE_ID
  }

  const params = new URLSearchParams(window.location.search)
  const instanceId = params.get(INSTANCE_QUERY_KEY)?.trim()
  return instanceId || DEFAULT_INSTANCE_ID
}

export function getScopedStorageKey(baseKey) {
  return `${baseKey}:${getFrontendInstanceId()}`
}
