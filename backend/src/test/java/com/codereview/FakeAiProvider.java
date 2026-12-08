package com.codereview;

import com.codereview.ai.provider.AiProvider;
import com.codereview.ai.provider.AiProviderException;
import com.codereview.ai.provider.AiResult;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/** Deterministic MOCKED AI provider: no network, no API key. Used by every automated test. */
public class FakeAiProvider implements AiProvider {
  public final List<String> prompts = new ArrayList<>();
  public Function<String, String> responder = p -> "{}";
  public AiProviderException failure;
  public boolean available = true;

  @Override public String providerName() { return "Fake"; }
  @Override public String modelName() { return "fake-model"; }
  @Override public boolean isAvailable() { return available; }

  @Override
  public AiResult complete(String system, String user) {
    prompts.add(user);
    if (failure != null) throw failure;
    return new AiResult(responder.apply(user), 100, 50, "Fake", "fake-model", 5);
  }
}
