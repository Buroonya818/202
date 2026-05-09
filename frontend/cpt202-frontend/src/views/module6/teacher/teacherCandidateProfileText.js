export function normalizeProfileText(value) {
  return typeof value === 'string' ? value.trim() : ''
}

export function candidateSelfIntroduction(application) {
  return normalizeProfileText(application?.student?.profileSummary) || 'No self introduction available.'
}

export function candidateApplicationMotivation(application) {
  return normalizeProfileText(application?.coverLetter) || 'No motivation submitted.'
}
