import React, { useState, useEffect, useCallback } from 'react';
import { getOrders, createOrder, updatePriority, deleteOrder } from '../services/api';

function OrderManagement() {
  const [orders, setOrders] = useState([]);
  const [loading, setLoading] = useState(true);
  const [showModal, setShowModal] = useState(false);
  const [form, setForm] = useState({
    orderNumber: '', customerName: '', productCode: 'PROD-A',
    productName: '', quantity: 100, dueDate: '', priority: 3,
  });

  const productMap = {
    'PROD-A': "기어박스 ASS'Y", 'PROD-B': '모터하우징', 'PROD-C': '브래킷 SET',
  };

  const fetchOrders = useCallback(async () => {
    try {
      setLoading(true);
      const res = await getOrders();
      setOrders(res.data);
    } catch (err) { console.error(err); }
    finally { setLoading(false); }
  }, []);

  useEffect(() => { fetchOrders(); }, [fetchOrders]);

  const handleSubmit = async (e) => {
    e.preventDefault();
    try {
      await createOrder({ ...form, productName: productMap[form.productCode] || form.productCode, status: 'NEW' });
      setShowModal(false);
      fetchOrders();
    } catch (err) { alert('오류: ' + (err.response?.data?.message || err.message)); }
  };

  const resetForm = () => {
    setForm({
      orderNumber: 'ORD-' + new Date().getFullYear() + '-' + String(Math.floor(Math.random()*900)+100),
      customerName: '', productCode: 'PROD-A', productName: '',
      quantity: 100, dueDate: new Date(Date.now() + 7*86400000).toISOString().split('T')[0], priority: 3,
    });
  };

  const handlePriorityChange = async (id, p) => {
    try { await updatePriority(id, p); fetchOrders(); } catch (err) { console.error(err); }
  };

  const handleDelete = async (id) => {
    if (!window.confirm('이 오더를 삭제하시겠습니까?')) return;
    try { await deleteOrder(id); fetchOrders(); } catch (err) { alert('삭제 중 오류 발생'); }
  };

  const statusKo = {
    NEW: '신규', SCHEDULED: '배정완료', IN_PROGRESS: '진행중', COMPLETED: '완료', DELAYED: '지연'
  };

  const statusBadge = (s) => {
    const m = { NEW:'badge-primary', SCHEDULED:'badge-success', IN_PROGRESS:'badge-warning', COMPLETED:'badge-gray', DELAYED:'badge-danger' };
    return <span className={'badge ' + (m[s]||'badge-gray')}>{statusKo[s] || s}</span>;
  };

  if (loading) return <div className="loading"><div className="loading-spinner"></div></div>;

  return (
    <div>
      <div className="card-header" style={{marginBottom:16}}>
        <div>
          <h2 className="card-title">주문 관리</h2>
          <span className="card-subtitle">총 {orders.length}건의 오더</span>
        </div>
        <button className="btn btn-primary" onClick={() => { resetForm(); setShowModal(true); }}>+ 신규 오더</button>
      </div>

      <div className="card" style={{padding:0}}>
        <div className="table-container">
          <table>
            <thead>
              <tr>
                <th>오더 번호</th><th>고객사</th><th>품목</th>
                <th>수량</th><th>납기일</th><th>우선순위</th><th>상태</th><th>관리</th>
              </tr>
            </thead>
            <tbody>
              {orders.map(o => (
                <tr key={o.id}>
                  <td style={{fontWeight:600}}>{o.orderNumber}</td>
                  <td>{o.customerName}</td>
                  <td><div>{o.productName}</div><div style={{fontSize:11,color:'#64748B'}}>{o.productCode}</div></td>
                  <td>{o.quantity?.toLocaleString()}</td>
                  <td><span style={{color: new Date(o.dueDate)<new Date()?'#F87171':'#F1F5F9'}}>{o.dueDate}</span></td>
                  <td>
                    <select value={o.priority} onChange={e=>handlePriorityChange(o.id,parseInt(e.target.value))}
                            style={{width:70,padding:'2px 4px',fontSize:12}}>
                      {[1,2,3,4,5].map(p=><option key={p} value={p}>P{p}</option>)}
                    </select>
                  </td>
                  <td>{statusBadge(o.status)}</td>
                  <td><button className="btn btn-danger btn-sm" onClick={()=>handleDelete(o.id)}>삭제</button></td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </div>

      {showModal && (
        <div className="modal-overlay" onClick={()=>setShowModal(false)}>
          <div className="modal" onClick={e=>e.stopPropagation()}>
            <h3 className="modal-title">신규 오더 등록</h3>
            <form onSubmit={handleSubmit}>
              <div className="grid-2">
                <div className="form-group">
                  <label>오더 번호</label>
                  <input className="form-input" value={form.orderNumber} onChange={e=>setForm({...form,orderNumber:e.target.value})} required/>
                </div>
                <div className="form-group">
                  <label>고객사</label>
                  <input className="form-input" value={form.customerName} onChange={e=>setForm({...form,customerName:e.target.value})} placeholder="예: 삼성전자" required/>
                </div>
              </div>
              <div className="grid-2">
                <div className="form-group">
                  <label>품목</label>
                  <select value={form.productCode} onChange={e=>setForm({...form,productCode:e.target.value})}>
                    <option value="PROD-A">PROD-A: 기어박스 ASS'Y</option>
                    <option value="PROD-B">PROD-B: 모터하우징</option>
                    <option value="PROD-C">PROD-C: 브래킷 SET</option>
                  </select>
                </div>
                <div className="form-group">
                  <label>수량</label>
                  <input type="number" className="form-input" value={form.quantity} onChange={e=>setForm({...form,quantity:parseInt(e.target.value)})} min="1" required/>
                </div>
              </div>
              <div className="grid-2">
                <div className="form-group">
                  <label>납기일</label>
                  <input type="date" className="form-input" value={form.dueDate} onChange={e=>setForm({...form,dueDate:e.target.value})} required/>
                </div>
                <div className="form-group">
                  <label>우선순위 (1=최고, 5=최저)</label>
                  <select value={form.priority} onChange={e=>setForm({...form,priority:parseInt(e.target.value)})}>
                    {[1,2,3,4,5].map(p=><option key={p} value={p}>P{p} {p===1?'(긴급)':p===2?'(높음)':p===3?'(보통)':p===4?'(낮음)':'(최저)'}</option>)}
                  </select>
                </div>
              </div>
              <div className="modal-actions">
                <button type="button" className="btn btn-outline" onClick={()=>setShowModal(false)}>취소</button>
                <button type="submit" className="btn btn-primary">오더 등록</button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
}

export default OrderManagement;
