package com.aps.model;

import javax.persistence.*;
import java.time.LocalDateTime;

/**
 * Operation (공정) - 기준정보
 * 제품 생산을 위한 단위 공정을 정의합니다.
 */
@Entity
@Table(name = "operations")
public class Operation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "operation_name", nullable = false)
    private String operationName;

    /** 표준공수 - Tact Time (분) */
    @Column(name = "tact_time_minutes", nullable = false)
    private Integer tactTimeMinutes;

    /** 필요 자원 */
    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "resource_id", nullable = false)
    private Resource resource;

    /** 교체시간 (분) - 작업 전환에 필요한 시간 */
    @Column(name = "changeover_time_minutes", nullable = false)
    private Integer changeoverTimeMinutes = 0;

    /** 공정 순서 (동일 제품 내) */
    @Column(name = "sequence_order")
    private Integer sequenceOrder = 1;

    /** 제품 코드 (어떤 제품의 공정인지) */
    @Column(name = "product_code")
    private String productCode;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }

    // Getters & Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getOperationName() { return operationName; }
    public void setOperationName(String operationName) { this.operationName = operationName; }

    public Integer getTactTimeMinutes() { return tactTimeMinutes; }
    public void setTactTimeMinutes(Integer tactTimeMinutes) { this.tactTimeMinutes = tactTimeMinutes; }

    public Resource getResource() { return resource; }
    public void setResource(Resource resource) { this.resource = resource; }

    public Integer getChangeoverTimeMinutes() { return changeoverTimeMinutes; }
    public void setChangeoverTimeMinutes(Integer changeoverTimeMinutes) { this.changeoverTimeMinutes = changeoverTimeMinutes; }

    public Integer getSequenceOrder() { return sequenceOrder; }
    public void setSequenceOrder(Integer sequenceOrder) { this.sequenceOrder = sequenceOrder; }

    public String getProductCode() { return productCode; }
    public void setProductCode(String productCode) { this.productCode = productCode; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    /** 교체시간 포함 총 소요시간 */
    public int getTotalProcessingTime() {
        return tactTimeMinutes + changeoverTimeMinutes;
    }
}
