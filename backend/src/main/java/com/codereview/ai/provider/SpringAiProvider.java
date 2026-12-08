package com.codereview.ai.provider;

import com.codereview.config.AppProperties;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.metadata.Usage;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.openai.OpenAiChatOptions;
import org.springframework.ai.openai.OpenAiChatModel;
import org.springframework.ai.openai.api.OpenAiApi;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.retry.support.RetryTemplate;
import java.net.http.HttpClient;
import java.time.Duration;
import org.springframework.web.client.RestClient;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientResponseException;

/**
 * Gemini through Spring AI's OpenAI-compatible chat client (Gemini exposes an OpenAI-compatible endpoint; see application.yml).
 * Messages are passed as objects, not templates, so braces in submitted source code are never interpreted as template variables.
 */
@Component
public class SpringAiProvider implements AiProvider {
  private final ChatClient chatClient;
  private final AppProperties.Ai cfg;
  private final ThreadPoolTaskExecutor executor;

  public SpringAiProvider(AppProperties props, @Qualifier("aiExecutor") ThreadPoolTaskExecutor executor) {
    this.cfg = props.ai();
    this.executor = executor;
    if (!cfg.available()) {
      this.chatClient = null;
      return;
    }
    var timeout = Duration.ofSeconds(cfg.timeoutSeconds());
    var factory = new JdkClientHttpRequestFactory(HttpClient.newBuilder().connectTimeout(timeout).build());
    factory.setReadTimeout(timeout);
    var api = OpenAiApi.builder().apiKey(cfg.apiKey()).baseUrl("https://generativelanguage.googleapis.com")
        .completionsPath("/v1beta/openai/chat/completions").restClientBuilder(RestClient.builder().requestFactory(factory)).build();
    this.chatClient = ChatClient.create(OpenAiChatModel.builder().openAiApi(api)
        .retryTemplate(RetryTemplate.builder().maxAttempts(1).build()).build());
  }

  @Override public String providerName() { return "Google Gemini (via Spring AI)"; }
  @Override public String modelName() { return cfg.model(); }
  @Override public boolean isAvailable() { return cfg.available(); }

  @Override
  public AiResult complete(String systemPrompt, String userPrompt) {
    if (!isAvailable()) throw new AiProviderException(AiProviderException.Kind.NOT_CONFIGURED, "No Gemini API key is configured (set GEMINI_API_KEY).");
    long t0 = System.nanoTime();
    var call = executor.submit(() -> chatClient
        .prompt(new Prompt(List.of(new SystemMessage(systemPrompt), new UserMessage(userPrompt)), OpenAiChatOptions.builder().model(cfg.model()).responseFormat(new org.springframework.ai.openai.api.ResponseFormat(org.springframework.ai.openai.api.ResponseFormat.Type.JSON_OBJECT, null)).temperature(cfg.temperature()).maxTokens(cfg.maxOutputTokens()).build()))
        .call().chatResponse());
    try {
      ChatResponse r = call.get(cfg.timeoutSeconds(), TimeUnit.SECONDS);
      if (r == null || r.getResult() == null || r.getResult().getOutput() == null || r.getResult().getOutput().getText() == null)
        throw new AiProviderException(AiProviderException.Kind.INVALID_RESPONSE, "The AI provider returned an empty response.");
      Usage u = r.getMetadata() == null ? null : r.getMetadata().getUsage();
      return new AiResult(r.getResult().getOutput().getText(), u == null ? null : u.getPromptTokens(), u == null ? null : u.getCompletionTokens(), providerName(), cfg.model(), (System.nanoTime() - t0) / 1_000_000);
    } catch (TimeoutException e) {
      call.cancel(true);
      throw new AiProviderException(AiProviderException.Kind.TIMEOUT, "The AI request timed out after " + cfg.timeoutSeconds() + "s.");
    } catch (InterruptedException e) {
      call.cancel(true);
      Thread.currentThread().interrupt();
      throw new AiProviderException(AiProviderException.Kind.OTHER, "The AI request was interrupted.");
    } catch (ExecutionException e) {
      throw classify(e.getCause());
    }
  }

  static AiProviderException classify(Throwable t) {
    for (Throwable c = t; c != null; c = c.getCause()) {
      if (c instanceof java.net.SocketTimeoutException) return new AiProviderException(AiProviderException.Kind.TIMEOUT, "Gemini timed out.");
      if (c instanceof java.io.IOException) return new AiProviderException(AiProviderException.Kind.UNAVAILABLE, "Cannot reach Gemini.");
      if (c instanceof AiProviderException a) return a;
      if (c instanceof RestClientResponseException r) return byStatus(r.getStatusCode().value());
    }
    String m = t == null || t.getMessage() == null ? "" : t.getMessage();
    for (String code : new String[] {"400", "401", "403", "404", "429", "500", "502", "503", "504"}) if (m.contains("HTTP " + code) || m.contains(code + " ")) return byStatus(Integer.parseInt(code));
    if (t instanceof java.net.ConnectException || t instanceof java.net.UnknownHostException || t instanceof java.io.IOException)
      return new AiProviderException(AiProviderException.Kind.UNAVAILABLE, "The AI provider could not be reached (network error).");
    return new AiProviderException(AiProviderException.Kind.OTHER, "The AI provider call failed.");
  }

  private static AiProviderException byStatus(int s) {
    if (s == 401 || s == 403) return new AiProviderException(AiProviderException.Kind.INVALID_API_KEY, "The AI provider rejected the API key (HTTP " + s + ").");
    if (s == 429) return new AiProviderException(AiProviderException.Kind.RATE_LIMITED, "The AI provider rate limit was exceeded (HTTP 429).");
    if (s >= 500) return new AiProviderException(AiProviderException.Kind.UNAVAILABLE, "The AI provider is temporarily unavailable (HTTP " + s + ").");
    return new AiProviderException(AiProviderException.Kind.OTHER, "The AI provider rejected the request (HTTP " + s + ").");
  }
}
