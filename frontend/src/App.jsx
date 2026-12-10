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

  useEffect(() => {
    const token = getStoredToken();
    if (!token) {
      return;
    }

    let active = true;
    fetchCurrentUser()
      .then((me) => {
        if (active) setUser(me);
      })
      .catch(() => {
        setStoredToken(null);
        if (active) setUser(null);
      })
      .finally(() => {
        if (active) setCheckingSession(false);
      });

    return () => {
      active = false;
    };
  }, []);

  function handleSignOut() {
    setStoredToken(null);
    setUser(null);
    setAuthMode('signin');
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
        <AuthPanel
          mode={authMode}
          onModeChange={setAuthMode}
          onAuthenticated={setUser}
        />
      </div>
    </main>
  );
}
