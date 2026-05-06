export function shouldSyncProfileFormAfterDocumentMutation(profileForm, initialProfile) {
  return JSON.stringify(profileForm) === initialProfile
}

export function shouldDisableProfileSave({ saving = false } = {}) {
  return !!saving
}
