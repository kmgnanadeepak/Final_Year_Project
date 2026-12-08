package com.codereview;

import com.codereview.ai.prompt.SecretRedactor;
import com.codereview.translation.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class TranslationPairsTest {
  @Test void allDirectedPairsUseTheSharedValidatedResponsePipeline() {
    var provider = new FakeAiProvider();
    provider.responder = p -> """
        {"translatedCode":"sample","summary":"mock","changes":[],"dependencies":[],"unsupported":[],
         "differences":[],"warnings":[],"limitations":[],"identifierMap":{}}
        """;
    var engine = new TranslationEngine(provider,new SecretRedactor(),new ObjectMapper(),TestSupport.props());
    for(var source:TranslationLanguage.values()) for(var target:TranslationLanguage.values()) {
      var file = new TranslationEngine.Source("src/sample."+source.description().extensions().getFirst(),"example",source.name());
      var request = new TranslationEngine.Request(target.name(),List.of(file));
      if(source==target){assertThrows(RuntimeException.class,()->engine.plan(request));continue;}
      var plan=engine.plan(request);
      var result=engine.translate(plan.getFirst(),plan,target,Map.of());
      assertEquals(target.description().id(),result.targetLanguage());
      assertTrue(result.translatedFilename().endsWith("."+target.description().extensions().getFirst()));
      assertEquals("sample",result.translatedCode());
    }
    assertEquals(90,provider.prompts.size());
  }
}
