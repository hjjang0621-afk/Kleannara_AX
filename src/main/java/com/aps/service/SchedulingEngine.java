package com.aps.service;

import com.aps.model.*;
import com.aps.repository.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

/**
 * APS 스케줄링 엔진 (핵심 비즈니스 로직)
 *
 * 4가지 핵심 엔진:
 * 1. Priority Scheduler - 우선순위 기반 작업 순서 결정
 * 2. Finite Capacity Engine - 유한 부하 스케줄링
 * 3. Material Pegging Check - 자재 가용성 점검
 * 4. What-if Simulator - 시뮬레이션 엔진
 */
@Service
public class SchedulingEngine {

    private static final Logger log = LoggerFactory.getLogger(SchedulingEngine.class);

    /** 작업 시작 시간 (08:00) */
    private static final LocalTime WORK_START = LocalTime.of(8, 0);
    /** 작업 종료 시간 (20:00) - 12시간 */
    private static final LocalTime WORK_END = LocalTime.of(20, 0);
    /** 하루 가용 작업시간 (분) */
    private static final int MINUTES_PER_DAY = 720;

    @Autowired
    private OrderRepository orderRepository;
    @Autowired
    private OperationRepository operationRepository;
    @Autowired
    private ResourceRepository resourceRepository;
    @Autowired
    private WorkOrderRepository workOrderRepository;
    @Autowired
    private BomRepository bomRepository;
    @Autowired
    private InventoryRepository inventoryRepository;

    // ══════════════════════════════════════════════════════════════
    // 1. PRIORITY SCHEDULER (우선순위 스케줄러)
    // ══════════════════════════════════════════════════════════════

    /**
     * 미배정 오더를 우선순위에 따라 정렬합니다.
     * - 우선순위 가중치 (40%)
     * - 납기일 EDD: Earliest Due Date (40%)
     * - 총 리드타임 (20%)
     *
     * @return 정렬된 오더 리스트
     */
    public List<Order> prioritizeOrders() {
        List<Order> unscheduled = orderRepository.findByStatusIn(
                Arrays.asList("NEW", "SCHEDULED"));

        LocalDate today = LocalDate.now();

        unscheduled.sort((a, b) -> {
            double scoreA = calculatePriorityScore(a, today);
            double scoreB = calculatePriorityScore(b, today);
            return Double.compare(scoreA, scoreB); // 낮을수록 높은 우선순위
        });

        log.info("[Priority Scheduler] {} 건의 오더를 우선순위로 정렬 완료", unscheduled.size());
        return unscheduled;
    }

    /**
     * 우선순위 점수 계산 (낮을수록 긴급)
     */
    private double calculatePriorityScore(Order order, LocalDate today) {
        // 1. 우선순위 가중치 (1=최고=10점, 5=최저=50점)
        double priorityWeight = order.getPriority() * 10.0;

        // 2. 납기 긴급도 (D-Day가 가까울수록 낮은 점수)
        long daysUntilDue = ChronoUnit.DAYS.between(today, order.getDueDate());
        double dueDateWeight = daysUntilDue * 2.0;
        if (daysUntilDue < 0) dueDateWeight = daysUntilDue * 5.0; // 납기 초과 시 페널티

        // 3. 총 리드타임 (공정이 많을수록 더 빨리 시작해야 함)
        List<Operation> ops = operationRepository.findByProductCodeOrderBySequenceOrderAsc(
                order.getProductCode());
        int totalLeadTime = ops.stream()
                .mapToInt(Operation::getTotalProcessingTime)
                .sum();
        double leadTimeWeight = totalLeadTime * 0.5;

        return (priorityWeight * 0.4) + (dueDateWeight * 0.4) + (leadTimeWeight * 0.2);
    }

    // ══════════════════════════════════════════════════════════════
    // 2. FINITE CAPACITY ENGINE (유한 부하 스케줄링)
    // ══════════════════════════════════════════════════════════════

