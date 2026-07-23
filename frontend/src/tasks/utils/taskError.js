export function getTaskError(error) {
  const response = error.response?.data
  return {
    message: response?.message ?? 'The task request could not be completed.',
    fields: response?.details?.fields ?? {},
  }
}
