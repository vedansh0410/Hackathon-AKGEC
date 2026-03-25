import React, { useState } from 'react';
import { useNavigate, Link } from 'react-router-dom';
import toast from 'react-hot-toast';
import { login } from '../services/api';

export default function Login() {
  const navigate = useNavigate();
  const [form, setForm] = useState({ usernameOrEmail: '', password: '' });
  const [loading, setLoading] = useState(false);

  const handle = e => setForm({ ...form, [e.target.name]: e.target.value });

  const submit = async e => {
    e.preventDefault();
    setLoading(true);
    try {
      const { data } = await login(form);
      localStorage.setItem('token', data.data.token);
      localStorage.setItem('user', JSON.stringify(data.data));
      toast.success('Welcome back!');
      navigate('/');
    } catch (err) {
      toast.error(err.response?.data?.message || 'Login failed');
    } finally { setLoading(false); }
  };

  return (
    <div style={{ minHeight:'100vh', display:'flex', alignItems:'center',
                  justifyContent:'center', background:'var(--navy)' }}>
      <div className="card" style={{ width:400, padding:40 }}>
        {/* Logo */}
        <div style={{ textAlign:'center', marginBottom:32 }}>
          <div style={{ width:56, height:56, borderRadius:14, background:'var(--accent)',
                        display:'inline-flex', alignItems:'center', justifyContent:'center',
                        fontWeight:900, fontSize:28, color:'#fff', marginBottom:12 }}>F</div>
          <h1 style={{ fontSize:24, fontWeight:800, color:'var(--navy)' }}>FinSight AI</h1>
          <p style={{ color:'var(--gray)', fontSize:14, marginTop:4 }}>Sign in to your account</p>
        </div>

        <form onSubmit={submit} style={{ display:'flex', flexDirection:'column', gap:18 }}>
          <div className="form-group">
            <label>Username or Email</label>
            <input name="usernameOrEmail" value={form.usernameOrEmail}
              onChange={handle} required placeholder="Enter username or email" />
          </div>
          <div className="form-group">
            <label>Password</label>
            <input name="password" type="password" value={form.password}
              onChange={handle} required placeholder="Enter password" />
          </div>
          <button className="btn btn-primary" type="submit" disabled={loading}
            style={{ width:'100%', justifyContent:'center', padding:'12px' }}>
            {loading ? 'Signing in...' : 'Sign In'}
          </button>
        </form>

        <p style={{ textAlign:'center', marginTop:20, fontSize:14, color:'var(--gray)' }}>
          No account? <Link to="/register" style={{ color:'var(--accent)', fontWeight:600 }}>Register</Link>
        </p>
      </div>
    </div>
  );
}
