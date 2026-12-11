import { useEffect, useState } from 'react';
import {
  fetchCurrentUser,
  fetchPreviewTicket,
  getStoredToken,
  setStoredToken,
} from './api/client';
import AuthPanel from './components/AuthPanel';
import Dashboard from './components/Dashboard';
import HeroSection from './components/HeroSection';
import './App.css';

export default function App() {
  const [authMode, setAuthMode] = useState('signin');
  const [user, setUser] = useState(null);
  const [checkingSession, setCheckingSession] = useState(() => Boolean(getStoredToken()));
  const [previewTicket, setPreviewTicket] = useState(null);
  const [sessionError, setSessionError] = useState('');
  const [sessionRetry, setSessionRetry] = useState(0);

  useEffect(() => {
    function handleAuthenticationRequired() {
      setStoredToken(null);
      setUser(null);
      setAuthMode('signin');
      setSessionError('Your session expired or is no longer valid. Please sign in again.');
      setCheckingSession(false);
    }
    window.addEventListener('pcfix:authentication-required', handleAuthenticationRequired);
    return () => window.removeEventListener('pcfix:authentication-required', handleAuthenticationRequired);
  }, []);

  useEffect(() => {
    let active = true;
    fetchPreviewTicket()
      .then((ticket) => {
        if (active) setPreviewTicket(ticket);
      })
      .catch(() => {
        // Fallback sample ticket values render automatically in HeroSection
      });
    return () => {
      active = false;
    };
  }, []);

  function retrySessionCheck() {
    setSessionError('');
    setCheckingSession(true);
    setSessionRetry((retry) => retry + 1);
  }

  useEffect(() => {
    const token = getStoredToken();
    if (!token) {
      return;
    }

    let active = true;
    fetchCurrentUser()
      .then((me) => {
        if (active) { setUser(me); setSessionError(''); }
      })
      .catch((err) => {
        if (active) { setUser(null); setSessionError(err.message || 'Unable to verify your saved session.'); }
      })
      .finally(() => {
        if (active) setCheckingSession(false);
      });

    return () => {
      active = false;
    };
  }, [sessionRetry]);

  function handleSignOut() {
    setStoredToken(null);
    setUser(null);
    setAuthMode('signin');
    setSessionError('');
  }

  if (checkingSession) {
    return (
      <div className="page-shell">
        <p className="session-loading">Restoring your PCFix session...</p>
      </div>
    );
  }

  if (user) {
    return <Dashboard user={user} onSignOut={handleSignOut} />;
  }

  return (
    <main className="page-shell">
      <div className="auth-layout">
        <HeroSection previewTicket={previewTicket} />
        {sessionError && <div className="form-error session-restore-error" role="alert"><span>{sessionError}</span>{getStoredToken() && <button type="button" className="btn btn-outline btn-compact" onClick={retrySessionCheck}>Retry</button>}</div>}
        <AuthPanel
          mode={authMode}
          onModeChange={setAuthMode}
          onAuthenticated={setUser}
        />
      </div>
    </main>
  );
}
