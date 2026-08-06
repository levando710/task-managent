export function getMemberError(error) {
  const data = error.response?.data
  return error.response
    ? (data?.message ?? 'The member request could not be completed.')
    : 'The server could not be reached. Make sure the backend is running.'
}
