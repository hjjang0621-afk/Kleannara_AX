package com.aps.repository;

import com.aps.model.Resource;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface ResourceRepository extends JpaRepository<Resource, Long> {
    List<Resource> findByStatus(String status);

    @Query("SELECT r FROM Resource r WHERE r.status = 'ACTIVE'")
    List<Resource> findAllActive();
}
