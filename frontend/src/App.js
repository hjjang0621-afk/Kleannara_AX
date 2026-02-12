import React, { useState } from 'react';
import Dashboard from './components/Dashboard';
import GanttChart from './components/GanttChart';
import LoadChart from './components/LoadChart';
import OrderManagement from './components/OrderManagement';
import WhatIfSimulator from './components/WhatIfSimulator';
import './App.css';

const TABS = [
  { id: 'dashboard', label: '\uB300\uC2DC\uBCF4\uB4DC', icon: '\u2261' },
  { id: 'gantt', label: '\uAC04\uD2B8 \uCC28\uD2B8', icon: '\u2630' },
  { id: 'load', label: '\uC790\uC6D0 \uBD80\uD558', icon: '\u2593' },
  { id: 'orders', label: '\uC8FC\uBB38 \uAD00\uB9AC', icon: '\u2709' },
  { id: 'whatif', label: '\uAC00\uC0C1 \uBD84\uC11D', icon: '\u2699' },
];

function App() {
  const [activeTab, setActiveTab] = useState('dashboard');

  const renderTab = () => {
    switch (activeTab) {
      case 'dashboard': return <Dashboard />;
      case 'gantt': return <GanttChart />;
      case 'load': return <LoadChart />;
      case 'orders': return <OrderManagement />;
      case 'whatif': return <WhatIfSimulator />;
      default: return <Dashboard />;
    }
  };

  return (
    <div className="app">
      <header className="app-header">
        <div className="header-left">
          <span className="logo-icon">APS</span>
          <h1>생산계획 스케줄링 시스템</h1>
        </div>
        <div className="header-right">
          <span className="header-badge">v1.0</span>
        </div>
      </header>

      <nav className="app-nav">
        {TABS.map(tab => (
          <button
            key={tab.id}
            className={`nav-tab ${activeTab === tab.id ? 'active' : ''}`}
            onClick={() => setActiveTab(tab.id)}
          >
            <span className="nav-icon">{tab.icon}</span>
            <span className="nav-label">{tab.label}</span>
          </button>
        ))}
      </nav>

      <main className="app-main">
        {renderTab()}
      </main>
    </div>
  );
}

export default App;
