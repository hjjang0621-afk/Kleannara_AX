package com.aps.controller;

import com.aps.dto.GanttData;
import com.aps.model.*;
import com.aps.repository.*;
import com.aps.service.SchedulingEngine;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

/**
 * APS 스케줄링 API 컨트롤러
 */
@RestController
@RequestMapping("/api")
public class ApsController {

    @Autowired private SchedulingEngine schedulingEngine;
    @Autowired private ResourceRepository resourceRepository;
    @Autowired private OperationRepository operationRepository;
    @Autowired private OrderRepository orderRepository;
    @Autowired private WorkOrderRepository workOrderRepository;
    @Autowired private BomRepository bomRepository;
    @Autowired private InventoryRepository inventoryRepository;
    @Autowired private ExecutionRepository executionRepository;

    // ══════════════════════════════════════════════════════════════
    // 대시보드 API
    // ══════════════════════════════════════════════════════════════

    @GetMapping("/dashboard")
    public ResponseEntity<Map<String, Object>> getDashboard() {
        Map<String, Object> dashboard = new HashMap<>();

        // OTIF 계산
        dashboard.put("otif", schedulingEngine.calculateOTIF());

        // 병목 공정 Top 3
        dashboard.put("bottlenecks", schedulingEngine.findBottlenecks(3));

        // 오더 현황
        long totalOrders = orderRepository.count();
        long newOrders = orderRepository.findByStatus("NEW").size();
        long scheduledOrders = orderRepository.findByStatus("SCHEDULED").size();
        long completedOrders = orderRepository.findByStatus("COMPLETED").size();

        Map<String, Object> orderSummary = new HashMap<>();
        orderSummary.put("total", totalOrders);
        orderSummary.put("new", newOrders);
        orderSummary.put("scheduled", scheduledOrders);
        orderSummary.put("completed", completedOrders);
        dashboard.put("orderSummary", orderSummary);

        // 자원 현황
        long totalResources = resourceRepository.count();
        long activeResources = resourceRepository.findAllActive().size();
        Map<String, Object> resourceSummary = new HashMap<>();
        resourceSummary.put("total", totalResources);
        resourceSummary.put("active", activeResources);
        dashboard.put("resourceSummary", resourceSummary);

        return ResponseEntity.ok(dashboard);
    }

    // ══════════════════════════════════════════════════════════════
    // 스케줄링 API
    // ══════════════════════════════════════════════════════════════

    @PostMapping("/scheduling/run")
    public ResponseEntity<Map<String, Object>> runScheduling() {
        List<WorkOrder> result = schedulingEngine.runScheduling();

        Map<String, Object> response = new HashMap<>();
        response.put("message", "스케줄링 완료");
        response.put("workOrderCount", result.size());
        response.put("timestamp", java.time.LocalDateTime.now().toString());
        return ResponseEntity.ok(response);
    }

    @GetMapping("/scheduling/gantt")
    public ResponseEntity<GanttData> getGanttData() {
        List<WorkOrder> workOrders = workOrderRepository.findAllOrdered();
        List<Resource> resources = resourceRepository.findAllActive();

        // 오더별 색상 할당
        String[] colors = {
            "#4F46E5", "#059669", "#D97706", "#DC2626",
            "#7C3AED", "#2563EB", "#DB2777", "#EA580C",
            "#0891B2", "#65A30D"
        };
        Map<Long, String> orderColorMap = new HashMap<>();
        int colorIdx = 0;

        List<GanttData.GanttTask> tasks = new ArrayList<>();
        for (WorkOrder wo : workOrders) {
            Long orderId = wo.getOrder().getId();
            if (!orderColorMap.containsKey(orderId)) {
                orderColorMap.put(orderId, colors[colorIdx % colors.length]);
                colorIdx++;
            }

            GanttData.GanttTask task = new GanttData.GanttTask();
            task.setId(wo.getId());
            task.setWorkOrderNumber(wo.getWorkOrderNumber());
            task.setOrderNumber(wo.getOrder().getOrderNumber());
            task.setOperationName(wo.getOperation().getOperationName());
            task.setProductName(wo.getOrder().getProductName());
            task.setResourceId(wo.getResource().getId());
            task.setResourceName(wo.getResource().getResourceName());
            task.setStart(wo.getPlannedStart() != null ? wo.getPlannedStart().toString() : null);
            task.setEnd(wo.getPlannedEnd() != null ? wo.getPlannedEnd().toString() : null);
            task.setQuantity(wo.getQuantity());
            task.setStatus(wo.getStatus());
            task.setMaterialShortage(wo.getMaterialShortage());
            task.setColor(orderColorMap.get(orderId));
            tasks.add(task);
        }

        List<GanttData.GanttResource> ganttResources = resources.stream()
                .map(r -> new GanttData.GanttResource(r.getId(), r.getResourceName()))
                .collect(Collectors.toList());

        return ResponseEntity.ok(new GanttData(tasks, ganttResources));
    }

