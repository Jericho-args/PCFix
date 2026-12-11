import { useEffect, useState } from 'react';
import { createTicket, fetchCustomerInvoice, fetchCustomerInvoices, fetchMyTickets, fetchTicketDetails } from '../api/client';
import RepairProgressBar from './RepairProgressBar';
import ManagerAssignments from './ManagerAssignments';
import TechnicianTickets from './TechnicianTickets';
import OwnerStaffAccounts from './OwnerStaffAccounts';
import CashierBilling from './CashierBilling';
import InventoryDashboard from './InventoryDashboard';
import OwnerReports from './OwnerReports';

const STAGE_META = {
  RECEIVED: { label: 'Received', tone: 'teal' },
  DIAGNOSING: { label: 'Diagnosing', tone: 'teal' },
  WAITING_FOR_PARTS: { label: 'Waiting for parts', tone: 'amber' },
  REPAIRING: { label: 'Repairing', tone: 'teal' },
  READY_FOR_PICKUP: { label: 'Ready for pickup', tone: 'blue' },
  COMPLETED: { label: 'Completed', tone: 'green' },
};

const DEVICE_TYPES = [
  'Laptop',
  'Desktop PC',
  'All-in-One PC',
  'Monitor',
  'Printer',
  'Tablet',
  'Other',
];

