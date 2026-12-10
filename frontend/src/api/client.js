const TOKEN_STORAGE_KEY = 'pcfix_auth_token';

export function getStoredToken() {
  return localStorage.getItem(TOKEN_STORAGE_KEY);
}

export function setStoredToken(token) {
  if (token) {
    localStorage.setItem(TOKEN_STORAGE_KEY, token);
  } else {
    localStorage.removeItem(TOKEN_STORAGE_KEY);
  }
}

async function request(path, options = {}) {
  const token = getStoredToken();
  const headers = {
    'Content-Type': 'application/json',
    ...(options.headers || {}),
  };

  if (token) {
    headers.Authorization = `Bearer ${token}`;
  }

  let response;
  try {
    response = await fetch(path, {
      ...options,
      headers,
    });
  } catch {
    throw new Error('Unable to reach the PCFix server. Make sure the backend is running.');
  }

  const contentType = response.headers.get('content-type') || '';
  const data = contentType.includes('application/json')
    ? await response.json()
    : null;

  if (!response.ok) {
    const message = data?.message || `Request failed (${response.status}).`;
    throw new Error(message);
  }

  return data;
}

export function signUp({ fullName, phoneNumber, email, password }) {
  return request('/api/auth/signup', {
    method: 'POST',
    body: JSON.stringify({ fullName, phoneNumber, email, password }),
  });
}

export function signIn({ email, password }) {
  return request('/api/auth/signin', {
    method: 'POST',
    body: JSON.stringify({ email, password }),
  });
}

export function fetchCurrentUser() {
  return request('/api/auth/me');
}

export function fetchPreviewTicket() {
  return request('/api/tickets/preview');
}

export function fetchMyTickets() {
  return request('/api/tickets');
}

export function createTicket({ deviceType, brandModel, issueDescription, contactNumber }) {
  return request('/api/tickets', {
    method: 'POST',
    body: JSON.stringify({ deviceType, brandModel, issueDescription, contactNumber }),
  });
}
