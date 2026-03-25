import React, { useEffect, useState } from 'react';
import { Line, Doughnut } from 'react-chartjs-2';
import { Chart as ChartJS, CategoryScale, LinearScale, PointElement,
         LineElement, ArcElement, Tooltip, Legend, Filler } from 'chart.js';
import { getSummary, getDailySpend, getCategorySpend, exportCSV, exportPDF } from '../services/api';
import toast from 'react-hot-toast';

ChartJS.register(CategoryScale, LinearScale, PointElement, LineElement,
                 ArcElement, Tooltip, Legend, Filler);

const COLORS = ['#1e88e5','#2e7d32','#e65100','#6a1b9a','#006064','#bf360c','#37474f'];

export default function Dashboard() {
  const [summary, setSummary]   = useState(null);
  const [daily,   setDaily]     = useState([]);
  const [catData, setCatData]   = useState({});
  const [loading, setLoading]   = useState(true);

  useEffect(() => {
    Promise.all([getSummary(), getDailySpend(), getCategorySpend()])
      .then(([s, d, c]) => {
        setSummary(s.data.data);
        setDaily(d.data.data);
        setCatData(c.data.data);
      })
      .catch(() => toast.error('Failed to load dashboard'))
      .finally(() => setLoading(false));
  }, []);

  if (loading) return (
    <div style={{ display:'flex', justifyContent:'center', paddingTop:80 }}>
      <div className="spinner" />
    </div>
  );

  const lineData = {
    labels: daily.map(d => d.date),
    datasets: [{
      label: 'Daily Spend (Rs.)',
      data: daily.map(d => d.total),
      borderColor: '#1e88e5',
      backgroundColor: 'rgba(30,136,229,0.08)',
      tension: 0.4, fill: true, pointRadius: 3
    }]
  };

  const catLabels = Object.keys(catData);
  const donutData = {
    labels: catLabels,
    datasets: [{
      data: catLabels.map(k => catData[k]),
      backgroundColor: COLORS,
      borderWidth: 2
    }]
  };

  const topMerchants = Object.entries(summary?.topMerchants || {}).slice(0,5);

  return (
    <div>
      <div className="page-header">
        <h1>Dashboard</h1>
        <p>Your financial overview at a glance</p>
      </div>

      {/* Stat cards */}
      <div className="grid-4" style={{ marginBottom:24 }}>
        {[
          { label:'Total Spend',    value:`Rs. ${(summary?.totalSpend||0).toLocaleString('en-IN',{maximumFractionDigits:0})}`, color:'var(--accent)' },
          { label:'Transactions',   value:summary?.transactionCount||0,  color:'var(--green)'  },
          { label:'Categories',     value:catLabels.length,              color:'var(--orange)' },
          { label:'Top Merchant',   value:topMerchants[0]?.[0]||'-',     color:'var(--navy)'   },
        ].map(s => (
          <div className="stat-card" key={s.label} style={{ borderLeftColor:s.color }}>
            <div className="stat-value" style={{ color:s.color }}>{s.value}</div>
            <div className="stat-label">{s.label}</div>
          </div>
        ))}
      </div>

      {/* Charts row */}
      <div className="grid-2" style={{ marginBottom:24 }}>
        <div className="card">
          <h3 style={{ marginBottom:16, fontSize:16, fontWeight:700 }}>Spending Trend (Last 30 Days)</h3>
          {daily.length > 0
            ? <Line data={lineData} options={{ responsive:true, plugins:{legend:{display:false}} }} />
            : <p style={{ color:'var(--gray)', textAlign:'center', padding:40 }}>No data yet</p>}
        </div>
        <div className="card">
          <h3 style={{ marginBottom:16, fontSize:16, fontWeight:700 }}>Category Breakdown</h3>
          {catLabels.length > 0
            ? <Doughnut data={donutData} options={{ responsive:true, plugins:{legend:{position:'right'}} }} />
            : <p style={{ color:'var(--gray)', textAlign:'center', padding:40 }}>No data yet</p>}
        </div>
      </div>

      {/* Top merchants + Export */}
      <div className="grid-2">
        <div className="card">
          <h3 style={{ marginBottom:16, fontSize:16, fontWeight:700 }}>Top Merchants</h3>
          {topMerchants.length > 0 ? (
            <table>
              <thead><tr><th>Merchant</th><th>Transactions</th></tr></thead>
              <tbody>
                {topMerchants.map(([m,c]) => (
                  <tr key={m}><td>{m}</td><td>{c}</td></tr>
                ))}
              </tbody>
            </table>
          ) : <p style={{ color:'var(--gray)' }}>No data yet</p>}
        </div>

        <div className="card">
          <h3 style={{ marginBottom:16, fontSize:16, fontWeight:700 }}>Export Reports</h3>
          <p style={{ color:'var(--gray)', fontSize:14, marginBottom:20 }}>
            Download your transaction data and financial reports.
          </p>
          <div style={{ display:'flex', gap:12 }}>
            <button className="btn btn-success" onClick={exportCSV}>⬇ Export CSV</button>
            <button className="btn btn-primary" onClick={exportPDF}>⬇ Export PDF</button>
          </div>
        </div>
      </div>
    </div>
  );
}
