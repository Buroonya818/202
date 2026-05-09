import test from 'node:test'
import assert from 'node:assert/strict'
import {
  candidateApplicationMotivation,
  candidateSelfIntroduction
} from './teacherCandidateProfileText.js'

test('candidate self introduction reads the student profile summary', () => {
  const application = {
    coverLetter: 'Application motivation',
    student: {
      profileSummary: 'Profile self introduction'
    }
  }

  assert.equal(candidateSelfIntroduction(application), 'Profile self introduction')
})

test('candidate self introduction does not fall back to application motivation', () => {
  const application = {
    coverLetter: 'Application motivation',
    student: {}
  }

  assert.equal(candidateSelfIntroduction(application), 'No self introduction available.')
})

test('candidate application motivation reads the application cover letter', () => {
  const application = {
    coverLetter: 'Application motivation',
    student: {
      profileSummary: 'Profile self introduction'
    }
  }

  assert.equal(candidateApplicationMotivation(application), 'Application motivation')
})
