import { useCallback, useEffect, useState } from 'react';
import { createInvoice, fetchCashierInvoices, fetchCashierTickets, markInvoicePaid } from '../api/client';

const peso = (value) => `₱${Number(value || 0).toLocaleString('en-PH', { minimumFractionDigits: 2, maximumFractionDigits: 2 })}`;
const pesoTotal = (labor, parts) => peso((Math.round(Number(labor || 0) * 100) + Math.round(Number(parts || 0) * 100)) / 100);

export default function CashierBilling({ user, onSignOut, isOwner = false, onBack }) {
  const [tab, setTab] = useState('ready');
  const [tickets, setTickets] = useState([]);
  const [invoices, setInvoices] = useState([]);
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState('');
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');

  const load = useCallback(async () => {
    setLoading(true); setError('');
    try {
      const [ticketRows, invoiceRows] = await Promise.all([fetchCashierTickets(), fetchCashierInvoices()]);
      setTickets(ticketRows); setInvoices(invoiceRows);
    } catch (err) { setTickets([]); setInvoices([]); setError(err.message || 'Unable to load billing records.'); }
    finally { setLoading(false); }
  }, []);
  useEffect(() => { load(); }, [load]);

  async function bill(ticket) {
    if (!window.confirm(`Generate an invoice for ${ticket.ticketNumber} totaling ${pesoTotal(ticket.laborFee, ticket.partsTotal)}?`)) return;
    setSaving(ticket.ticketNumber); setError(''); setSuccess('');
    try {
      const created = await createInvoice(ticket.ticketNumber);
      setSuccess(`Invoice ${created.invoiceNumber} generated.`); await load();
    } catch (err) { setError(err.message || 'Unable to generate invoice.'); }
    finally { setSaving(''); }
  }

  async function pay(invoice) {
    if (!window.confirm(`Mark invoice ${invoice.invoiceNumber} as paid?`)) return;
    setSaving(invoice.invoiceNumber); setError(''); setSuccess('');
    try {
      await markInvoicePaid(invoice.invoiceNumber);
      setSuccess(`${invoice.invoiceNumber} marked as paid.`); await load();
    } catch (err) { setError(err.message || 'Unable to mark invoice as paid.'); }
    finally { setSaving(''); }
  }

  return <div className="portal-shell">
    <header className="portal-header"><div className="portal-header-inner"><div className="portal-top-row">
      <div className="brand-mark"><span className="brand-pc">PC</span><span className="brand-fix">Fix</span></div>
      <div className="portal-user-controls"><span className="portal-user-name">{user.fullName}</span><span className="status-badge status-badge--green">{isOwner ? 'Shop owner' : 'Cashier'}</span>{onBack && <button type="button" className="btn btn-outline btn-compact" onClick={onBack}>Staff accounts</button>}<button type="button" className="btn btn-outline btn-compact" onClick={onSignOut}>Sign out</button></div>
    </div><nav className="portal-tabs" aria-label="Cashier billing tabs">
      <button type="button" className={`portal-tab ${tab === 'ready' ? 'is-active' : ''}`} onClick={() => setTab('ready')}>Ready to bill</button>
      <button type="button" className={`portal-tab ${tab === 'invoices' ? 'is-active' : ''}`} onClick={() => setTab('invoices')}>Invoices</button>
    </nav></div></header>
    <main className="portal-main"><h1 className="portal-heading">{tab === 'ready' ? 'Ready to bill' : 'Invoices'}</h1>
      {success && <p className="portal-success" role="status">{success}</p>}{error && <p className="form-error" role="alert">{error}</p>}
      {loading ? <div className="card portal-empty-card"><p className="auth-helper">Loading billing records...</p></div> : tab === 'ready' ?
        tickets.filter((ticket) => !ticket.invoiced).length === 0 ? <div className="card portal-empty-card"><p className="portal-empty-title">No completed repairs ready to bill.</p></div> :
          <div className="repair-list">{tickets.filter((ticket) => !ticket.invoiced).map((ticket) => <article className="card repair-item-card cashier-ticket" key={ticket.ticketNumber}>
            <div className="repair-item-title-row"><strong className="repair-ticket-code">{ticket.ticketNumber}</strong><span className="status-badge status-badge--blue">Ready to bill</span></div>
            <div className="manager-ticket-details"><div><span className="ticket-detail-label">Customer</span><p>{ticket.customerName || '—'}</p></div><div><span className="ticket-detail-label">Device</span><p>{ticket.device}</p></div><div><span className="ticket-detail-label">Issue</span><p>{ticket.issueDescription || '—'}</p></div><div><span className="ticket-detail-label">Labor</span><p>{peso(ticket.laborFee)}</p></div><div><span className="ticket-detail-label">Parts</span><p>{peso(ticket.partsTotal)}</p></div><div><span className="ticket-detail-label">Preview total</span><p><strong>{pesoTotal(ticket.laborFee, ticket.partsTotal)}</strong></p></div></div>
            <button className="btn btn-primary" type="button" disabled={saving === ticket.ticketNumber} onClick={() => bill(ticket)}>{saving === ticket.ticketNumber ? 'Generating...' : 'Generate invoice'}</button>
          </article>)}</div>
        : invoices.length === 0 ? <div className="card portal-empty-card"><p className="portal-empty-title">No invoices yet</p></div> :
          <div className="owner-staff-table-wrap"><table className="owner-staff-table"><thead><tr><th>Invoice</th><th>Ticket</th><th>Customer</th><th>Total</th><th>Status</th><th>Issued</th><th>Action</th></tr></thead><tbody>{invoices.map((invoice) => <tr key={invoice.invoiceNumber}><td>{invoice.invoiceNumber}</td><td>{invoice.ticketNumber}</td><td>{invoice.customerName || '—'}</td><td>{peso(invoice.total)}</td><td><span className={`status-badge ${invoice.status === 'PAID' ? 'status-badge--green' : 'status-badge--amber'}`}>{invoice.status}</span></td><td>{new Date(invoice.issuedAt).toLocaleDateString()}</td><td>{invoice.status === 'UNPAID' && <button type="button" className="btn btn-outline btn-compact" disabled={saving === invoice.invoiceNumber} onClick={() => pay(invoice)}>{saving === invoice.invoiceNumber ? 'Saving...' : 'Mark as paid'}</button>}</td></tr>)}</tbody></table></div>}
    </main>
  </div>;
}
