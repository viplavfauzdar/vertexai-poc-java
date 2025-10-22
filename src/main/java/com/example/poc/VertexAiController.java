package com.example.poc;

import com.google.cloud.vertexai.VertexAI;
import com.google.cloud.vertexai.generativeai.GenerativeModel;
import com.google.cloud.vertexai.api.GenerateContentResponse;
import com.google.cloud.vertexai.api.GenerationConfig;
import com.google.cloud.vertexai.generativeai.ContentMaker;
import com.google.cloud.vertexai.generativeai.ResponseHandler;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import java.util.Map;

record ChatReq(String query, String context, Double temperature, Integer maxOutputTokens, Boolean useGrounding) {}
record ChatResp(String text, int inputTokens, int outputTokens, int totalTokens) {}
record WhoAmIResp(String projectId, String location, String modelName) {}
record DiagResp(boolean ok, String message, String projectId, String location, String modelName, String sample) {}

@RestController
@RequestMapping(produces = MediaType.APPLICATION_JSON_VALUE)
public class VertexAiController {

  @PostMapping(value = "/chat", consumes = MediaType.APPLICATION_JSON_VALUE)
  public ChatResp chat(@RequestBody ChatReq req) {
    final String projectId = reqEnv("PROJECT_ID");
    final String location  = envOr("LOCATION", "us-central1");
    final String modelName = envOr("MODEL_NAME", "gemini-1.5-pro"); // <- alias

    final double temp = req.temperature() == null ? 0.3 : req.temperature();
    final int maxTok  = req.maxOutputTokens() == null ? 512 : req.maxOutputTokens();

    String sys = "You are a concise enterprise AI assistant. If unsure, say you don't know.";
    StringBuilder sb = new StringBuilder()
        .append(sys).append("\n\n")
        .append("User: ").append(req.query() == null ? "" : req.query());
    if (req.context() != null && !req.context().isBlank()) {
      sb.append("\n\nContext:\n").append(req.context());
    }

    try (VertexAI vertexAi = new VertexAI(projectId, location)) {
      GenerationConfig config = GenerationConfig.newBuilder()
          .setTemperature((float) temp)
          .setMaxOutputTokens(maxTok)
          .build();

      GenerativeModel model = new GenerativeModel.Builder()
          .setModelName(modelName)
          .setVertexAi(vertexAi)
          .setGenerationConfig(config)
          .build();

      GenerateContentResponse resp = model.generateContent(ContentMaker.fromString(sb.toString()));
      int input = 0, output = 0, total = 0;
      if (resp.hasUsageMetadata()) {
        var usage = resp.getUsageMetadata();
        input = usage.getPromptTokenCount();
        output = usage.getCandidatesTokenCount();
        total = usage.getTotalTokenCount();
        // Optional: log to stdout for Cloud Run logs
        System.out.printf("Tokens used — Input: %d, Output: %d, Total: %d%n", input, output, total);
      }
      String text = ResponseHandler.getText(resp);
      return new ChatResp(text == null ? "" : text, input, output, total);
    } catch (Exception e) {
      return new ChatResp("Error: " + e.getClass().getSimpleName() + " - " + e.getMessage(), 0, 0, 0);
    }
  }

  @GetMapping("/whoami")
  public WhoAmIResp whoami() {
    final String projectId = reqEnv("PROJECT_ID");
    final String location  = envOr("LOCATION", "us-central1");
    final String modelName = envOr("MODEL_NAME", "gemini-1.5-pro");
    return new WhoAmIResp(projectId, location, modelName);
  }

  @GetMapping("/diag")
  public DiagResp diag() {
    final String projectId = reqEnv("PROJECT_ID");
    final String location  = envOr("LOCATION", "us-central1");
    final String modelName = envOr("MODEL_NAME", "gemini-1.5-pro");

    try (VertexAI vertexAi = new VertexAI(projectId, location)) {
      GenerationConfig config = GenerationConfig.newBuilder()
          .setTemperature(0.0f)
          .setMaxOutputTokens(16)
          .build();

      GenerativeModel model = new GenerativeModel.Builder()
          .setModelName(modelName)
          .setVertexAi(vertexAi)
          .setGenerationConfig(config)
          .build();

      // Tiny "ping" prompt
      GenerateContentResponse resp = model.generateContent(ContentMaker.fromString("Reply with exactly one word: pong"));
      String text = ResponseHandler.getText(resp);
      boolean ok = text != null && text.toLowerCase().contains("pong");
      return new DiagResp(ok, ok ? "ok" : "unexpected response", projectId, location, modelName, text == null ? "" : text);
    } catch (Exception e) {
      return new DiagResp(false, e.getClass().getSimpleName() + ": " + e.getMessage(), projectId, location, modelName, "");
    }
  }

  private static String envOr(String key, String def) {
    String v = System.getenv(key);
    return (v == null || v.isBlank()) ? def : v;
  }

  private static String reqEnv(String key) {
    String v = System.getenv(key);
    if (v == null || v.isBlank()) throw new IllegalStateException("Missing env: " + key);
    return v;
  }
}
