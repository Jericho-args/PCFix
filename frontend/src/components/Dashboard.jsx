import { useEffect, useState } from 'react';
import { createTicket, fetchMyTickets, fetchTicketDetails } from '../api/client';
import RepairProgressBar from './RepairProgressBar';
import ManagerAssignments from './ManagerAssignments';
import TechnicianTickets from './TechnicianTickets';
import OwnerStaffAccounts from './OwnerStaffAccounts';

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

  const invoiceCandidates = tickets.filter(
    (ticket) => ticket.stage === 'READY_FOR_PICKUP' || ticket.stage === 'COMPLETED'
  );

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
            <h1 id="invoices-heading" className="portal-heading">
              Invoices
            </h1>

            {invoiceCandidates.length === 0 ? (
              <div className="card portal-empty-card">
                <p className="portal-empty-title">No invoices yet</p>
                <p className="auth-helper">
                  Invoices will appear here once a repair reaches Ready for pickup or Completed.
                </p>
              </div>
            ) : (
              <div className="repair-list">
                {invoiceCandidates.map((ticket) => (
                  <article key={ticket.id} className="card repair-item-card">
                    <div className="repair-item-top">
                      <div className="repair-item-info">
                        <div className="repair-item-title-row">
                          <span className="repair-ticket-code">INV-{ticket.ticketCode.replace('TKT-', '')}</span>
                          <span className="status-badge status-badge--green">
                            {ticket.stage === 'COMPLETED' ? 'Paid / Released' : 'Ready for pickup'}
                          </span>
                        </div>
                        <p className="repair-device-name">
                          {ticket.ticketCode} · {ticket.deviceName}
                        </p>
                        {ticket.issueDescription && (
                          <p className="repair-issue-text">{ticket.issueDescription}</p>
                        )}
                      </div>
                    </div>
                  </article>
                ))}
              </div>
            )}
          </section>
        )}
      </main>
    </div>
  );
}

export default function Dashboard({ user, onSignOut }) {
  const role = user.role?.toUpperCase();
  if (role === 'SHOP_MANAGER') {
    return <ManagerAssignments user={user} onSignOut={onSignOut} />;
  }
  if (role === 'TECHNICIAN') {
    return <TechnicianTickets user={user} onSignOut={onSignOut} />;
  }
  if (role === 'SHOP_OWNER') {
    return <OwnerStaffAccounts user={user} onSignOut={onSignOut} />;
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