    /**
     * 전체 스케줄링 실행 (메인 엔트리)
     * Forward Scheduling 방식: 현재 시점부터 앞으로 작업을 배치합니다.
     */
    @Transactional
    public List<WorkOrder> runScheduling() {
        log.info("═══════════════════════════════════════");
        log.info("  APS 스케줄링 엔진 실행 시작");
        log.info("═══════════════════════════════════════");

        // 기존 작업지시 전체 삭제 (재스케줄링)
        workOrderRepository.deleteAll();
        workOrderRepository.flush();

        // 오더 상태를 NEW로 리셋 (재스케줄링을 위해)
        List<Order> allOrders = orderRepository.findAll();
        for (Order o : allOrders) {
            if ("SCHEDULED".equals(o.getStatus())) {
                o.setStatus("NEW");
                orderRepository.save(o);
            }
        }
        orderRepository.flush();

        // 1. 오더 우선순위 정렬
        List<Order> prioritized = prioritizeOrders();

        // 2. 자원별 타임라인 초기화 (key=resourceId, value=가용시작시간)
        Map<Long, LocalDateTime> resourceTimeline = new HashMap<>();
        for (Resource r : resourceRepository.findAllActive()) {
            resourceTimeline.put(r.getId(), getNextWorkStart(LocalDateTime.now()));
        }

        // 3. 오더별 Forward Scheduling
        List<WorkOrder> allWorkOrders = new ArrayList<>();
        long woCounter = System.currentTimeMillis() % 100000;

        for (Order order : prioritized) {
            List<Operation> operations = operationRepository
                    .findByProductCodeOrderBySequenceOrderAsc(order.getProductCode());

            if (operations.isEmpty()) {
                log.warn("오더 {} ({}) 에 대한 공정이 정의되지 않았습니다.",
                        order.getOrderNumber(), order.getProductCode());
                continue;
            }

            // 이전 공정의 종료 시간 (공정 간 선후관계)
            LocalDateTime previousOpEnd = getNextWorkStart(LocalDateTime.now());

            for (Operation op : operations) {
                Resource resource = op.getResource();
                if (resource == null || !"ACTIVE".equals(resource.getStatus())) continue;

                // 유한 부하: 자원의 현재 가용 시작 시간
                LocalDateTime resourceAvailable = resourceTimeline.getOrDefault(
                        resource.getId(), getNextWorkStart(LocalDateTime.now()));

                // 시작 시간 = max(자원가용시간, 이전공정종료시간)
                LocalDateTime startTime = resourceAvailable.isAfter(previousOpEnd)
                        ? resourceAvailable : previousOpEnd;

                // 작업 시간 내로 조정
                startTime = adjustToWorkHours(startTime);

                // 소요 시간 계산 (수량 * 택타임 + 교체시간)
                int totalMinutes = (int) Math.ceil(
                        (order.getQuantity() * op.getTactTimeMinutes() / resource.getEfficiency())
                        + op.getChangeoverTimeMinutes());

                // 종료 시간 계산 (작업시간 고려하여 분배)
                LocalDateTime endTime = calculateEndTime(startTime, totalMinutes);

                // WorkOrder 생성
                WorkOrder wo = new WorkOrder();
                wo.setWorkOrderNumber(String.format("WO-%05d", woCounter++));
                wo.setOrder(order);
                wo.setOperation(op);
                wo.setResource(resource);
                wo.setQuantity(order.getQuantity());
                wo.setPlannedStart(startTime);
                wo.setPlannedEnd(endTime);
                wo.setStatus("PLANNED");

                allWorkOrders.add(wo);

                // 자원 타임라인 업데이트
                resourceTimeline.put(resource.getId(), endTime);
                previousOpEnd = endTime;

                log.debug("[Schedule] {} -> {} | {} ~ {}",
                        wo.getWorkOrderNumber(), resource.getResourceName(),
                        startTime, endTime);
            }

            // 오더 상태 업데이트
            order.setStatus("SCHEDULED");
            orderRepository.save(order);
        }

        // 4. 일괄 저장
        workOrderRepository.saveAll(allWorkOrders);

        // 5. Material Pegging 체크
        checkMaterialPegging(allWorkOrders);

        log.info("═══════════════════════════════════════");
        log.info("  스케줄링 완료: {} 건의 작업지시 생성", allWorkOrders.size());
        log.info("═══════════════════════════════════════");

        return allWorkOrders;
    }

