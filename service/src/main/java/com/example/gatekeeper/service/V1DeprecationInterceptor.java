package com.example.gatekeeper.service;

import java.time.Instant;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.web.servlet.HandlerInterceptor;

// Adds retirement notices to version 1 responses.
public class V1DeprecationInterceptor implements HandlerInterceptor {

    // When v1 became deprecated, and when we plan to switch it off.
    static final Instant DEPRECATED_ON = Instant.parse("2026-11-29T00:00:00Z");
    static final Instant SUNSET_ON = Instant.parse("2027-05-31T23:59:59Z");

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        // RFC 9745: "@" followed by seconds since 1 January 1970.
        response.setHeader("Deprecation", "@" + DEPRECATED_ON.getEpochSecond());
        // RFC 8594: a normal web date. setDateHeader writes the right format.
        response.setDateHeader("Sunset", SUNSET_ON.toEpochMilli());
        // Where the replacement is: the same address under /v2.
        String replacement = request.getRequestURI().replaceFirst("^/v1/", "/v2/");
        response.setHeader("Link", "<" + replacement + ">; rel=\"successor-version\"");
        // true lets the request carry on. v1 still works.
        return true;
    }
}
