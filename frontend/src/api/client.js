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
    const message = data?.message || (response.status === 502
      ? 'The backend is unavailable. Start the Spring Boot server and try again.'
      : `Request failed (${response.status}).`);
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

export function fetchTicketDetails(ticketCode) {
  return request(`/api/tickets/${encodeURIComponent(ticketCode)}`);
}

export function createTicket({ deviceType, brandModel, issueDescription, contactNumber }) {
  return request('/api/tickets', {
    method: 'POST',
    body: JSON.stringify({ deviceType, brandModel, issueDescription, contactNumber }),
  });
}

export function fetchManagerTickets(unassigned = false) {
  return request(`/api/manager/tickets${unassigned ? '?unassigned=true' : ''}`);
}

export function fetchTechnicians() {
  return request('/api/manager/technicians');
}

export function assignTechnician(ticketCode, technicianId) {
  return request(`/api/manager/tickets/${encodeURIComponent(ticketCode)}/assign`, {
    method: 'PUT',
    body: JSON.stringify({ technicianId: Number(technicianId) }),
  });
}

export function fetchTechnicianTickets() {
  return request('/api/technician/tickets');
}

export function updateTechnicianTicketStatus(ticketCode, stage) {
  return request(`/api/technician/tickets/${encodeURIComponent(ticketCode)}/status`, {
    method: 'PUT',
    body: JSON.stringify({ stage }),
  });
}

export function updateTechnicianLaborFee(ticketCode, laborFee) {
  return request(`/api/technician/tickets/${encodeURIComponent(ticketCode)}/labor-fee`, {
    method: 'PUT',
    body: JSON.stringify({ laborFee }),
  });
}

export function fetchOwnerStaff() {
  return request('/api/owner/staff');
}

export function createOwnerStaff(payload) {
  return request('/api/owner/staff', { method: 'POST', body: JSON.stringify(payload) });
}

export function updateOwnerStaff(id, payload) {
  return request(`/api/owner/staff/${id}`, { method: 'PUT', body: JSON.stringify(payload) });
}

export function setOwnerStaffActive(id, active) {
  return request(`/api/owner/staff/${id}/active`, { method: 'PUT', body: JSON.stringify({ active }) });
}

export function resetOwnerStaffPassword(id, password) {
  return request(`/api/owner/staff/${id}/password`, { method: 'PUT', body: JSON.stringify({ password }) });
}
