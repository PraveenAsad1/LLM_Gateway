import { useState, useEffect, useCallback } from 'react'
import { BarChart, Bar, XAxis, YAxis, CartesianGrid, Tooltip, ResponsiveContainer } from 'recharts'
import StatBlock from './StatBlock'
import DeveloperDashboard from './DeveloperDashboard'
import RecentLogsTable from './RecentLogsTable'

export default function AdminDashboard({ token }) {
  const [data, setData] = useState(null)
  const [departments, setDepartments] = useState([])
  const [providers, setProviders] = useState([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState(null)

  const [lookupKey, setLookupKey] = useState('')
  const [activeLookupKey, setActiveLookupKey] = useState(null)

  const [editing, setEditing] = useState(null) // { scope: 'department'|'team', name, value }
  const [savingBudget, setSavingBudget] = useState(false)

  const fetchAll = useCallback(async () => {
    try {
      const headers = { 'Authorization': `Bearer ${token}` }
      const [summaryRes, orgRes, healthRes] = await Promise.all([
        fetch('/api/usage/summary', { headers }),
        fetch('/api/usage/org/departments', { headers }),
        fetch('/api/health/providers')
      ])

      if (!summaryRes.ok) {
        throw new Error('Network response was not ok')
      }

      setData(await summaryRes.json())
      if (orgRes.ok) setDepartments(await orgRes.json())
      if (healthRes.ok) setProviders(await healthRes.json())
    } catch (err) {
      setError("Couldn't load usage summary right now. Try again shortly.")
    } finally {
      setLoading(false)
    }
  }, [token])

  useEffect(() => {
    fetchAll()
    const interval = setInterval(fetchAll, 5000)
    return () => clearInterval(interval)
  }, [fetchAll])

  const handleLookup = (e) => {
    e.preventDefault()
    const key = lookupKey.trim()
    if (key) {
      setActiveLookupKey(key)
    }
  }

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
      a.download = 'llm-gateway-usage.csv'
      document.body.appendChild(a)
      a.click()
      a.remove()
      window.URL.revokeObjectURL(url)
    } catch (err) {
      console.error('CSV export failed', err)
    }
  }

  const handleBudgetSave = async (e) => {
    e.preventDefault()
    if (!editing) return
    const parsed = parseFloat(editing.value)
    if (Number.isNaN(parsed) || parsed < 0) return

    setSavingBudget(true)
    const segment = editing.scope === 'department' ? 'departments' : 'teams'
    try {
      const res = await fetch(`/api/usage/org/${segment}/${editing.name}/budget`, {
        method: 'PATCH',
        headers: {
          'Authorization': `Bearer ${token}`,
          'Content-Type': 'application/json'
        },
        body: JSON.stringify({ monthlyBudgetUsd: parsed })
      })
      if (res.ok) {
        setEditing(null)
        await fetchAll()
      }
    } finally {
      setSavingBudget(false)
    }
  }

  const stateClass = (state) => {
    if (state === 'CLOSED') return 'status-ok'
    if (state === 'HALF_OPEN') return 'status-warn'
    return 'status-bad'
  }

  if (loading) {
    return <div className="container">Loading summary data...</div>
  }

  if (error) {
    return <div className="container"><div className="error-message">{error}</div></div>
  }

  if (!data) return null

  const chartData = data.providerBreakdown ? Object.keys(data.providerBreakdown).map(provider => ({
    name: provider,
    requests: data.providerBreakdown[provider].count
  })) : []

  return (
    <div className="container" style={{ animation: 'fadeIn 0.3s ease-in-out' }}>
      <div className="section-header">
        <h2 style={{ margin: 0 }}>System Overview</h2>
        <div className="health-pills">
          {providers.map((p) => (
            <span key={p.role} className={`status-pill ${stateClass(p.circuitState)}`}>
              {p.role}: {p.type.replace('Provider', '')} ({p.circuitState}){p.isMock ? ' [mock]' : ''}
            </span>
          ))}
        </div>
      </div>

      <div className="stat-grid">
        <StatBlock title="Total System Requests" value={(data.totalRequests || 0).toLocaleString()} />
        <StatBlock title="Total Input Tokens" value={(data.totalInputTokens || 0).toLocaleString()} />
        <StatBlock title="Total Output Tokens" value={(data.totalOutputTokens || 0).toLocaleString()} />
        <StatBlock title="Total System Cost" value={`$${(data.totalCostUsd || 0).toFixed(4)}`} />
      </div>

      <div className="chart-container">
        <h3 className="chart-title">Requests by Provider</h3>
        {chartData.length > 0 ? (
          <div style={{ width: '100%', height: 300 }}>
            <ResponsiveContainer>
              <BarChart data={chartData} margin={{ top: 20, right: 30, left: 20, bottom: 5 }}>
                <CartesianGrid strokeDasharray="3 3" stroke="var(--color-border)" vertical={false} />
                <XAxis dataKey="name" axisLine={false} tickLine={false} tick={{ fill: 'var(--color-text-muted)', fontFamily: 'IBM Plex Sans' }} />
                <YAxis axisLine={false} tickLine={false} tick={{ fill: 'var(--color-text-muted)', fontFamily: 'IBM Plex Mono' }} />
                <Tooltip
                  cursor={{ fill: 'var(--color-bg)' }}
                  contentStyle={{
                    backgroundColor: 'var(--color-surface)',
                    border: '1px solid var(--color-border)',
                    borderRadius: '0',
                    fontFamily: 'IBM Plex Sans'
                  }}
                  itemStyle={{ fontFamily: 'IBM Plex Mono', color: 'var(--color-text)' }}
                />
                <Bar dataKey="requests" fill="var(--color-accent)" radius={[0, 0, 0, 0]} maxBarSize={60} />
              </BarChart>
            </ResponsiveContainer>
          </div>
        ) : (
          <p style={{ color: 'var(--color-text-muted)' }}>No provider data available.</p>
        )}
      </div>

      {departments.length > 0 && (
        <div style={{ marginTop: '3rem' }}>
          <div className="section-header">
            <h2 style={{ margin: 0 }}>Departments &amp; Teams</h2>
            <button className="btn" onClick={handleExportCsv}>Export CSV</button>
          </div>
          <div className="org-grid">
            {departments.map((dept) => {
              const pct = dept.monthlyBudgetUsd > 0
                ? Math.min(100, (dept.totalCostUsd / dept.monthlyBudgetUsd) * 100)
                : 0
              const isEditingDept = editing?.scope === 'department' && editing?.name === dept.name
              return (
                <div key={dept.name} className="dept-card">
                  <div className="dept-card-header">
                    <h3>{dept.displayName}</h3>
                    <div className="budget-inline">
                      {isEditingDept ? (
                        <form onSubmit={handleBudgetSave} className="budget-form">
                          <input
                            type="number"
                            step="0.01"
                            min="0"
                            value={editing.value}
                            onChange={(e) => setEditing({ ...editing, value: e.target.value })}
                            className="budget-input mono"
                            disabled={savingBudget}
                            autoFocus
                          />
                          <button type="submit" className="btn-link" disabled={savingBudget}>Save</button>
                          <button type="button" className="btn-link" onClick={() => setEditing(null)}>Cancel</button>
                        </form>
                      ) : (
                        <>
                          <span className="mono">
                            ${(dept.totalCostUsd || 0).toFixed(4)} / ${(dept.monthlyBudgetUsd || 0).toFixed(2)}
                          </span>
                          <button
                            className="btn-link"
                            onClick={() => setEditing({ scope: 'department', name: dept.name, value: String(dept.monthlyBudgetUsd) })}
                          >
                            Edit
                          </button>
                        </>
                      )}
                    </div>
                  </div>
                  <div className="budget-track">
                    <div className="budget-fill" style={{ width: `${pct}%` }} />
                  </div>
                  <table className="org-table">
                    <thead>
                      <tr>
                        <th>Team</th>
                        <th>Reqs</th>
                        <th>Spend</th>
                        <th>Budget</th>
                      </tr>
                    </thead>
                    <tbody>
                      {(dept.teams || []).map((team) => {
                        const isEditingTeam = editing?.scope === 'team' && editing?.name === team.name
                        return (
                          <tr key={team.name}>
                            <td>{team.displayName}</td>
                            <td className="mono">{(team.totalRequests || 0).toLocaleString()}</td>
                            <td className="mono">${(team.totalCostUsd || 0).toFixed(4)}</td>
                            <td className="mono">
                              {isEditingTeam ? (
                                <form onSubmit={handleBudgetSave} className="budget-form">
                                  <input
                                    type="number"
                                    step="0.01"
                                    min="0"
                                    value={editing.value}
                                    onChange={(e) => setEditing({ ...editing, value: e.target.value })}
                                    className="budget-input mono"
                                    disabled={savingBudget}
                                    autoFocus
                                  />
                                  <button type="submit" className="btn-link" disabled={savingBudget}>Save</button>
                                  <button type="button" className="btn-link" onClick={() => setEditing(null)}>✕</button>
                                </form>
                              ) : (
                                <>
                                  ${(team.monthlyBudgetUsd || 0).toFixed(2)}{' '}
                                  <button
                                    className="btn-link"
                                    onClick={() => setEditing({ scope: 'team', name: team.name, value: String(team.monthlyBudgetUsd) })}
                                  >
                                    Edit
                                  </button>
                                </>
                              )}
                            </td>
                          </tr>
                        )
                      })}
                    </tbody>
                  </table>
                </div>
              )
            })}
          </div>
        </div>
      )}

      <RecentLogsTable token={token} />

      <div style={{ marginTop: '3rem' }}>
        <h2 style={{ marginBottom: '1.5rem' }}>Lookup Developer Usage</h2>
        <form onSubmit={handleLookup} className="lookup-form">
          <input
            type="text"
            placeholder="Enter full API key (e.g. developer-key-...)"
            value={lookupKey}
            onChange={(e) => setLookupKey(e.target.value)}
          />
          <button type="submit" className="btn btn-primary">Lookup</button>
        </form>

        {activeLookupKey && (
          <div style={{ marginTop: '2rem', borderTop: '1px solid var(--color-border)', paddingTop: '2rem' }}>
            <h3 style={{ marginBottom: '1rem' }}>Usage for key: <span className="mono">{activeLookupKey}</span></h3>
            <DeveloperDashboard token={token} apiKey={activeLookupKey} showLogs={false} />
          </div>
        )}
      </div>
    </div>
  )
}
