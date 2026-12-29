package com.example.ebankbot.credit;

import com.example.ebankbot.security.BotToken;
import io.modelcontextprotocol.client.McpClient;
import io.modelcontextprotocol.client.transport.HttpClientStreamableHttpTransport;
import io.modelcontextprotocol.spec.McpSchema;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.net.http.HttpRequest;
import java.util.Map;

/** Calls credit-service directly. These tools take a chatId, so they are never given to the LLM. */
@Component
public class CreditMcpClient {
    private final BotToken token;
    private final String url;

    public CreditMcpClient(BotToken token, @Value("${credit.mcp-url}") String url) {
        this.token = token;
        this.url = url;
    }

    public String call(String tool, Map<String, Object> args) {
        var transport = HttpClientStreamableHttpTransport.builder(url).endpoint("/mcp")
                .requestBuilder(HttpRequest.newBuilder().header("Authorization", "Bearer " + token.get()))
                .build();
        try (var client = McpClient.sync(transport).build()) {
            client.initialize();
            var result = client.callTool(new McpSchema.CallToolRequest(tool, args));
            if (Boolean.TRUE.equals(result.isError())) throw new IllegalStateException(result.toString());
            return ((McpSchema.TextContent) result.content().get(0)).text();
        }
    }
}
