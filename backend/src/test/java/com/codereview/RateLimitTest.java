package com.codereview;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(properties = "app.review.reviews-per-minute=2")
@AutoConfigureMockMvc
@ActiveProfiles("test")
class RateLimitTest {
  @Autowired MockMvc mvc;

  @Test void expensiveEndpointIsRateLimited() throws Exception {
    String b = "{\"fileName\":\"A.java\",\"sourceCode\":\"class A {}\",\"mode\":\"STATIC_ONLY\"}";
    for (int i = 0; i < 2; i++) mvc.perform(post("/api/v1/reviews").contentType(MediaType.APPLICATION_JSON).content(b + " ".repeat(i))).andExpect(status().isAccepted());
    mvc.perform(post("/api/v1/reviews").contentType(MediaType.APPLICATION_JSON).content(b)).andExpect(status().isTooManyRequests());
  }
}
