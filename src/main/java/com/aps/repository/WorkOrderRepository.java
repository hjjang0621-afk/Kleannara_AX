package com.aps.repository;

import com.aps.model.WorkOrder;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface WorkOrderRepository extends JpaRepository<WorkOrder, Long> {
    List<WorkOrder> findByOrderId(Long orderId);
    List<WorkOrder> findByResourceIdAndStatusIn(Long resourceId, List<String> statuses);

    @Query("SELECT wo FROM WorkOrder wo WHERE wo.resource.id = :resourceId " +
           "AND wo.status IN ('PLANNED','IN_PROGRESS') " +
           "AND wo.plannedEnd > :start AND wo.plannedStart < :end " +
           "ORDER BY wo.plannedStart ASC")
    List<WorkOrder> findOverlapping(@Param("resourceId") Long resourceId,
                                    @Param("start") LocalDateTime start,
                                    @Param("end") LocalDateTime end);

    @Query("SELECT wo FROM WorkOrder wo WHERE wo.resource.id = :resourceId " +
           "AND wo.status IN ('PLANNED','IN_PROGRESS') " +
           "ORDER BY wo.plannedStart ASC")
    List<WorkOrder> findByResourceScheduled(@Param("resourceId") Long resourceId);

    List<WorkOrder> findByStatus(String status);

    @Query("SELECT wo FROM WorkOrder wo ORDER BY wo.plannedStart ASC")
    List<WorkOrder> findAllOrdered();

    @Modifying
    void deleteByOrderId(Long orderId);
}
