const formatter = new Intl.DateTimeFormat(undefined, {
  dateStyle: 'medium',
  timeStyle: 'short',
})

export function formatCommentDate(value) {
  return formatter.format(new Date(value))
}
