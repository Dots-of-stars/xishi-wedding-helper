package com.xishi.helper.repository;

import com.xishi.helper.entity.Task;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface TaskRepository extends JpaRepository<Task, Long> {
    List<Task> findByOwnerName(String ownerName);

    List<Task> findByStatus(String status);

    List<Task> findByOwnerNameAndStatus(String ownerName, String status);
}