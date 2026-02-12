package com.aps.repository;

import com.aps.model.Bom;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface BomRepository extends JpaRepository<Bom, Long> {
    List<Bom> findByProductCode(String productCode);
}
