import ReactMarkdown from 'react-markdown'
import remarkGfm from 'remark-gfm'

const compactElements = ['p', 'strong', 'em', 'del', 'code', 'br']

export default function MarkdownRenderer({ source, compact }) {
  return (
    <ReactMarkdown
      remarkPlugins={[remarkGfm]}
      skipHtml
      disallowedElements={compact ? undefined : ['img']}
      allowedElements={compact ? compactElements : undefined}
      unwrapDisallowed
    >
      {source}
    </ReactMarkdown>
  )
}
