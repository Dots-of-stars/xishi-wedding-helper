package com.xishi.helper.repository;

import com.xishi.helper.entity.GiftRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface GiftRecordRepository extends JpaRepository<GiftRecord, Long> {
    List<GiftRecord> findAllByOrderByCreatedAtDesc();
}
