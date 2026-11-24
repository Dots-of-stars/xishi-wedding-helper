package com.xishi.helper.repository;

import com.xishi.helper.entity.FamilyActivity;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface FamilyActivityRepository extends JpaRepository<FamilyActivity, Long> {
    List<FamilyActivity> findAllByOrderByCreatedAtDesc(Pageable pageable);
}
