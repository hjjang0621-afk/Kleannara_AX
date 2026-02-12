package com.aps.repository;

import com.aps.model.Operation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface OperationRepository extends JpaRepository<Operation, Long> {
    List<Operation> findByProductCodeOrderBySequenceOrderAsc(String productCode);
    List<Operation> findByResourceId(Long resourceId);
}
