package emk.bedrock.api.model;

public record ChatRequestResponse(
        String requestId,
        String status,
        String response,
        String sessionId,
        String err
) {
}
