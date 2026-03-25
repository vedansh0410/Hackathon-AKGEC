import React, { useEffect, useState } from 'react';
import { getNotifications, markRead } from '../services/api';
import toast from 'react-hot-toast';

export default function Notifications() {
  const [notifs,  setNotifs]  = useState([]);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    getNotifications()
      .then(r => setNotifs(r.data.data))
      .catch(() => toast.error('Failed to load notifications'))
      .finally(() => setLoading(false));
  }, []);

  const handleRead = async id => {
    await markRead(id);
    setNotifs(notifs.map(n => n.id === id ? {...n, isRead:true} : n));
  };

  if (loading) return <div style={{ display:'flex', justifyContent:'center', paddingTop:80 }}><div className="spinner" /></div>;

  const unread = notifs.filter(n => !n.isRead);

  return (
    <div>
      <div className="page-header">
        <h1>Notifications & Alerts</h1>
        <p>{unread.length} unread alert{unread.length !== 1 ? 's' : ''}</p>
      </div>

      <div className="card">
        {notifs.length === 0 ? (
          <div style={{ textAlign:'center', padding:60, color:'var(--gray)' }}>
            <div style={{ fontSize:48, marginBottom:12 }}>🔔</div>
            <p>No alerts yet. Parse some SMS to start detecting anomalies!</p>
          </div>
        ) : (
          notifs.map(n => (
            <div key={n.id} style={{
              display:'flex', alignItems:'flex-start', justifyContent:'space-between',
              padding:'16px 0', borderBottom:'1px solid var(--border)',
              opacity: n.isRead ? 0.6 : 1,
            }}>
              <div style={{ display:'flex', gap:14, flex:1 }}>
                <div style={{
                  width:40, height:40, borderRadius:10, flexShrink:0,
                  background: n.type==='ANOMALY' ? '#ffebee' : '#e3f2fd',
                  display:'flex', alignItems:'center', justifyContent:'center', fontSize:20
                }}>
                  {n.type === 'ANOMALY' ? '⚠' : n.type === 'SPIKE' ? '💸' : '🔔'}
                </div>
                <div>
                  <p style={{ fontSize:14, fontWeight: n.isRead ? 400 : 600, marginBottom:4 }}>
                    {n.message}
                  </p>
                  <p style={{ fontSize:12, color:'var(--gray)' }}>
                    {n.type} • {n.createdAt ? new Date(n.createdAt)
                      .toLocaleString('en-IN', { day:'2-digit', month:'short',
                                                  hour:'2-digit', minute:'2-digit' }) : ''}
                  </p>
                </div>
              </div>
              {!n.isRead && (
                <button className="btn btn-outline" style={{ fontSize:12, padding:'5px 12px' }}
                  onClick={() => handleRead(n.id)}>
                  Mark Read
                </button>
              )}
            </div>
          ))
        )}
      </div>
    </div>
  );
}
