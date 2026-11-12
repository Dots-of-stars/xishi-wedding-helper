package com.xishi.helper.repository;

import com.xishi.helper.entity.AgentTrace;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface AgentTraceRepository extends JpaRepository<AgentTrace, Long> {
    List<AgentTrace> findTop20ByMemberIdOrderByIdDesc(Long memberId);
}
