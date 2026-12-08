package com.codereview;

import com.codereview.config.AppProperties;

/** Test helper to vary a few AI context limits. */
class AppPropertiesBuilder {
  private int fullMax = 14_000, ctxMax = 24_000;
  AppPropertiesBuilder withLimits(int full, int ctx) { fullMax = full; ctxMax = ctx; return this; }

  AppProperties build() {
    AppProperties p = TestSupport.props(), q = p;
    var a = p.ai();
    return new AppProperties(q.version(), q.corsAllowedOrigins(), q.limits(), q.staticAnalysis(), q.review(),
        new AppProperties.Ai(a.enabled(), a.apiKey(), a.model(), a.temperature(), a.maxOutputTokens(), a.timeoutSeconds(), a.maxRetries(), a.retryBackoffMs(), a.maxResponseChars(), fullMax, ctxMax, a.promptVersion()), q.evaluation());
  }
}