    /**
     * 작업시간을 고려한 종료시간 계산
     */
    private LocalDateTime calculateEndTime(LocalDateTime start, int totalMinutes) {
        LocalDateTime current = start;
        int remaining = totalMinutes;

        while (remaining > 0) {
            LocalDateTime dayEnd = current.toLocalDate().atTime(WORK_END);
            long availableToday = ChronoUnit.MINUTES.between(current, dayEnd);

            if (availableToday <= 0) {
                // 다음 작업일로 이동
                current = current.toLocalDate().plusDays(1).atTime(WORK_START);
                continue;
            }

            if (remaining <= availableToday) {
                current = current.plusMinutes(remaining);
                remaining = 0;
            } else {
                remaining -= (int) availableToday;
                current = current.toLocalDate().plusDays(1).atTime(WORK_START);
            }
        }
        return current;
    }

    /**
     * 작업시간 내로 시작 시간 조정
     */
    private LocalDateTime adjustToWorkHours(LocalDateTime dt) {
        if (dt.toLocalTime().isBefore(WORK_START)) {
            return dt.toLocalDate().atTime(WORK_START);
        }
        if (dt.toLocalTime().isAfter(WORK_END) || dt.toLocalTime().equals(WORK_END)) {
            return dt.toLocalDate().plusDays(1).atTime(WORK_START);
        }
        return dt;
    }

    /**
     * 다음 작업 시작 가능 시간
     */
    private LocalDateTime getNextWorkStart(LocalDateTime from) {
        LocalDateTime adjusted = adjustToWorkHours(from);
        if (adjusted.toLocalTime().isBefore(WORK_START)) {
            return adjusted.toLocalDate().atTime(WORK_START);
        }
        return adjusted;
    }

    // ══════════════════════════════════════════════════════════════
    // 3. MATERIAL PEGGING CHECK (자재 가용성 점검)
    // ══════════════════════════════════════════════════════════════

    /**
     * BOM 기준으로 자재 재고를 점검하고, 부족 시 플래그를 설정합니다.
     */
    @Transactional
    public void checkMaterialPegging(List<WorkOrder> workOrders) {
        log.info("[Material Pegging] 자재 가용성 점검 시작...");

        // 오더별로 그룹핑 (동일 오더의 첫 공정만 자재 소요)
        Map<Long, List<WorkOrder>> byOrder = workOrders.stream()
                .collect(Collectors.groupingBy(wo -> wo.getOrder().getId()));

        for (Map.Entry<Long, List<WorkOrder>> entry : byOrder.entrySet()) {
            WorkOrder firstWo = entry.getValue().stream()
                    .min(Comparator.comparing(WorkOrder::getPlannedStart))
                    .orElse(null);
            if (firstWo == null) continue;

            Order order = firstWo.getOrder();
            List<Bom> bomItems = bomRepository.findByProductCode(order.getProductCode());

            List<String> shortages = new ArrayList<>();

            for (Bom bom : bomItems) {
                double required = bom.getRequiredQuantity() * order.getQuantity();
                Optional<Inventory> inv = inventoryRepository.findByMaterialCode(bom.getMaterialCode());

                double available = inv.map(Inventory::getCurrentStock).orElse(0.0);

                if (available < required) {
                    String msg = String.format("%s: 필요 %.0f, 재고 %.0f (부족 %.0f)",
                            bom.getMaterialCode(), required, available, required - available);
                    shortages.add(msg);
                    log.warn("[Material Pegging] 자재 부족 - {}", msg);
                }
            }

            if (!shortages.isEmpty()) {
                for (WorkOrder wo : entry.getValue()) {
                    wo.setMaterialShortage(true);
                    wo.setShortageDetail(String.join("; ", shortages));
                    workOrderRepository.save(wo);
                }
            }
        }
        log.info("[Material Pegging] 자재 가용성 점검 완료");
    }

