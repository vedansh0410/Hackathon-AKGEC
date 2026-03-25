import React, { useEffect, useState } from 'react';
import { Bar, Doughnut } from 'react-chartjs-2';
import { Chart as ChartJS, CategoryScale, LinearScale, BarElement,
         ArcElement, Tooltip, Legend } from 'chart.js';
import { getDailySpend, getCategorySpend, getMerchantCount } from '../services/api';
import toast from 'react-hot-toast';

ChartJS.register(CategoryScale, LinearScale, BarElement, ArcElement, Tooltip, Legend);

const PALETTE = ['#1e88e5','#2e7d32','#e65100','#6a1b9a','#006064','#bf360c','#37474f','#1565c0'];

export default function Analytics() {
  const [daily,     setDaily]     = useState([]);
  const [catData,   setCatData]   = useState({});
  const [merchants, setMerchants] = useState({});
  const [loading,   setLoading]   = useState(true);

  useEffect(() => {
    Promise.all([getDailySpend(), getCategorySpend(), getMerchantCount()])
      .then(([d, c, m]) => {
        setDaily(d.data.data);
        setCatData(c.data.data);
        setMerchants(m.data.data);
      })
      .catch(() => toast.error('Failed to load analytics'))
      .finally(() => setLoading(false));
  }, []);

  if (loading) return <div style={{ display:'flex', justifyContent:'center', paddingTop:80 }}><div className="spinner" /></div>;

  const barData = {
    labels: daily.map(d => d.date),
    datasets: [{ label:'Daily Spend (Rs.)', data: daily.map(d => d.total),
                 backgroundColor:'rgba(30,136,229,0.7)', borderRadius:4 }]
  };

  const catKeys = Object.keys(catData);
  const donut = {
    labels: catKeys,
    datasets: [{ data: catKeys.map(k => catData[k]),
                 backgroundColor: PALETTE, borderWidth:2 }]
  };

  const topM = Object.entries(merchants).sort((a,b) => b[1]-a[1]).slice(0,8);
  const merchantBar = {
    labels: topM.map(([m]) => m),
    datasets: [{ label:'Transactions', data: topM.map(([,c]) => c),
                 backgroundColor: PALETTE, borderRadius:4 }]
  };

  const totalSpend = catKeys.reduce((s,k) => s + catData[k], 0);

  return (
    <div>
      <div className="page-header">
        <h1>Analytics</h1>
        <p>Deep insights into your spending patterns</p>
      </div>

      {/* Summary row */}
      <div className="grid-3" style={{ marginBottom:24 }}>
        {[
          { label:'Total Categories', value: catKeys.length,    color:'var(--accent)' },
          { label:'Total Spend',      value:`Rs.${(totalSpend||0).toLocaleString('en-IN',{maximumFractionDigits:0})}`, color:'var(--green)' },
          { label:'Unique Merchants', value: Object.keys(merchants).length, color:'var(--orange)' },
        ].map(s => (
          <div className="stat-card" key={s.label} style={{ borderLeftColor:s.color }}>
            <div className="stat-value" style={{ color:s.color }}>{s.value}</div>
            <div className="stat-label">{s.label}</div>
          </div>
        ))}
      </div>

      {/* Daily spend bar chart */}
      <div className="card" style={{ marginBottom:24 }}>
        <h3 style={{ marginBottom:16, fontSize:16, fontWeight:700 }}>Daily Spend — Last 30 Days</h3>
        {daily.length > 0
          ? <Bar data={barData} options={{ responsive:true, plugins:{legend:{display:false}} }} />
          : <p style={{ color:'var(--gray)', textAlign:'center', padding:40 }}>No data available</p>}
      </div>

      {/* Category + Merchant charts */}
      <div className="grid-2">
        <div className="card">
          <h3 style={{ marginBottom:16, fontSize:16, fontWeight:700 }}>Category Breakdown</h3>
          {catKeys.length > 0
            ? <>
                <Doughnut data={donut} options={{ responsive:true, plugins:{legend:{position:'right'}} }} />
                <div style={{ marginTop:16 }}>
                  {catKeys.map((k,i) => (
                    <div key={k} style={{ display:'flex', justifyContent:'space-between',
                                          padding:'5px 0', borderBottom:'1px solid var(--border)',
                                          fontSize:13 }}>
                      <span style={{ display:'flex', alignItems:'center', gap:8 }}>
                        <span style={{ width:12,height:12,borderRadius:3,
                                       background:PALETTE[i%PALETTE.length],display:'inline-block' }} />
                        {k}
                      </span>
                      <strong>Rs. {catData[k].toLocaleString('en-IN',{maximumFractionDigits:0})}</strong>
                    </div>
                  ))}
                </div>
              </>
            : <p style={{ color:'var(--gray)', textAlign:'center', padding:40 }}>No data available</p>}
        </div>

        <div className="card">
          <h3 style={{ marginBottom:16, fontSize:16, fontWeight:700 }}>Top Merchants by Frequency</h3>
          {topM.length > 0
            ? <Bar data={merchantBar} options={{ indexAxis:'y', responsive:true,
                plugins:{legend:{display:false}} }} />
            : <p style={{ color:'var(--gray)', textAlign:'center', padding:40 }}>No data available</p>}
        </div>
      </div>
    </div>
  );
}
