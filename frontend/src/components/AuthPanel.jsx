import { useState } from 'react';
import { setStoredToken, signIn, signUp } from '../api/client';
import ShopRolePreviewCard from './ShopRolePreviewCard';

export default function AuthPanel({ mode, onModeChange, onAuthenticated }) {
  const [selectedRole, setSelectedRole] = useState(null);
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState('');

  // Sign-in state
  const [signInEmail, setSignInEmail] = useState('');
  const [signInPassword, setSignInPassword] = useState('');

  // Sign-up state
  const [fullName, setFullName] = useState('');
  const [phoneNumber, setPhoneNumber] = useState('');
  const [signUpEmail, setSignUpEmail] = useState('');
  const [signUpPassword, setSignUpPassword] = useState('');

  function switchMode(nextMode) {
    setError('');
    onModeChange(nextMode);
  }

  async function handleSignInSubmit(event) {
    event.preventDefault();
    setError('');

    if (!signInEmail.trim() || !signInPassword) {
      setError('Please enter your email and password.');
      return;
    }

    setSubmitting(true);
    try {
      const result = await signIn({
        email: signInEmail.trim(),
        password: signInPassword,
      });
      setStoredToken(result.token);
      onAuthenticated(result.user);
    } catch (err) {
      setError(err.message || 'Sign in failed.');
    } finally {
      setSubmitting(false);
    }
  }

  async function handleSignUpSubmit(event) {
    event.preventDefault();
    setError('');

    if (!fullName.trim() || !phoneNumber.trim() || !signUpEmail.trim() || !signUpPassword) {
      setError('Please complete all fields to create your account.');
      return;
    }
    if (signUpPassword.length < 6) {
      setError('Password must be at least 6 characters.');
      return;
    }

    setSubmitting(true);
    try {
      const result = await signUp({
        fullName: fullName.trim(),
        phoneNumber: phoneNumber.trim(),
        email: signUpEmail.trim(),
        password: signUpPassword,
      });
      setStoredToken(result.token);
      onAuthenticated(result.user);
    } catch (err) {
      setError(err.message || 'Could not create your account.');
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <section className="auth-column">
      <div className="card auth-card">
        {mode === 'signin' ? (
          <>
            <h2 className="auth-title">Sign in</h2>
            <form className="auth-form" onSubmit={handleSignInSubmit} noValidate>
              <div className="form-field">
                <label htmlFor="signin-email">Email</label>
                <input
                  id="signin-email"
                  type="email"
                  autoComplete="email"
                  value={signInEmail}
                  onChange={(e) => setSignInEmail(e.target.value)}
                  disabled={submitting}
                  required
                />
              </div>

              <div className="form-field">
                <label htmlFor="signin-password">Password</label>
                <input
                  id="signin-password"
                  type="password"
                  autoComplete="current-password"
                  value={signInPassword}
                  onChange={(e) => setSignInPassword(e.target.value)}
                  disabled={submitting}
                  required
                />
              </div>

              {error && (
                <p className="form-error" role="alert">
                  {error}
                </p>
              )}

              <div className="signin-actions">
                <button
                  type="submit"
                  className="btn btn-primary"
                  disabled={submitting}
                >
                  {submitting ? 'Signing in...' : 'Sign in'}
                </button>
                <button
                  type="button"
                  className="btn btn-outline"
                  onClick={() => switchMode('signup')}
                  disabled={submitting}
                >
                  Create an account
                </button>
              </div>

              <p className="auth-helper">
                Sign in with your registered PCFix account.
              </p>
            </form>
          </>
        ) : (
          <>
            <h2 className="auth-title">Create your account</h2>
            <form className="auth-form" onSubmit={handleSignUpSubmit} noValidate>
              <div className="form-field">
                <label htmlFor="signup-fullname">Full name</label>
                <input
                  id="signup-fullname"
                  type="text"
                  autoComplete="name"
                  value={fullName}
                  onChange={(e) => setFullName(e.target.value)}
                  disabled={submitting}
                  required
                />
              </div>

              <div className="form-field">
                <label htmlFor="signup-phone">Phone number</label>
                <input
                  id="signup-phone"
                  type="tel"
                  autoComplete="tel"
                  value={phoneNumber}
                  onChange={(e) => setPhoneNumber(e.target.value)}
                  disabled={submitting}
                  required
                />
              </div>

              <div className="form-field">
                <label htmlFor="signup-email">Email</label>
                <input
                  id="signup-email"
                  type="email"
                  autoComplete="email"
                  value={signUpEmail}
                  onChange={(e) => setSignUpEmail(e.target.value)}
                  disabled={submitting}
                  required
                />
              </div>

              <div className="form-field">
                <label htmlFor="signup-password">Password</label>
                <input
                  id="signup-password"
                  type="password"
                  autoComplete="new-password"
                  value={signUpPassword}
                  onChange={(e) => setSignUpPassword(e.target.value)}
                  disabled={submitting}
                  required
                />
              </div>

              {error && (
                <p className="form-error" role="alert">
                  {error}
                </p>
              )}

              <div className="signup-actions">
                <button
                  type="submit"
                  className="btn btn-primary"
                  disabled={submitting}
                >
                  {submitting ? 'Creating account...' : 'Create account'}
                </button>
                <button
                  type="button"
                  className="btn btn-outline"
                  onClick={() => switchMode('signin')}
                  disabled={submitting}
                >
                  I already have an account
                </button>
              </div>

              <p className="auth-helper">
                Your account details are saved securely in the PCFix database.
              </p>
            </form>
          </>
        )}
      </div>

      <ShopRolePreviewCard
        selectedRole={selectedRole}
        onSelectRole={setSelectedRole}
      />
    </section>
  );
}
