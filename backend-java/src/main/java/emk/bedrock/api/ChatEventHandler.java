package emk.bedrock.api;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestStreamHandler;
import emk.bedrock.api.aws.ChatService;
import emk.bedrock.api.aws.DynamoDb;
import emk.bedrock.api.exceptions.CustomException;
import emk.bedrock.api.exceptions.ExceptionCode;
import emk.bedrock.api.model.*;
import emk.bedrock.api.util.DataMapping;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.InputStream;
import java.io.OutputStream;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Lambda handler
 */
public class ChatEventHandler implements RequestStreamHandler {

    private final static Logger LOGGER = LoggerFactory.getLogger(ChatEventHandler.class);
    private final static String DYNAMODB_TABLE = Optional.ofNullable(System.getenv("DYNAMODB_TABLE"))
            .orElseThrow(() -> new CustomException("DYNAMODB_TABLE environment variable is not set", ExceptionCode.ENV));
    private final static DynamoDb dynamoDb;
    private final static ChatService chatService;

    static {
        dynamoDb = new DynamoDb();
        chatService = new ChatService();
        LOGGER.info("Static data initialization: {}", initOk() ? "OK" : "FAILED");
    }

    public void handleRequest(InputStream input, OutputStream output, Context context) {

        if (initOk()) {

            ChatRequestEvent chatRequestEvent = null;

            try {
                LOGGER.info("Event handler launched !");
                AwsEvent<ChatRequestEvent> awsEvent = DataMapping.parseAwsEventStr(input, ChatRequestEvent.class);
                chatRequestEvent = awsEvent.getDetail();
                LOGGER.info("chatRequestEvent: requestId: {}, status: {}, time: {}",
                        chatRequestEvent.getRequestId(), chatRequestEvent.getStatus(), chatRequestEvent.getTime());
            } catch (CustomException e) {
                LOGGER.error("ERROR: Exception during event parsing: {}", e.getMessage());
                LOGGER.error("ERROR: Process aborted !");
            }

            if(chatRequestEvent != null) {

                try {
                    // Set request status to running state
                    Map<String, String> runningStatus = new HashMap<>();
                    runningStatus.put("status", RequestStatus.RUNNING.getValue());
                    dynamoDb.updateChatRequest(DYNAMODB_TABLE, chatRequestEvent.getRequestId(), runningStatus);

                    // Process chat request
                    ChatResponse chatResponse = chatService.processRequest(chatRequestEvent.getChatRequest());
                    long time = Instant.now().toEpochMilli();
                    long completionTimeSec = time - chatRequestEvent.getTime();
                    LOGGER.info("completionTimeSec: {}", completionTimeSec);
                    LOGGER.info("chatResponse: sessionId: {}", chatResponse.sessionId());
                    LOGGER.info("chatResponse: messageText: {}", chatResponse.messageText());

                    // Update database with response content
                    Map<String, String> newValues = new HashMap<>();
                    newValues.put("status", RequestStatus.COMPLETED.getValue());
                    newValues.put("sessionId", chatResponse.sessionId());
                    newValues.put("response", chatResponse.messageText());
                    newValues.put("durationSec", String.valueOf(completionTimeSec));
                    dynamoDb.updateChatRequest(DYNAMODB_TABLE, chatRequestEvent.getRequestId(), newValues);

                } catch (CustomException e) {
                    SetRequestInError(chatRequestEvent, e.getMessage());
                    LOGGER.error("ERROR: Exception: {}", e.getMessage());
                }
            }

        } else {
            LOGGER.error("INIT failed. Process aborted");
        }
    }

    private static void SetRequestInError(ChatRequestEvent chatRequestEvent, String errorMsg) {
        long time = Instant.now().toEpochMilli();
        long completionTimeSec = time - chatRequestEvent.getTime();
        Map<String, String> newValues = new HashMap<>();
        newValues.put("status", RequestStatus.ERROR.getValue());
        newValues.put("durationSec", String.valueOf(completionTimeSec));
        newValues.put("errorMsg", errorMsg);
        dynamoDb.updateChatRequest(DYNAMODB_TABLE, chatRequestEvent.getRequestId(), newValues);
    }

    private static boolean initOk() {
        return dynamoDb.initOk() && chatService.initOk();
    }

}