function CustomerDashboard({ user, onSignOut }) {
  const [activeTab, setActiveTab] = useState('repairs');

  const [tickets, setTickets] = useState([]);
  const [loadingTickets, setLoadingTickets] = useState(true);
  const [loadError, setLoadError] = useState('');
  const [expandedTicketId, setExpandedTicketId] = useState(null);
  const [successMessage, setSuccessMessage] = useState('');
  const [selectedTicketCode, setSelectedTicketCode] = useState('');
  const [ticketDetails, setTicketDetails] = useState(null);
  const [loadingDetails, setLoadingDetails] = useState(false);
  const [detailsError, setDetailsError] = useState('');
  const [invoices, setInvoices] = useState([]);
  const [invoiceLoading, setInvoiceLoading] = useState(false);
  const [invoiceError, setInvoiceError] = useState('');
  const [selectedInvoiceNumber, setSelectedInvoiceNumber] = useState('');
  const [invoiceDetail, setInvoiceDetail] = useState(null);
  const [invoiceDetailLoading, setInvoiceDetailLoading] = useState(false);
  const [invoiceDetailError, setInvoiceDetailError] = useState('');

  // New request form state
  const [deviceType, setDeviceType] = useState('Laptop');
  const [brandModel, setBrandModel] = useState('');
  const [issueDescription, setIssueDescription] = useState('');
  const [contactNumber, setContactNumber] = useState(user.phoneNumber || '');
  const [submitting, setSubmitting] = useState(false);
  const [formError, setFormError] = useState('');

  useEffect(() => {
    let active = true;
    fetchMyTickets()
      .then((list) => {
        if (active) setTickets(list);
      })
      .catch((err) => {
        if (active) setLoadError(err.message || 'Unable to load repair tickets.');
      })
      .finally(() => {
        if (active) setLoadingTickets(false);
      });
    return () => {
      active = false;
    };
  }, []);

  useEffect(() => {
    if (activeTab !== 'invoices' || selectedInvoiceNumber) return undefined;
    let active = true;
    setInvoiceLoading(true); setInvoiceError('');
    fetchCustomerInvoices().then((list) => { if (active) setInvoices(list); })
      .catch((err) => { if (active) setInvoiceError(err.message || 'Unable to load invoices.'); })
      .finally(() => { if (active) setInvoiceLoading(false); });
    return () => { active = false; };
  }, [activeTab, selectedInvoiceNumber]);

  function switchTab(tab) {
    setActiveTab(tab);
    setFormError('');
    if (tab !== 'repairs') {
      setSuccessMessage('');
    }
  }

  async function handleSubmitRequest(event) {
    event.preventDefault();
    setFormError('');
    setSuccessMessage('');

    if (!brandModel.trim()) {
      setFormError('Please enter the device brand and model.');
      return;
    }
    if (!issueDescription.trim()) {
      setFormError("Please describe what's wrong with your device.");
      return;
    }
    if (!contactNumber.trim()) {
      setFormError('Please provide a contact number.');
      return;
    }

    setSubmitting(true);
    try {
      const created = await createTicket({
        deviceType,
        brandModel: brandModel.trim(),
        issueDescription: issueDescription.trim(),
        contactNumber: contactNumber.trim(),
      });
      setTickets((prev) => [created, ...prev]);
      setExpandedTicketId(created.id);
      setDeviceType('Laptop');
      setBrandModel('');
      setIssueDescription('');
      setContactNumber(user.phoneNumber || '');
      setSuccessMessage(`Repair request ${created.ticketCode} submitted and saved.`);
      setActiveTab('repairs');
    } catch (err) {
      setFormError(err.message || 'Could not submit repair request.');
    } finally {
      setSubmitting(false);
    }
  }

  function toggleTracker(ticketId) {
    setExpandedTicketId((prev) => (prev === ticketId ? null : ticketId));
  }

  async function openTicketDetails(ticketCode) {
    setSelectedTicketCode(ticketCode);
    setTicketDetails(null);
    setDetailsError('');
    setLoadingDetails(true);
    try {
      setTicketDetails(await fetchTicketDetails(ticketCode));
    } catch (err) {
      setDetailsError(err.message || 'Unable to load this repair ticket.');
    } finally {
      setLoadingDetails(false);
    }
  }

  function closeTicketDetails() {
    setSelectedTicketCode('');
    setTicketDetails(null);
    setDetailsError('');
  }

  async function openInvoice(invoiceNumber) {
    setSelectedInvoiceNumber(invoiceNumber); setInvoiceDetail(null); setInvoiceDetailError(''); setInvoiceDetailLoading(true);
    try { setInvoiceDetail(await fetchCustomerInvoice(invoiceNumber)); }
    catch (err) { setInvoiceDetailError(err.message || 'Unable to load this invoice.'); }
    finally { setInvoiceDetailLoading(false); }
  }

  function backToInvoices() {
    setSelectedInvoiceNumber(''); setInvoiceDetail(null); setInvoiceDetailError('');
  }

  return (
    <div className="portal-shell">
      <header className="portal-header">
        <div className="portal-header-inner">
          <div className="portal-top-row">
            <div className="brand-mark">
              <span className="brand-pc">PC</span>
              <span className="brand-fix">Fix</span>
            </div>

            <div className="portal-user-controls">
              <span className="portal-user-name">{user.fullName}</span>
              <span className="status-badge status-badge--green">Customer</span>
              <button type="button" className="btn btn-outline btn-compact" onClick={onSignOut}>
                Sign out
              </button>
            </div>
          </div>

          <nav className="portal-tabs" aria-label="Customer portal navigation">
            <button
              type="button"
              className={`portal-tab ${activeTab === 'repairs' ? 'is-active' : ''}`}
              onClick={() => switchTab('repairs')}
            >
              My repairs
            </button>
            <button
              type="button"
              className={`portal-tab ${activeTab === 'new-request' ? 'is-active' : ''}`}
              onClick={() => switchTab('new-request')}
            >
              New request
            </button>
            <button
              type="button"
              className={`portal-tab ${activeTab === 'invoices' ? 'is-active' : ''}`}
              onClick={() => switchTab('invoices')}
            >
              Invoices
            </button>
          </nav>
        </div>
      </header>

      <main className="portal-main">
        {activeTab === 'repairs' && selectedTicketCode ? (
          <section aria-labelledby="ticket-details-heading">
            <button type="button" className="btn btn-outline btn-compact" onClick={closeTicketDetails}>
              Back to My repairs
            </button>
            <h1 id="ticket-details-heading" className="portal-heading">Repair ticket details</h1>
            {loadingDetails ? (
              <div className="card portal-empty-card"><p className="auth-helper">Loading ticket details...</p></div>
            ) : detailsError ? (
              <div className="card portal-empty-card"><p className="form-error" role="alert">{detailsError.toLowerCase().includes('not found') ? 'This repair ticket was not found.' : detailsError}</p></div>
            ) : ticketDetails && (
              <article className="card ticket-detail-card">
                <div className="repair-item-title-row">
                  <span className="repair-ticket-code">{ticketDetails.ticketCode}</span>
                  <span className={`status-badge status-badge--${(STAGE_META[ticketDetails.stage] || {}).tone || 'teal'}`}>
                    {(STAGE_META[ticketDetails.stage] || {}).label || ticketDetails.stage}
                  </span>
                </div>
                <div className="ticket-detail-grid">
                  <div><span className="ticket-detail-label">Device type</span><p>{ticketDetails.deviceType}</p></div>
                  <div><span className="ticket-detail-label">Brand and model</span><p>{ticketDetails.brandModel}</p></div>
                  <div><span className="ticket-detail-label">Contact number</span><p>{ticketDetails.contactNumber || 'Not provided'}</p></div>
                  <div><span className="ticket-detail-label">Submitted</span><p>{ticketDetails.createdAt ? new Date(ticketDetails.createdAt).toLocaleString() : '—'}</p></div>
                  <div className="ticket-detail-description"><span className="ticket-detail-label">Issue description</span><p>{ticketDetails.issueDescription || 'No description provided.'}</p></div>
                </div>
                <h2 className="ticket-detail-progress-heading">Repair progress</h2>
                <RepairProgressBar currentStage={ticketDetails.stage} />
              </article>
            )}
          </section>
        ) : activeTab === 'repairs' && (
          <section aria-labelledby="repairs-heading">
            <h1 id="repairs-heading" className="portal-heading">
              My repairs
            </h1>

            {successMessage && (
              <p className="portal-success" role="status">
                {successMessage}
              </p>
            )}

            {loadError && (
              <p className="form-error" role="alert">
                {loadError}
              </p>
            )}

            {loadingTickets ? (
              <div className="card portal-empty-card">
                <p className="auth-helper">Loading your repair requests...</p>
              </div>
            ) : tickets.length === 0 ? (
              <div className="card portal-empty-card">
                <p className="portal-empty-title">No repair requests yet</p>
                <p className="auth-helper">
                  Submit a new repair request and track your device from drop-off to pickup.
                </p>
                <div className="portal-empty-action">
                  <button
                    type="button"
                    className="btn btn-primary"
                    onClick={() => switchTab('new-request')}
                  >
                    Create a repair request
                  </button>
                </div>
              </div>
            ) : (
              <div className="repair-list">
                {tickets.map((ticket) => {
                  const stageMeta = STAGE_META[ticket.stage] || {
                    label: ticket.stage,
                    tone: 'teal',
                  };
                  const isExpanded = expandedTicketId === ticket.id;

                  return (
                    <article key={ticket.id} className="card repair-item-card">
                      <div className="repair-item-top">
                        <div className="repair-item-info">
                          <div className="repair-item-title-row">
                            <span className="repair-ticket-code">{ticket.ticketCode}</span>
                            <span className={`status-badge status-badge--${stageMeta.tone}`}>
                              {stageMeta.label}
                            </span>
                          </div>
                          <p className="repair-device-name">{ticket.deviceName}</p>
                          {ticket.issueDescription && (
                            <p className="repair-issue-text">{ticket.issueDescription}</p>
                          )}
                        </div>

                        <button
                          type="button"
                          className="btn btn-outline btn-compact"
                          onClick={() => toggleTracker(ticket.id)}
                          aria-expanded={isExpanded}
                        >
                          {isExpanded ? 'Hide tracker' : 'Track repair'}
                        </button>
                        <button type="button" className="btn btn-outline btn-compact" onClick={() => openTicketDetails(ticket.ticketCode)}>
                          View details
                        </button>
                      </div>

                      {isExpanded && (
                        <div className="repair-tracker-drawer">
                          <hr className="ticket-divider" />
                          <RepairProgressBar currentStage={ticket.stage} />
                          <div className="repair-tracker-meta">
                            {ticket.contactNumber && (
                              <span>Contact: {ticket.contactNumber}</span>
                            )}
                            {ticket.createdAt && (
                              <span>
                                Submitted: {new Date(ticket.createdAt).toLocaleString()}
                              </span>
                            )}
                          </div>
                        </div>
                      )}
                    </article>
                  );
                })}
              </div>
            )}
          </section>
        )}

        {activeTab === 'new-request' && (
          <section aria-labelledby="new-request-heading">
            <h1 id="new-request-heading" className="portal-heading">
              New repair request
            </h1>

            <div className="card new-request-card">
              <form className="auth-form" onSubmit={handleSubmitRequest} noValidate>
                <div className="form-field">
                  <label htmlFor="request-device-type">Device type</label>
                  <select
                    id="request-device-type"
                    className="form-select"
                    value={deviceType}
                    onChange={(e) => setDeviceType(e.target.value)}
                    disabled={submitting}
                  >
                    {DEVICE_TYPES.map((type) => (
                      <option key={type} value={type}>
                        {type}
                      </option>
                    ))}
                  </select>
                </div>

                <div className="form-field">
                  <label htmlFor="request-brand-model">Brand and model</label>
                  <input
                    id="request-brand-model"
                    type="text"
                    placeholder="Lenovo IdeaPad 3"
                    value={brandModel}
                    onChange={(e) => setBrandModel(e.target.value)}
                    disabled={submitting}
                    required
                  />
                </div>

                <div className="form-field">
                  <label htmlFor="request-issue">What's wrong?</label>
                  <textarea
                    id="request-issue"
                    rows={4}
                    placeholder="Won't turn on after a power outage"
                    value={issueDescription}
                    onChange={(e) => setIssueDescription(e.target.value)}
                    disabled={submitting}
                    required
                  />
                </div>

                <div className="form-field">
                  <label htmlFor="request-contact">Contact number</label>
                  <input
                    id="request-contact"
                    type="tel"
                    placeholder="0917 123 4567"
                    value={contactNumber}
                    onChange={(e) => setContactNumber(e.target.value)}
                    disabled={submitting}
                    required
                  />
                </div>

                {formError && (
                  <p className="form-error" role="alert">
                    {formError}
                  </p>
                )}

                <div className="new-request-actions">
                  <button
                    type="submit"
                    className="btn btn-primary"
                    disabled={submitting}
                  >
                    {submitting ? 'Submitting...' : 'Submit request'}
                  </button>
                </div>
              </form>
            </div>
          </section>
        )}

        {activeTab === 'invoices' && (
          <section aria-labelledby="invoices-heading">
            {selectedInvoiceNumber ? (
              <>
                <button type="button" className="btn btn-outline btn-compact invoice-screen-control" onClick={backToInvoices}>Back to invoices</button>
                {invoiceDetailLoading ? <div className="card portal-empty-card"><p className="auth-helper">Loading invoice...</p></div>
                  : invoiceDetailError ? <div className="card portal-empty-card"><p className="form-error" role="alert">{invoiceDetailError}</p></div>
                    : invoiceDetail && <article className="card invoice-print-view">
                      <div className="invoice-actions invoice-screen-control"><button type="button" className="btn btn-primary" onClick={() => window.print()}>Print / Save as PDF</button></div>
                      <div className="invoice-header"><div><h1>{invoiceDetail.shopName || 'PCFix'}</h1><p>Repair service invoice</p></div><div><span>Invoice</span><strong>{invoiceDetail.invoiceNumber}</strong><span>Issued {new Date(invoiceDetail.issuedAt).toLocaleDateString()}</span></div></div>
                      <div className="invoice-customer-grid"><div><h2>Bill to</h2><p>{invoiceDetail.customerName}</p><p>{invoiceDetail.contactNumber || '—'}</p></div><div><h2>Repair ticket</h2><p>{invoiceDetail.ticketNumber}</p><p>{invoiceDetail.brandModel} ({invoiceDetail.deviceType})</p><p>{invoiceDetail.issueDescription}</p></div></div>
                      <table className="invoice-items-table"><thead><tr><th>Description</th><th>Qty</th><th>Unit price</th><th>Line total</th></tr></thead><tbody>{invoiceDetail.items.map((item, index) => <tr key={`${item.description}-${index}`}><td>{item.description}</td><td>{item.quantity}</td><td>₱{Number(item.unitPrice).toFixed(2)}</td><td>₱{Number(item.lineTotal).toFixed(2)}</td></tr>)}</tbody></table>
                      <div className="invoice-totals"><p><span>Subtotal</span><strong>₱{Number(invoiceDetail.subtotal).toFixed(2)}</strong></p><p className="invoice-total"><span>Total</span><strong>₱{Number(invoiceDetail.total).toFixed(2)}</strong></p></div>
                      <p className="invoice-payment-status">Payment status: <span className={`status-badge ${invoiceDetail.status === 'PAID' ? 'status-badge--green' : 'status-badge--amber'}`}>{invoiceDetail.status}</span></p>
                    </article>}
              </>
            ) : <>
              <h1 id="invoices-heading" className="portal-heading">Invoices</h1>
              {invoiceError && <p className="form-error" role="alert">{invoiceError}</p>}
              {invoiceLoading ? <div className="card portal-empty-card"><p className="auth-helper">Loading invoices...</p></div>
                : invoices.length === 0 ? <div className="card portal-empty-card"><p className="portal-empty-title">No invoices yet. Your invoice will appear here once your repair is billed.</p></div>
                  : <div className="repair-list">{invoices.map((invoice) => <article key={invoice.invoiceNumber} className="card repair-item-card"><div className="repair-item-top"><div className="repair-item-info"><div className="repair-item-title-row"><strong className="repair-ticket-code">{invoice.invoiceNumber}</strong><span className={`status-badge ${invoice.status === 'PAID' ? 'status-badge--green' : 'status-badge--amber'}`}>{invoice.status}</span></div><p className="repair-device-name">{invoice.ticketNumber} · {invoice.device}</p><p className="repair-issue-text">Total: ₱{Number(invoice.total).toFixed(2)} · Issued {new Date(invoice.issuedAt).toLocaleDateString()}</p></div><button type="button" className="btn btn-outline btn-compact" onClick={() => openInvoice(invoice.invoiceNumber)}>View invoice</button></div></article>)}</div>}
            </>}
          </section>
        )}
      </main>
    </div>
  );
}

