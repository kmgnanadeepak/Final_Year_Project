package com.codereview.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/** Sliding-window rate limit (per client address) for expensive POST endpoints. In-memory, single instance. */
@Component
public class RateLimitFilter extends OncePerRequestFilter {
  private final ConcurrentHashMap<String, Deque<Long>> hits = new ConcurrentHashMap<>();
  private final int perMinute;

  public RateLimitFilter(AppProperties p) { this.perMinute = p.review().reviewsPerMinute(); }

  @Override
  protected boolean shouldNotFilter(HttpServletRequest r) {
    String uri = r.getRequestURI();
    return !("POST".equals(r.getMethod()) && (uri.equals("/api/v1/reviews") || uri.startsWith("/api/v1/evaluation")));
  }

  @Override
  protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain) throws ServletException, IOException {
    if (!allow(req.getRemoteAddr())) {
      res.setStatus(429);
      res.setHeader("Retry-After", "60");
      res.setContentType("application/json");
      res.getWriter().write("{\"code\":\"RATE_LIMITED\",\"message\":\"Too many review requests. Please wait a minute and retry.\"}");
      return;
    }
    chain.doFilter(req, res);
  }

  boolean allow(String client) {
    long now = System.currentTimeMillis();
    Deque<Long> q = hits.computeIfAbsent(client, k -> new ArrayDeque<>());
    synchronized (q) {
      while (!q.isEmpty() && now - q.peekFirst() > 60_000) q.pollFirst();
      if (q.size() >= perMinute) return false;
      q.addLast(now);
      return true;
    }
  }
}
