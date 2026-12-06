import './App.css'
import { useContext, useState } from 'react'
import { AuthContext } from 'react-oauth2-code-pkce'

// Override with VITE_API_URL in web-client/.env if the API runs elsewhere.
const API_URL = import.meta.env.VITE_API_URL ?? 'http://localhost:8084'

const explain = (status) => {
  if (status === 401) return 'Unauthorized: the token is missing, invalid or expired.'
  if (status === 403) return 'Forbidden: your role is not allowed to call this endpoint.'
  return `Unexpected response (HTTP ${status}).`
}

function App() {
  const { token, tokenData, logIn, logOut } = useContext(AuthContext)

  const [result, setResult] = useState(null)
  const [showRaw, setShowRaw] = useState(false)

  const callApi = async (path) => {
    try {
      const response = await fetch(`${API_URL}${path}`, {
        method: 'GET',
        headers: { Authorization: `Bearer ${token}` },
      })
      const body = await response.text()
      setResult({
        path,
        status: response.status,
        ok: response.ok,
        text: response.ok ? body : explain(response.status),
      })
    } catch (error) {
      console.error('API error:', error)
      setResult({
        path,
        status: null,
        ok: false,
        text: 'Could not reach the API. Is pkce-api running?',
      })
    }
  }

  const username = tokenData?.preferred_username
  const roles = tokenData?.realm_access?.roles ?? []
  const expiresAt = tokenData?.exp
      ? new Date(tokenData.exp * 1000).toLocaleTimeString()
      : null

  return (
      <div style={{ padding: '2rem' }}>
        <h1>OAuth2 PKCE Demo</h1>

        {!token ? (
            <button onClick={() => logIn()}>Login</button>
        ) : (
            <>
              <div style={{ marginBottom: '1.5rem' }}>
                <button onClick={() => logOut()}>Logout</button>
              </div>

              <div style={{ marginBottom: '1.5rem' }}>
                <h3>Signed in as</h3>
                <p>
                  <strong>{username ?? 'unknown user'}</strong>
                </p>
                <p>Roles: {roles.length ? roles.join(', ') : 'none'}</p>
                {expiresAt && <p>Access token expires at {expiresAt}</p>}
              </div>

              <div style={{ marginBottom: '1.5rem' }}>
                <h3>Call the API</h3>
                <button onClick={() => callApi('/api/home')}>GET /api/home</button>{' '}
                <button onClick={() => callApi('/api/admin')}>GET /api/admin (admin only)</button>
              </div>

              {result && (
                  <div
                      style={{
                        marginBottom: '1.5rem',
                        padding: '1rem',
                        borderLeft: `4px solid ${result.ok ? '#4caf50' : '#e53935'}`,
                      }}
                  >
                    <p>
                      <strong>{result.path}</strong>
                      {result.status !== null && (
                          <span style={{ color: result.ok ? '#4caf50' : '#e53935' }}>
                    {' '}
                            HTTP {result.status}
                  </span>
                      )}
                    </p>
                    <p>{result.text}</p>
                  </div>
              )}

              <div>
                <button onClick={() => setShowRaw(!showRaw)}>
                  {showRaw ? 'Hide' : 'Show'} raw token data (debug)
                </button>
                {showRaw && <pre>{JSON.stringify(tokenData, null, 2)}</pre>}
              </div>
            </>
        )}
      </div>
  )
}

export default App