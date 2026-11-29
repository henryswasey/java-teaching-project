package com.example.gatekeeper.service;

import java.io.IOException;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.web.servlet.HandlerInterceptor;

// Runs before the controller. The service trusts this header because only
// Gatekeeper should be able to reach it. It does not check any token itself.
public class RequiredIdentityInterceptor implements HandlerInterceptor {

    private static final Logger log = LoggerFactory.getLogger(RequiredIdentityInterceptor.class);

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws IOException {
        String accountId = request.getHeader("X-Account-Id");
        if (accountId != null && !accountId.isBlank()) {
            log.info("accepted accountId={} agentId={}", accountId, request.getHeader("X-Agent-Id"));
            return true;
        }
        log.warn("rejected: missing claim accountId, agentId={}", request.getHeader("X-Agent-Id"));
        // We write the body ourselves so the caller really receives the message.
        response.setStatus(422);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.getWriter().write(
                "{\"status\":422,\"error\":\"Unprocessable Content\","
                        + "\"message\":\"missing claim: accountId (header X-Account-Id)\"}");
        // false stops here: the controller never runs.
        return false;
    }
}
