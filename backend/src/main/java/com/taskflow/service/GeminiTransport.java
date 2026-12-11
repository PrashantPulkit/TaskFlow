package com.taskflow.service;

import java.io.IOException;
import java.net.http.HttpRequest;

public interface GeminiTransport {
    GeminiResponse send(HttpRequest request) throws IOException, InterruptedException;

    record GeminiResponse(int statusCode, String body) {}
}
