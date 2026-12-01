package com.llm.chats;

import com.llm.dto.UserInput;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.openai.OpenAiChatOptions;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;

import java.util.List;
import java.util.Map;

@RestController
public class ChatController {

    private static final Logger log = LoggerFactory.getLogger(ChatController.class);
    private final ChatClient chatClient;

    public ChatController(ChatClient.Builder chatClientBuilder) {
        this.chatClient = chatClientBuilder.build();
    }

    @PostMapping("/v1/chats")
    public String chat(@Valid @RequestBody UserInput userInput) {
        log.info("userInput : {}", userInput);
        var chatResponse = chatClient.prompt()
                .user(userInput.prompt())
                .call()
                .chatResponse();
        log.info("Usage : {}", chatResponse.getMetadata().getUsage());
        return chatResponse.getResult().getOutput().getText();
    }

    @PostMapping("/v1/chats/messages")
    public String chatWithMessages(@Valid @RequestBody UserInput userInput) {
        log.info("userInput (messages) : {}", userInput);
        var systemMessage = new SystemMessage(
                "You are a helpful Java and Spring Boot assistant. " +
                "Only answer questions related to Java, Spring, or Spring Boot. " +
                "If the user asks anything unrelated to Java or Spring, politely refuse and explain that you only answer Java and Spring questions.");
        var userMessage = new UserMessage(userInput.prompt());
        var prompt = new Prompt(List.of(systemMessage, userMessage));

        var chatResponse = chatClient.prompt(prompt)
                .call()
                .chatResponse();
        log.info("FinishReason : {}, Usage : {}",
                chatResponse.getResult().getMetadata().getFinishReason(),
                chatResponse.getMetadata().getUsage());
        return chatResponse.getResult().getOutput().getText();
    }

    @PostMapping("/v1/chats/options")
    public Map<String, Object> chatWithOptions(
            @Valid @RequestBody UserInput userInput,
            @RequestParam(defaultValue = "0.0") Double temperature,
            @RequestParam(defaultValue = "25") Integer maxTokens) {
        log.info("userInput (options) : {}, temperature={}, maxTokens={}", userInput, temperature, maxTokens);
        var options = OpenAiChatOptions.builder()
                .temperature(temperature)
                .maxCompletionTokens(maxTokens);

        var chatResponse = chatClient.prompt()
                .user(userInput.prompt())
                .options(options)
                .call()
                .chatResponse();

        var finishReason = chatResponse.getResult().getMetadata().getFinishReason();
        var usage = chatResponse.getMetadata().getUsage();
        log.info("FinishReason : {}, Usage : {}", finishReason, usage);

        return Map.of(
                "content", chatResponse.getResult().getOutput().getText(),
                "finishReason", String.valueOf(finishReason),
                "promptTokens", usage.getPromptTokens(),
                "completionTokens", usage.getCompletionTokens(),
                "totalTokens", usage.getTotalTokens()
        );
    }

    @PostMapping("/v1/chats/stream")
    public Flux<String> chatWithStream(@Valid @RequestBody UserInput userInput) {
        log.info("userInput (stream) : {}", userInput);
        return chatClient.prompt()
                .user(userInput.prompt())
                .stream()
                .content();
    }
}
