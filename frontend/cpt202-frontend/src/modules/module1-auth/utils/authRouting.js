export const identityRouteMap = {
  STUDENT: '/student',
  TEACHER: '/teacher',
  ADMIN: '/admin'
}

export function resolveIdentityRoute(identity) {
  return identityRouteMap[identity] || ''
}
