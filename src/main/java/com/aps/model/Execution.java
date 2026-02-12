package com.aps.model;

import javax.persistence.*;
import java.time.LocalDateTime;

/**
 * Execution (생산실적) - 실적데이터
 * 실제 생산 실적을 기록합니다.
 */
@Entity
@Table(name = "execution")
public class Execution {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** 연관된 작업지시 */
    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "work_order_id", nullable = false)
    private WorkOrder workOrder;

    /** 실제 시작 시간 */
    @Column(name = "actual_start")
    private LocalDateTime actualStart;

    /** 실제 종료 시간 */
    @Column(name = "actual_end")
    private LocalDateTime actualEnd;

    /** 실제 생산량 */
    @Column(name = "produced_quantity", nullable = false)
    private Integer producedQuantity = 0;

    /** 불량 수량 */
    @Column(name = "defect_quantity", nullable = false)
    private Integer defectQuantity = 0;

    /** 비고 */
    @Column
    private String remarks;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }

    // Getters & Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public WorkOrder getWorkOrder() { return workOrder; }
    public void setWorkOrder(WorkOrder workOrder) { this.workOrder = workOrder; }

    public LocalDateTime getActualStart() { return actualStart; }
    public void setActualStart(LocalDateTime actualStart) { this.actualStart = actualStart; }

    public LocalDateTime getActualEnd() { return actualEnd; }
    public void setActualEnd(LocalDateTime actualEnd) { this.actualEnd = actualEnd; }

    public Integer getProducedQuantity() { return producedQuantity; }
    public void setProducedQuantity(Integer producedQuantity) { this.producedQuantity = producedQuantity; }

    public Integer getDefectQuantity() { return defectQuantity; }
    public void setDefectQuantity(Integer defectQuantity) { this.defectQuantity = defectQuantity; }

    public String getRemarks() { return remarks; }
    public void setRemarks(String remarks) { this.remarks = remarks; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    /** 수율 계산 */
    public double getYieldRate() {
        if (producedQuantity == 0) return 0;
        return (double)(producedQuantity - defectQuantity) / producedQuantity * 100;
    }
}
