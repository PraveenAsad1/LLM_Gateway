import { useState, useEffect } from 'react'

export default function RecentLogsTable({ token, limit = 25 }) {
  const [logs, setLogs] = useState([])
  const [error, setError] = useState(null)

  useEffect(() => {
    async function fetchLogs() {
      try {
        const res = await fetch(`/api/usage/logs?limit=${limit}`, {
          headers: { 'Authorization': `Bearer ${token}` }
        })
        if (!res.ok) throw new Error('Failed to load logs')
        setLogs(await res.json())
        setError(null)
      } catch (err) {
        setError("Couldn't load recent requests.")
      }
    }

    fetchLogs()
    const interval = setInterval(fetchLogs, 5000)
    return () => clearInterval(interval)
  }, [token, limit])

  return (
    <div className="chart-container" style={{ marginTop: '3rem' }}>
      <h3 className="chart-title">Recent Requests</h3>
      {error && <div className="error-message">{error}</div>}
      {logs.length === 0 ? (
        <p style={{ color: 'var(--color-text-muted)', margin: 0 }}>No requests logged yet.</p>
      ) : (
        <div style={{ overflowX: 'auto' }}>
          <table className="org-table">
            <thead>
              <tr>
                <th>Time</th>
                <th>Dept / Team</th>
                <th>Provider</th>
                <th>Tokens (In / Out)</th>
                <th>Cost</th>
                <th>Latency</th>
                <th>Failover</th>
              </tr>
            </thead>
            <tbody>
              {logs.map((log) => (
                <tr key={log.id}>
                  <td className="mono">
                    {log.createdAt ? new Date(log.createdAt).toLocaleTimeString() : '—'}
                  </td>
                  <td>
                    {log.department || log.team
                      ? `${log.department || '—'} / ${log.team || '—'}`
                      : 'unassigned'}
                  </td>
                  <td className="mono">{log.providerUsed}</td>
                  <td className="mono">
                    {log.inputTokens} / {log.outputTokens}
                  </td>
                  <td className="mono">${(log.costUsd || 0).toFixed(5)}</td>
                  <td className="mono">{log.totalLatencyMs} ms</td>
                  <td>
                    {log.wasFailover ? (
                      <span className="status-pill status-warn">yes</span>
                    ) : (
                      <span style={{ color: 'var(--color-text-muted)' }}>no</span>
                    )}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </div>
  )
}
