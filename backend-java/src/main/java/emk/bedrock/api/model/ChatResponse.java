package emk.bedrock.api.model;

public record ChatResponse(
        String messageText,
        String sessionId
) {
}
