const PHASE_TEXT_MAP = {
  SUBMITTED: 'Submitted',
  INTERVIEW_INVITED: 'Interview Invited',
  INTERVIEW_CONFIRMED: 'Interview Confirmed',
  INTERVIEW_DECLINED: 'Interview Declined',
  OFFER_SENT: 'Offer Sent',
  ACCEPTED: 'Accepted',
  REJECTED: 'Rejected',
  WITHDRAWN: 'Withdrawn'
}

const PHASE_CLASS_MAP = {
  SUBMITTED: 'pending',
  INTERVIEW_INVITED: 'pending',
  INTERVIEW_CONFIRMED: 'pending',
  INTERVIEW_DECLINED: 'pending',
  OFFER_SENT: 'provisional',
  ACCEPTED: 'accepted',
  REJECTED: 'rejected',
  WITHDRAWN: 'withdrawn'
}

const WITHDRAWN_DISPLAY_TEXT_MAP = {
  STUDENT_WITHDRAWN: '已撤回 / Withdrawn by student',
  WITHDRAWN_BY_SECOND_ROUND_OPEN: '征集志愿开放，普通申请已关闭 / Closed for second round',
  WITHDRAWN_AFTER_APPROVED_EXIT: '已退出项目 / Exited after approved request'
}

const WITHDRAWN_DISPLAY_DESCRIPTION_MAP = {
  STUDENT_WITHDRAWN: 'You withdrew this application before it reached a final decision.',
  WITHDRAWN_BY_SECOND_ROUND_OPEN: 'The normal-round application was closed when 征集志愿 opened.',
  WITHDRAWN_AFTER_APPROVED_EXIT: 'Your approved project exit changed the accepted application to withdrawn.'
}

export function deriveApplicationPhase(application) {
  if (!application || typeof application !== 'object') return null
  if (application?.phase) return application.phase

  const status = application?.status
  if (status === 'WITHDRAWN') return 'WITHDRAWN'
  if (status === 'REJECTED') return 'REJECTED'
  if (status === 'ACCEPTED') return 'ACCEPTED'
  if (status === 'PROVISIONAL_ACCEPTED') return 'OFFER_SENT'
  if (status !== 'PENDING') return status || null

  if (application?.secondRoundApplication) return 'SUBMITTED'

  const interviewSlots = application?.interviewSlots || []
  if (!interviewSlots.length) return 'SUBMITTED'
  if (application?.interviewAccepted === true) return 'INTERVIEW_CONFIRMED'
  if (application?.interviewAccepted === false) return 'INTERVIEW_DECLINED'
  return 'INTERVIEW_INVITED'
}

export function applicationPhaseText(phase) {
  return PHASE_TEXT_MAP[phase] || phase || 'Unknown'
}

export function applicationPhaseClass(phase) {
  return PHASE_CLASS_MAP[phase] || 'pending'
}

export function withdrawnDisplayText(applicationOrType) {
  const displayType = typeof applicationOrType === 'string'
    ? applicationOrType
    : applicationOrType?.withdrawnDisplayType
  return WITHDRAWN_DISPLAY_TEXT_MAP[displayType] || PHASE_TEXT_MAP.WITHDRAWN
}

export function withdrawnDisplayDescription(applicationOrType) {
  const displayType = typeof applicationOrType === 'string'
    ? applicationOrType
    : applicationOrType?.withdrawnDisplayType
  return WITHDRAWN_DISPLAY_DESCRIPTION_MAP[displayType] || 'This application has been withdrawn.'
}

export function applicationDisplayText(application) {
  const phase = deriveApplicationPhase(application)
  if (phase === 'WITHDRAWN') return withdrawnDisplayText(application)
  return applicationPhaseText(phase)
}

export function canWithdrawApplication(application) {
  const phase = deriveApplicationPhase(application)
  return application?.status === 'PENDING' && ['SUBMITTED', 'INTERVIEW_INVITED', 'INTERVIEW_CONFIRMED', 'INTERVIEW_DECLINED'].includes(phase)
}

export function canRespondInterviewInvitation(application) {
  return deriveApplicationPhase(application) === 'INTERVIEW_INVITED'
}