export default function Dashboard({ user, onSignOut }) {
  const [ownerScreen, setOwnerScreen] = useState('staff');
  const role = user.role?.toUpperCase();
  if (role === 'SHOP_MANAGER') {
    return <ManagerAssignments user={user} onSignOut={onSignOut} />;
  }
  if (role === 'TECHNICIAN') {
    return <TechnicianTickets user={user} onSignOut={onSignOut} />;
  }
  if (role === 'SHOP_OWNER') {
    if (ownerScreen === 'billing') return <CashierBilling user={user} onSignOut={onSignOut} isOwner onBack={() => setOwnerScreen('staff')} />;
    if (ownerScreen === 'inventory') return <InventoryDashboard user={user} onSignOut={onSignOut} isOwner onBack={() => setOwnerScreen('staff')} />;
    if (ownerScreen === 'reports') return <OwnerReports user={user} onSignOut={onSignOut} onBack={() => setOwnerScreen('staff')} />;
    return <OwnerStaffAccounts user={user} onSignOut={onSignOut} onOpenBilling={() => setOwnerScreen('billing')} onOpenInventory={() => setOwnerScreen('inventory')} onOpenReports={() => setOwnerScreen('reports')} />;
  }
  if (role === 'INVENTORY_STAFF') return <InventoryDashboard user={user} onSignOut={onSignOut} />;
  if (role === 'CASHIER') {
    return <CashierBilling user={user} onSignOut={onSignOut} />;
  }
  if (role === 'CUSTOMER') {
    return <CustomerDashboard user={user} onSignOut={onSignOut} />;
  }
  return <div className="portal-shell">
    <header className="portal-header"><div className="portal-header-inner"><div className="portal-top-row">
      <div className="brand-mark"><span className="brand-pc">PC</span><span className="brand-fix">Fix</span></div>
      <div className="portal-user-controls"><span className="portal-user-name">{user.fullName}</span><span className="status-badge status-badge--green">{role?.replaceAll('_', ' ') || 'Unknown role'}</span><button type="button" className="btn btn-outline btn-compact" onClick={onSignOut}>Sign out</button></div>
    </div></div></header>
    <main className="portal-main"><section className="card portal-empty-card"><h1 className="portal-heading">This screen is coming soon</h1><p className="auth-helper">Your role: {role?.replaceAll('_', ' ') || 'Unknown role'}</p></section></main>
  </div>;
}
