import { useState } from 'react'
import Login from './Login'
import DeveloperDashboard from './DeveloperDashboard'
import AdminDashboard from './AdminDashboard'
import DepartmentDashboard from './DepartmentDashboard'
import LiveChat from './LiveChat'
import './index.css'

function App() {
  // Restoring token from localStorage to survive page refreshes
  const [token, setToken] = useState(localStorage.getItem('jwt_token'))
  const [role, setRole] = useState(localStorage.getItem('jwt_role'))
  const [username, setUsername] = useState(localStorage.getItem('jwt_username'))
  const [apiKey, setApiKey] = useState(localStorage.getItem('jwt_apikey'))
  const [department, setDepartment] = useState(localStorage.getItem('jwt_department'))
  const [team, setTeam] = useState(localStorage.getItem('jwt_team'))
  const [activeTab, setActiveTab] = useState('dashboard')

  const handleLoginSuccess = (jwtToken) => {
    setToken(jwtToken)
    localStorage.setItem('jwt_token', jwtToken)
    
    try {
      // Decode JWT to get role, username, apiKey
      const base64Url = jwtToken.split('.')[1]
      const base64 = base64Url.replace(/-/g, '+').replace(/_/g, '/')
      const jsonPayload = decodeURIComponent(atob(base64).split('').map(function(c) {
          return '%' + ('00' + c.charCodeAt(0).toString(16)).slice(-2)
      }).join(''))
      
      const claims = JSON.parse(jsonPayload)
      setRole(claims.role)
      setUsername(claims.sub)
      setApiKey(claims.apiKey)
      setDepartment(claims.department || null)
      setTeam(claims.team || null)
      
      localStorage.setItem('jwt_role', claims.role)
      localStorage.setItem('jwt_username', claims.sub)
      localStorage.setItem('jwt_apikey', claims.apiKey || '')
      localStorage.setItem('jwt_department', claims.department || '')
      localStorage.setItem('jwt_team', claims.team || '')
    } catch (e) {
      console.error("Failed to decode token", e)
    }
  }

  const handleLogout = () => {
    setToken(null)
    setRole(null)
    setUsername(null)
    setApiKey(null)
    setDepartment(null)
    setTeam(null)
    setActiveTab('dashboard')
    
    localStorage.removeItem('jwt_token')
    localStorage.removeItem('jwt_role')
    localStorage.removeItem('jwt_username')
    localStorage.removeItem('jwt_apikey')
    localStorage.removeItem('jwt_department')
    localStorage.removeItem('jwt_team')
  }

  if (!token) {
    return <Login onLoginSuccess={handleLoginSuccess} />
  }

  return (
    <div>
      <div className="topbar">
        <div className="topbar-left">
          <span>LLM_Gateway</span>
          <nav className="topbar-nav">
            <button
              className={`nav-tab ${activeTab === 'dashboard' ? 'active' : ''}`}
              onClick={() => setActiveTab('dashboard')}
            >
              Dashboard
            </button>
            <button
              className={`nav-tab ${activeTab === 'chat' ? 'active' : ''}`}
              onClick={() => setActiveTab('chat')}
            >
              Live Chat
            </button>
          </nav>
        </div>
        <div className="topbar-right">
          <span>{username} ({role})</span>
          <button className="btn" onClick={handleLogout}>Logout</button>
        </div>
      </div>
      
      {activeTab === 'chat' ? (
        <LiveChat apiKey={apiKey} />
      ) : (
        <>
          {role === 'DEVELOPER' && <DeveloperDashboard token={token} apiKey={apiKey} department={department} team={team} />}
          {role === 'DEPT_LEAD' && <DepartmentDashboard token={token} department={department} />}
          {role === 'ADMIN' && <AdminDashboard token={token} />}
        </>
      )}
    </div>
  )
}

export default App
