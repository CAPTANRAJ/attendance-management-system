import { useCallback, useEffect, useState } from 'react';
import { api, apiText, STATUSES } from '../api';

export default function Reports() {
  const [from, setFrom] = useState('');
  const [to, setTo] = useState('');
  const [memberId, setMemberId] = useState('');
  const [status, setStatus] = useState('');
  const [group, setGroup] = useState('');
  const [members, setMembers] = useState([]);
  const [rows, setRows] = useState([]);
  const [total, setTotal] = useState(0);
  const [error, setError] = useState('');
  const [busy, setBusy] = useState(false);

  useEffect(() => {
    api('/api/members').then(setMembers).catch(() => {});
  }, []);

  const query = useCallback(() => {
    const p = new URLSearchParams();
    if (from) p.set('from', from);
    if (to) p.set('to', to);
    if (memberId) p.set('memberId', memberId);
    if (status) p.set('status', status);
    if (group) p.set('group', group);
    return p;
  }, [from, to, memberId, status, group]);

  const load = useCallback(async () => {
    setError('');
    setBusy(true);
    try {
      const p = query();
      p.set('size', '200');
      const data = await api(`/api/attendance?${p.toString()}`);
      setRows(data.content || []);
      setTotal(data.totalElements || 0);
    } catch (e) {
      setError(e.message);
    } finally {
      setBusy(false);
    }
  }, [query]);

  useEffect(() => { load(); }, [load]);

  async function exportCsv() {
    setError('');
    try {
      const csv = await apiText(`/api/attendance/export.csv?${query().toString()}`);
      const url = URL.createObjectURL(new Blob([csv], { type: 'text/csv' }));
      const a = document.createElement('a');
      a.href = url;
      a.download = 'attendance.csv';
      a.click();
      URL.revokeObjectURL(url);
    } catch (e) {
      setError(e.message);
    }
  }

  return (
    <>
      <h1>Reports</h1>
      {error && <div className="error">{error}</div>}
      <div className="card">
        <div className="form-row">
          <label>From<input type="date" value={from} onChange={(e) => setFrom(e.target.value)} /></label>
          <label>To<input type="date" value={to} onChange={(e) => setTo(e.target.value)} /></label>
          <label>Member
            <select value={memberId} onChange={(e) => setMemberId(e.target.value)}>
              <option value="">All members</option>
              {members.map((m) => <option key={m.id} value={m.id}>{m.fullName} ({m.memberCode})</option>)}
            </select>
          </label>
          <label>Status
            <select value={status} onChange={(e) => setStatus(e.target.value)}>
              <option value="">All statuses</option>
              {STATUSES.map((s) => <option key={s} value={s}>{s.replace('_', ' ')}</option>)}
            </select>
          </label>
          <label>Group<input value={group} onChange={(e) => setGroup(e.target.value)} placeholder="Exact group name" /></label>
          <button className="btn secondary" onClick={exportCsv}>Export CSV</button>
        </div>
        <p className="muted">{busy ? 'Loading…' : `${total} record(s) match the filters.`}</p>
        <table>
          <thead><tr><th>Date</th><th>Code</th><th>Name</th><th>Group</th><th>Status</th><th>In</th><th>Out</th><th>Marked by</th></tr></thead>
          <tbody>
            {rows.map((r) => (
              <tr key={r.id}>
                <td>{r.date}</td><td>{r.memberCode}</td><td>{r.memberName}</td><td>{r.groupName || '—'}</td>
                <td><span className={`badge badge-${r.status}`}>{r.status.replace('_', ' ')}</span></td>
                <td>{r.checkIn || '—'}</td><td>{r.checkOut || '—'}</td><td>{r.markedBy || '—'}</td>
              </tr>
            ))}
            {rows.length === 0 && !busy && <tr><td colSpan="8" className="muted">No records match. Mark attendance first, or widen the filters.</td></tr>}
          </tbody>
        </table>
      </div>
    </>
  );
}
