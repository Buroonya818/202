import test from 'node:test'
import assert from 'node:assert/strict'
import { ensureApiSuccess } from './result.js'

test('ensureApiSuccess returns payload data for successful backend Result', () => {
  const payload = ensureApiSuccess({
    data: {
      code: 200,
      message: 'ok',
      data: { value: 42 }
    }
  })

  assert.deepEqual(payload, { value: 42 })
})

test('ensureApiSuccess rejects backend Result failures even when HTTP status is 200', () => {
  assert.throws(
    () => ensureApiSuccess({
      data: {
        code: 403,
        message: 'You can only answer questions for your own projects',
        data: null
      }
    }),
    /You can only answer questions for your own projects/
  )
})
