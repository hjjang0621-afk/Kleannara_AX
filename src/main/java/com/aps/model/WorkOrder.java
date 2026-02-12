package com.aps.model;

import javax.persistence.*;
import java.time.LocalDateTime;

/**
 * WorkOrder (작업지시) - 계획데이터
 * 스케줄링 엔진이 생성하는 구체적 작업 할당 정보입니다.
 */
@Entity
@Table(name = "work_orders")
public class WorkOrder {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** 작업지시번호 */
    @Column(name = "work_order_number", nullable = false, unique = true)
    private String workOrderNumber;

    /** 연관된 오더 */
    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "order_id", nullable = false)
    private Order order;

    /** 할당된 공정 */
    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "operation_id", nullable = false)
    private Operation operation;

    /** 할당된 자원 */
    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "resource_id", nullable = false)
    private Resource resource;

    /** 생산 수량 */
    @Column(nullable = false)
    private Integer quantity;

    /** 시작 예정 일시 */
    @Column(name = "planned_start")
    private LocalDateTime plannedStart;

    /** 종료 예정 일시 */
    @Column(name = "planned_end")
    private LocalDateTime plannedEnd;

    /** 상태: PLANNED, IN_PROGRESS, COMPLETED, CANCELLED */
    @Column(nullable = false)
    private String status = "PLANNED";

    /** 자재부족 플래그 */
    @Column(name = "material_shortage")
    private Boolean materialShortage = false;

    /** 자재부족 상세 메시지 */
    @Column(name = "shortage_detail")
    private String shortageDetail;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }

    // Getters & Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getWorkOrderNumber() { return workOrderNumber; }
    public void setWorkOrderNumber(String workOrderNumber) { this.workOrderNumber = workOrderNumber; }

    public Order getOrder() { return order; }
    public void setOrder(Order order) { this.order = order; }

    public Operation getOperation() { return operation; }
    public void setOperation(Operation operation) { this.operation = operation; }

    public Resource getResource() { return resource; }
    public void setResource(Resource resource) { this.resource = resource; }

    public Integer getQuantity() { return quantity; }
    public void setQuantity(Integer quantity) { this.quantity = quantity; }

    public LocalDateTime getPlannedStart() { return plannedStart; }
    public void setPlannedStart(LocalDateTime plannedStart) { this.plannedStart = plannedStart; }

    public LocalDateTime getPlannedEnd() { return plannedEnd; }
    public void setPlannedEnd(LocalDateTime plannedEnd) { this.plannedEnd = plannedEnd; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public Boolean getMaterialShortage() { return materialShortage; }
    public void setMaterialShortage(Boolean materialShortage) { this.materialShortage = materialShortage; }

    public String getShortageDetail() { return shortageDetail; }
    public void setShortageDetail(String shortageDetail) { this.shortageDetail = shortageDetail; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    /** 소요시간 (분) 계산 */
    public long getDurationMinutes() {
        if (plannedStart != null && plannedEnd != null) {
            return java.time.Duration.between(plannedStart, plannedEnd).toMinutes();
        }
        return 0;
    }
}
