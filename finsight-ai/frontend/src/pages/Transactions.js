import React, { useEffect, useState } from 'react';
import { getAllTransactions } from '../services/api';
import toast from 'react-hot-toast';

export default function Transactions() {
  const [txns,    setTxns]    = useState([]);
  const [search,  setSearch]  = useState('');
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    getAllTransactions()
      .then(r => setTxns(r.data.data))
      .catch(() => toast.error('Failed to load transactions'))
      .finally(() => setLoading(false));
  }, []);

  const filtered = txns.filter(t =>
    [t.merchant, t.category, t.transactionType].join(' ').toLowerCase()
      .includes(search.toLowerCase())
  );

  const fmt = n => `Rs. ${Number(n).toLocaleString('en-IN', { minimumFractionDigits:2 })}`;
  const date = d => d ? new Date(d).toLocaleDateString('en-IN',
    { day:'2-digit', month:'short', year:'numeric' }) : '-';

  if (loading) return <div style={{ display:'flex', justifyContent:'center', paddingTop:80 }}><div className="spinner" /></div>;

  return (
    <div>
      <div className="page-header">
        <h1>Transactions</h1>
        <p>{txns.length} total transactions</p>
      </div>

      <div className="card">
        <div style={{ display:'flex', justifyContent:'space-between', alignItems:'center', marginBottom:16 }}>
          <input
            style={{ padding:'9px 14px', borderRadius:8, border:'1.5px solid var(--border)',
                     fontSize:14, width:280, outline:'none' }}
            placeholder="Search merchant, category..."
            value={search} onChange={e => setSearch(e.target.value)}
          />
          <span style={{ color:'var(--gray)', fontSize:13 }}>{filtered.length} results</span>
        </div>

        {filtered.length === 0
          ? <p style={{ textAlign:'center', color:'var(--gray)', padding:40 }}>No transactions found</p>
          : (
          <div style={{ overflowX:'auto' }}>
            <table>
              <thead>
                <tr>
                  <th>Date</th><th>Merchant</th><th>Category</th>
                  <th>Amount</th><th>Type</th><th>UPI App</th>
                </tr>
              </thead>
              <tbody>
                {filtered.map(t => (
                  <tr key={t.id}>
                    <td>{date(t.createdAt)}</td>
                    <td><strong>{t.merchant || '-'}</strong></td>
                    <td>
                      <span className={`badge badge-${(t.category||'other').toLowerCase()}`}>
                        {t.category || 'Other'}
                      </span>
                    </td>
                    <td style={{ fontWeight:700,
                      color: t.transactionType==='CREDIT' ? 'var(--green)' : 'var(--red)' }}>
                      {t.transactionType==='CREDIT' ? '+' : '-'}{fmt(t.amount)}
                    </td>
                    <td>
                      <span className={`badge badge-${t.transactionType?.toLowerCase()}`}>
                        {t.transactionType}
                      </span>
                    </td>
                    <td style={{ fontSize:12, color:'var(--gray)' }}>{t.upiApp || '-'}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>
    </div>
  );
}
