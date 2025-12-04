package emk.bedrock.api.model;

public record ChatMessage(
        String role,
        String text,
        String timestamp
) {

//    @Override
//    public String toString() {
//        return "\"role\":\"" + role + "\", \"content\":\"" + content + "\", \"timestamp\":\"" + timestamp + "\"}";
//    }
//    public String toString() {
//        return "{role:" + role + ", content:" + content + ", timestamp:" + timestamp + "}";
//    }
}
