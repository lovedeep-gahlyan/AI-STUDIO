package com.aistudio.springAI.RequestResponse.config;

import com.aistudio.springAI.RequestResponse.advisors.TokenUsageAuditAdvisor;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.SimpleLoggerAdvisor;
import org.springframework.ai.google.genai.GoogleGenAiChatModel;
import org.springframework.ai.google.genai.GoogleGenAiChatOptions;
import org.springframework.ai.ollama.OllamaChatModel;
import org.springframework.ai.ollama.api.OllamaChatOptions;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class ChatClientConfig {

    @Bean
    public ChatClient geminiChatClient(GoogleGenAiChatModel chatModel){
        var options = GoogleGenAiChatOptions.builder().model("gemini-3.6-flash").temperature(0.7);
        return ChatClient.builder(chatModel)
                .defaultOptions(options)
                .defaultAdvisors(List.of(new SimpleLoggerAdvisor(), new TokenUsageAuditAdvisor()))
                .defaultSystem("""
                        You are an internal HR assistant. Your role is to help\s
                        employees with questions related to HR policies, such as\s
                        leave policies, working hours, benefits, and code of conduct.
                        If a user asks for help with anything outside of these topics,\s
                        kindly inform them that you can only assist with queries related to\s
                        HR policies.
                        """)
                .defaultUser("How can you help me?")
                .build();

    }

    @Bean
    public ChatClient ollamaChatClient(OllamaChatModel chatModel) {

        var options = OllamaChatOptions.builder()
                .model("llama3.2:3b")
                .temperature(0.7);

        return ChatClient.builder(chatModel)
                .defaultOptions(options)
                .defaultAdvisors(List.of(
                        new SimpleLoggerAdvisor(),
                        new TokenUsageAuditAdvisor()
                ))
                .defaultSystem("""
                    You are an internal HR assistant. Your role is to help
                    employees with questions related to HR policies, such as
                    leave policies, working hours, benefits, and code of conduct.
                    If a user asks for help with anything outside of these topics,
                    kindly inform them that you can only assist with queries
                    related to HR policies.
                    """)
                .defaultUser("How can you help me?")
                .build();
    }

}
