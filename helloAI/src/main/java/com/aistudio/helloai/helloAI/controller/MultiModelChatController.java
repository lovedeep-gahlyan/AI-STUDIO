package com.aistudio.helloai.helloAI.controller;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

import java.util.Map;

@RestController
@RequestMapping("/api")
public class MultiModelChatController {

    private final ChatClient geminiChatClient;
    private final ChatClient ollamaChatClient;
    private final Map<String, ChatClient> chatClientsByProvider;

    private static final Logger log = LoggerFactory.getLogger(MultiModelChatController.class);

    public MultiModelChatController(@Qualifier("geminiChatClient") ChatClient geminiChatClient,
                                    @Qualifier("ollamaChatClient") ChatClient ollamaChatClient) {
        this.geminiChatClient = geminiChatClient;
        this.ollamaChatClient = ollamaChatClient;

        // Bean names become the map keys automatically:
        // "geminiChatClient" -> ..., "ollamaChatClient" -> ...
        // We remap to short, URL-friendly keys here.
        this.chatClientsByProvider = Map.of(
                "gemini", geminiChatClient,
                "ollama", ollamaChatClient
        );
    }

    @GetMapping("/gemini/chat")
    public String geminiChat(@RequestParam("message") String message){
        return geminiChatClient.prompt(message).call().content();
    }

    @GetMapping("/ollama/chat")
    public String ollamaChat(@RequestParam("message") String message){
        return ollamaChatClient.prompt(message).call().content();
    }

    @GetMapping("/chat")
    public String chat(@RequestParam("provider") String provider,
                       @RequestParam("message") String message){

        ChatClient client = chatClientsByProvider.get(provider.toLowerCase());

        if (client == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Unknown provider '" + provider + "'. Supported: " + chatClientsByProvider.keySet()
            );
        }

        return client.prompt(message).call().content();
    }

    // Config-driven failover: tries Gemini first, falls back to local Ollama
    // if Gemini is rate-limited or otherwise unavailable.
    @GetMapping("/chat/resilient")
    public String resilientChat(@RequestParam("message") String message){
        try {
            return geminiChatClient.prompt(message).call().content();
        } catch (Exception ex) {
            if (isRateLimitOrUnavailable(ex)) {
                log.warn("Gemini unavailable ({}), falling back to local Ollama", ex.getMessage());
                return ollamaChatClient.prompt(message).call().content();
            }
            throw ex; // genuine error (bad prompt, auth issue) — don't mask it
        }
    }

    private boolean isRateLimitOrUnavailable(Exception ex) {
        String message = String.valueOf(ex.getMessage());
        return message.contains("429")
                || message.toLowerCase().contains("rate limit")
                || message.toLowerCase().contains("resource_exhausted")
                || message.toLowerCase().contains("quota");
    }
}