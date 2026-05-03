export function ensureApiSuccess(response) {
  const body = response?.data
  if (body && typeof body === 'object' && Object.hasOwn(body, 'code')) {
    if (body.code !== 200) {
      throw new Error(body.message || 'Request failed.')
    }
    return body.data
  }

  return body
}

export function apiErrorMessage(error, fallback) {
  return error?.response?.data?.message || error?.message || fallback
}
