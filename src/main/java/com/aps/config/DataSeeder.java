package com.aps.config;

import com.aps.model.*;
import com.aps.repository.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.time.LocalDate;

/**
 * 샘플 데이터 초기화
 * 중견기업 제조 환경을 시뮬레이션하는 현실적인 데이터를 생성합니다.
 */
@Component
public class DataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    @Autowired private ResourceRepository resourceRepository;
    @Autowired private OperationRepository operationRepository;
    @Autowired private BomRepository bomRepository;
    @Autowired private OrderRepository orderRepository;
    @Autowired private InventoryRepository inventoryRepository;
    @Autowired private com.aps.service.SchedulingEngine schedulingEngine;

    @Override
    public void run(String... args) {
        if (resourceRepository.count() > 0) {
            log.info("데이터가 이미 존재합니다. 시딩을 건너뜁니다.");
            return;
        }
        log.info("═══ 샘플 데이터 시딩 시작 ═══");
        seedResources();
        seedOperations();
        seedBom();
        seedInventory();
        seedOrders();
        log.info("═══ 샘플 데이터 시딩 완료 ═══");

        // 자동 스케줄링 실행
        log.info("═══ 자동 스케줄링 실행 ═══");
        schedulingEngine.runScheduling();
    }

    private void seedResources() {
        createResource("CNC 선반 #1", 720, 0.92, "A동 1라인", "ACTIVE");
        createResource("CNC 선반 #2", 720, 0.88, "A동 2라인", "ACTIVE");
        createResource("밀링머신 #1", 720, 0.95, "B동 1라인", "ACTIVE");
        createResource("레이저 절단기", 600, 0.90, "C동", "ACTIVE");
        createResource("프레스 #1", 720, 0.85, "D동 1라인", "ACTIVE");
        createResource("프레스 #2", 720, 0.87, "D동 2라인", "ACTIVE");
        createResource("도장 라인", 480, 0.93, "E동", "ACTIVE");
        createResource("조립 라인 #1", 720, 0.90, "F동 1라인", "ACTIVE");
        createResource("조립 라인 #2", 720, 0.88, "F동 2라인", "ACTIVE");
        createResource("검사 장비", 720, 0.98, "G동", "ACTIVE");
        log.info("자원 10건 생성 완료");
    }

    private Resource createResource(String name, int capacity, double efficiency, String location, String status) {
        Resource r = new Resource();
        r.setResourceName(name);
        r.setCapacityMinutesPerDay(capacity);
        r.setEfficiency(efficiency);
        r.setLocation(location);
        r.setStatus(status);
        return resourceRepository.save(r);
    }

    private void seedOperations() {
        // 제품 A: 기어박스 (4공정)
        createOperation("소재절단-A", 15, 4L, 10, 1, "PROD-A");   // 레이저절단기
        createOperation("CNC가공-A", 45, 1L, 20, 2, "PROD-A");    // CNC선반#1
        createOperation("프레스성형-A", 30, 5L, 15, 3, "PROD-A");  // 프레스#1
        createOperation("최종조립-A", 25, 8L, 10, 4, "PROD-A");    // 조립라인#1

        // 제품 B: 모터하우징 (3공정)
        createOperation("CNC가공-B", 60, 2L, 25, 1, "PROD-B");    // CNC선반#2
        createOperation("밀링가공-B", 40, 3L, 15, 2, "PROD-B");   // 밀링머신#1
        createOperation("도장-B", 20, 7L, 30, 3, "PROD-B");       // 도장라인

        // 제품 C: 브래킷 (3공정)
        createOperation("프레스가공-C", 20, 6L, 12, 1, "PROD-C"); // 프레스#2
        createOperation("조립-C", 35, 9L, 8, 2, "PROD-C");        // 조립라인#2
        createOperation("검사-C", 10, 10L, 5, 3, "PROD-C");       // 검사장비

        log.info("공정 10건 생성 완료");
    }

    private void createOperation(String name, int tactTime, Long resourceId, int changeover, int seq, String productCode) {
        Resource resource = resourceRepository.findById(resourceId).orElse(null);
        if (resource == null) return;

        Operation op = new Operation();
        op.setOperationName(name);
        op.setTactTimeMinutes(tactTime);
        op.setResource(resource);
        op.setChangeoverTimeMinutes(changeover);
        op.setSequenceOrder(seq);
        op.setProductCode(productCode);
        operationRepository.save(op);
    }

    private void seedBom() {
        // 기어박스 BOM
        createBom("PROD-A", "MAT-001", "합금강 환봉", 2.5, 3);
        createBom("PROD-A", "MAT-002", "베어링 6205", 4.0, 5);
        createBom("PROD-A", "MAT-003", "오일 씰", 2.0, 2);

        // 모터하우징 BOM
        createBom("PROD-B", "MAT-004", "알루미늄 인고트", 3.0, 4);
        createBom("PROD-B", "MAT-005", "도장 도료", 0.5, 2);

        // 브래킷 BOM
        createBom("PROD-C", "MAT-006", "SPCC 강판", 1.5, 2);
        createBom("PROD-C", "MAT-007", "볼트 M8", 8.0, 1);

        log.info("BOM 7건 생성 완료");
    }

    private void createBom(String productCode, String materialCode, String materialName, double qty, int leadTime) {
        Bom bom = new Bom();
        bom.setProductCode(productCode);
        bom.setMaterialCode(materialCode);
        bom.setMaterialName(materialName);
        bom.setRequiredQuantity(qty);
        bom.setLeadTimeDays(leadTime);
        bomRepository.save(bom);
    }

    private void seedInventory() {
        createInventory("MAT-001", "합금강 환봉", 500.0, "KG", 100.0);
        createInventory("MAT-002", "베어링 6205", 800.0, "EA", 200.0);
        createInventory("MAT-003", "오일 씰", 600.0, "EA", 100.0);
        createInventory("MAT-004", "알루미늄 인고트", 300.0, "KG", 50.0);
        createInventory("MAT-005", "도장 도료", 50.0, "L", 10.0);
        createInventory("MAT-006", "SPCC 강판", 1000.0, "KG", 200.0);
        createInventory("MAT-007", "볼트 M8", 5000.0, "EA", 500.0);
        log.info("재고 7건 생성 완료");
    }

    private void createInventory(String code, String name, double stock, String unit, double safety) {
        Inventory inv = new Inventory();
        inv.setMaterialCode(code);
        inv.setMaterialName(name);
        inv.setCurrentStock(stock);
        inv.setUnit(unit);
        inv.setSafetyStock(safety);
        inventoryRepository.save(inv);
    }

    private void seedOrders() {
        LocalDate today = LocalDate.now();

        createOrder("ORD-2026-001", "삼성전자", "PROD-A", "기어박스 ASS'Y", 100, today.plusDays(7), 1);
        createOrder("ORD-2026-002", "현대자동차", "PROD-B", "모터하우징", 80, today.plusDays(10), 2);
        createOrder("ORD-2026-003", "LG전자", "PROD-C", "브래킷 SET", 200, today.plusDays(5), 1);
        createOrder("ORD-2026-004", "SK하이닉스", "PROD-A", "기어박스 ASS'Y", 50, today.plusDays(14), 3);
        createOrder("ORD-2026-005", "포스코", "PROD-B", "모터하우징", 120, today.plusDays(8), 2);
        createOrder("ORD-2026-006", "한화에어로스페이스", "PROD-C", "브래킷 SET", 150, today.plusDays(12), 4);
        createOrder("ORD-2026-007", "두산에너빌리티", "PROD-A", "기어박스 ASS'Y", 75, today.plusDays(6), 1);
        createOrder("ORD-2026-008", "현대모비스", "PROD-B", "모터하우징", 60, today.plusDays(9), 3);

        log.info("오더 8건 생성 완료");
    }

    private void createOrder(String orderNum, String customer, String productCode, String productName,
                             int qty, LocalDate dueDate, int priority) {
        Order o = new Order();
        o.setOrderNumber(orderNum);
        o.setCustomerName(customer);
        o.setProductCode(productCode);
        o.setProductName(productName);
        o.setQuantity(qty);
        o.setDueDate(dueDate);
        o.setPriority(priority);
        o.setStatus("NEW");
        orderRepository.save(o);
    }
}
