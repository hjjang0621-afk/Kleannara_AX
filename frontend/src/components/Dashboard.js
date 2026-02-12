import React, { useState, useEffect, useCallback } from 'react';
import { getDashboard, runScheduling } from '../services/api';

function Dashboard() {
  const [data, setData] = useState(null);
  const [loading, setLoading] = useState(true);
  const [scheduling, setScheduling] = useState(false);
  const [message, setMessage] = useState(null);

  const fetchData = useCallback(async () => {
    try {
      setLoading(true);
      const res = await getDashboard();
      setData(res.data);
    } catch (err) {
      console.error(err);
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => { fetchData(); }, [fetchData]);

  const handleScheduling = async () => {
    try {
      setScheduling(true);
      const res = await runScheduling();
      setMessage({ type: 'success', text: `${res.data.message} (${res.data.workOrderCount}건 작업지시 생성)` });
      fetchData();
    } catch (err) {
      setMessage({ type: 'danger', text: '오류: ' + (err.response?.data?.message || err.message) });
    } finally {
      setScheduling(false);
    }
  };

  if (loading) return <div className="loading"><div className="loading-spinner"></div><p>데이터 로딩 중...</p></div>;
  if (!data) return <div className="empty-state"><p>데이터가 없습니다</p></div>;

  const otif = data.otif || {};
  const bottlenecks = data.bottlenecks || [];
  const orderSummary = data.orderSummary || {};
  const resourceSummary = data.resourceSummary || {};

  const otifRate = otif.otifRate || 0;
  const gaugeColor = otifRate >= 90 ? '#059669' : otifRate >= 70 ? '#D97706' : '#DC2626';
  const gaugeDash = (otifRate / 100) * 251.2;

  return (
    <div>
      <div className="card-header" style={{ marginBottom: 16 }}>
        <div>
          <h2 className="card-title">메인 대시보드</h2>
          <span className="card-subtitle">생산계획 전체 현황</span>
        </div>
        <button className="btn btn-primary btn-lg" onClick={handleScheduling} disabled={scheduling}>
          {scheduling ? '스케줄링 처리 중...' : '스케줄링 실행'}
        </button>
      </div>

      {message && (
        <div className={`alert alert-${message.type}`}>
          {message.text}
          <button style={{ float: 'right', background: 'none', border: 'none', color: 'inherit', cursor: 'pointer' }}
                  onClick={() => setMessage(null)}>X</button>
        </div>
      )}

      {/* KPI 카드 */}
      <div className="grid-4" style={{ marginBottom: 20 }}>
        <div className="kpi-card">
          <div className="kpi-value primary">{orderSummary.total || 0}</div>
          <div className="kpi-label">전체 오더</div>
        </div>
        <div className="kpi-card">
          <div className="kpi-value success">{orderSummary.scheduled || 0}</div>
          <div className="kpi-label">스케줄링 완료</div>
        </div>
        <div className="kpi-card">
          <div className="kpi-value warning">{orderSummary.new || 0}</div>
          <div className="kpi-label">미배정</div>
        </div>
        <div className="kpi-card">
          <div className="kpi-value">{resourceSummary.active || 0} / {resourceSummary.total || 0}</div>
          <div className="kpi-label">가동 중 자원</div>
        </div>
      </div>

      <div className="grid-2">
        {/* OTIF 게이지 */}
        <div className="card">
          <div className="card-header">
            <span className="card-title">납기 준수율 (OTIF)</span>
            <span className="card-subtitle">정시 완납 비율</span>
          </div>
          <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'center', gap: 30 }}>
            <svg width="160" height="160" viewBox="0 0 100 100">
              <circle cx="50" cy="50" r="40" fill="none" stroke="#334155" strokeWidth="10" />
              <circle cx="50" cy="50" r="40" fill="none"
                      stroke={gaugeColor} strokeWidth="10"
                      strokeDasharray={`${gaugeDash} 251.2`}
                      strokeLinecap="round"
                      transform="rotate(-90 50 50)"
                      style={{ transition: 'stroke-dasharray 1s ease' }} />
              <text x="50" y="48" textAnchor="middle" fill={gaugeColor} fontSize="20" fontWeight="700">
                {otifRate}%
              </text>
              <text x="50" y="62" textAnchor="middle" fill="#94A3B8" fontSize="8">
                OTIF
              </text>
            </svg>
            <div>
              <p style={{ fontSize: 14, color: '#94A3B8', marginBottom: 8 }}>
                <span style={{ color: '#34D399', fontWeight: 600 }}>{otif.onTimeOrders || 0}</span>건 납기 준수
              </p>
              <p style={{ fontSize: 14, color: '#94A3B8' }}>
                <span style={{ color: '#F87171', fontWeight: 600 }}>{otif.delayedOrders || 0}</span>건 납기 지연
              </p>
            </div>
          </div>
        </div>

        {/* 병목 공정 Top 3 */}
        <div className="card">
          <div className="card-header">
            <span className="card-title">병목 공정 Top 3</span>
            <span className="card-subtitle">부하율 최상위 설비</span>
          </div>
          {bottlenecks.length === 0 ? (
            <div className="empty-state"><p>스케줄링을 실행하면 병목 공정이 표시됩니다</p></div>
          ) : (
            <div>
              {bottlenecks.map((b, i) => {
                const rate = b.loadRate || 0;
                const barClass = rate >= 90 ? 'critical' : rate >= 80 ? 'warning' : 'normal';
                return (
                  <div key={i} className="load-bar-container">
                    <div className="load-bar-header">
                      <span style={{ fontWeight: 500 }}>
                        <span style={{ color: '#64748B', marginRight: 6 }}>#{i+1}</span>
                        {b.resourceName}
                      </span>
                      <span className={`badge badge-${rate >= 90 ? 'danger' : rate >= 80 ? 'warning' : 'success'}`}>
                        {rate}%
                      </span>
                    </div>
                    <div className="load-bar-track" style={{ height: 20 }}>
                      <div className={`load-bar-fill ${barClass}`} style={{ width: `${Math.min(rate, 100)}%` }} />
                      <div className="load-threshold" style={{ left: '80%' }} />
                    </div>
                  </div>
                );
              })}
            </div>
          )}
        </div>
      </div>

      {/* 납기 지연 오더 */}
      {otif.delayedOrderDetails && otif.delayedOrderDetails.length > 0 && (
        <div className="card" style={{ marginTop: 16 }}>
          <div className="card-header">
            <span className="card-title" style={{ color: '#F87171' }}>납기 지연 오더</span>
          </div>
          <div className="table-container">
            <table>
              <thead>
                <tr>
                  <th>오더 번호</th>
                  <th>납기일</th>
                  <th>완료 예정일</th>
                  <th>지연 일수</th>
                </tr>
              </thead>
              <tbody>
                {otif.delayedOrderDetails.map((d, i) => (
                  <tr key={i}>
                    <td style={{ fontWeight: 500 }}>{d.orderNumber}</td>
                    <td>{d.dueDate}</td>
                    <td style={{ color: '#F87171' }}>{d.plannedEnd}</td>
                    <td><span className="badge badge-danger">+{d.delayDays}일</span></td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      )}
    </div>
  );
}

export default Dashboard;
