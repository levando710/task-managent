const messages = {
  EMAIL_ALREADY_REGISTERED: 'This email is already registered.',
  INVALID_CREDENTIALS: 'The email or password is incorrect.',
  DATABASE_UNAVAILABLE: 'The system is temporarily unavailable. Try again later.',
}

export function getAuthError(error) {
  const data = error.response?.data
  const fields = data?.details?.fields ?? {}

  return {
    message:
      messages[data?.code] ??
      (error.response
        ? 'We could not complete the request. Check your details and try again.'
        : 'We could not reach the server. Make sure the backend is running.'),
    fields,
  }
}
