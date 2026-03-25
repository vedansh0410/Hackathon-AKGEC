import React, { useState } from 'react';
import { Outlet, NavLink, useNavigate } from 'react-router-dom';
import { FiHome, FiList, FiBarChart2, FiMessageSquare, FiBell, FiLogOut, FiMenu, FiX } from 'react-icons/fi';

const NAV = [
  { to: '/',              icon: <FiHome />,         label: 'Dashboard'     },
  { to: '/transactions',  icon: <FiList />,         label: 'Transactions'  },
  { to: '/analytics',     icon: <FiBarChart2 />,    label: 'Analytics'     },
  { to: '/parse',         icon: <FiMessageSquare />,label: 'Parse SMS'     },
  { to: '/notifications', icon: <FiBell />,         label: 'Alerts'        },
];

export default function Layout() {
  const navigate = useNavigate();
  const [open, setOpen] = useState(true);
  const user = JSON.parse(localStorage.getItem('user') || '{}');

  const logout = () => { localStorage.clear(); navigate('/login'); };

  return (
    <div style={{ display:'flex', minHeight:'100vh' }}>
      {/* Sidebar */}
      <aside style={{
        width: open ? 230 : 64, transition: 'width .25s',
        background: 'var(--navy)', color:'#fff', display:'flex',
        flexDirection:'column', flexShrink:0
      }}>
        {/* Logo */}
        <div style={{ padding:'20px 16px', borderBottom:'1px solid #1e3a5f',
                      display:'flex', alignItems:'center', gap:10 }}>
          <div style={{ width:36,height:36, borderRadius:10,
                        background:'var(--accent)', display:'flex',
                        alignItems:'center', justifyContent:'center',
                        fontWeight:900, fontSize:18, flexShrink:0 }}>F</div>
          {open && <span style={{ fontWeight:800, fontSize:16 }}>FinSight AI</span>}
        </div>

        {/* Toggle */}
        <button onClick={() => setOpen(!open)}
          style={{ background:'none', border:'none', color:'#90caf9',
                   padding:'12px 20px', cursor:'pointer', textAlign:'left',
                   fontSize:18, display:'flex' }}>
          {open ? <FiX /> : <FiMenu />}
        </button>

        {/* Nav links */}
        <nav style={{ flex:1, padding:'8px 0' }}>
          {NAV.map(({ to, icon, label }) => (
            <NavLink key={to} to={to} end={to==='/'} style={({ isActive }) => ({
              display:'flex', alignItems:'center', gap:12,
              padding:'12px 20px', color: isActive ? '#fff' : '#90caf9',
              background: isActive ? 'rgba(30,136,229,0.25)' : 'transparent',
              borderLeft: isActive ? '3px solid var(--accent)' : '3px solid transparent',
              textDecoration:'none', fontSize:14, fontWeight: isActive ? 700 : 400,
              transition:'all .2s'
            })}>
              <span style={{ fontSize:18, flexShrink:0 }}>{icon}</span>
              {open && <span>{label}</span>}
            </NavLink>
          ))}
        </nav>

        {/* User + logout */}
        {open && (
          <div style={{ padding:'16px', borderTop:'1px solid #1e3a5f' }}>
            <div style={{ fontSize:13, color:'#90caf9', marginBottom:8 }}>
              {user.username || 'User'}<br />
              <span style={{ fontSize:11, color:'#546e7a' }}>{user.role || 'USER'}</span>
            </div>
            <button onClick={logout} className="btn btn-outline" style={{
              width:'100%', justifyContent:'center',
              color:'#ef9a9a', borderColor:'#ef9a9a'
            }}>
              <FiLogOut /> Logout
            </button>
          </div>
        )}
      </aside>

      {/* Main content */}
      <main style={{ flex:1, padding:'32px', overflowY:'auto',
                     background:'#f0f4f8' }}>
        <Outlet />
      </main>
    </div>
  );
}
