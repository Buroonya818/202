import test from 'node:test'
import assert from 'node:assert/strict'
import {
  formatInterviewSlot,
  formatInterviewSlotParts,
  splitReadableSlot
} from './studentInterviewSlots.js'

test('readable weekday slot keeps full weekday and time range', () => {
  assert.deepEqual(splitReadableSlot('Wednesday 15:00-15:30'), {
    date: 'Wednesday',
    time: '15:00-15:30'
  })
  assert.equal(formatInterviewSlot('Wednesday 15:00-15:30'), 'Wednesday 15:00-15:30')
})

test('date-time slot formats into complete date and time parts', () => {
  assert.deepEqual(formatInterviewSlotParts('2026-05-06 10:00:00'), {
    date: '06/05/2026',
    time: '10:00'
  })
})
