import test from 'node:test'
import assert from 'node:assert/strict'
import {
  candidateProfileBackRoute,
  candidateProfileRouteForMember
} from './teacherCandidateProfileNavigation.js'

test('workspace member candidate route preserves workspace return target', () => {
  assert.deepEqual(
    candidateProfileRouteForMember({
      applicationId: 42,
      projectCode: 'P-100'
    }),
    {
      name: 'teacher-application-candidate',
      params: { applicationId: '42' },
      query: {
        projectCode: 'P-100',
        returnTo: 'teacher-workspace-project'
      }
    }
  )
})

test('candidate profile back route returns to workspace project when requested', () => {
  assert.deepEqual(
    candidateProfileBackRoute(
      { query: { projectCode: 'P-100', returnTo: 'teacher-workspace-project' } },
      { projectCode: 'P-100' }
    ),
    {
      name: 'teacher-workspace-project',
      params: { projectCode: 'P-100' }
    }
  )
})

test('candidate profile back route defaults to applications project filter', () => {
  assert.deepEqual(
    candidateProfileBackRoute(
      { query: { projectCode: 'P-100' } },
      { projectCode: 'P-100' }
    ),
    {
      name: 'teacher-applications',
      query: { projectCode: 'P-100' }
    }
  )
})
