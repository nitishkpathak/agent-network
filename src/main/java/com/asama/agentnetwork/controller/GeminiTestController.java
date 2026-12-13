package com.asama.agentnetwork.controller;

import com.asama.agentnetwork.service.GeminiService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/ai")
public class GeminiTestController {

    private final GeminiService geminiService;

    public GeminiTestController(GeminiService geminiService) {
        this.geminiService = geminiService;
    }

    @GetMapping("/test")
    public Map<String, String> testGemini() {

        String response = geminiService.generateContent(
                "Reply with exactly this sentence: Gemini API connection successful."
        );

        return Map.of(
                "status", "success",
                "geminiResponse", response
        );
    }
}