export function shouldSyncProfileFormAfterDocumentMutation(profileForm, initialProfile) {
  return JSON.stringify(profileForm) === initialProfile
}

export function shouldDisableProfileSave({ saving = false } = {}) {
  return !!saving
}

export function shouldWarnBeforeLeavingProfile(profileForm, initialProfile) {
  if (!initialProfile) return false
  return JSON.stringify(profileForm) !== initialProfile
}
