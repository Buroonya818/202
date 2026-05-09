export function parseDateValue(value) {
  if (!value) return null
  if (value instanceof Date) return value
  const parsed = new Date(String(value).replace(' ', 'T'))
  return Number.isNaN(parsed.getTime()) ? null : parsed
}

export function splitReadableSlot(value) {
  const slot = String(value || '').trim()
  const match = slot.match(/^(Monday|Tuesday|Wednesday|Thursday|Friday|Saturday|Sunday)\s+(.+)$/i)
  if (!match) return null
  return {
    date: match[1],
    time: match[2]
  }
}

export function formatInterviewSlotParts(value) {
  const readableSlot = splitReadableSlot(value)
  if (readableSlot) return readableSlot

  const parsed = parseDateValue(value)
  if (!parsed) {
    const fallback = String(value || '').trim()
    return {
      date: fallback || '-',
      time: ''
    }
  }

  const year = parsed.getFullYear()
  const month = String(parsed.getMonth() + 1).padStart(2, '0')
  const day = String(parsed.getDate()).padStart(2, '0')
  const hours = String(parsed.getHours()).padStart(2, '0')
  const minutes = String(parsed.getMinutes()).padStart(2, '0')
  return {
    date: `${day}/${month}/${year}`,
    time: `${hours}:${minutes}`
  }
}

export function formatInterviewSlot(value) {
  const parts = formatInterviewSlotParts(value)
  return [parts.date, parts.time].filter(Boolean).join(' ') || '-'
}