    // ══════════════════════════════════════════════════════════════
    // 4. WHAT-IF SIMULATOR (시뮬레이션)
    // ══════════════════════════════════════════════════════════════

    /**
     * What-if 시뮬레이션: 특정 설비를 비가동 상태로 만들고 영향 분석
     *
     * @param resourceId 비가동 처리할 자원 ID
     * @return 시뮬레이션 결과 (영향 받는 작업, 납기 지연 등)
     */
    public Map<String, Object> runWhatIfSimulation(Long resourceId) {
        log.info("[What-if] 시뮬레이션 시작 - 자원 ID: {}", resourceId);

        Map<String, Object> result = new HashMap<>();
        Resource resource = resourceRepository.findById(resourceId).orElse(null);
        if (resource == null) {
            result.put("error", "자원을 찾을 수 없습니다: " + resourceId);
            return result;
        }

        result.put("targetResource", resource.getResourceName());

        // 해당 자원에 할당된 작업들
        List<WorkOrder> affected = workOrderRepository.findByResourceScheduled(resourceId);
        result.put("affectedWorkOrders", affected.size());

        // 영향 받는 오더들 분석
        List<Map<String, Object>> impactDetails = new ArrayList<>();
        Set<Long> affectedOrderIds = new HashSet<>();
        int delayedCount = 0;

        for (WorkOrder wo : affected) {
            if (affectedOrderIds.contains(wo.getOrder().getId())) continue;
            affectedOrderIds.add(wo.getOrder().getId());

            Order order = wo.getOrder();
            Map<String, Object> impact = new HashMap<>();
            impact.put("orderNumber", order.getOrderNumber());
            impact.put("productName", order.getProductName());
            impact.put("dueDate", order.getDueDate().toString());
            impact.put("currentPlannedEnd", wo.getPlannedEnd().toString());

            // 대체 자원 검색 (동일 공정 가능한 다른 자원)
            List<Operation> altOps = operationRepository.findByResourceId(resourceId);
            // 시뮬: 해당 자원의 모든 작업을 제거하고 재계산 시
            // 추가 지연 시간 = 해당 자원의 작업 총시간 / 대체 자원 수
            long additionalDelay = wo.getDurationMinutes();
            LocalDateTime newEnd = wo.getPlannedEnd().plusMinutes(additionalDelay);
            impact.put("estimatedNewEnd", newEnd.toString());

            boolean willDelay = newEnd.toLocalDate().isAfter(order.getDueDate());
            impact.put("willDelayDelivery", willDelay);
            if (willDelay) {
                long delayDays = ChronoUnit.DAYS.between(order.getDueDate(), newEnd.toLocalDate());
                impact.put("delayDays", delayDays);
                delayedCount++;
            }

            impactDetails.add(impact);
        }

        result.put("impactDetails", impactDetails);
        result.put("totalAffectedOrders", affectedOrderIds.size());
        result.put("ordersWithDelay", delayedCount);
        result.put("riskLevel", delayedCount == 0 ? "LOW" :
                delayedCount <= 2 ? "MEDIUM" : "HIGH");

        log.info("[What-if] 시뮬레이션 완료 - 영향 오더: {}, 납기지연: {}",
                affectedOrderIds.size(), delayedCount);

        return result;
    }

    // ══════════════════════════════════════════════════════════════
    // 분석/통계 메서드
    // ══════════════════════════════════════════════════════════════

