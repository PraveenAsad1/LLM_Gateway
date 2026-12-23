import { useState, useRef, useEffect } from 'react'

export default function LiveChat({ apiKey }) {
  const [messages, setMessages] = useState([
    {
      role: 'system',
      content: 'Connected to LLM Gateway. Send a prompt to test routing, failover, and cost tracking.'
    }
  ])
  const [prompt, setPrompt] = useState('')
  const [model, setModel] = useState('qwen/qwen3.8-27b')
  const [sending, setSending] = useState(false)
  const bottomRef = useRef(null)

  useEffect(() => {
    bottomRef.current?.scrollIntoView({ behavior: 'smooth' })
  }, [messages])

  const handleSubmit = async (e) => {
    e.preventDefault()
    const trimmed = prompt.trim()
    if (!trimmed || sending) return

    setMessages((prev) => [...prev, { role: 'user', content: trimmed }])
    setPrompt('')
    setSending(true)

    try {
      const response = await fetch('/api/chat', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
          apiKey: apiKey || 'anonymous-ui',
          prompt: trimmed,
          model
        })
      })

      const data = await response.json()

      if (!response.ok) {
        setMessages((prev) => [
          ...prev,
          { role: 'error', content: data.message || data.error || 'Request failed.' }
        ])
      } else {
        const totalTokens = (data.promptTokens || 0) + (data.completionTokens || 0)
        setMessages((prev) => [
          ...prev,
          {
            role: 'assistant',
            content: data.content,
            meta: `${data.providerUsed} | ${totalTokens} tokens (${data.promptTokens || 0} in / ${data.completionTokens || 0} out)`
          }
        ])
      }
    } catch (err) {
      setMessages((prev) => [
        ...prev,
        { role: 'error', content: `Network error: ${err.message}` }
      ])
    } finally {
      setSending(false)
    }
  }

  return (
    <div className="container" style={{ animation: 'fadeIn 0.3s ease-in-out' }}>
      <div className="chat-header">
        <h2>Live Chat</h2>
        <div className="chat-meta-key">
          Key: <span className="mono">{apiKey || 'not assigned'}</span>
        </div>
      </div>

      <div className="chat-panel">
        <div className="chat-messages">
          {messages.map((msg, idx) => (
            <div key={idx} className={`chat-message chat-message-${msg.role}`}>
              <div className="chat-message-content">{msg.content}</div>
              {msg.meta && <div className="chat-message-meta mono">{msg.meta}</div>}
            </div>
          ))}
          <div ref={bottomRef} />
        </div>

        <form onSubmit={handleSubmit} className="chat-form">
          <input
            type="text"
            value={model}
            onChange={(e) => setModel(e.target.value)}
            placeholder="Model"
            aria-label="Model"
            className="chat-model-input mono"
            disabled={sending}
          />
          <input
            type="text"
            value={prompt}
            onChange={(e) => setPrompt(e.target.value)}
            placeholder="Enter a prompt to send through the gateway..."
            aria-label="Prompt"
            className="chat-prompt-input"
            disabled={sending}
          />
          <button type="submit" className="btn btn-primary" disabled={sending || !prompt.trim()}>
            {sending ? 'Sending...' : 'Send'}
          </button>
        </form>
      </div>
    </div>
  )
}
