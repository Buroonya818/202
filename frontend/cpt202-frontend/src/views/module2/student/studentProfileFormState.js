export function shouldSyncProfileFormAfterDocumentMutation(profileForm, initialProfile) {
  return JSON.stringify(profileForm) === initialProfile
}
