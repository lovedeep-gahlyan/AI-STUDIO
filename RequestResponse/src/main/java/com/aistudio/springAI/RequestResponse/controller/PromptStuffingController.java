package com.aistudio.springAI.RequestResponse.controller;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class PromptStuffingController {

    private final ChatClient geminiChatClient;

    public PromptStuffingController(@Qualifier("geminiChatClient")ChatClient geminiChatClient) {
        this.geminiChatClient = geminiChatClient;
    }

    @Value("classpath:/templates/systemPromptTemplate.st")
    Resource systemPromptTemplate;

    @GetMapping("/prompt-stuffing")
    public String promptStuffing(@RequestParam("message") String message) {
        return geminiChatClient
                .prompt()
                .system(systemPromptTemplate)
                .user(message)
                .call().content();
    }
}
