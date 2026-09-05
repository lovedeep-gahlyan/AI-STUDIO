package com.aistudio.springai.toolcalling.controller;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static org.springframework.ai.chat.memory.ChatMemory.CONVERSATION_ID;

@RestController
@RequestMapping("/api/rag")
public class RAGController {

    private final VectorStore vectorStore;
    private final Map<String, ChatClient> chatClientsByProvider;
    private final ChatClient webSearchChatClient;

    @Value("classpath:/templates/systemPromptRandomDataTemplate.st")
    Resource promptTemplate;

    @Value("classpath:/templates/systemPromptTemplate.st")
    Resource hrSystemTemplate;

    public RAGController(@Qualifier("geminiChatClient") ChatClient geminiChatClient,
                         @Qualifier("ollamaChatClient") ChatClient ollamaChatClient,
                         @Qualifier("webSearchRAGChatClient") ChatClient webSearchChatClient,
                         VectorStore vectorStore) {
        this.vectorStore = vectorStore;
        this.chatClientsByProvider = Map.of(
                "gemini", geminiChatClient,
                "ollama", ollamaChatClient
        );
        this.webSearchChatClient = webSearchChatClient;
    }

    @GetMapping("/random/chat")
    public ResponseEntity<String> randomChat(@RequestHeader("username") String username,
                                             @RequestParam("message") String message,
                                             @RequestParam(value = "provider", defaultValue = "gemini") String provider) {

        ChatClient chatClient = chatClientsByProvider.get(provider.toLowerCase());
        if (chatClient == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Unknown provider '" + provider + "'. Supported: " + chatClientsByProvider.keySet());
        }

//        SearchRequest searchRequest = SearchRequest.builder().query(message).topK(3).similarityThreshold(0.5).build();
//        List<Document> similarDocs = vectorStore.similaritySearch(searchRequest);
//        String similarContext = similarDocs.stream().map(Document::getText)
//                .collect(Collectors.joining(System.lineSeparator()));

        String answer = chatClient.prompt()
//                .system(promptSystemSpec -> promptSystemSpec.text(promptTemplate).param("documents", similarContext))
                .advisors(a -> a.param(CONVERSATION_ID, username))
                .user(message)
                .call().content();

        return ResponseEntity.ok(answer);
    }

    @GetMapping("/document/chat")
    public ResponseEntity<String> documentChat(@RequestHeader("username") String username,
                                             @RequestParam("message") String message,
                                             @RequestParam(value = "provider", defaultValue = "gemini") String provider) {

        ChatClient chatClient = chatClientsByProvider.get(provider.toLowerCase());
        if (chatClient == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Unknown provider '" + provider + "'. Supported: " + chatClientsByProvider.keySet());
        }

//        SearchRequest searchRequest = SearchRequest.builder().query(message).topK(3).similarityThreshold(0.5).build();
//        List<Document> similarDocs = vectorStore.similaritySearch(searchRequest);
//        String similarContext = similarDocs.stream().map(Document::getText)
//                .collect(Collectors.joining(System.lineSeparator()));

        String answer = chatClient.prompt()
//                .system(promptSystemSpec -> promptSystemSpec.text(hrSystemTemplate).param("documents", similarContext))
                .advisors(a -> a.param(CONVERSATION_ID, username))
                .user(message)
                .call().content();

        return ResponseEntity.ok(answer);
    }

    @GetMapping("/web-search/chat")
    public ResponseEntity<String> webSearchChat(@RequestHeader("username")
                                                String username, @RequestParam("message") String message) {
        String answer = webSearchChatClient.prompt()
                .advisors(a -> a.param(CONVERSATION_ID, username))
                .user(message)
                .call().content();
        return ResponseEntity.ok(answer);
    }

}