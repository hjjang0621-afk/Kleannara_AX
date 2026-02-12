import React, { useState, useEffect, useCallback, useRef } from 'react';
import { getGanttData, runScheduling } from '../services/api';

function GanttChart() {
  const [data, setData] = useState(null);
  const [loading, setLoading] = useState(true);
  const [tooltip, setTooltip] = useState(null);
  const containerRef = useRef(null);

  const fetchData = useCallback(async () => {
    try {
      setLoading(true);
      const res = await getGanttData();
      setData(res.data);
    } catch (err) {
      console.error(err);
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => { fetchData(); }, [fetchData]);

  if (loading) return <div className="loading"><div className="loading-spinner"></div><p>간트 차트 로딩 중...</p></div>;
  if (!data || !data.tasks || data.tasks.length === 0) {
    return (
      <div className="card">
        <div className="empty-state">
          <h3>배정된 작업지시가 없습니다</h3>
          <p>대시보드에서 "스케줄링 실행" 버튼을 먼저 클릭하세요.</p>
          <button className="btn btn-primary" style={{ marginTop: 16 }}
                  onClick={async () => { await runScheduling(); fetchData(); }}>
            스케줄링 실행
          </button>
        </div>
      </div>
    );
  }

  const { tasks, resources } = data;

  // 시간 범위 계산
  const allStarts = tasks.filter(t => t.start).map(t => new Date(t.start));
  const allEnds = tasks.filter(t => t.end).map(t => new Date(t.end));
  const minDate = new Date(Math.min(...allStarts));
  const maxDate = new Date(Math.max(...allEnds));

  const rangeStart = new Date(minDate);
  rangeStart.setDate(rangeStart.getDate() - 1);
  rangeStart.setHours(0, 0, 0, 0);

  const rangeEnd = new Date(maxDate);
  rangeEnd.setDate(rangeEnd.getDate() + 2);
  rangeEnd.setHours(0, 0, 0, 0);

  // 날짜 라벨 생성
  const days = [];
  const d = new Date(rangeStart);
  while (d <= rangeEnd) {
    days.push(new Date(d));
    d.setDate(d.getDate() + 1);
  }

  const DAY_WIDTH = 120;
  const totalWidth = days.length * DAY_WIDTH;
  const today = new Date();
  today.setHours(0, 0, 0, 0);

  const dateToPx = (dateStr) => {
    const date = new Date(dateStr);
    const diff = date.getTime() - rangeStart.getTime();
    const total = rangeEnd.getTime() - rangeStart.getTime();
    return (diff / total) * totalWidth;
  };

  const handleBarHover = (e, task) => {
    const rect = e.target.getBoundingClientRect();
    setTooltip({ x: rect.right + 8, y: rect.top, task });
  };

  const formatDate = (dateStr) => {
    if (!dateStr) return '-';
    const d = new Date(dateStr);
    return `${d.getMonth()+1}/${d.getDate()} ${String(d.getHours()).padStart(2,'0')}:${String(d.getMinutes()).padStart(2,'0')}`;
  };

  return (
    <div>
      <div className="card-header" style={{ marginBottom: 12 }}>
        <div>
          <h2 className="card-title">간트 차트</h2>
          <span className="card-subtitle">설비/자원별 작업 할당 현황 (X축: 시간, Y축: 자원)</span>
        </div>
        <div style={{ display: 'flex', gap: 8, alignItems: 'center' }}>
          <span style={{ fontSize: 12, color: '#64748B' }}>
            {tasks.length}건 작업지시 | {resources.length}개 자원
          </span>
          <button className="btn btn-outline btn-sm" onClick={fetchData}>새로고침</button>
        </div>
      </div>

      {/* 범례 */}
      <div style={{ display: 'flex', gap: 16, marginBottom: 12, flexWrap: 'wrap' }}>
        {[...new Set(tasks.map(t => t.orderNumber))].map(orderNum => {
          const task = tasks.find(t => t.orderNumber === orderNum);
          return (
            <span key={orderNum} style={{ display: 'flex', alignItems: 'center', gap: 4, fontSize: 12 }}>
              <span style={{ width: 12, height: 12, borderRadius: 3, background: task.color, display: 'inline-block' }} />
              {orderNum} ({task.productName})
            </span>
          );
        })}
      </div>

      <div className="card" style={{ padding: 0, overflow: 'hidden' }}>
        <div className="gantt-container" ref={containerRef} onMouseLeave={() => setTooltip(null)}>
          <div className="gantt-wrapper">
            {/* 헤더 */}
            <div className="gantt-header">
              <div className="gantt-resource-header">설비/자원</div>
              <div className="gantt-time-header" style={{ width: totalWidth }}>
                {days.map((day, i) => {
                  const isToday = day.getTime() === today.getTime();
                  return (
                    <div key={i} className={`gantt-day ${isToday ? 'today' : ''}`}
                         style={{ width: DAY_WIDTH }}>
                      {day.toLocaleDateString('ko-KR', { month: 'short', day: 'numeric', weekday: 'short' })}
                    </div>
                  );
                })}
              </div>
            </div>

            {/* 행 */}
            {resources.map(resource => {
              const resTasks = tasks.filter(t => t.resourceId === resource.id);
              return (
                <div key={resource.id} className="gantt-row">
                  <div className="gantt-resource-label">{resource.name}</div>
                  <div className="gantt-timeline" style={{ width: totalWidth }}>
                    {days.map((day, i) => (
                      <div key={i} style={{
                        position: 'absolute', left: i * DAY_WIDTH, top: 0, bottom: 0,
                        width: 1, background: 'var(--border)',
                      }} />
                    ))}

                    {/* 오늘 표시선 */}
                    {(() => {
                      const todayPx = dateToPx(today.toISOString());
                      if (todayPx > 0 && todayPx < totalWidth) {
                        return <div style={{
                          position: 'absolute', left: todayPx, top: 0, bottom: 0,
                          width: 2, background: 'rgba(79,70,229,0.5)', zIndex: 3,
                        }} />;
                      }
                      return null;
                    })()}

                    {/* 작업 바 */}
                    {resTasks.map(task => {
                      const left = dateToPx(task.start);
                      const right = dateToPx(task.end);
                      const width = Math.max(right - left, 30);
                      return (
                        <div
                          key={task.id}
                          className={`gantt-bar ${task.materialShortage ? 'shortage' : ''}`}
                          style={{
                            left: left,
                            width: width,
                            background: task.materialShortage ? undefined : task.color,
                            backgroundColor: task.materialShortage ? task.color : undefined,
                          }}
                          onMouseEnter={(e) => handleBarHover(e, task)}
                          onMouseLeave={() => setTooltip(null)}
                        >
                          {width > 60 ? `${task.operationName}` : ''}
                        </div>
                      );
                    })}
                  </div>
                </div>
              );
            })}
          </div>
        </div>
      </div>

      {/* 툴팁 */}
      {tooltip && (
        <div className="gantt-bar-tooltip" style={{ top: tooltip.y, left: tooltip.x }}>
          <p><strong>{tooltip.task.workOrderNumber}</strong></p>
          <p>오더: {tooltip.task.orderNumber}</p>
          <p>공정: {tooltip.task.operationName}</p>
          <p>제품: {tooltip.task.productName}</p>
          <p>수량: {tooltip.task.quantity}</p>
          <p>시작: {formatDate(tooltip.task.start)}</p>
          <p>종료: {formatDate(tooltip.task.end)}</p>
          {tooltip.task.materialShortage && (
            <p style={{ color: '#F87171', fontWeight: 600 }}>자재 부족!</p>
          )}
        </div>
      )}
    </div>
  );
}

export default GanttChart;
