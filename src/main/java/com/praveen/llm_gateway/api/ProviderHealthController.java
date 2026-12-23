package com.praveen.llm_gateway.api;

import com.praveen.llm_gateway.router.FailoverRouter;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/health")
public class ProviderHealthController {

    private final FailoverRouter failoverRouter;

    public ProviderHealthController(FailoverRouter failoverRouter) {
        this.failoverRouter = failoverRouter;
    }

    @GetMapping("/providers")
    public List<FailoverRouter.ProviderStatus> getProviderHealth() {
        return failoverRouter.getProviderStatuses();
    }
}
