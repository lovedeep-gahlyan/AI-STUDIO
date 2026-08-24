package com.aistudio.springai.rag.config;

import com.aistudio.springai.rag.advisor.TokenUsageAuditAdvisor;
import org.springframework.ai.chat.cache.semantic.SemanticCacheAdvisor;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.SimpleLoggerAdvisor;
import org.springframework.ai.chat.client.advisor.api.Advisor;

import org.springframework.ai.ollama.OllamaChatModel;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class OpenChatClientConfig {


    @Bean
    public ChatClient openChatClient(OllamaChatModel chatModel, SemanticCacheAdvisor semanticCacheAdvisor) {
        Advisor loggerAdvisor = new SimpleLoggerAdvisor();
        return ChatClient.builder(chatModel)
                .defaultAdvisors(List.of(loggerAdvisor, new TokenUsageAuditAdvisor(), semanticCacheAdvisor))
                .build();
    }

}
