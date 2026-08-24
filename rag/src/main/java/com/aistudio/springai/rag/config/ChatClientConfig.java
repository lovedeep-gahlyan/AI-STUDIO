//package com.aistudio.springai.rag.config;
//
//import org.springframework.ai.chat.client.ChatClient;
//import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
//import org.springframework.ai.chat.client.advisor.SimpleLoggerAdvisor;
//import org.springframework.ai.chat.client.advisor.api.Advisor;
//import org.springframework.ai.chat.memory.ChatMemory;
//import org.springframework.ai.chat.memory.MessageWindowChatMemory;
//import org.springframework.ai.chat.memory.repository.jdbc.JdbcChatMemoryRepository;
//import org.springframework.context.annotation.Bean;
//import org.springframework.context.annotation.Configuration;
//
//import java.util.List;
//
//@Configuration
//public class ChatClientConfig {
//
//    @Bean
//    ChatMemory chatMemory(JdbcChatMemoryRepository jdbcChatMemoryRepository) {
//        return MessageWindowChatMemory.builder().maxMessages(10)
//                .chatMemoryRepository(jdbcChatMemoryRepository).build();
//    }
//
//    @Bean
//    public ChatClient chatClient(ChatClient.Builder chatClientBuilder, ChatMemory chatMemory){
//        Advisor memoryAdvisor = MessageChatMemoryAdvisor.builder(chatMemory).build();
//        Advisor loggerAdvisor = new SimpleLoggerAdvisor();
//        return chatClientBuilder
//                .defaultAdvisors(List.of(memoryAdvisor,loggerAdvisor))
//                .build();
//    }
//
//}

package com.aistudio.springai.rag.config;

import com.aistudio.springai.rag.rag.PIIMaskingDocumentPostProcessor;
import org.springframework.ai.chat.cache.semantic.SemanticCacheAdvisor;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.client.advisor.SimpleLoggerAdvisor;
import org.springframework.ai.chat.client.advisor.api.Advisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.memory.MessageWindowChatMemory;
import org.springframework.ai.chat.memory.repository.jdbc.JdbcChatMemoryRepository;
import org.springframework.ai.google.genai.GoogleGenAiChatModel;
import org.springframework.ai.ollama.OllamaChatModel;
import org.springframework.ai.rag.advisor.RetrievalAugmentationAdvisor;
import org.springframework.ai.rag.preretrieval.query.transformation.TranslationQueryTransformer;
import org.springframework.ai.rag.retrieval.search.VectorStoreDocumentRetriever;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class ChatClientConfig {

    @Bean
    ChatMemory chatMemory(JdbcChatMemoryRepository jdbcChatMemoryRepository) {
        return MessageWindowChatMemory.builder().maxMessages(10)
                .chatMemoryRepository(jdbcChatMemoryRepository).build();
    }

    @Bean
    public ChatClient geminiChatClient(GoogleGenAiChatModel chatModel, ChatMemory chatMemory, RetrievalAugmentationAdvisor geminiRetrievalAugmentationAdvisor, SemanticCacheAdvisor semanticCacheAdvisor) {
        Advisor memoryAdvisor = MessageChatMemoryAdvisor.builder(chatMemory).build();
        Advisor loggerAdvisor = new SimpleLoggerAdvisor();
        return ChatClient.builder(chatModel)
                .defaultAdvisors(List.of(memoryAdvisor, loggerAdvisor, geminiRetrievalAugmentationAdvisor, semanticCacheAdvisor))
                .build();
    }

    @Bean
    public ChatClient ollamaChatClient(OllamaChatModel chatModel, ChatMemory chatMemory, RetrievalAugmentationAdvisor ollamaRetrievalAugmentationAdvisor, SemanticCacheAdvisor semanticCacheAdvisor) {
        Advisor memoryAdvisor = MessageChatMemoryAdvisor.builder(chatMemory).build();
        Advisor loggerAdvisor = new SimpleLoggerAdvisor();
        return ChatClient.builder(chatModel)
                .defaultAdvisors(List.of(memoryAdvisor, loggerAdvisor, ollamaRetrievalAugmentationAdvisor,semanticCacheAdvisor))
                .build();
    }

    @Bean
    RetrievalAugmentationAdvisor geminiRetrievalAugmentationAdvisor(VectorStore vectorStore,
                                                                    GoogleGenAiChatModel chatModel) {
        var translationQueryTransformer = TranslationQueryTransformer.builder()
                .chatClientBuilder(ChatClient.builder(chatModel))
                .targetLanguage("english")
                .build();

        return RetrievalAugmentationAdvisor.builder()
                .queryTransformers(translationQueryTransformer)
                .documentRetriever(VectorStoreDocumentRetriever.builder()
                        .vectorStore(vectorStore)
                        .topK(3)
                        .similarityThreshold(0.5)
                        .build())
                .documentPostProcessors(PIIMaskingDocumentPostProcessor.builder())
                .build();
    }

    @Bean
    RetrievalAugmentationAdvisor ollamaRetrievalAugmentationAdvisor(VectorStore vectorStore,
                                                                    OllamaChatModel chatModel) {
        var translationQueryTransformer = TranslationQueryTransformer.builder()
                .chatClientBuilder(ChatClient.builder(chatModel))
                .targetLanguage("english")
                .build();

        return RetrievalAugmentationAdvisor.builder()
                .queryTransformers(translationQueryTransformer)
                .documentRetriever(VectorStoreDocumentRetriever.builder()
                        .vectorStore(vectorStore)
                        .topK(3)
                        .similarityThreshold(0.5)
                        .build())
                .documentPostProcessors(PIIMaskingDocumentPostProcessor.builder())
                .build();
    }

}
