import { useCallback, useEffect, useState } from 'react';
import { assignTechnician, fetchManagerTickets, fetchTechnicians } from '../api/client';

const STATUS = {
  RECEIVED: ['Received', 'teal'], DIAGNOSING: ['Diagnosing', 'teal'],
  WAITING_FOR_PARTS: ['Waiting for parts', 'amber'], REPAIRING: ['Repairing', 'teal'],
  READY_FOR_PICKUP: ['Ready for pickup', 'blue'], COMPLETED: ['Completed', 'green'],
};

export default function ManagerAssignments({ user, onSignOut }) {
  const [filter, setFilter] = useState('unassigned');
  const [tickets, setTickets] = useState([]);
  const [technicians, setTechnicians] = useState([]);
  const [selected, setSelected] = useState({});
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');
  const [saving, setSaving] = useState('');

  const loadData = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const [list, staff] = await Promise.all([fetchManagerTickets(filter === 'unassigned'), fetchTechnicians()]);
      setTickets(list);
      setTechnicians(staff);
      setSelected(Object.fromEntries(list.filter((t) => t.technicianId).map((t) => [t.ticketCode, String(t.technicianId)])));
    } catch (err) {
      setTickets([]); setTechnicians([]);
      setError(err.message || 'Unable to load manager tickets.');
    } finally {
      setLoading(false);
    }
  }, [filter]);

  useEffect(() => { loadData(); }, [loadData]);

  async function handleAssign(ticket) {
    setError('');
    setSuccess('');
    const technicianId = selected[ticket.ticketCode];
    if (!technicianId) {
      setError('Choose a technician before assigning this ticket.');
      return;
    }
    setSaving(ticket.ticketCode);
    try {
      const updated = await assignTechnician(ticket.ticketCode, technicianId);
      setTickets((current) => filter === 'unassigned'
        ? current.filter((item) => item.ticketCode !== ticket.ticketCode)
        : current.map((item) => item.ticketCode === ticket.ticketCode ? updated : item));
      setSuccess(`${ticket.ticketCode} assigned to ${updated.technicianName}.`);
    } catch (err) {
      setError(err.message || 'Unable to assign technician.');
    } finally {
      setSaving('');
    }
  }

  return <div className="portal-shell">
    <header className="portal-header"><div className="portal-header-inner"><div className="portal-top-row">
      <div className="brand-mark"><span className="brand-pc">PC</span><span className="brand-fix">Fix</span></div>
      <div className="portal-user-controls"><span className="portal-user-name">{user.fullName}</span>
        <span className="status-badge status-badge--green">Shop manager</span>
        <button type="button" className="btn btn-outline btn-compact" onClick={onSignOut}>Sign out</button>
      </div>
    </div></div></header>
    <main className="portal-main">
      <h1 className="portal-heading">Assign tickets to technicians</h1>
      <div className="portal-tabs" aria-label="Ticket filters">
        {['unassigned', 'all'].map((key) => <button key={key} type="button" className={`portal-tab ${filter === key ? 'is-active' : ''}`} onClick={() => setFilter(key)}>{key === 'all' ? 'All' : 'Unassigned'}</button>)}
      </div>
      {success && <p className="portal-success" role="status">{success}</p>}
      {error && <p className="form-error" role="alert">{error}</p>}
      {loading ? <div className="card portal-empty-card"><p className="auth-helper">Loading tickets...</p></div> : tickets.length === 0 ?
        <div className="card portal-empty-card"><p className="auth-helper">No tickets found for this filter.</p></div> :
        <div className="manager-ticket-list">{tickets.map((ticket) => {
          const status = STATUS[ticket.stage] || [ticket.stage, 'teal'];
          return <article className="card manager-ticket-card" key={ticket.ticketCode}>
            <div className="manager-ticket-head"><strong className="repair-ticket-code">{ticket.ticketCode}</strong><span className={`status-badge status-badge--${status[1]}`}>{status[0]}</span></div>
            <div className="manager-ticket-details">
              <div><span className="ticket-detail-label">Customer</span><p>{ticket.customerName || '—'}</p></div>
              <div><span className="ticket-detail-label">Device</span><p>{ticket.brandModel} ({ticket.deviceType})</p></div>
              <div><span className="ticket-detail-label">Issue</span><p>{ticket.issueDescription || '—'}</p></div>
              <div><span className="ticket-detail-label">Submitted</span><p>{ticket.createdAt ? new Date(ticket.createdAt).toLocaleString() : '—'}</p></div>
              <div><span className="ticket-detail-label">Assigned technician</span><p>{ticket.technicianName || 'Unassigned'}</p></div>
            </div>
            <div className="manager-assign-controls">
              <select className="form-select" aria-label={`Technician for ${ticket.ticketCode}`} value={selected[ticket.ticketCode] || ''} onChange={(event) => setSelected((current) => ({ ...current, [ticket.ticketCode]: event.target.value }))}>
                <option value="">Select technician</option>{technicians.map((technician) => <option key={technician.id} value={technician.id}>{technician.name}</option>)}
              </select>
              <button type="button" className="btn btn-primary" onClick={() => handleAssign(ticket)} disabled={saving === ticket.ticketCode || technicians.length === 0}>{saving === ticket.ticketCode ? 'Saving...' : ticket.technicianId ? 'Reassign' : 'Assign'}</button>
            </div>
          </article>;
        })}</div>}
    </main>
  </div>;
}
