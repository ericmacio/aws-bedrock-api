package emk.bedrock.api.model;

public record ServerResponse(
        int status,
        String data,
        String sessionId,
        String error
) {

    public String toJsonString() {
        return '{' + "\"status\":" + status + ", \"data\":\"" + data + "\", \"error\":\"" + error + "\"" + "}";
    }
}
