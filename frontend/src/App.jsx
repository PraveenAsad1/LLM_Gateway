import { useState } from 'react'
import Login from './Login'
import DeveloperDashboard from './DeveloperDashboard'
import AdminDashboard from './AdminDashboard'
import './index.css'

function App() {
  // Restoring token from localStorage to survive page refreshes
  const [token, setToken] = useState(localStorage.getItem('jwt_token'))
  const [role, setRole] = useState(localStorage.getItem('jwt_role'))
  const [username, setUsername] = useState(localStorage.getItem('jwt_username'))
  const [apiKey, setApiKey] = useState(localStorage.getItem('jwt_apikey'))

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
      
      localStorage.setItem('jwt_role', claims.role)
      localStorage.setItem('jwt_username', claims.sub)
      localStorage.setItem('jwt_apikey', claims.apiKey || '')
    } catch (e) {
      console.error("Failed to decode token", e)
    }
  }

  const handleLogout = () => {
    setToken(null)
    setRole(null)
    setUsername(null)
    setApiKey(null)
    
    localStorage.removeItem('jwt_token')
    localStorage.removeItem('jwt_role')
    localStorage.removeItem('jwt_username')
    localStorage.removeItem('jwt_apikey')
  }

  if (!token) {
    return <Login onLoginSuccess={handleLoginSuccess} />
  }

  return (
    <div>
      <div className="topbar">
        <div className="topbar-left">LLM_Gateway</div>
        <div className="topbar-right">
          <span>{username} ({role})</span>
          <button className="btn" onClick={handleLogout}>Logout</button>
        </div>
      </div>
      
      {role === 'DEVELOPER' && <DeveloperDashboard token={token} apiKey={apiKey} />}
      {role === 'ADMIN' && <AdminDashboard token={token} />}
    </div>
  )
}

export default App
