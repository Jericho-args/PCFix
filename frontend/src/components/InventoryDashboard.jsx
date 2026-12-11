import { useCallback, useEffect, useState } from 'react';
import { adjustInventoryStock, createInventoryPart, fetchInventoryParts, fetchLowStockParts, setInventoryPartActive, updateInventoryPart } from '../api/client';

const peso = (amount) => `₱${Number(amount || 0).toFixed(2)}`;

export default function InventoryDashboard({ user, onSignOut, isOwner = false, onBack }) {
  const [parts, setParts] = useState([]);
  const [lowParts, setLowParts] = useState(null);
  const [search, setSearch] = useState('');
  const [lowOnly, setLowOnly] = useState(false);
  const [loading, setLoading] = useState(true);
  const [form, setForm] = useState(null);
  const [error, setError] = useState('');
  const [lowStockError, setLowStockError] = useState('');
  const [success, setSuccess] = useState('');
  const [saving, setSaving] = useState(false);

  const load = useCallback(async () => {
    const [partsResult, lowStockResult] = await Promise.allSettled([fetchInventoryParts(search, lowOnly), fetchLowStockParts()]);
    if (partsResult.status === 'fulfilled') { setParts(partsResult.value); setError(''); }
    else { setParts([]); setError(partsResult.reason.message || 'Unable to load inventory.'); }
    if (lowStockResult.status === 'fulfilled') { setLowParts(lowStockResult.value); setLowStockError(''); }
    else { setLowParts(null); setLowStockError(lowStockResult.reason.message || 'Low-stock count is temporarily unavailable.'); }
    setLoading(false);
  }, [search, lowOnly]);
  useEffect(() => {
    let active = true;
    Promise.allSettled([fetchInventoryParts(search, lowOnly), fetchLowStockParts()])
      .then(([partsResult, lowStockResult]) => {
        if (!active) return;
        if (partsResult.status === 'fulfilled') { setParts(partsResult.value); setError(''); }
        else { setParts([]); setError(partsResult.reason.message || 'Unable to load inventory.'); }
        if (lowStockResult.status === 'fulfilled') { setLowParts(lowStockResult.value); setLowStockError(''); }
        else { setLowParts(null); setLowStockError(lowStockResult.reason.message || 'Low-stock count is temporarily unavailable.'); }
      })
      .finally(() => { if (active) setLoading(false); });
    return () => { active = false; };
  }, [search, lowOnly]);

  function openForm(part = null) {
    setError(''); setSuccess('');
    setForm(part ? { id: part.id, name: part.name, sku: part.sku || '', category: part.category || '', quantityInStock: String(part.quantityInStock), minStockThreshold: String(part.minStockThreshold), unitPrice: String(part.unitPrice) }
      : { name: '', sku: '', category: '', quantityInStock: '0', minStockThreshold: '5', unitPrice: '0.00' });
  }
  async function submit(event) {
    event.preventDefault(); setError(''); setSuccess('');
    if (!form.name.trim() || !/^\d+(\.\d{1,2})?$/.test(form.unitPrice) || !/^\d+$/.test(form.quantityInStock) || !/^\d+$/.test(form.minStockThreshold)) {
      setError('Enter a name, non-negative stock and minimum, and a price with up to 2 decimal places.'); return;
    }
    setSaving(true);
    const payload = { ...form, quantityInStock: Number(form.quantityInStock), minStockThreshold: Number(form.minStockThreshold), unitPrice: form.unitPrice };
    try {
      const saved = form.id ? await updateInventoryPart(form.id, payload) : await createInventoryPart(payload);
      setSuccess(`${saved.name} saved.`); setForm(null); await load();
    } catch (err) { setError(err.message || 'Unable to save part.'); }
    finally { setSaving(false); }
  }
  async function stock(part) {
    const quantity = window.prompt(`Quantity to add or subtract for ${part.name}:`, '1');
    if (quantity === null) return;
    const reason = window.prompt('Reason (for example: restock or correction):', 'restock');
    if (reason === null) return;
    if (!/^-?\d+$/.test(quantity) || Number(quantity) === 0) { setError('Enter a non-zero whole-number stock adjustment.'); return; }
    setError(''); setSuccess('');
    try { const result = await adjustInventoryStock(part.id, quantity, reason); setSuccess(`Stock updated for ${result.name}.`); await load(); }
    catch (err) { setError(err.message || 'Unable to adjust stock.'); }
  }
  async function toggleActive(part) {
    if (part.active && !window.confirm(`Deactivate ${part.name}? Existing repair and invoice records will be kept.`)) return;
    try { const updated = await setInventoryPartActive(part.id, !part.active); setSuccess(`${updated.name} ${updated.active ? 'reactivated' : 'deactivated'}.`); await load(); }
    catch (err) { setError(err.message || 'Unable to change part status.'); }
  }

  return <div className="portal-shell">
    <header className="portal-header"><div className="portal-header-inner"><div className="portal-top-row"><div className="brand-mark"><span className="brand-pc">PC</span><span className="brand-fix">Fix</span></div><div className="portal-user-controls"><span className="portal-user-name">{user.fullName}</span><span className="status-badge status-badge--green">{isOwner ? 'Shop owner' : 'Inventory staff'}</span>{onBack && <button className="btn btn-outline btn-compact" type="button" onClick={onBack}>Owner home</button>}<button className="btn btn-outline btn-compact" type="button" onClick={onSignOut}>Sign out</button></div></div></div></header>
    <main className="portal-main">
      <div className="owner-staff-heading"><h1 className="portal-heading">Parts inventory</h1><button className="btn btn-primary" type="button" onClick={() => openForm()}>Add part</button></div>
      {lowParts ? <div className="inventory-low-banner" role="status">{lowParts.length} parts are low on stock.</div> : <p className="form-error" role="alert">{lowStockError || 'Loading low-stock count...'}</p>}
      {success && <p className="portal-success" role="status">{success}</p>}{error && <p className="form-error" role="alert">{error}</p>}
      {form && <section className="card owner-staff-form-card"><div className="owner-staff-heading"><h2>{form.id ? 'Edit part' : 'Add part'}</h2><button type="button" className="btn btn-outline btn-compact" onClick={() => setForm(null)}>Close</button></div><form className="owner-staff-form" onSubmit={submit}>
        {[['name', 'Name'], ['sku', 'SKU'], ['category', 'Category'], ['quantityInStock', 'Stock'], ['minStockThreshold', 'Minimum stock'], ['unitPrice', 'Unit price (₱)']].map(([key, label]) => <label key={key}>{label}<input type={key === 'name' || key === 'sku' || key === 'category' ? 'text' : 'number'} min="0" step={key === 'unitPrice' ? '0.01' : '1'} value={form[key]} onChange={(event) => setForm({ ...form, [key]: event.target.value })} required={['name', 'quantityInStock', 'minStockThreshold', 'unitPrice'].includes(key)} readOnly={Boolean(form.id && key === 'quantityInStock')} /></label>)}
        <div className="owner-staff-form-actions"><button className="btn btn-primary" type="submit" disabled={saving}>{saving ? 'Saving...' : 'Save part'}</button></div>
      </form></section>}
      <div className="inventory-filters"><input aria-label="Search parts" placeholder="Search name, SKU or category" value={search} onChange={(event) => { setLoading(true); setSearch(event.target.value); }} /><label><input type="checkbox" checked={lowOnly} onChange={(event) => { setLoading(true); setLowOnly(event.target.checked); }} /> Low stock only</label></div>
      {loading ? <div className="card portal-empty-card"><p className="auth-helper">Loading parts...</p></div> : parts.length === 0 ? <div className="card portal-empty-card"><p className="portal-empty-title">No parts found.</p></div> :
        <div className="owner-staff-table-wrap"><table className="owner-staff-table"><thead><tr><th>Name</th><th>SKU</th><th>Stock</th><th>Minimum</th><th>Price</th><th>Status</th><th>Actions</th></tr></thead><tbody>{parts.map((part) => <tr key={part.id}><td>{part.name}{part.lowStock && <span className="status-badge status-badge--red inventory-low-badge">Low stock</span>}</td><td>{part.sku || '—'}</td><td>{part.quantityInStock}</td><td>{part.minStockThreshold}</td><td>{peso(part.unitPrice)}</td><td>{part.active ? 'Active' : 'Inactive'}</td><td><div className="owner-staff-actions"><button className="btn btn-outline btn-compact" type="button" onClick={() => openForm(part)}>Edit</button><button className="btn btn-outline btn-compact" type="button" onClick={() => stock(part)}>Restock</button><button className="btn btn-outline btn-compact" type="button" onClick={() => toggleActive(part)}>{part.active ? 'Deactivate' : 'Reactivate'}</button></div></td></tr>)}</tbody></table></div>}
    </main>
  </div>;
}
