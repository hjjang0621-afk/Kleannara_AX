package com.aps.model;

import javax.persistence.*;
import java.time.LocalDateTime;

/**
 * Resource (설비/자원) - 기준정보
 * 생산라인, 기계, 작업자 등 생산에 투입되는 자원을 정의합니다.
 */
@Entity
@Table(name = "resources")
public class Resource {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "resource_name", nullable = false)
    private String resourceName;

    /** 가동능력 (단위: 분/일) - 하루 최대 가동 가능 시간 */
    @Column(name = "capacity_minutes_per_day", nullable = false)
    private Integer capacityMinutesPerDay;

    /** 효율성 (0.0 ~ 1.0) */
    @Column(nullable = false)
    private Double efficiency;

    /** 설비 위치 */
    @Column
    private String location;

    /** 가동 상태: ACTIVE, MAINTENANCE, DOWN */
    @Column(nullable = false)
    private String status = "ACTIVE";

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    // Getters & Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getResourceName() { return resourceName; }
    public void setResourceName(String resourceName) { this.resourceName = resourceName; }

    public Integer getCapacityMinutesPerDay() { return capacityMinutesPerDay; }
    public void setCapacityMinutesPerDay(Integer capacityMinutesPerDay) { this.capacityMinutesPerDay = capacityMinutesPerDay; }

    public Double getEfficiency() { return efficiency; }
    public void setEfficiency(Double efficiency) { this.efficiency = efficiency; }

    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }

    /** 유효 가동능력 (효율 반영) */
    public int getEffectiveCapacity() {
        return (int) (capacityMinutesPerDay * efficiency);
    }
}
