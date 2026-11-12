package com.xishi.helper.service;

import com.xishi.helper.entity.AgentTrace;
import com.xishi.helper.exception.BusinessException;
import com.xishi.helper.repository.AgentTraceRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AgentTraceServiceTest {

    @Mock
    private AgentTraceRepository agentTraceRepository;

    @Test
    void savesTraceWithCurrentMemberId() {
        AgentTraceService service = new AgentTraceService(agentTraceRepository);

        service.save(7L, "SIBLING", "你好", "你好呀", 120);

        ArgumentCaptor<AgentTrace> captor = ArgumentCaptor.forClass(AgentTrace.class);
        verify(agentTraceRepository).save(captor.capture());
        assertEquals(7L, captor.getValue().getMemberId());
        assertEquals("SIBLING", captor.getValue().getUserRole());
    }

    @Test
    void queriesTracesOnlyByCurrentMemberId() {
        AgentTrace trace = new AgentTrace();
        trace.setMemberId(8L);
        when(agentTraceRepository.findTop20ByMemberIdOrderByIdDesc(8L))
                .thenReturn(List.of(trace));

        AgentTraceService service = new AgentTraceService(agentTraceRepository);

        assertEquals(List.of(trace), service.getRecentTraces(8L));
        verify(agentTraceRepository).findTop20ByMemberIdOrderByIdDesc(8L);
    }

    @Test
    void rejectsTraceAccessWithoutMemberId() {
        AgentTraceService service = new AgentTraceService(agentTraceRepository);

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> service.getRecentTraces(null));

        assertEquals(401, exception.getCode());
    }
}