export function createStudentFlowHelpers(sourceRef) {
  function text(value) {
    if (typeof value !== 'string') return value || ''
    return value.replace(/\\u([0-9a-fA-F]{4})/g, (_, hex) => String.fromCharCode(parseInt(hex, 16)))
  }

  function displayList(values) {
    return (values || []).map((item) => text(item)).filter(Boolean)
  }

  function teacherLine(teacher = {}) {
    return [text(teacher.name), text(teacher.department)].filter(Boolean).join(' / ')
  }

  function parseDateValue(value) {
    if (!value) return null
    if (value instanceof Date) return value
    const parsed = new Date(String(value).replace(' ', 'T'))
    return Number.isNaN(parsed.getTime()) ? null : parsed
  }

  function formatDateTime(value) {
    const parsed = parseDateValue(value)
    if (!parsed) return '-'

    const year = parsed.getFullYear()
    const month = String(parsed.getMonth() + 1).padStart(2, '0')
    const day = String(parsed.getDate()).padStart(2, '0')
    const hours = String(parsed.getHours()).padStart(2, '0')
    const minutes = String(parsed.getMinutes()).padStart(2, '0')
    return `${day}/${month}/${year} ${hours}:${minutes}`
  }

  function formatDate(value) {
    const parsed = parseDateValue(value)
    if (!parsed) return '-'
    const year = parsed.getFullYear()
    const month = String(parsed.getMonth() + 1).padStart(2, '0')
    const day = String(parsed.getDate()).padStart(2, '0')
    return `${year}-${month}-${day}`
  }

  function statusText(status) {
    const map = {
      PENDING: 'Pending',
      PROVISIONAL_ACCEPTED: 'Provisional Offer',
      ACCEPTED: 'Accepted',
      REJECTED: 'Rejected',
      WITHDRAWN: 'Withdrawn'
    }
    return map[status] || status || 'Unknown'
  }

  function statusClass(status) {
    if (status === 'PENDING') return 'pending'
    if (status === 'PROVISIONAL_ACCEPTED') return 'provisional'
    if (status === 'ACCEPTED') return 'accepted'
    if (status === 'REJECTED') return 'rejected'
    if (status === 'WITHDRAWN') return 'withdrawn'
    return 'pending'
  }

  function roleText(role) {
    return role === 'GROUP_LEADER' ? 'Group Leader' : 'Member'
  }

  function applicationPhase(application) {
    return deriveApplicationPhase(application)
  }

  function phaseText(phase) {
    return applicationPhaseText(phase)
  }

  function displayApplicationText(application) {
    return applicationDisplayText(application)
  }

  function withdrawnText(applicationOrType) {
    return withdrawnDisplayText(applicationOrType)
  }

  function withdrawnDescription(applicationOrType) {
    return withdrawnDisplayDescription(applicationOrType)
  }

  function phaseClass(phase) {
    return applicationPhaseClass(phase)
  }

  function canWithdraw(application) {
    return canWithdrawApplication(application)
  }

  function canRespondInterview(application) {
    return canRespondInterviewInvitation(application)
  }

  function completionPercent(student = sourceRef.value.student || {}) {
    const requiredFields = [
      student.name,
      student.studentNo,
      student.department,
      student.major,
      student.grade
    ]
    const completeCount = requiredFields.filter((item) => (typeof item === 'string' ? item.trim() : !!item)).length
    return Math.round((completeCount / 5) * 100)
  }

  function fullProfileCompletionPercent(student = sourceRef.value.student || {}) {
    const requiredFields = [
      student.name,
      student.studentNo,
      student.department,
      student.major,
      student.grade,
      student.email,
      student.phone
    ]
    const completeCount = requiredFields.filter((item) => (typeof item === 'string' ? item.trim() : !!item)).length
    return Math.round((completeCount / requiredFields.length) * 100)
  }

  function isProfileReady(student = sourceRef.value.student || {}) {
    return completionPercent(student) === 100
  }

  function isSecondRoundMode() {
    return !!sourceRef.value.summary?.secondRoundMode
  }

  function phaseLabel() {
    return sourceRef.value.summary?.phaseLabel || 'NORMAL'
  }

  function isSlided() {
    return !!sourceRef.value.summary?.slided
  }

  function hasAcceptedOffer() {
    return !!sourceRef.value.summary?.hasAcceptedOffer
  }

  function applicationSlotLimit() {
    return Number(sourceRef.value.summary?.applicationSlotLimit || 0)
  }

  function remainingSlots() {
    return Number(sourceRef.value.summary?.remainingSlots || 0)
  }

  function canSubmitNewApplication() {
    return !hasAcceptedOffer() && remainingSlots() > 0
  }

  return {
    text,
    displayList,
    teacherLine,
    parseDateValue,
    formatDateTime,
    formatDate,
    statusText,
    statusClass,
    applicationPhase,
    phaseText,
    applicationDisplayText: displayApplicationText,
    withdrawnDisplayText: withdrawnText,
    withdrawnDisplayDescription: withdrawnDescription,
    phaseClass,
    roleText,
    canWithdraw,
    canRespondInterview,
    completionPercent,
    fullProfileCompletionPercent,
    isProfileReady,
    isSecondRoundMode,
    phaseLabel,
    isSlided,
    hasAcceptedOffer,
    applicationSlotLimit,
    remainingSlots,
    canSubmitNewApplication
  }
}
