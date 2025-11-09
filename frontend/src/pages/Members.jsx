import { useEffect, useState } from 'react';
import { api } from '../api';
import { useAuth } from '../AuthContext';

const empty = { memberCode: '', fullName: '', email: '', phone: '', groupName: '' };

export default function Members() {
  const { isAdmin } = useAuth();
  const [members, setMembers] = useState([]);
  const [form, setForm] = useState(empty);
  const [editingId, setEditingId] = useState(null);
  const [search, setSearch] = useState('');
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');
  const [busy, setBusy] = useState(false);

  async function load() {
    try {
      setMembers(await api('/api/members'));
    } catch (e) {
      setError(e.message);
    }
  }

  useEffect(() => { load(); }, []);

  const set = (k) => (e) => setForm({ ...form, [k]: e.target.value });

  async function submit(e) {
    e.preventDefault();
    setError(''); setSuccess(''); setBusy(true);
    try {
      if (editingId) {
        await api(`/api/members/${editingId}`, { method: 'PUT', body: JSON.stringify(form) });
        setSuccess('Member updated.');
      } else {
        await api('/api/members', { method: 'POST', body: JSON.stringify(form) });
        setSuccess('Member added.');
      }
      setForm(empty);
      setEditingId(null);
      await load();
    } catch (err) {
      setError(err.message);
    } finally {
      setBusy(false);
    }
  }

  async function deactivate(id) {
    if (!window.confirm('Deactivate this member? They can no longer be marked.')) return;
    try {
      await api(`/api/members/${id}/deactivate`, { method: 'PATCH' });
      await load();
    } catch (e) {
      setError(e.message);
    }
  }

  function edit(m) {
    setEditingId(m.id);
    setForm({ memberCode: m.memberCode, fullName: m.fullName, email: m.email, phone: m.phone || '', groupName: m.groupName || '' });
  }

  const visible = members.filter((m) =>
    `${m.fullName} ${m.memberCode} ${m.email} ${m.groupName || ''}`.toLowerCase().includes(search.toLowerCase()));

  return (
    <>
      <h1>Members</h1>
      {error && <div className="error">{error}</div>}
      {success && <div className="success">{success}</div>}
      {!isAdmin && <p className="muted">You can view members. Only ADMIN can add or edit them.</p>}

      {isAdmin && (
        <form className="card" onSubmit={submit}>
          <h2>{editingId ? 'Edit member' : 'Add member'}</h2>
          <div className="form-row">
            <label>Code<input value={form.memberCode} onChange={set('memberCode')} required /></label>
            <label>Full name<input value={form.fullName} onChange={set('fullName')} required /></label>
            <label>Email<input type="email" value={form.email} onChange={set('email')} required /></label>
            <label>Phone<input value={form.phone} onChange={set('phone')} /></label>
            <label>Group<input value={form.groupName} onChange={set('groupName')} placeholder="Team, department…" /></label>
          </div>
          <button className="btn" disabled={busy}>{editingId ? 'Save changes' : 'Add member'}</button>
          {editingId && (
            <button type="button" className="btn secondary" onClick={() => { setEditingId(null); setForm(empty); }}>Cancel</button>
          )}
        </form>
      )}

      <div className="card">
        <div className="form-row">
          <label>Search<input value={search} onChange={(e) => setSearch(e.target.value)} placeholder="Name, code, email, group" /></label>
        </div>
        <table>
          <thead><tr><th>Code</th><th>Name</th><th>Email</th><th>Phone</th><th>Group</th><th>Status</th>{isAdmin && <th>Actions</th>}</tr></thead>
          <tbody>
            {visible.map((m) => (
              <tr key={m.id}>
                <td>{m.memberCode}</td><td>{m.fullName}</td><td>{m.email}</td><td>{m.phone || '—'}</td><td>{m.groupName || '—'}</td>
                <td>{m.active ? <span className="badge badge-PRESENT">Active</span> : <span className="badge badge-ABSENT">Inactive</span>}</td>
                {isAdmin && (
                  <td>
                    <button className="btn secondary small" onClick={() => edit(m)}>Edit</button>{' '}
                    {m.active && <button className="btn danger small" onClick={() => deactivate(m.id)}>Deactivate</button>}
                  </td>
                )}
              </tr>
            ))}
            {visible.length === 0 && <tr><td colSpan="7" className="muted">No members found.</td></tr>}
          </tbody>
        </table>
      </div>
    </>
  );
}
