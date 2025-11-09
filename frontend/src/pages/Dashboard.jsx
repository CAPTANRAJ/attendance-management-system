import { useEffect, useState } from 'react';
import { api, todayISO } from '../api';

export default function Dashboard() {
  const [date, setDate] = useState(todayISO());
  const [data, setData] = useState(null);
  const [error, setError] = useState('');

  useEffect(() => {
    setError('');
    api(`/api/dashboard?date=${date}`)
      .then(setData)
      .catch((e) => setError(e.message));
  }, [date]);

  if (error) return <><h1>Dashboard</h1><div className="error">{error}</div></>;
  if (!data) return <p>Loading dashboard…</p>;

  return (
    <>
      <h1>Dashboard</h1>
      <div className="form-row">
        <label>Date<input type="date" value={date} onChange={(e) => setDate(e.target.value)} /></label>
      </div>
      <div className="cards">
        <div className="stat"><div className="value">{data.totalMembers}</div><div className="label">Active members</div></div>
        <div className="stat"><div className="value">{data.attendancePercent}%</div><div className="label">Attendance on {data.date}</div></div>
        {Object.entries(data.todayCounts).map(([status, count]) => (
          <div className="stat" key={status}>
            <div className="value">{count}</div>
            <div className="label">{status.replace('_', ' ')}</div>
          </div>
        ))}
      </div>
      <div className="card">
        <h2>Per-member attendance (all time)</h2>
        {data.perMember.length === 0 ? (
          <p className="muted">No members yet. An admin can add members from the Members page.</p>
        ) : (
          <table>
            <thead><tr><th>Code</th><th>Name</th><th>Group</th><th>Marked days</th><th>Present days</th><th>Attendance</th></tr></thead>
            <tbody>
              {data.perMember.map((m) => (
                <tr key={m.memberId}>
                  <td>{m.memberCode}</td><td>{m.fullName}</td><td>{m.groupName || '—'}</td>
                  <td>{m.markedDays}</td><td>{m.presentDays}</td>
                  <td>
                    <div className="bar"><div style={{ width: `${m.percent}%` }} /></div>
                    <span className="muted">{m.percent}%</span>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        )}
      </div>
    </>
  );
}
