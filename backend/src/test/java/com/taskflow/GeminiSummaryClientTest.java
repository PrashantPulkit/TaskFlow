package com.taskflow;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.taskflow.exception.GeminiUnavailableException;
import com.taskflow.service.GeminiSummaryClient;
import com.taskflow.service.GeminiTransport;
import org.junit.jupiter.api.Test;

import java.net.http.HttpRequest;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class GeminiSummaryClientTest {
    private static final String SUCCESS = """
        {"candidates":[{"finishReason":"STOP","content":{"parts":[{"text":"  Clear status and next actions  "}]}}]}
        """;

    @Test
    void sendsKeyUsesCurrentModelAndReturnsGeneratedText() throws Exception {
        GeminiTransport transport = mock(GeminiTransport.class);
        when(transport.send(any())).thenAnswer(invocation -> {
            HttpRequest request = invocation.getArgument(0);
            assertEquals("test-key", request.headers().firstValue("x-goog-api-key").orElseThrow());
            assertTrue(request.uri().getPath().contains("gemini-2.5-flash:generateContent"));
            return new GeminiTransport.GeminiResponse(200, SUCCESS);
        });

        String result = new GeminiSummaryClient(transport, new ObjectMapper(), "test-key", "gemini-2.5-flash")
            .summarize("trusted stats plus untrusted task-title data");

        assertEquals("Clear status and next actions", result);
        verify(transport, times(1)).send(any());
    }

    @Test
    void retriesTransientFailureBeforeReturningSuccess() throws Exception {
        GeminiTransport transport = mock(GeminiTransport.class);
        when(transport.send(any()))
            .thenReturn(new GeminiTransport.GeminiResponse(503, "temporary error"))
            .thenReturn(new GeminiTransport.GeminiResponse(200, SUCCESS));

        String result = new GeminiSummaryClient(transport, new ObjectMapper(), "test-key", "gemini-2.5-flash")
            .summarize("summary prompt");

        assertEquals("Clear status and next actions", result);
        verify(transport, times(2)).send(any());
    }

    @Test
    void stopsAfterThreeTransientFailures() throws Exception {
        GeminiTransport transport = mock(GeminiTransport.class);
        when(transport.send(any())).thenReturn(new GeminiTransport.GeminiResponse(503, "temporary error"));
        GeminiSummaryClient client = new GeminiSummaryClient(transport, new ObjectMapper(), "test-key", "gemini-2.5-flash");

        GeminiUnavailableException error = assertThrows(GeminiUnavailableException.class, () -> client.summarize("prompt"));

        assertTrue(error.getMessage().contains("3 attempts"));
        verify(transport, times(3)).send(any());
    }

    @Test
    void doesNotCallGeminiWithoutAnApiKey() {
        GeminiTransport transport = mock(GeminiTransport.class);
        GeminiSummaryClient client = new GeminiSummaryClient(transport, new ObjectMapper(), "", "gemini-2.5-flash");

        assertThrows(GeminiUnavailableException.class, () -> client.summarize("prompt"));
        verifyNoInteractions(transport);
    }

    @Test
    void doesNotRetryNonTransientClientErrors() throws Exception {
        GeminiTransport transport = mock(GeminiTransport.class);
        when(transport.send(any())).thenReturn(new GeminiTransport.GeminiResponse(400, "bad request"));
        GeminiSummaryClient client = new GeminiSummaryClient(transport, new ObjectMapper(), "test-key", "gemini-2.5-flash");

        assertThrows(GeminiUnavailableException.class, () -> client.summarize("prompt"));
        verify(transport, times(1)).send(any());
    }

    @Test
    void retriesWhenModelOutputWasTruncated() throws Exception {
        GeminiTransport transport = mock(GeminiTransport.class);
        when(transport.send(any()))
            .thenReturn(new GeminiTransport.GeminiResponse(200,
                "{\"candidates\":[{\"finishReason\":\"MAX_TOKENS\",\"content\":{\"parts\":[{\"text\":\"partial\"}]}}]}"))
            .thenReturn(new GeminiTransport.GeminiResponse(200, SUCCESS));

        String result = new GeminiSummaryClient(transport, new ObjectMapper(), "test-key", "gemini-2.5-flash")
            .summarize("summary prompt");

        assertEquals("Clear status and next actions", result);
        verify(transport, times(2)).send(any());
    }
}
