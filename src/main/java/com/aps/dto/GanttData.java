package com.aps.dto;

import java.util.List;
import java.util.Map;

/**
 * 간트 차트 데이터를 위한 DTO
 */
public class GanttData {
    private List<GanttTask> tasks;
    private List<GanttResource> resources;

    public GanttData() {}
    public GanttData(List<GanttTask> tasks, List<GanttResource> resources) {
        this.tasks = tasks;
        this.resources = resources;
    }

    public List<GanttTask> getTasks() { return tasks; }
    public void setTasks(List<GanttTask> tasks) { this.tasks = tasks; }
    public List<GanttResource> getResources() { return resources; }
    public void setResources(List<GanttResource> resources) { this.resources = resources; }

    public static class GanttTask {
        private Long id;
        private String workOrderNumber;
        private String orderNumber;
        private String operationName;
        private String productName;
        private Long resourceId;
        private String resourceName;
        private String start;
        private String end;
        private Integer quantity;
        private String status;
        private Boolean materialShortage;
        private String color;

        // Getters & Setters
        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public String getWorkOrderNumber() { return workOrderNumber; }
        public void setWorkOrderNumber(String workOrderNumber) { this.workOrderNumber = workOrderNumber; }
        public String getOrderNumber() { return orderNumber; }
        public void setOrderNumber(String orderNumber) { this.orderNumber = orderNumber; }
        public String getOperationName() { return operationName; }
        public void setOperationName(String operationName) { this.operationName = operationName; }
        public String getProductName() { return productName; }
        public void setProductName(String productName) { this.productName = productName; }
        public Long getResourceId() { return resourceId; }
        public void setResourceId(Long resourceId) { this.resourceId = resourceId; }
        public String getResourceName() { return resourceName; }
        public void setResourceName(String resourceName) { this.resourceName = resourceName; }
        public String getStart() { return start; }
        public void setStart(String start) { this.start = start; }
        public String getEnd() { return end; }
        public void setEnd(String end) { this.end = end; }
        public Integer getQuantity() { return quantity; }
        public void setQuantity(Integer quantity) { this.quantity = quantity; }
        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }
        public Boolean getMaterialShortage() { return materialShortage; }
        public void setMaterialShortage(Boolean materialShortage) { this.materialShortage = materialShortage; }
        public String getColor() { return color; }
        public void setColor(String color) { this.color = color; }
    }

    public static class GanttResource {
        private Long id;
        private String name;

        public GanttResource() {}
        public GanttResource(Long id, String name) {
            this.id = id;
            this.name = name;
        }

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
    }
}
