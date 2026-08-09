package com.aistudio.springAI.RequestResponse.controller;


import com.google.genai.Chat;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class ChatController {

    private final ChatClient geminiChatClient;

    public ChatController(@Qualifier("geminiChatClient")ChatClient geminiChatClient) {
        this.geminiChatClient = geminiChatClient;
    }

    @GetMapping("/chat")
    public String chat(@RequestParam("message") String message){
        return geminiChatClient.prompt()
                .user(message)
                .call().content();
    }
}
