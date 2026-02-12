import React, { useState, useEffect, useCallback } from 'react';
import { getResources, runWhatIf } from '../services/api';

function WhatIfSimulator() {
  const [resources, setResources] = useState([]);
  const [selectedResource, setSelectedResource] = useState(null);
  const [result, setResult] = useState(null);
  const [running, setRunning] = useState(false);
  const [loading, setLoading] = useState(true);

  const fetchResources = useCallback(async () => {
    try {
      setLoading(true);
      const res = await getResources();
      setResources(res.data);
    } catch (err) { console.error(err); }
    finally { setLoading(false); }
  }, []);

  useEffect(() => { fetchResources(); }, [fetchResources]);

  const handleSimulate = async () => {
    if (!selectedResource) return;
    try {
      setRunning(true);
      setResult(null);
      const res = await runWhatIf(selectedResource);
      setResult(res.data);
    } catch (err) {
      alert('오류: ' + (err.response?.data?.message || err.message));
    } finally { setRunning(false); }
  };

  if (loading) return <div className="loading"><div className="loading-spinner"></div></div>;

  const riskColors = { LOW: '#34D399', MEDIUM: '#FBBF24', HIGH: '#F87171' };
  const riskKo = { LOW: '낮음', MEDIUM: '보통', HIGH: '높음' };

  return (
    <div>
      <div className="card-header" style={{marginBottom:16}}>
        <div>
          <h2 className="card-title">가상 분석 (What-If)</h2>
          <span className="card-subtitle">설비 고장 시 납기 영향도 분석 시뮬레이터</span>
        </div>
      </div>

      <div className="card">
        <h4 style={{marginBottom:12,fontSize:14,color:'#94A3B8'}}>시나리오: 설비 비가동 상황</h4>
        <p style={{fontSize:13,color:'#64748B',marginBottom:16}}>
          특정 설비의 가동능력을 0으로 설정했을 때, 영향 받는 오더와 납기 지연 일수를 계산합니다.
          분석할 설비를 선택한 후 "시뮬레이션 실행" 버튼을 클릭하세요.
        </p>

        <div style={{display:'flex',gap:12,alignItems:'flex-end',flexWrap:'wrap'}}>
          <div className="form-group" style={{flex:1,minWidth:250,marginBottom:0}}>
            <label>대상 설비 (가동능력 = 0 가정)</label>
            <select value={selectedResource || ''} onChange={e=>setSelectedResource(parseInt(e.target.value))}>
              <option value="">-- 설비를 선택하세요 --</option>
              {resources.filter(r=>r.status==='ACTIVE').map(r=>(
                <option key={r.id} value={r.id}>{r.resourceName} ({r.location})</option>
              ))}
            </select>
          </div>
          <button className="btn btn-warning btn-lg" onClick={handleSimulate}
                  disabled={!selectedResource || running}
                  style={{marginBottom:0}}>
            {running ? '분석 중...' : '시뮬레이션 실행'}
          </button>
        </div>
      </div>

      {result && (
        <div style={{marginTop:16}}>
          {/* 리스크 요약 */}
          <div className="grid-4" style={{marginBottom:16}}>
            <div className="kpi-card">
              <div className="kpi-value" style={{color:riskColors[result.riskLevel]||'#94A3B8',fontSize:28}}>
                {riskKo[result.riskLevel] || result.riskLevel}
              </div>
              <div className="kpi-label">위험 수준</div>
            </div>
            <div className="kpi-card">
              <div className="kpi-value primary" style={{fontSize:20}}>{result.targetResource}</div>
              <div className="kpi-label">대상 설비</div>
            </div>
            <div className="kpi-card">
              <div className="kpi-value warning">{result.totalAffectedOrders || 0}</div>
              <div className="kpi-label">영향 오더 수</div>
            </div>
            <div className="kpi-card">
              <div className="kpi-value danger">{result.ordersWithDelay || 0}</div>
              <div className="kpi-label">납기 지연 오더</div>
            </div>
          </div>

          {/* 영향 분석 상세 */}
          {result.impactDetails && result.impactDetails.length > 0 && (
            <div className="card">
              <div className="card-header">
                <span className="card-title">영향 분석 상세</span>
              </div>
              <div className="table-container">
                <table>
                  <thead>
                    <tr>
                      <th>오더 번호</th>
                      <th>제품</th>
                      <th>납기일</th>
                      <th>현재 완료 예정</th>
                      <th>예상 변경일</th>
                      <th>납기 영향</th>
                    </tr>
                  </thead>
                  <tbody>
                    {result.impactDetails.map((item, i) => (
                      <tr key={i}>
                        <td style={{fontWeight:600}}>{item.orderNumber}</td>
                        <td>{item.productName}</td>
                        <td>{item.dueDate}</td>
                        <td>{item.currentPlannedEnd?.split('T')[0]}</td>
                        <td style={{color: item.willDelayDelivery ? '#F87171' : '#34D399'}}>
                          {item.estimatedNewEnd?.split('T')[0]}
                        </td>
                        <td>
                          {item.willDelayDelivery ? (
                            <span className="badge badge-danger">지연 +{item.delayDays}일</span>
                          ) : (
                            <span className="badge badge-success">영향 없음</span>
                          )}
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            </div>
          )}

          {result.impactDetails && result.impactDetails.length === 0 && (
            <div className="alert alert-success">
              해당 설비 비가동 시에도 영향 받는 오더가 없습니다. 현재 스케줄이 유지됩니다.
            </div>
          )}
        </div>
      )}
    </div>
  );
}

export default WhatIfSimulator;
