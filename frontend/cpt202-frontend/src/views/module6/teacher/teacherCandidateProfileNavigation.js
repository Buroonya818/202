export function candidateProfileRouteForMember(member) {
  if (!member?.applicationId) {
    return null
  }

  return {
    name: 'teacher-application-candidate',
    params: {
      applicationId: String(member.applicationId)
    },
    query: {
      ...(member.projectCode ? { projectCode: String(member.projectCode) } : {}),
      returnTo: 'teacher-workspace-project'
    }
  }
}

export function candidateProfileBackRoute(route, applicationItem = {}) {
  const queryProjectCode = route?.query?.projectCode
  const projectCode = queryProjectCode || applicationItem?.projectCode || ''

  if (route?.query?.returnTo === 'teacher-workspace-project' && projectCode) {
    return {
      name: 'teacher-workspace-project',
      params: {
        projectCode: String(projectCode)
      }
    }
  }

  return {
    name: 'teacher-applications',
    query: projectCode ? { projectCode: String(projectCode) } : {}
  }
}
