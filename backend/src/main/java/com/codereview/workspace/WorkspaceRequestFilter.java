package com.codereview.workspace;

import com.codereview.exception.ErrorResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.util.concurrent.Semaphore;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 10)
class WorkspaceRequestFilter extends OncePerRequestFilter {
  private final Semaphore slots = new Semaphore(3);
  private final ObjectMapper json;
  WorkspaceRequestFilter(ObjectMapper json) { this.json = json; }

  @Override protected boolean shouldNotFilter(HttpServletRequest req) {
    return !req.getRequestURI().startsWith(req.getContextPath() + "/api/v1/workspaces") || req.getMethod().equals("OPTIONS");
  }
  @Override protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain) throws ServletException, IOException {
    if (!slots.tryAcquire()) {
      res.setStatus(429);
      res.setContentType("application/json");
      json.writeValue(res.getOutputStream(), ErrorResponse.of("WORKSPACE_BUSY", "Other workspace requests are in progress. Retry shortly.", null));
      return;
    }
    try { chain.doFilter(req, res); }
    finally { slots.release(); }
  }
}
