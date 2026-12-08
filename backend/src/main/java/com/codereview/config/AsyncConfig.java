package com.codereview.config;

import java.util.concurrent.ThreadPoolExecutor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

/** Bounded executors: reviews (queue + abort when full), analyzers and AI calls (timeout wrappers). */
@Configuration
public class AsyncConfig {
  @Bean(name = "reviewExecutor")
  ThreadPoolTaskExecutor reviewExecutor(AppProperties p) {
    var e = new ThreadPoolTaskExecutor();
    e.setCorePoolSize(p.review().workerThreads());
    e.setMaxPoolSize(p.review().workerThreads());
    e.setQueueCapacity(p.review().queueCapacity());
    e.setThreadNamePrefix("review-");
    e.setRejectedExecutionHandler(new ThreadPoolExecutor.AbortPolicy());
    return e;
  }

  @Bean(name = "analyzerExecutor")
  ThreadPoolTaskExecutor analyzerExecutor(AppProperties p) {
    var e = new ThreadPoolTaskExecutor();
    e.setCorePoolSize(p.staticAnalysis().maxPoolSize());
    e.setMaxPoolSize(p.staticAnalysis().maxPoolSize());
    e.setQueueCapacity(50);
    e.setThreadNamePrefix("analyzer-");
    e.setDaemon(true);
    return e;
  }

  @Bean(name = "aiExecutor")
  ThreadPoolTaskExecutor aiExecutor(AppProperties p) {
    var e = new ThreadPoolTaskExecutor();
    e.setCorePoolSize(p.review().workerThreads() * 2);
    e.setMaxPoolSize(p.review().workerThreads() * 2);
    e.setQueueCapacity(20);
    e.setThreadNamePrefix("ai-");
    e.setDaemon(true);
    return e;
  }
}
