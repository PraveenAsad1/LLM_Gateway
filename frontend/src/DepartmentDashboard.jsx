import { useState, useEffect } from 'react'
import StatBlock from './StatBlock'
import RecentLogsTable from './RecentLogsTable'

export default function DepartmentDashboard({ token, department }) {
  const [data, setData] = useState(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState(null)

  useEffect(() => {
    async function fetchDepartment() {
      try {
        const response = await fetch(`/api/usage/org/departments/${department}`, {
          headers: {
            'Authorization': `Bearer ${token}`
          }
        })
        if (!response.ok) {
          throw new Error('Failed to fetch department usage')
        }
        const result = await response.json()
        setData(result)
      } catch (err) {
        setError("Couldn't load department usage right now. Try again shortly.")
      } finally {
        setLoading(false)
      }
    }

    if (department) {
      fetchDepartment()
      const interval = setInterval(fetchDepartment, 5000)
      return () => clearInterval(interval)
    }
  }, [token, department])

  if (loading) {
    return <div className="container">Loading department data...</div>
  }

  if (error) {
    return <div className="container"><div className="error-message">{error}</div></div>
  }

  if (!data) return null

  const budgetPct = data.monthlyBudgetUsd > 0
    ? Math.min(100, (data.totalCostUsd / data.monthlyBudgetUsd) * 100)
    : 0

  const handleExportCsv = async () => {
    try {
      const res = await fetch('/api/usage/org/export.csv', {
        headers: { 'Authorization': `Bearer ${token}` }
      })
      if (!res.ok) return
      const blob = await res.blob()
      const url = window.URL.createObjectURL(blob)
      const a = document.createElement('a')
      a.href = url
      a.download = `llm-gateway-${department}.csv`
      document.body.appendChild(a)
      a.click()
      a.remove()
      window.URL.revokeObjectURL(url)
    } catch (err) {
      console.error('CSV export failed', err)
    }
  }

  return (
    <div className="container" style={{ animation: 'fadeIn 0.3s ease-in-out' }}>
      <div className="section-header" style={{ marginBottom: '0.5rem' }}>
        <h2 style={{ margin: 0 }}>{data.displayName} Department</h2>
        <button className="btn" onClick={handleExportCsv}>Export CSV</button>
      </div>
      <div style={{ marginBottom: '2rem', color: 'var(--color-text-muted)', fontSize: '0.9rem' }}>
        Monthly budget: <span className="mono">${data.monthlyBudgetUsd.toFixed(2)}</span> ({budgetPct.toFixed(1)}% used)
      </div>

      <div className="stat-grid">
        <StatBlock title="Department Requests" value={(data.totalRequests || 0).toLocaleString()} />
        <StatBlock title="Input Tokens" value={(data.totalInputTokens || 0).toLocaleString()} />
        <StatBlock title="Output Tokens" value={(data.totalOutputTokens || 0).toLocaleString()} />
        <StatBlock title="Department Spend" value={`$${(data.totalCostUsd || 0).toFixed(4)}`} />
      </div>

      <div className="dept-card">
        <div className="budget-track" style={{ marginBottom: '1.5rem' }}>
          <div className="budget-fill" style={{ width: `${budgetPct}%` }} />
        </div>
        <h3 className="chart-title">Teams</h3>
        <table className="org-table">
          <thead>
            <tr>
              <th>Team</th>
              <th>Requests</th>
              <th>Tokens (In / Out)</th>
              <th>Spend</th>
              <th>Budget</th>
            </tr>
          </thead>
          <tbody>
            {(data.teams || []).map((team) => (
              <tr key={team.name}>
                <td>{team.displayName}</td>
                <td className="mono">{(team.totalRequests || 0).toLocaleString()}</td>
                <td className="mono">
                  {(team.totalInputTokens || 0).toLocaleString()} / {(team.totalOutputTokens || 0).toLocaleString()}
                </td>
                <td className="mono">${(team.totalCostUsd || 0).toFixed(4)}</td>
                <td className="mono">${(team.monthlyBudgetUsd || 0).toFixed(2)}</td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>

      <RecentLogsTable token={token} />
    </div>
  )
}
