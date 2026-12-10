import { useEffect, useState } from 'react';
import { fetchTechnicianTickets, updateTechnicianLaborFee, updateTechnicianTicketStatus } from '../api/client';

const STAGES = [
  ['RECEIVED', 'Received'], ['DIAGNOSING', 'Diagnosing'],
  ['WAITING_FOR_PARTS', 'Waiting for parts'], ['REPAIRING', 'Repairing'],
  ['READY_FOR_PICKUP', 'Ready for pickup'], ['COMPLETED', 'Completed'],
];
const STATUS_TONES = { RECEIVED: 'teal', DIAGNOSING: 'teal', WAITING_FOR_PARTS: 'amber', REPAIRING: 'teal', READY_FOR_PICKUP: 'blue', COMPLETED: 'green' };

export default function TechnicianTickets({ user, onSignOut }) {
  const [tickets, setTickets] = useState([]);
  const [statuses, setStatuses] = useState({});
  const [fees, setFees] = useState({});
  const [filter, setFilter] = useState('active');
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState('');
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');

  useEffect(() => {
    let active = true;
    fetchTechnicianTickets().then((list) => {
      if (!active) return;
      setTickets(list);
      setStatuses(Object.fromEntries(list.map((ticket) => [ticket.ticketCode, ticket.stage])));
      setFees(Object.fromEntries(list.map((ticket) => [ticket.ticketCode, ticket.laborFee == null ? '' : String(ticket.laborFee)])));
    }).catch((err) => {
      if (active) setError(err.message || 'Unable to load assigned tickets.');
    }).finally(() => {
      if (active) setLoading(false);
    });
    return () => { active = false; };
  }, []);

  const visibleTickets = tickets.filter((ticket) => filter === 'completed'
    ? ticket.stage === 'COMPLETED' : ticket.stage !== 'COMPLETED');

  async function saveStatus(ticket) {
    setError(''); setSuccess(''); setSaving(`${ticket.ticketCode}-status`);
    try {
      const updated = await updateTechnicianTicketStatus(ticket.ticketCode, statuses[ticket.ticketCode]);
      setTickets((current) => current.map((item) => item.ticketCode === updated.ticketCode ? updated : item));
      setSuccess(`Status saved for ${ticket.ticketCode}.`);
    } catch (err) { setError(err.message || 'Unable to save status.'); }
    finally { setSaving(''); }
  }

  async function saveFee(ticket) {
    const fee = fees[ticket.ticketCode];
    if (!/^\d+(\.\d{1,2})?$/.test(fee)) {
      setError('Enter a non-negative labor fee with no more than 2 decimal places.');
      setSuccess('');
      return;
    }
    setError(''); setSuccess(''); setSaving(`${ticket.ticketCode}-fee`);
    try {
      const updated = await updateTechnicianLaborFee(ticket.ticketCode, fee);
      setTickets((current) => current.map((item) => item.ticketCode === updated.ticketCode ? updated : item));
      setSuccess(`Labor fee saved for ${ticket.ticketCode}.`);
    } catch (err) { setError(err.message || 'Unable to save labor fee.'); }
    finally { setSaving(''); }
  }

  return <div className="portal-shell">
    <header className="portal-header"><div className="portal-header-inner"><div className="portal-top-row">
      <div className="brand-mark"><span className="brand-pc">PC</span><span className="brand-fix">Fix</span></div>
      <div className="portal-user-controls"><span className="portal-user-name">{user.fullName}</span><span className="status-badge status-badge--green">Technician</span><button type="button" className="btn btn-outline btn-compact" onClick={onSignOut}>Sign out</button></div>
    </div></div></header>
    <main className="portal-main">
      <h1 className="portal-heading">My assigned tickets</h1>
      <nav className="portal-tabs" aria-label="Ticket filter">
        {['active', 'completed'].map((tab) => <button key={tab} type="button" className={`portal-tab ${filter === tab ? 'is-active' : ''}`} onClick={() => setFilter(tab)}>{tab === 'active' ? 'Active' : 'Completed'}</button>)}
      </nav>
      {success && <p className="portal-success" role="status">{success}</p>}
      {error && <p className="form-error" role="alert">{error}</p>}
      {loading ? <div className="card portal-empty-card"><p className="auth-helper">Loading assigned tickets...</p></div>
        : tickets.length === 0 ? <div className="card portal-empty-card"><p className="portal-empty-title">No tickets assigned to you yet.</p></div>
          : visibleTickets.length === 0 ? <div className="card portal-empty-card"><p className="auth-helper">No tickets in this filter.</p></div>
            : <div className="technician-ticket-list">{visibleTickets.map((ticket) => <article className="card technician-ticket-card" key={ticket.ticketCode}>
              <div className="manager-ticket-head"><strong className="repair-ticket-code">{ticket.ticketCode}</strong><span className={`status-badge status-badge--${STATUS_TONES[ticket.stage] || 'teal'}`}>{STAGES.find(([key]) => key === ticket.stage)?.[1] || ticket.stage}</span></div>
              <div className="manager-ticket-details">
                <div><span className="ticket-detail-label">Customer</span><p>{ticket.customerName || '—'}</p></div>
                <div><span className="ticket-detail-label">Device</span><p>{ticket.brandModel} ({ticket.deviceType})</p></div>
                <div><span className="ticket-detail-label">Issue</span><p>{ticket.issueDescription || '—'}</p></div>
                <div><span className="ticket-detail-label">Submitted</span><p>{ticket.createdAt ? new Date(ticket.createdAt).toLocaleString() : '—'}</p></div>
                <div><span className="ticket-detail-label">Assigned</span><p>{ticket.assignedAt ? new Date(ticket.assignedAt).toLocaleString() : '—'}</p></div>
                <div><span className="ticket-detail-label">Labor fee</span><p>{ticket.laborFee == null ? 'Not set' : `₱${Number(ticket.laborFee).toFixed(2)}`}</p></div>
              </div>
              <div className="technician-edit-row">
                <label htmlFor={`status-${ticket.ticketCode}`}>Update status</label>
                <select id={`status-${ticket.ticketCode}`} className="form-select" value={statuses[ticket.ticketCode] || ticket.stage} onChange={(event) => setStatuses((current) => ({ ...current, [ticket.ticketCode]: event.target.value }))}>
                  {STAGES.map(([key, label]) => <option key={key} value={key}>{label}</option>)}
                </select>
                <button type="button" className="btn btn-primary" disabled={saving === `${ticket.ticketCode}-status`} onClick={() => saveStatus(ticket)}>{saving === `${ticket.ticketCode}-status` ? 'Saving...' : 'Save status'}</button>
              </div>
              <div className="technician-edit-row">
                <label htmlFor={`fee-${ticket.ticketCode}`}>Labor fee (₱)</label>
                <input id={`fee-${ticket.ticketCode}`} type="text" inputMode="decimal" placeholder="0.00" value={fees[ticket.ticketCode] ?? ''} onChange={(event) => setFees((current) => ({ ...current, [ticket.ticketCode]: event.target.value }))} />
                <button type="button" className="btn btn-outline" disabled={saving === `${ticket.ticketCode}-fee`} onClick={() => saveFee(ticket)}>{saving === `${ticket.ticketCode}-fee` ? 'Saving...' : 'Save fee'}</button>
              </div>
              <section className="parts-unavailable"><h2>Parts used</h2><p>Available once inventory is set up.</p></section>
            </article>)}</div>}
    </main>
  </div>;
}
