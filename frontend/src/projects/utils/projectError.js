export function getProjectError(error) {
  const data = error.response?.data

  return {
    message: error.response
      ? (data?.message ?? 'The project request could not be completed.')
      : 'The server could not be reached. Make sure the backend is running.',
    fields: data?.details?.fields ?? {},
  }
}
