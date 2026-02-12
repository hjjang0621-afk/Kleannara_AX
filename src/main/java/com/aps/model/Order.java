package com.aps.model;

import javax.persistence.*;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Order (수주 오더) - 계획데이터
 * 고객 주문 정보를 관리합니다.
 */
@Entity
@Table(name = "orders")
public class Order {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** 오더번호 (사용자 지정) */
    @Column(name = "order_number", nullable = false, unique = true)
    private String orderNumber;

    /** 고객사 */
    @Column(name = "customer_name", nullable = false)
    private String customerName;

    /** 품목 코드 */
    @Column(name = "product_code", nullable = false)
    private String productCode;

    /** 품목명 */
    @Column(name = "product_name")
    private String productName;

    /** 주문 수량 */
    @Column(nullable = false)
    private Integer quantity;

    /** 납기일 */
    @Column(name = "due_date", nullable = false)
    private LocalDate dueDate;

    /** 우선순위 (1=최고, 5=최저) */
    @Column(nullable = false)
    private Integer priority = 3;

    /** 상태: NEW, SCHEDULED, IN_PROGRESS, COMPLETED, DELAYED */
    @Column(nullable = false)
    private String status = "NEW";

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

    public String getOrderNumber() { return orderNumber; }
    public void setOrderNumber(String orderNumber) { this.orderNumber = orderNumber; }

    public String getCustomerName() { return customerName; }
    public void setCustomerName(String customerName) { this.customerName = customerName; }

    public String getProductCode() { return productCode; }
    public void setProductCode(String productCode) { this.productCode = productCode; }

    public String getProductName() { return productName; }
    public void setProductName(String productName) { this.productName = productName; }

    public Integer getQuantity() { return quantity; }
    public void setQuantity(Integer quantity) { this.quantity = quantity; }

    public LocalDate getDueDate() { return dueDate; }
    public void setDueDate(LocalDate dueDate) { this.dueDate = dueDate; }

    public Integer getPriority() { return priority; }
    public void setPriority(Integer priority) { this.priority = priority; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
