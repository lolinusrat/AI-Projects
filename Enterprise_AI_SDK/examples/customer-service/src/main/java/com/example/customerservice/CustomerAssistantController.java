package com.example.customerservice;

import com.enterprise.ai.api.ChatRequest;
import com.enterprise.ai.api.ChatResponse;
import com.enterprise.ai.api.EnterpriseAIClient;
import com.enterprise.ai.api.StreamChunk;
import java.util.Map;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;

/**
 * Every capability the platform offers, as a product team would actually use it.
 *
 * <p>The point of this class is what it does <em>not</em> contain: no HTTP client,
 * no API key, no retry loop, no token counting, no trace propagation, no model
 * name. Those concerns exist — they are simply not this team's to own.
 */
@RestController
@RequestMapping("/api/customers")
public class CustomerAssistantController {

    private final EnterpriseAIClient ai;

    public CustomerAssistantController(EnterpriseAIClient ai) {
        this.ai = ai;
    }

    /**
     * Plain chat against a managed prompt.
     *
     * <p>The prompt id resolves to a version at request time, so prompt changes
     * ship without redeploying this service.
     */
    @PostMapping("/{customerId}/summary")
    public Map<String, Object> summarise(@PathVariable String customerId,
                                         @RequestBody SummaryRequest request) {
        ChatResponse response = ai.chat(ChatRequest.builder()
                .promptId("customer-summary")
                .variable("customerId", customerId)
                .variable("notes", request.notes())
                .userId(request.userId())
                .tenantId(request.tenantId())
                .build());

        // Cost and model are reported back per call, so chargeback needs no
        // separate instrumentation in this service.
        return Map.of(
                "summary", response.content(),
                "model", String.valueOf(response.model()),
                "promptVersion", String.valueOf(response.promptVersion()),
                "tokens", response.usage().totalTokens(),
                "cost", response.cost().totalCost());
    }

    /**
     * Structured output: the platform constrains generation to the record's
     * schema and the controller receives a typed object.
     */
    @PostMapping("/{customerId}/analysis")
    public CustomerSummary analyse(@PathVariable String customerId,
                                   @RequestBody SummaryRequest request) {
        return ai.chat(ChatRequest.builder()
                .promptId("customer-analysis")
                .variable("customerId", customerId)
                .variable("notes", request.notes())
                .tenantId(request.tenantId())
                .build(), CustomerSummary.class);
    }

    /**
     * Retrieval-augmented answering. The SDK asks for retrieval; the runtime
     * service owns which corpus is searched and how context is composed.
     */
    @PostMapping("/{customerId}/ask")
    public Map<String, Object> ask(@PathVariable String customerId,
                                   @RequestBody QuestionRequest request) {
        ChatResponse response = ai.chat(ChatRequest.builder()
                .promptId("customer-qa")
                .variable("customerId", customerId)
                .variable("question", request.question())
                .ragQuery(request.question())
                .ragTopK(5)
                .tenantId(request.tenantId())
                .build());

        return Map.of("answer", response.content(), "cost", response.cost().totalCost());
    }

    /**
     * Streaming, exposed to the browser as server-sent events.
     *
     * <p>The terminal chunk carries token usage and cost, so a streamed answer is
     * as accountable as a blocking one.
     */
    @GetMapping(value = "/{customerId}/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<String> stream(@PathVariable String customerId, @RequestParam String question) {
        return ai.stream(ChatRequest.builder()
                        .promptId("customer-qa")
                        .variable("customerId", customerId)
                        .variable("question", question)
                        .build())
                .map(this::renderChunk);
    }

    /**
     * Agent invocation with a human approval gate.
     *
     * <p>A refund is not something an autonomous agent should do unreviewed. The
     * request is parked until a human decides, and the SDK surfaces that as a
     * typed exception rather than a silent success.
     */
    @PostMapping("/{customerId}/refund-investigation")
    public Map<String, Object> investigate(@PathVariable String customerId,
                                           @RequestBody QuestionRequest request) {
        ChatResponse response = ai.chat(ChatRequest.builder()
                .promptId("refund-investigation")
                .variable("customerId", customerId)
                .variable("question", request.question())
                .enableAgent("incident-investigator")
                .approvalReason("Refund investigations can issue credits to a customer account")
                .tenantId(request.tenantId())
                .build());

        return Map.of("finding", response.content(), "model", String.valueOf(response.model()));
    }

    private String renderChunk(StreamChunk chunk) {
        if (chunk.last()) {
            return "[done] tokens=" + (chunk.usage() == null ? 0 : chunk.usage().totalTokens());
        }
        return chunk.text();
    }

    /**
     * @param notes    free-text account notes to summarise
     * @param userId   end user making the request
     * @param tenantId tenant the cost is charged to
     */
    public record SummaryRequest(String notes, String userId, String tenantId) {
    }

    /**
     * @param question the customer's question
     * @param tenantId tenant the cost is charged to
     */
    public record QuestionRequest(String question, String tenantId) {
    }
}
