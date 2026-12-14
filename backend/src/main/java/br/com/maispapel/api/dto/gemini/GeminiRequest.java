package br.com.maispapel.api.dto.gemini;

import java.util.List;

public record GeminiRequest(
    List<Content> contents,
    GenerationConfig generationConfig
) {
    public record Content(List<Part> parts) {}
    public record Part(String text) {}
    public record GenerationConfig(String response_mime_type) {}

    public static GeminiRequest of(String prompt) {
        return new GeminiRequest(
            List.of(new Content(List.of(new Part(prompt)))),
            new GenerationConfig("application/json")
        );
    }
}