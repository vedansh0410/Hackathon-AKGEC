import React, { useState } from 'react';
import { parseSMS } from '../services/api';
import toast from 'react-hot-toast';

const SAMPLES = [
  'Dear UPI User, Rs.1,500.00 debited from A/c XX1234 to Amazon via GooglePay on 21-Mar-26.',
  'Your A/c XX5678 is credited with Rs.5000.00 from Salary on 01-Apr-26.',
  'Rs.350 debited from SBI A/c to Swiggy via PhonePe. Ref: 987654321.',
  'INR 2200.00 transferred to Uber via GooglePay on 20-Mar-26. UPI Ref: 112233.',
];

export default function ParseSMS() {
  const [sms,     setSms]     = useState('');
  const [result,  setResult]  = useState(null);
  const [loading, setLoading] = useState(false);

  const submit = async e => {
    e.preventDefault();
    if (!sms.trim()) { toast.error('Enter SMS text'); return; }
    setLoading(true); setResult(null);
    try {
      const { data } = await parseSMS({ smsText: sms });
      setResult(data.data);
      toast.success('SMS parsed successfully!');
    } catch (err) {
      toast.error(err.response?.data?.message || 'Failed to parse SMS');
    } finally { setLoading(false); }
  };

  return (
    <div>
      <div className="page-header">
        <h1>Parse UPI SMS</h1>
        <p>Paste a bank SMS to extract transaction details</p>
      </div>

      <div className="grid-2">
        {/* Input panel */}
        <div className="card">
          <h3 style={{ marginBottom:16, fontSize:16, fontWeight:700 }}>Enter SMS Text</h3>
          <form onSubmit={submit} style={{ display:'flex', flexDirection:'column', gap:16 }}>
            <div className="form-group">
              <label>SMS Text</label>
              <textarea value={sms} onChange={e => setSms(e.target.value)}
                rows={6} placeholder="Paste your bank SMS here..."
                style={{ resize:'vertical' }} />
            </div>
            <button className="btn btn-primary" type="submit" disabled={loading}
              style={{ alignSelf:'flex-start' }}>
              {loading ? 'Parsing...' : '⚡ Parse SMS'}
            </button>
          </form>

          {/* Sample SMS buttons */}
          <div style={{ marginTop:24 }}>
            <p style={{ fontSize:13, fontWeight:600, color:'var(--gray)', marginBottom:10 }}>
              Try a sample SMS:
            </p>
            <div style={{ display:'flex', flexDirection:'column', gap:8 }}>
              {SAMPLES.map((s, i) => (
                <button key={i} className="btn btn-outline"
                  style={{ justifyContent:'flex-start', fontSize:12,
                           textAlign:'left', padding:'8px 12px', whiteSpace:'normal' }}
                  onClick={() => setSms(s)}>
                  {s.substring(0, 70)}...
                </button>
              ))}
            </div>
          </div>
        </div>

        {/* Result panel */}
        <div className="card">
          <h3 style={{ marginBottom:16, fontSize:16, fontWeight:700 }}>Parsed Result</h3>
          {result ? (
            <div style={{ display:'flex', flexDirection:'column', gap:14 }}>
              {[
                { label:'Transaction ID', value:`#${result.id}` },
                { label:'Amount', value:`Rs. ${result.amount?.toLocaleString('en-IN',{minimumFractionDigits:2})}`,
                  color: result.transactionType==='CREDIT' ? 'var(--green)' : 'var(--red)' },
                { label:'Merchant',    value:result.merchant },
                { label:'Category',    value:result.category },
                { label:'Type',        value:result.transactionType },
                { label:'UPI App',     value:result.upiApp },
                { label:'Status',      value:result.status },
              ].map(({ label, value, color }) => (
                <div key={label} style={{ display:'flex', justifyContent:'space-between',
                                          borderBottom:'1px solid var(--border)', paddingBottom:10 }}>
                  <span style={{ fontSize:13, color:'var(--gray)' }}>{label}</span>
                  <strong style={{ fontSize:14, color: color || 'var(--navy)' }}>{value || '-'}</strong>
                </div>
              ))}
              <div style={{ marginTop:8, padding:14, background:'var(--lt-blue)',
                            borderRadius:8, fontSize:12, color:'var(--gray)' }}>
                <strong>Raw SMS:</strong><br />{result.smsText}
              </div>
            </div>
          ) : (
            <div style={{ textAlign:'center', padding:60, color:'var(--gray)' }}>
              <div style={{ fontSize:48, marginBottom:12 }}>📱</div>
              <p>Paste a bank SMS and click Parse to see results</p>
            </div>
          )}
        </div>
      </div>
    </div>
  );
}
