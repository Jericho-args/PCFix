import { useEffect, useState } from 'react';
import { createOwnerStaff, fetchOwnerStaff, resetOwnerStaffPassword, setOwnerStaffActive, updateOwnerStaff } from '../api/client';

const ROLE_OPTIONS = [
  ['SHOP_MANAGER', 'Shop manager'], ['TECHNICIAN', 'Technician'],
  ['INVENTORY_STAFF', 'Inventory staff'], ['CASHIER', 'Cashier'],
];
const roleLabel = (role) => ROLE_OPTIONS.find(([key]) => key === role)?.[1] || role;

export default function OwnerStaffAccounts({ user, onSignOut, onOpenBilling, onOpenInventory, onOpenReports }) {
  const [staff, setStaff] = useState([]);
  const [loading, setLoading] = useState(true);
  const [form, setForm] = useState(null);
  const [mode, setMode] = useState('add');
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');
  const [showPassword, setShowPassword] = useState(false);

  async function loadStaff() {
    setLoading(true);
    try { setStaff(await fetchOwnerStaff()); }
    catch (err) { setStaff([]); setError(err.message || 'Unable to load staff accounts.'); }
    finally { setLoading(false); }
  }

  useEffect(() => { loadStaff(); }, []);

  function openAdd() {
    setMode('add'); setShowPassword(false); setError(''); setSuccess('');
    setForm({ fullName: '', phoneNumber: '', email: '', role: 'TECHNICIAN', password: '' });
  }

  function openEdit(member) {
    setMode('edit'); setError(''); setSuccess('');
    setForm({ id: member.id, fullName: member.fullName, phoneNumber: member.phoneNumber, role: member.role });
  }

  async function submitForm(event) {
    event.preventDefault(); setError(''); setSuccess('');
    if (!form.fullName.trim() || !form.phoneNumber.trim()) { setError('Name and phone are required.'); return; }
    if (mode === 'add' && (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(form.email) || form.password.length < 8)) {
      setError('Enter a valid email and a password of at least 8 characters.'); return;
    }
    setSaving(true);
    try {
      if (mode === 'add') {
        const result = await createOwnerStaff(form);
        setSuccess(`Created ${result.staff.fullName} (${roleLabel(result.staff.role)}).`);
      } else {
        const result = await updateOwnerStaff(form.id, { fullName: form.fullName.trim(), phoneNumber: form.phoneNumber.trim(), role: form.role });
        setSuccess(result.warning ? `${result.staff.fullName} updated. ${result.warning}` : `${result.staff.fullName} updated.`);
      }
      setForm(null); await loadStaff();
    } catch (err) { setError(err.message || 'Unable to save staff account.'); }
    finally { setSaving(false); }
  }

  async function toggleActive(member) {
    const action = member.active ? 'disable' : 'enable';
    if (member.active && !window.confirm(`Disable ${member.fullName}? They will no longer be able to sign in.`)) return;
    setError(''); setSuccess('');
    try {
      const result = await setOwnerStaffActive(member.id, !member.active);
      setStaff((items) => items.map((item) => item.id === member.id ? result.staff : item));
      setSuccess(`${member.fullName} ${action}d.${result.warning ? ` ${result.warning}` : ''}`);
    } catch (err) { setError(err.message || `Unable to ${action} staff account.`); }
  }

  async function handleReset(member) {
    const password = window.prompt(`Enter a new password for ${member.fullName} (at least 8 characters):`);
    if (password === null) return;
    if (password.length < 8) { setError('Password must be at least 8 characters.'); return; }
    setError(''); setSuccess('');
    try { await resetOwnerStaffPassword(member.id, password); setSuccess(`Password reset for ${member.fullName}.`); }
    catch (err) { setError(err.message || 'Unable to reset password.'); }
  }

  return <div className="portal-shell">
    <header className="portal-header"><div className="portal-header-inner"><div className="portal-top-row">
      <div className="brand-mark"><span className="brand-pc">PC</span><span className="brand-fix">Fix</span></div>
      <div className="portal-user-controls"><span className="portal-user-name">{user.fullName}</span><span className="status-badge status-badge--green">Shop owner</span><button type="button" className="btn btn-outline btn-compact" onClick={onSignOut}>Sign out</button></div>
    </div>
      <nav className="portal-tabs" aria-label="Owner navigation">
        <button type="button" className="portal-tab is-active">Staff accounts</button>
        <button type="button" className="portal-tab" onClick={onOpenInventory}>Inventory</button>
        <button type="button" className="portal-tab" onClick={onOpenBilling}>Cashier billing</button>
        <button type="button" className="portal-tab" onClick={onOpenReports}>Reports</button>
      </nav>
    </div></header>
    <main className="portal-main">
      <div className="owner-staff-heading"><h1 className="portal-heading">Staff accounts</h1><button type="button" className="btn btn-primary" onClick={openAdd}>Add staff</button></div>
      {success && <p className="portal-success" role="status">{success}</p>}
      {error && <p className="form-error" role="alert">{error}</p>}
      {form && <section className="card owner-staff-form-card" aria-label={mode === 'add' ? 'Add staff' : 'Edit staff'}>
        <div className="owner-staff-heading"><h2>{mode === 'add' ? 'Add staff account' : 'Edit staff account'}</h2><button type="button" className="btn btn-outline btn-compact" onClick={() => setForm(null)}>Close</button></div>
        <form className="owner-staff-form" onSubmit={submitForm}>
          <label>Full name<input value={form.fullName} onChange={(event) => setForm({ ...form, fullName: event.target.value })} required /></label>
          <label>Phone<input type="tel" value={form.phoneNumber} onChange={(event) => setForm({ ...form, phoneNumber: event.target.value })} required /></label>
          {mode === 'add' && <label>Email<input type="email" value={form.email} onChange={(event) => setForm({ ...form, email: event.target.value })} required /></label>}
          <label>Role<select className="form-select" value={form.role} onChange={(event) => setForm({ ...form, role: event.target.value })}>{ROLE_OPTIONS.map(([value, label]) => <option key={value} value={value}>{label}</option>)}</select></label>
          {mode === 'add' && <label>Initial password<div className="password-input-row"><input type={showPassword ? 'text' : 'password'} minLength="8" autoComplete="new-password" value={form.password} onChange={(event) => setForm({ ...form, password: event.target.value })} required /><button type="button" className="btn btn-outline btn-compact" onClick={() => setShowPassword((shown) => !shown)}>{showPassword ? 'Hide' : 'Show'}</button></div></label>}
          <div className="owner-staff-form-actions"><button type="submit" className="btn btn-primary" disabled={saving}>{saving ? 'Saving...' : mode === 'add' ? 'Create staff account' : 'Save changes'}</button></div>
        </form>
      </section>}
      {loading ? <div className="card portal-empty-card"><p className="auth-helper">Loading staff accounts...</p></div>
        : staff.length === 0 ? <div className="card portal-empty-card"><p className="portal-empty-title">No staff accounts yet</p><p className="auth-helper">Add a staff account to give your team access.</p></div>
          : <div className="owner-staff-table-wrap"><table className="owner-staff-table"><thead><tr><th>Name</th><th>Email</th><th>Phone</th><th>Role</th><th>Status</th><th>Actions</th></tr></thead><tbody>
            {staff.map((member) => <tr key={member.id}><td>{member.fullName}</td><td>{member.email}</td><td>{member.phoneNumber}</td><td><span className="status-badge status-badge--teal">{roleLabel(member.role)}</span></td><td><span className={`status-badge ${member.active ? 'status-badge--green' : 'status-badge--amber'}`}>{member.active ? 'Active' : 'Disabled'}</span></td><td>{ROLE_OPTIONS.some(([role]) => role === member.role) && <div className="owner-staff-actions"><button type="button" className="btn btn-outline btn-compact" onClick={() => openEdit(member)}>Edit</button><button type="button" className="btn btn-outline btn-compact" onClick={() => toggleActive(member)}>{member.active ? 'Disable' : 'Enable'}</button><button type="button" className="btn btn-outline btn-compact" onClick={() => handleReset(member)}>Reset password</button></div>}</td></tr>)}
          </tbody></table></div>}
    </main>
  </div>;
}
