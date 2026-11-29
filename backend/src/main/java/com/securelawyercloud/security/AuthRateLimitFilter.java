package com.securelawyercloud.security;

import jakarta.servlet.*;
import jakarta.servlet.http.*;
import org.springframework.web.filter.OncePerRequestFilter;
import java.io.IOException;
import java.util.LinkedHashMap;

/** Bounded per-process limit. Uses the socket peer, never untrusted forwarding headers. */
public class AuthRateLimitFilter extends OncePerRequestFilter {
    private final int limit;
    private final LinkedHashMap<String,long[]> buckets=new LinkedHashMap<>();
    public AuthRateLimitFilter(int limit) { this.limit=limit; }
    private synchronized boolean allow(String ip) {
        long now=System.currentTimeMillis();
        buckets.entrySet().removeIf(e -> now-e.getValue()[0]>=60_000);
        var bucket=buckets.get(ip);
        if (bucket==null) {
            if (buckets.size()>=10_000) return false;
            bucket=new long[]{now,0}; buckets.put(ip,bucket);
        }
        return ++bucket[1]<=limit;
    }
    @Override protected void doFilterInternal(HttpServletRequest request,HttpServletResponse response,FilterChain chain)
            throws ServletException,IOException {
        String path=request.getServletPath();
        if ("POST".equals(request.getMethod()) && (path.equals("/api/auth/login") || path.equals("/api/auth/register"))
            && !allow(request.getRemoteAddr())) {
            response.setStatus(429); response.setContentType("application/json"); response.setHeader("Retry-After","60");
            response.getWriter().write("{\"success\":false,\"message\":\"Too many attempts. Please try again in a minute.\"}"); return;
        }
        chain.doFilter(request,response);
    }
}
