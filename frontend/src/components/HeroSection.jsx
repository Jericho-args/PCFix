import RepairProgressBar from './RepairProgressBar';

export default function HeroSection({ previewTicket }) {
  const ticketCode = previewTicket?.ticketCode || 'TKT-1038';
  const deviceName = previewTicket?.deviceName || 'Lenovo IdeaPad 3 (laptop)';
  const stage = previewTicket?.stage || 'REPAIRING';

  return (
    <section className="hero-column" aria-labelledby="hero-heading">
      <div className="brand-mark">
        <span className="brand-pc">PC</span>
        <span className="brand-fix">Fix</span>
      </div>

      <h1 id="hero-heading" className="hero-title">
        Know where your repair stands.
      </h1>

      <p className="hero-subtitle">
        Send in your device details, then follow the repair from drop-off to
        pickup. No phone calls, no paper stub.
      </p>

      <div className="card ticket-preview-card">
        <p className="ticket-label">Repair ticket</p>
        <p className="ticket-code">{ticketCode}</p>
        <p className="ticket-device">{deviceName}</p>
        <hr className="ticket-divider" />
        <RepairProgressBar currentStage={stage} />
      </div>
    </section>
  );
}
