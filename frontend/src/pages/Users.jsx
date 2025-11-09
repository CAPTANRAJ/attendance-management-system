import { useEffect, useState } from 'react';
import { api } from '../api';

export default function Users() {
  const [users, setUsers] = useState([]);
  const [error, setError] = useState('');

  useEffect(() => {
    api('/api/users').then(setUsers).catch((e) => setError(e.message));
  }, []);

  return (
    <>
      <h1>Users</h1>
      {error && <div className="error">{error}</div>}
      <div className="card">
        <table>
          <thead><tr><th>Username</th><th>Email</th><th>Role</th><th>Enabled</th></tr></thead>
          <tbody>
            {users.map((u) => (
              <tr key={u.id}>
                <td>{u.username}</td><td>{u.email}</td><td>{u.role}</td><td>{u.enabled ? 'Yes' : 'No'}</td>
              </tr>
            ))}
            {users.length === 0 && <tr><td colSpan="4" className="muted">No users found.</td></tr>}
          </tbody>
        </table>
      </div>
    </>
  );
}
