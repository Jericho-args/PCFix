const TOKEN_STORAGE_KEY = 'pcfix_auth_token';
let tokenValidationPromise = null;
let tokenValidationValue = null;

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
    if (response.status === 401 && token) await confirmSessionToken(token, path);
    const message = data?.message || (response.status === 502
      ? 'The backend is unavailable. Start the Spring Boot server and try again.'
      : `Request failed (${response.status}).`);
    const error = new Error(message);
    error.status = response.status;
    throw error;
  }

  return data;
}

function expireStoredSession(token) {
  if (getStoredToken() !== token) return;
  setStoredToken(null);
  window.dispatchEvent(new Event('pcfix:authentication-required'));
}

async function confirmSessionToken(token, failedPath) {
  if (getStoredToken() !== token) return;
  if (failedPath === '/api/auth/me') {
    expireStoredSession(token);
    return;
  }
  if (!tokenValidationPromise || tokenValidationValue !== token) {
    tokenValidationValue = token;
    tokenValidationPromise = fetch('/api/auth/me', { headers: { Authorization: `Bearer ${token}` } })
      .then((response) => { if (response.status === 401) expireStoredSession(token); })
      .catch(() => {})
      .finally(() => { tokenValidationPromise = null; tokenValidationValue = null; });
  }
  await tokenValidationPromise;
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

export function fetchCustomerInvoices() { return request('/api/invoices'); }
export function fetchCustomerInvoice(invoiceNumber) { return request(`/api/invoices/${encodeURIComponent(invoiceNumber)}`); }
export function fetchCashierTickets() { return request('/api/cashier/tickets'); }
export function fetchCashierInvoices(status) {
  return request(`/api/cashier/invoices${status ? `?status=${encodeURIComponent(status)}` : ''}`);
}
export function createInvoice(ticketNumber) {
  return request('/api/cashier/invoices', { method: 'POST', body: JSON.stringify({ ticketNumber }) });
}
export function markInvoicePaid(invoiceNumber) {
  return request(`/api/cashier/invoices/${encodeURIComponent(invoiceNumber)}/pay`, { method: 'PUT' });
}

export function fetchInventoryParts(search = '', lowStockOnly = false) {
  const params = new URLSearchParams();
  if (search) params.set('search', search);
  if (lowStockOnly) params.set('lowStockOnly', 'true');
  return request(`/api/inventory${params.size ? `?${params.toString()}` : ''}`);
}
export function fetchLowStockParts() { return request('/api/inventory/low-stock'); }
export function createInventoryPart(payload) { return request('/api/inventory', { method: 'POST', body: JSON.stringify(payload) }); }
export function updateInventoryPart(id, payload) { return request(`/api/inventory/${id}`, { method: 'PUT', body: JSON.stringify(payload) }); }
export function adjustInventoryStock(id, quantityChange, reason) { return request(`/api/inventory/${id}/stock`, { method: 'PUT', body: JSON.stringify({ quantityChange: Number(quantityChange), reason }) }); }
export function setInventoryPartActive(id, active) { return request(`/api/inventory/${id}/${active ? 'reactivate' : 'deactivate'}`, { method: 'PUT' }); }
export function fetchTechnicianParts() { return request('/api/technician/parts'); }
export function fetchTicketParts(ticketCode) { return request(`/api/technician/tickets/${encodeURIComponent(ticketCode)}/parts`); }
export function addTicketPart(ticketCode, partId, quantity) { return request(`/api/technician/tickets/${encodeURIComponent(ticketCode)}/parts`, { method: 'POST', body: JSON.stringify({ partId: Number(partId), quantity: Number(quantity) }) }); }
export function removeTicketPart(ticketCode, useId) { return request(`/api/technician/tickets/${encodeURIComponent(ticketCode)}/parts/${useId}`, { method: 'DELETE' }); }
export function fetchOwnerReport(from, to) { return request(`/api/owner/reports?from=${encodeURIComponent(from)}&to=${encodeURIComponent(to)}`); }
