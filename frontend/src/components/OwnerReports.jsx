import { useEffect, useState } from 'react';
import { fetchOwnerReport } from '../api/client';

const dateText = (date) => `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, '0')}-${String(date.getDate()).padStart(2, '0')}`;
const peso = (value) => `₱${Number(value || 0).toLocaleString('en-PH', { minimumFractionDigits: 2, maximumFractionDigits: 2 })}`;
const initialToday = new Date();
const INITIAL_TO = dateText(initialToday);
const INITIAL_FROM = dateText(new Date(initialToday.getFullYear(), initialToday.getMonth(), initialToday.getDate() - 29));

export default function OwnerReports({ user, onSignOut, onBack }) {
  const [from, setFrom] = useState(INITIAL_FROM);
  const [to, setTo] = useState(INITIAL_TO);
  const [report, setReport] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  async function generate(start = from, end = to) {
    setLoading(true); setError(''); setReport(null);
    try { setReport(await fetchOwnerReport(start, end)); }
    catch (err) { setError(err.message || 'Unable to generate report.'); }
    finally { setLoading(false); }
  }
  useEffect(() => {
    let current = true;
    fetchOwnerReport(INITIAL_FROM, INITIAL_TO)
      .then((data) => { if (current) setReport(data); })
      .catch((err) => { if (current) setError(err.message || 'Unable to generate report.'); })
      .finally(() => { if (current) setLoading(false); });
    return () => { current = false; };
  }, []);

  function quickRange(key) {
    const now = new Date(); const end = dateText(now); let startDate = new Date(now);
    if (key === '7') startDate.setDate(now.getDate() - 6);
    else if (key === '30') startDate.setDate(now.getDate() - 29);
    else startDate = new Date(now.getFullYear(), now.getMonth(), 1);
    const start = dateText(startDate);
    setFrom(start); setTo(end);
    generate(start, end);
  }
  function exportCsv() {
    if (!report) return;
    const rows = [['Section', 'Name', 'Count', 'Amount'],
      ['Summary', 'Tickets received', report.ticketsReceived, ''], ['Summary', 'Tickets completed', report.ticketsCompleted, ''],
      ['Revenue', 'Paid revenue', '', report.paidRevenue], ['Revenue', 'Total issued', '', report.totalIssued], ['Revenue', 'Unpaid', '', report.totalUnpaid],
      ...Object.entries(report.currentStatusCounts).map(([status, count]) => ['Current status', status, count, '']),
      ...report.revenueByDay.map((day) => ['Revenue by day', day.date, '', day.total]),
      ...report.technicians.map((t) => ['Technician', t.name, `assigned ${t.assigned}; completed ${t.completed}`, t.revenue]),
      ...report.topParts.map((p) => ['Part', p.name, p.quantity, p.total])];
    const csv = rows.map((row) => row.map((cell) => `"${String(cell ?? '').replaceAll('"', '""')}"`).join(',')).join('\r\n');
    const url = URL.createObjectURL(new Blob([csv], { type: 'text/csv;charset=utf-8' }));
    const link = document.createElement('a'); link.href = url; link.download = `pcfix-report-${from}-to-${to}.csv`; link.click(); URL.revokeObjectURL(url);
  }
  const maxDaily = Math.max(1, ...(report?.revenueByDay || []).map((day) => Number(day.total)));

  return <div className="portal-shell">
    <header className="portal-header"><div className="portal-header-inner"><div className="portal-top-row"><div className="brand-mark"><span className="brand-pc">PC</span><span className="brand-fix">Fix</span></div><div className="portal-user-controls"><span className="portal-user-name">{user.fullName}</span><span className="status-badge status-badge--green">Shop owner</span>{onBack && <button className="btn btn-outline btn-compact" type="button" onClick={onBack}>Owner home</button>}<button className="btn btn-outline btn-compact" type="button" onClick={onSignOut}>Sign out</button></div></div></div></header>
    <main className="portal-main"><div className="owner-staff-heading"><h1 className="portal-heading">Reports</h1><button type="button" className="btn btn-outline" disabled={!report} onClick={exportCsv}>Export CSV</button></div>
      <div className="report-date-controls"><label>From<input type="date" value={from} onChange={(event) => setFrom(event.target.value)} /></label><label>To<input type="date" value={to} onChange={(event) => setTo(event.target.value)} /></label><button type="button" className="btn btn-outline btn-compact" onClick={() => quickRange('7')}>Last 7 days</button><button type="button" className="btn btn-outline btn-compact" onClick={() => quickRange('30')}>Last 30 days</button><button type="button" className="btn btn-outline btn-compact" onClick={() => quickRange('month')}>This month</button><button type="button" className="btn btn-primary" onClick={() => generate()} disabled={loading}>Generate report</button></div>
      {error && <p className="form-error" role="alert">{error}</p>}{loading && <div className="card portal-empty-card"><p className="auth-helper">Generating report...</p></div>}
      {!loading && report && <>{report.ticketsReceived === 0 && report.ticketsCompleted === 0 && report.paidRevenue === 0 && report.totalIssued === 0 && report.technicians.length === 0 && report.topParts.length === 0 && report.lowStockCount === 0 && <div className="card portal-empty-card"><p className="portal-empty-title">No report data in this date range.</p></div>}<div className="report-summary-cards">{[['Tickets received', report.ticketsReceived], ['Tickets completed', report.ticketsCompleted], ['Total paid revenue', peso(report.paidRevenue)], ['Unpaid amount', peso(report.totalUnpaid)]].map(([label, value]) => <article className="card report-summary-card" key={label}><span>{label}</span><strong>{value}</strong></article>)}</div>
        <div className="report-panels"><section className="card report-panel"><h2>Revenue by day</h2><div className="report-chart">{report.revenueByDay.length === 0 ? <p className="auth-helper">No paid revenue in this date range.</p> : report.revenueByDay.map((day) => <div className="report-bar-column" key={day.date}><span>{peso(day.total)}</span><div className="report-bar" style={{ height: `${Math.max(3, Number(day.total) / maxDaily * 150)}px` }} /><small>{day.date.slice(5)}</small></div>)}</div><p>Labor {peso(report.laborRevenue)} · Parts {peso(report.partsRevenue)}</p></section><section className="card report-panel"><h2>Current ticket status</h2>{Object.entries(report.currentStatusCounts).map(([stage, count]) => <p className="report-status-row" key={stage}><span>{stage.replaceAll('_', ' ')}</span><strong>{count}</strong></p>)}<p>Low stock parts: <strong>{report.lowStockCount}</strong></p></section></div>
        <section className="card report-panel"><h2>Technician performance</h2><div className="owner-staff-table-wrap"><table className="owner-staff-table"><thead><tr><th>Technician</th><th>Assigned</th><th>Completed</th><th>Invoice revenue</th></tr></thead><tbody>{report.technicians.map((tech) => <tr key={tech.name}><td>{tech.name}</td><td>{tech.assigned}</td><td>{tech.completed}</td><td>{peso(tech.revenue)}</td></tr>)}</tbody></table></div></section>
        <section className="card report-panel"><h2>Top parts used</h2>{report.topParts.length === 0 ? <p className="auth-helper">No parts used in this period.</p> : <div className="owner-staff-table-wrap"><table className="owner-staff-table"><thead><tr><th>Part</th><th>Quantity</th><th>Value</th></tr></thead><tbody>{report.topParts.map((part) => <tr key={part.name}><td>{part.name}</td><td>{part.quantity}</td><td>{peso(part.total)}</td></tr>)}</tbody></table></div>}</section>
      </>}
    </main>
  </div>;
}
