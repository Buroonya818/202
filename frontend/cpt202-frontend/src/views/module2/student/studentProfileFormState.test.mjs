import test from 'node:test'
import assert from 'node:assert/strict'
import {
  shouldDisableProfileSave,
  shouldWarnBeforeLeavingProfile,
  shouldSyncProfileFormAfterDocumentMutation
} from './studentProfileFormState.js'

test('document refresh preserves unsaved profile edits', () => {
  const profileForm = {
    name: 'Unsaved Name',
    email: 'unsaved@example.com'
  }
  const initialProfile = JSON.stringify({
    name: 'Stored Name',
    email: 'stored@example.com'
  })

  assert.equal(shouldSyncProfileFormAfterDocumentMutation(profileForm, initialProfile), false)
})

test('document refresh may sync profile form when there are no unsaved edits', () => {
  const profileForm = {
    name: 'Stored Name',
    email: 'stored@example.com'
  }
  const initialProfile = JSON.stringify(profileForm)

  assert.equal(shouldSyncProfileFormAfterDocumentMutation(profileForm, initialProfile), true)
})

test('profile save remains clickable when field validation needs user feedback', () => {
  assert.equal(
    shouldDisableProfileSave({
      phoneInvalid: true,
      emailInvalid: true,
      addressInvalid: true
    }),
    false
  )
})

test('profile navigation warns when form has unsaved edits', () => {
  const storedProfile = {
    name: 'Stored Name',
    email: 'stored@example.com'
  }
  const profileForm = {
    name: 'Unsaved Name',
    email: 'stored@example.com'
  }

  assert.equal(
    shouldWarnBeforeLeavingProfile(profileForm, JSON.stringify(storedProfile)),
    true
  )
})

test('profile navigation does not warn after saved data becomes the baseline', () => {
  const profileForm = {
    name: 'Saved Name',
    email: 'saved@example.com'
  }

  assert.equal(
    shouldWarnBeforeLeavingProfile(profileForm, JSON.stringify(profileForm)),
    false
  )
})

test('profile navigation does not warn before the saved baseline is loaded', () => {
  const profileForm = {
    name: '',
    email: ''
  }

  assert.equal(
    shouldWarnBeforeLeavingProfile(profileForm, ''),
    false
  )
})
