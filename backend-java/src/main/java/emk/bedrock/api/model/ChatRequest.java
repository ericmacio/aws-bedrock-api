package emk.bedrock.api.model;

public class ChatRequest {
    private String requestId;
    private String status;
    private String app;
    private String message;
    private String tool;
    private String sessionId;
    private String response;
    private long time;

    public ChatRequest() {
    }

    public ChatRequest(String requestId, String status, String app, String message, String tool, String sessionId, String response) {
        this.requestId = requestId;
        this.status = status;
        this.app = app;
        this.message = message;
        this.tool = tool;
        this.sessionId = sessionId;
        this.response = response;
    }

    public String getRequestId() {
        return requestId;
    }

    public String getStatus() {
        return status;
    }

    public String getApp() {
        return app;
    }

    public String getMessage() {
        return message;
    }

    public String getTool() {
        return tool;
    }

    public String getResponse() {
        return response;
    }

    public String getSessionId() {
        return sessionId;
    }

    public long getTime() {
        return time;
    }

    public void setResponse(String response) {
        this.response = response;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public void setRequestId(String requestId) {
        this.requestId = requestId;
    }

    public void setTime(long time) {
        this.time = time;
    }
}
