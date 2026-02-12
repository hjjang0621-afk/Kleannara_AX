package com.aps.model;

import javax.persistence.*;
import java.time.LocalDateTime;

/**
 * BOM (Bill of Materials) - 기준정보
 * 제품별 원자재 소요량과 리드타임을 정의합니다.
 */
@Entity
@Table(name = "bom")
public class Bom {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** 제품 코드 */
    @Column(name = "product_code", nullable = false)
    private String productCode;

    /** 원자재 코드 */
    @Column(name = "material_code", nullable = false)
    private String materialCode;

    /** 원자재명 */
    @Column(name = "material_name")
    private String materialName;

    /** 소요량 (제품 1개 당) */
    @Column(name = "required_quantity", nullable = false)
    private Double requiredQuantity;

    /** 리드타임 (일) */
    @Column(name = "lead_time_days", nullable = false)
    private Integer leadTimeDays;

    /** 단위 */
    @Column
    private String unit = "EA";

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }

    // Getters & Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getProductCode() { return productCode; }
    public void setProductCode(String productCode) { this.productCode = productCode; }

    public String getMaterialCode() { return materialCode; }
    public void setMaterialCode(String materialCode) { this.materialCode = materialCode; }

    public String getMaterialName() { return materialName; }
    public void setMaterialName(String materialName) { this.materialName = materialName; }

    public Double getRequiredQuantity() { return requiredQuantity; }
    public void setRequiredQuantity(Double requiredQuantity) { this.requiredQuantity = requiredQuantity; }

    public Integer getLeadTimeDays() { return leadTimeDays; }
    public void setLeadTimeDays(Integer leadTimeDays) { this.leadTimeDays = leadTimeDays; }

    public String getUnit() { return unit; }
    public void setUnit(String unit) { this.unit = unit; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
