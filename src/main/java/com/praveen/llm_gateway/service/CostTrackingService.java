package com.praveen.llm_gateway.service;

import com.praveen.llm_gateway.model.RequestLog;
import com.praveen.llm_gateway.repository.RequestLogRepository;
import com.praveen.llm_gateway.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

@Service
public class CostTrackingService {

    private static final Logger log = LoggerFactory.getLogger(CostTrackingService.class);
    private final RequestLogRepository repository;
    private final UserRepository userRepository;

    public CostTrackingService(RequestLogRepository repository) {
        this(repository, null);
    }

    @Autowired
    public CostTrackingService(RequestLogRepository repository, UserRepository userRepository) {
        this.repository = repository;
        this.userRepository = userRepository;
    }

    // Cost logging is best-effort and must never block or fail the
    // primary chat response. Failures here are logged, not propagated.
    // Snapshots department/team asynchronously at log time so historical
    // billing remains accurate even if a user or team changes later.
    @Async
    public void logRequestAsync(RequestLog requestLog) {
        try {
            if (userRepository != null && requestLog.getApiKey() != null
                    && (requestLog.getDepartment() == null || requestLog.getTeam() == null)) {
                userRepository.findByApiKey(requestLog.getApiKey()).ifPresent(user -> {
                    if (user.getDepartment() != null && requestLog.getDepartment() == null) {
                        requestLog.setDepartment(user.getDepartment().getName());
                    }
                    if (user.getTeam() != null && requestLog.getTeam() == null) {
                        requestLog.setTeam(user.getTeam().getName());
                    }
                });
            }
            repository.save(requestLog);
        } catch (Exception e) {
            log.error("Failed to save request log for apiKey: {} - {}", requestLog.getApiKey(), e.getMessage());
        }
    }
}
