import React, { useState, useEffect, useCallback } from 'react';
import { getResourceLoad } from '../services/api';

function LoadChart() {
  const [loadData, setLoadData] = useState([]);
  const [loading, setLoading] = useState(true);
  const [days, setDays] = useState(14);

  const fetchData = useCallback(async () => {
    try {
      setLoading(true);
      const today = new Date().toISOString().split('T')[0];
      const end = new Date(Date.now() + days * 86400000).toISOString().split('T')[0];
      const res = await getResourceLoad(today, end);
      setLoadData(res.data);
    } catch (err) {
      console.error(err);
    } finally {
      setLoading(false);
    }
  }, [days]);

  useEffect(() => { fetchData(); }, [fetchData]);

  if (loading) return <div className="loading"><div className="loading-spinner"></div></div>;

  const maxLoad = Math.max(...loadData.map(d => d.loadRate), 100);

  const statusKo = (s) => s === 'CRITICAL' ? '과부하' : s === 'WARNING' ? '주의' : '정상';

  return (
    <div>
      <div className="card-header" style={{ marginBottom: 16 }}>
        <div>
          <h2 className="card-title">자원 부하 그래프</h2>
          <span className="card-subtitle">설비별 가동률 시각화 (80% 이상 적색 표시)</span>
        </div>
        <div style={{ display: 'flex', gap: 8 }}>
          {[7, 14, 30].map(d => (
            <button key={d}
                    className={`btn ${days === d ? 'btn-primary' : 'btn-outline'} btn-sm`}
                    onClick={() => setDays(d)}>
              {d}일
            </button>
          ))}
        </div>
      </div>

      {/* 요약 카드 */}
      <div className="grid-3" style={{ marginBottom: 20 }}>
        <div className="kpi-card">
          <div className="kpi-value success">
            {loadData.filter(d => d.status === 'NORMAL').length}
          </div>
          <div className="kpi-label">정상 (&lt;80%)</div>
        </div>
        <div className="kpi-card">
          <div className="kpi-value warning">
            {loadData.filter(d => d.status === 'WARNING').length}
          </div>
          <div className="kpi-label">주의 (80-90%)</div>
        </div>
        <div className="kpi-card">
          <div className="kpi-value danger">
            {loadData.filter(d => d.status === 'CRITICAL').length}
          </div>
          <div className="kpi-label">과부하 (&gt;90%)</div>
        </div>
      </div>

      {/* 부하 바 차트 */}
      <div className="card">
        {loadData.length === 0 ? (
          <div className="empty-state"><p>부하 데이터가 없습니다. 스케줄링을 먼저 실행하세요.</p></div>
        ) : (
          loadData.map((item, i) => {
            const rate = item.loadRate || 0;
            const barClass = item.status === 'CRITICAL' ? 'critical' :
                           item.status === 'WARNING' ? 'warning' : 'normal';
            return (
              <div key={i} className="load-bar-container" style={{ marginBottom: 16 }}>
                <div className="load-bar-header">
                  <div>
                    <span style={{ fontWeight: 600 }}>{item.resourceName}</span>
                    <span style={{ color: '#64748B', fontSize: 12, marginLeft: 8 }}>
                      {item.totalLoadMinutes}분 / {item.totalCapacityMinutes}분
                    </span>
                  </div>
                  <div style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
                    <span className={`badge badge-${item.status === 'CRITICAL' ? 'danger' :
                                    item.status === 'WARNING' ? 'warning' : 'success'}`}>
                      {statusKo(item.status)}
                    </span>
                    <span style={{ fontWeight: 700, fontSize: 16,
                      color: item.status === 'CRITICAL' ? '#F87171' :
                             item.status === 'WARNING' ? '#FBBF24' : '#34D399' }}>
                      {rate}%
                    </span>
                  </div>
                </div>
                <div className="load-bar-track" style={{ height: 32 }}>
                  <div className={`load-bar-fill ${barClass}`}
                       style={{ width: `${Math.min((rate / maxLoad) * 100, 100)}%` }}>
                    {rate > 15 ? `${rate}%` : ''}
                  </div>
                  <div className="load-threshold" style={{ left: `${(80 / maxLoad) * 100}%` }} />
                </div>
              </div>
            );
          })
        )}
      </div>

      {/* 범례 */}
      <div style={{ display: 'flex', gap: 20, justifyContent: 'center', marginTop: 12, fontSize: 12, color: '#94A3B8' }}>
        <span style={{ display: 'flex', alignItems: 'center', gap: 4 }}>
          <span style={{ width: 14, height: 14, borderRadius: 3, background: 'linear-gradient(90deg, #059669, #34D399)', display: 'inline-block' }} />
          정상 (&lt;80%)
        </span>
        <span style={{ display: 'flex', alignItems: 'center', gap: 4 }}>
          <span style={{ width: 14, height: 14, borderRadius: 3, background: 'linear-gradient(90deg, #D97706, #FBBF24)', display: 'inline-block' }} />
          주의 (80-90%)
        </span>
        <span style={{ display: 'flex', alignItems: 'center', gap: 4 }}>
          <span style={{ width: 14, height: 14, borderRadius: 3, background: 'linear-gradient(90deg, #DC2626, #F87171)', display: 'inline-block' }} />
          과부하 (&gt;90%)
        </span>
        <span style={{ display: 'flex', alignItems: 'center', gap: 4 }}>
          <span style={{ width: 2, height: 14, borderLeft: '2px dashed rgba(220,38,38,0.6)', display: 'inline-block' }} />
          80% 임계선
        </span>
      </div>
    </div>
  );
}

export default LoadChart;
