import { useState, useEffect } from 'react'
import StatBlock from './StatBlock'
import RecentLogsTable from './RecentLogsTable'

export default function DeveloperDashboard({ token, apiKey, department, team, showLogs = true }) {
  const [data, setData] = useState(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState(null)

  useEffect(() => {
    async function fetchData() {
      try {
        const response = await fetch(`/api/usage/${apiKey}`, {
          headers: {
            'Authorization': `Bearer ${token}`
          }
        })
        
        if (!response.ok) {
          throw new Error('Network response was not ok')
        }
        
        const result = await response.json()
        setData(result)
      } catch (err) {
        setError("Couldn't load your usage right now. Try again shortly.")
      } finally {
        setLoading(false)
      }
    }
    
    if (apiKey) {
      fetchData()
      
      // Live update every 5 seconds
      const interval = setInterval(fetchData, 5000)
      return () => clearInterval(interval)
    }
  }, [apiKey, token])

  if (loading) {
    return <div className="container">Loading your data...</div>
  }

  if (error) {
    return <div className="container"><div className="error-message">{error}</div></div>
  }

  if (!data) return null
  
  // Calculate aggregate stats for the developer
  const totalRequests = data.totalRequests || 0
  const totalCost = data.totalCostUsd || 0
  const totalInputTokens = data.totalInputTokens || 0
  const totalOutputTokens = data.totalOutputTokens || 0
  const hasFailover = data.hasFailover || false

  return (
    <div className="container" style={{animation: 'fadeIn 0.3s ease-in-out'}}>
      <h2 style={{marginBottom: department || team ? '0.5rem' : '2rem'}}>Usage Overview</h2>
      {(department || team) && (
        <div style={{marginBottom: '2rem', color: 'var(--color-text-muted)', fontSize: '0.9rem'}}>
          {department && <>Department: <span className="mono">{department}</span></>}
          {department && team && ' · '}
          {team && <>Team: <span className="mono">{team}</span></>}
        </div>
      )}
      
      <div className="stat-grid">
        <StatBlock title="Total Requests" value={totalRequests.toLocaleString()} showFailover={hasFailover} />
        <StatBlock title="Total Cost" value={`$${totalCost.toFixed(4)}`} />
        <StatBlock title="Input Tokens" value={totalInputTokens.toLocaleString()} />
        <StatBlock title="Output Tokens" value={totalOutputTokens.toLocaleString()} />
      </div>

      {showLogs && <RecentLogsTable token={token} />}
    </div>
  )
}
