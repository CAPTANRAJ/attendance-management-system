import { useCallback, useEffect, useState } from 'react';
import { api, STATUSES, todayISO } from '../api';

export default function MarkAttendance() {
  const [date, setDate] = useState(todayISO());
  const [members, setMembers] = useState([]);
  const [statusByMember, setStatusByMember] = useState({});
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');
  const [busy, setBusy] = useState(false);

  const load = useCallback(async () => {
    setError('');
    try {
      const active = await api('/api/members?onlyActive=true');
      setMembers(active);
      const existing = await api(`/api/attendance?from=${date}&to=${date}&size=200`);
      const map = {};
      (existing.content || []).forEach((r) => { map[r.memberId] = r.status; });
      setStatusByMember((prev) => {
        const next = { ...prev, ...map };
        active.forEach((m) => { if (!next[m.id]) next[m.id] = 'PRESENT'; });
        return next;
      });
    } catch (e) {
      setError(e.message);
    }
  }, [date]);

  useEffect(() => { load(); }, [load]);

  async function submit(e) {
    e.preventDefault();
    setError(''); setSuccess(''); setBusy(true);
    try {
      const entries = members.map((m) => ({
        memberId: m.id,
        status: statusByMember[m.id] || 'PRESENT',
        checkIn: null,
        checkOut: null,
        notes: '',
      }));
      await api('/api/attendance/mark', {
        method: 'POST',
        body: JSON.stringify({ date, entries }),
      });
      setSuccess(`Attendance saved for ${date} (${entries.length} members). Re-marking the same day updates it.`);
      await load();
    } catch (err) {
      setError(err.message);
    } finally {
      setBusy(false);
    }
  }

  return (
    <>
      <h1>Mark Attendance</h1>
      {error && <div className="error">{error}</div>}
      {success && <div className="success">{success}</div>}
      <form onSubmit={submit}>
        <div className="card">
          <div className="form-row">
            <label>Date<input type="date" value={date} onChange={(e) => setDate(e.target.value)} required /></label>
            <button className="btn" disabled={busy || members.length === 0}>
              {busy ? 'Saving…' : 'Save attendance'}
            </button>
          </div>
          {members.length === 0 ? (
            <p className="muted">No active members. An admin needs to add members first.</p>
          ) : (
            <table>
              <thead><tr><th>Code</th><th>Name</th><th>Group</th><th>Status</th></tr></thead>
              <tbody>
                {members.map((m) => (
                  <tr key={m.id}>
                    <td>{m.memberCode}</td><td>{m.fullName}</td><td>{m.groupName || '—'}</td>
                    <td>
                      <select
                        value={statusByMember[m.id] || 'PRESENT'}
                        onChange={(e) => setStatusByMember({ ...statusByMember, [m.id]: e.target.value })}
                      >
                        {STATUSES.map((s) => <option key={s} value={s}>{s.replace('_', ' ')}</option>)}
                      </select>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          )}
        </div>
      </form>
    </>
  );
}
