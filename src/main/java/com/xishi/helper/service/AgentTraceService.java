package com.xishi.helper.service;

import com.xishi.helper.entity.AgentTrace;
import com.xishi.helper.exception.BusinessException;
import com.xishi.helper.repository.AgentTraceRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class AgentTraceService {

    private final AgentTraceRepository agentTraceRepository;

    public AgentTraceService(AgentTraceRepository agentTraceRepository) {
        this.agentTraceRepository = agentTraceRepository;
    }

    public void save(Long memberId, String role, String message, String response, long latencyMs) {
        requireMemberId(memberId);
        AgentTrace trace = new AgentTrace();
        trace.setMemberId(memberId);
        trace.setUserRole(role);
        trace.setUserMessage(message);
        trace.setAiResponse(response);
        trace.setLatencyMs(latencyMs);
        trace.setCreatedAt(LocalDateTime.now());
        agentTraceRepository.save(trace);
    }

    public List<AgentTrace> getRecentTraces(Long memberId) {
        requireMemberId(memberId);
        return agentTraceRepository.findTop20ByMemberIdOrderByIdDesc(memberId);
    }

    private void requireMemberId(Long memberId) {
        if (memberId == null) {
            throw new BusinessException(401, "无法确认当前用户身份");
        }
    }
}
