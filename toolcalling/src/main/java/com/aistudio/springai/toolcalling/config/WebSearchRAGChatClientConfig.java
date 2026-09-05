package com.aistudio.springai.toolcalling.config;

import com.aistudio.springai.toolcalling.advisor.TokenUsageAuditAdvisor;
import com.aistudio.springai.toolcalling.rag.WebSearchDocumentRetriever;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.client.advisor.SimpleLoggerAdvisor;
import org.springframework.ai.chat.client.advisor.api.Advisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.google.genai.GoogleGenAiChatModel;
import org.springframework.ai.rag.advisor.RetrievalAugmentationAdvisor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

import java.util.List;

@Configuration
public class WebSearchRAGChatClientConfig {

    @Bean
    public ChatClient webSearchRAGChatClient(GoogleGenAiChatModel chatModel,
                                 ChatMemory chatMemory, RestClient.Builder restClientBuilder) {
        Advisor memoryAdvisor = MessageChatMemoryAdvisor.builder(chatMemory).build();
        var webSearchRAGAdvisor = RetrievalAugmentationAdvisor.builder()
                .documentRetriever(WebSearchDocumentRetriever.builder()
                        .restClientBuilder(restClientBuilder).maxResults(5).build())
                .build();
        return ChatClient.builder(chatModel)
                .defaultAdvisors(List.of(memoryAdvisor,
                        webSearchRAGAdvisor))
                .build();
    }
}