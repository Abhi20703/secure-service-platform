/*import './App.css'
import { useContext } from 'react';
import { AuthContext } from 'react-oauth2-code-pkce';

function App() {
  const {token,tokenData, logIn, logOut, is_authenticated}
                          =useContext(AuthContext);

  const [message, setMessage] = useState('');

  useEffect(() => {
    if(token){
      console.log('Token available:', token);
    }
  }, [token]);

  const fetchHello = async(params) => {
    try {
      await fetch('http://localhost:8080/api/home', {
        headers: {
          'Authorization': `Bearer ${token}`,
          'Content-Type': 'text/plain; charset=utf-8',
        },
      });

    if(response.ok) {
      const text = await response.text();
      setMessage(text);
      } 
    }catch (error) {
      console.warn("API error:", response.status);
      setMessage("API error");
    }
  }

  return (
    <div style={{padding: '2rem'}}>
      <h1>OAuth2 PKCE Demo</h1>
      <div>
        {!token ?(
          <button onClick={() => logIn()}>Login</button> 
        ) : (
          <>
          <button onClick={() => logOut()}>Logout</button>
          <div>
            <h3>Message from API</h3>
            <p>{message}</p>
            <h3>Token Data </h3>
            <pre>{JSON.stringify(tokenData, null, 2)}</pre>
          </div>
          </>
        )}
      </div>
    </div>
  )
}

export default App*/

import './App.css'
import { useContext, useEffect, useState } from 'react'
import { AuthContext } from 'react-oauth2-code-pkce'

function App() {
  const {
    token,
    tokenData,
    logIn,
    logOut,
  } = useContext(AuthContext)

  const [message, setMessage] = useState('')

  useEffect(() => {
    if (token) {
      console.log('Token available:', token)
    }
  }, [token])

 const fetchHello = async () => {
  try {
    const response = await fetch('http://localhost:8084/api/home', {
      method: 'GET',
      headers: {
        Authorization: `Bearer ${token}`,
      },
    });

    if (!response.ok) {
      throw new Error(`API returned status: ${response.status}`);
    }

    const text = await response.text();
    setMessage(text);

  } catch (error) {
    console.error('API error:', error);
    setMessage(error.message);
  }
};
  return (
    <div style={{ padding: '2rem' }}>
      <h1>OAuth2 PKCE Demo</h1>

      {!token ? (
        <button onClick={() => logIn()}>
          Login
        </button>
      ) : (
        <>
          <button onClick={() => logOut()}>
            Logout
          </button>

          <button onClick={fetchHello}>Call API</button>
          <div>
            <h3>Message from API</h3>
            <p>{message}</p>

            <h3>Token Data</h3>
            <pre>{JSON.stringify(tokenData, null, 2)}</pre>
          </div>
        </>
      )}
    </div>
  )
}

export default App
