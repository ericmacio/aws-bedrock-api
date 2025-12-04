package emk.bedrock.api.aws;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import emk.bedrock.api.exceptions.CustomException;
import emk.bedrock.api.exceptions.ExceptionCode;
import emk.bedrock.api.model.ChatMessage;
import emk.bedrock.api.util.DataMapping;
import emk.bedrock.api.util.Utils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import software.amazon.awssdk.services.bedrockruntime.model.ContentBlock;
import software.amazon.awssdk.services.bedrockruntime.model.ConversationRole;
import software.amazon.awssdk.services.bedrockruntime.model.Message;
import software.amazon.awssdk.services.s3.S3Client;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

public class Conversation {

    private final static Logger LOGGER = LoggerFactory.getLogger(Conversation.class);
    private final static String REGION = Optional.ofNullable(System.getenv("REGION")).orElse("eu-west-3");
    private final static String S3_BUCKET = Optional.ofNullable(System.getenv("S3_BUCKET_CONVERSATION"))
            .orElseThrow(() -> new CustomException("S3_BUCKET_CONVERSATION environment variable is not set", ExceptionCode.ENV));

    private final static S3Client s3Client;
    private final List<ChatMessage> chatMessageList = new ArrayList<>();
    private List<Message> messageList = new ArrayList<>();
    private String sessionId ;

    static {
        s3Client = AwsUtils.getS3Client(REGION);
    }

    public Conversation() {
        this.sessionId = null;
    }

    public void init(String sessionId) {
        // Load chat messages from S3 bucket if exist
        chatMessageList.clear(); // Will be loaded again from S3 bucket
        messageList.clear();
        if(sessionId == null) {
            UUID uuid = UUID.randomUUID();
            this.sessionId = uuid.toString();
            LOGGER.info("Generate new sessionId: {}", this.sessionId);
        } else {
            this.sessionId = sessionId;
            LOGGER.info("sessionId: {}", sessionId);
            String chatMessageStr = AwsUtils.readDataFromS3(s3Client, S3_BUCKET, getS3Key(sessionId));
            LOGGER.info("Loaded conversation from S3: {}", chatMessageStr);
            chatMessageList.addAll(buildMessageListFromStr(chatMessageStr));
            messageList = chatMessageList.stream()
                    .map(chatMessage -> buildBedrockMessageFromText(chatMessage.role(), chatMessage.text()))
                    .collect(Collectors.toCollection(ArrayList::new)); // to create a new and mutable list
        }
    }

    public String getSessionId() {
        return sessionId;
    }

    public List<Message> getMessageList() {
        return messageList;
    }

    public void saveMessageList() {
        AwsUtils.writeDataInS3(s3Client, S3_BUCKET, getS3Key(sessionId),
                DataMapping.writeObjAsStr(chatMessageList).getBytes(StandardCharsets.UTF_8));
    }

    public void addMessage(Message message) {
        messageList.add(message);
        chatMessageList.add(new ChatMessage(message.roleAsString(), message.content().getFirst().text(), Utils.getLocalDateTimeStr()));
    }

    public boolean initOk() {
        return s3Client != null;
    }

    public String getBucketName() {
        return S3_BUCKET;
    }

    public String getBucketKey() {
        return getS3Key(sessionId);
    }

    private List<ChatMessage> buildMessageListFromStr(String messageListStr) {
        byte[] jsonData = messageListStr.getBytes(StandardCharsets.UTF_8);
        List<ChatMessage> chatMessageList;
        try {
            ObjectMapper objectMapper = new ObjectMapper();
            chatMessageList = objectMapper.readValue(jsonData, new TypeReference<>() {});
        } catch (IOException e) {
            LOGGER.error("ERROR: parseMessageListStr exception: objectMapper.readValue");
            throw new CustomException("Cannot map data to Message class. Exception: " + e.getMessage(), ExceptionCode.PARSING);
        }
        return chatMessageList;
    }

    private static Message buildBedrockMessageFromText(String role, String inputText) {
        ConversationRole conversationRole = role.equals("assistant") ? ConversationRole.ASSISTANT : ConversationRole.USER;
        return Message.builder()
                .content(ContentBlock.fromText(inputText))
                .role(conversationRole)
                .build();
    }

    private String getS3Key(String sessionId) {
        return sessionId + ".json";
    }


}