    /**
     * 자원별 부하율 계산
     */
    public List<Map<String, Object>> calculateResourceLoad(LocalDate startDate, LocalDate endDate) {
        List<Resource> resources = resourceRepository.findAllActive();
        List<Map<String, Object>> loadData = new ArrayList<>();

        for (Resource resource : resources) {
            List<WorkOrder> wos = workOrderRepository.findByResourceScheduled(resource.getId());

            // 해당 기간 내 작업의 총 소요시간
            long totalLoad = wos.stream()
                    .filter(wo -> {
                        LocalDate woDate = wo.getPlannedStart().toLocalDate();
                        return !woDate.isBefore(startDate) && !woDate.isAfter(endDate);
                    })
                    .mapToLong(WorkOrder::getDurationMinutes)
                    .sum();

            // 기간 내 총 가용 능력
            long totalDays = ChronoUnit.DAYS.between(startDate, endDate) + 1;
            long totalCapacity = totalDays * resource.getEffectiveCapacity();

            double loadRate = totalCapacity > 0 ?
                    (double) totalLoad / totalCapacity * 100 : 0;

            Map<String, Object> item = new HashMap<>();
            item.put("resourceId", resource.getId());
            item.put("resourceName", resource.getResourceName());
            item.put("totalLoadMinutes", totalLoad);
            item.put("totalCapacityMinutes", totalCapacity);
            item.put("loadRate", Math.round(loadRate * 10.0) / 10.0);
            item.put("status", loadRate >= 90 ? "CRITICAL" :
                    loadRate >= 80 ? "WARNING" : "NORMAL");
            loadData.add(item);
        }

        // 부하율 내림차순 정렬
        loadData.sort((a, b) -> Double.compare(
                (Double) b.get("loadRate"), (Double) a.get("loadRate")));

        return loadData;
    }

    /**
     * 납기 준수율(OTIF) 계산
     */
    public Map<String, Object> calculateOTIF() {
        List<Order> allOrders = orderRepository.findAll();
        if (allOrders.isEmpty()) {
            Map<String, Object> empty = new HashMap<>();
            empty.put("otifRate", 0.0);
            empty.put("totalOrders", 0);
            empty.put("onTimeOrders", 0);
            empty.put("delayedOrders", 0);
            return empty;
        }

        int total = allOrders.size();
        int onTime = 0;
        int delayed = 0;
        List<Map<String, Object>> delayedList = new ArrayList<>();

        for (Order order : allOrders) {
            List<WorkOrder> wos = workOrderRepository.findByOrderId(order.getId());
            if (wos.isEmpty()) continue;

            LocalDateTime latestEnd = wos.stream()
                    .filter(wo -> wo.getPlannedEnd() != null)
                    .map(WorkOrder::getPlannedEnd)
                    .max(LocalDateTime::compareTo)
                    .orElse(null);

            if (latestEnd == null) continue;

            if (!latestEnd.toLocalDate().isAfter(order.getDueDate())) {
                onTime++;
            } else {
                delayed++;
                Map<String, Object> d = new HashMap<>();
                d.put("orderNumber", order.getOrderNumber());
                d.put("dueDate", order.getDueDate().toString());
                d.put("plannedEnd", latestEnd.toLocalDate().toString());
                d.put("delayDays", ChronoUnit.DAYS.between(order.getDueDate(), latestEnd.toLocalDate()));
                delayedList.add(d);
            }
        }

        double otifRate = total > 0 ? (double) onTime / total * 100 : 0;

        Map<String, Object> result = new HashMap<>();
        result.put("otifRate", Math.round(otifRate * 10.0) / 10.0);
        result.put("totalOrders", total);
        result.put("onTimeOrders", onTime);
        result.put("delayedOrders", delayed);
        result.put("delayedOrderDetails", delayedList);
        return result;
    }

    /**
     * 병목 공정 Top N 분석
     */
    public List<Map<String, Object>> findBottlenecks(int topN) {
        List<Map<String, Object>> loadData = calculateResourceLoad(
                LocalDate.now(), LocalDate.now().plusDays(14));

        return loadData.stream()
                .limit(topN)
                .collect(Collectors.toList());
    }
}