    @GetMapping("/scheduling/load")
    public ResponseEntity<List<Map<String, Object>>> getResourceLoad(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {

        if (startDate == null) startDate = LocalDate.now();
        if (endDate == null) endDate = startDate.plusDays(14);

        return ResponseEntity.ok(schedulingEngine.calculateResourceLoad(startDate, endDate));
    }

    @PostMapping("/scheduling/whatif/{resourceId}")
    public ResponseEntity<Map<String, Object>> whatIfSimulation(@PathVariable Long resourceId) {
        return ResponseEntity.ok(schedulingEngine.runWhatIfSimulation(resourceId));
    }

    // ══════════════════════════════════════════════════════════════
    // 자원(Resource) CRUD
    // ══════════════════════════════════════════════════════════════

    @GetMapping("/resources")
    public ResponseEntity<List<Resource>> getAllResources() {
        return ResponseEntity.ok(resourceRepository.findAll());
    }

    @PostMapping("/resources")
    public ResponseEntity<Resource> createResource(@RequestBody Resource resource) {
        return ResponseEntity.ok(resourceRepository.save(resource));
    }

    @PutMapping("/resources/{id}")
    public ResponseEntity<Resource> updateResource(@PathVariable Long id, @RequestBody Resource resource) {
        resource.setId(id);
        return ResponseEntity.ok(resourceRepository.save(resource));
    }

    @DeleteMapping("/resources/{id}")
    public ResponseEntity<Void> deleteResource(@PathVariable Long id) {
        resourceRepository.deleteById(id);
        return ResponseEntity.ok().build();
    }

    // ══════════════════════════════════════════════════════════════
    // 공정(Operation) CRUD
    // ══════════════════════════════════════════════════════════════

    @GetMapping("/operations")
    public ResponseEntity<List<Operation>> getAllOperations() {
        return ResponseEntity.ok(operationRepository.findAll());
    }

    @PostMapping("/operations")
    public ResponseEntity<Operation> createOperation(@RequestBody Operation operation) {
        return ResponseEntity.ok(operationRepository.save(operation));
    }

    // ══════════════════════════════════════════════════════════════
    // 오더(Order) CRUD
    // ══════════════════════════════════════════════════════════════

    @GetMapping("/orders")
    public ResponseEntity<List<Order>> getAllOrders() {
        return ResponseEntity.ok(orderRepository.findAllByOrderByPriorityAscDueDateAsc());
    }

    @PostMapping("/orders")
    public ResponseEntity<Order> createOrder(@RequestBody Order order) {
        return ResponseEntity.ok(orderRepository.save(order));
    }

    @PutMapping("/orders/{id}")
    public ResponseEntity<Order> updateOrder(@PathVariable Long id, @RequestBody Order order) {
        order.setId(id);
        return ResponseEntity.ok(orderRepository.save(order));
    }

    @DeleteMapping("/orders/{id}")
    public ResponseEntity<Void> deleteOrder(@PathVariable Long id) {
        orderRepository.deleteById(id);
        return ResponseEntity.ok().build();
    }

    @PatchMapping("/orders/{id}/priority")
    public ResponseEntity<Order> updatePriority(@PathVariable Long id, @RequestBody Map<String, Integer> body) {
        Order order = orderRepository.findById(id).orElseThrow();
        order.setPriority(body.get("priority"));
        return ResponseEntity.ok(orderRepository.save(order));
    }

    // ══════════════════════════════════════════════════════════════
    // 작업지시(WorkOrder) API
    // ══════════════════════════════════════════════════════════════

    @GetMapping("/workorders")
    public ResponseEntity<List<WorkOrder>> getAllWorkOrders() {
        return ResponseEntity.ok(workOrderRepository.findAllOrdered());
    }

    @PatchMapping("/workorders/{id}/reschedule")
    public ResponseEntity<WorkOrder> rescheduleWorkOrder(
            @PathVariable Long id,
            @RequestBody Map<String, String> body) {
        WorkOrder wo = workOrderRepository.findById(id).orElseThrow();
        if (body.containsKey("plannedStart")) {
            wo.setPlannedStart(java.time.LocalDateTime.parse(body.get("plannedStart")));
        }
        if (body.containsKey("plannedEnd")) {
            wo.setPlannedEnd(java.time.LocalDateTime.parse(body.get("plannedEnd")));
        }
        return ResponseEntity.ok(workOrderRepository.save(wo));
    }

    // ══════════════════════════════════════════════════════════════
    // BOM & 재고 API
    // ══════════════════════════════════════════════════════════════

    @GetMapping("/bom")
    public ResponseEntity<List<Bom>> getAllBom() {
        return ResponseEntity.ok(bomRepository.findAll());
    }

    @GetMapping("/inventory")
    public ResponseEntity<List<Inventory>> getAllInventory() {
        return ResponseEntity.ok(inventoryRepository.findAll());
    }

    // ══════════════════════════════════════════════════════════════
    // 실적(Execution) API
    // ══════════════════════════════════════════════════════════════

    @GetMapping("/executions")
    public ResponseEntity<List<Execution>> getAllExecutions() {
        return ResponseEntity.ok(executionRepository.findAll());
    }

    @PostMapping("/executions")
    public ResponseEntity<Execution> createExecution(@RequestBody Execution execution) {
        return ResponseEntity.ok(executionRepository.save(execution));
    }
}
