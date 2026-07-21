export function getUserFromToken(token) {
  try {
    // Payload JWT dùng Base64URL nên cần được chuẩn hóa trước khi giải mã trên trình duyệt.
    const payload = token.split('.')[1]
    const normalized = payload.replace(/-/g, '+').replace(/_/g, '/')
    const decoded = JSON.parse(atob(normalized))
    return { id: decoded.sub }
  } catch {
    return null
  }
}
