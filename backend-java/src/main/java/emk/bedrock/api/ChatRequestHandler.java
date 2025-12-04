package emk.bedrock.api;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import emk.bedrock.api.aws.AwsUtils;
import emk.bedrock.api.aws.DynamoDb;
import emk.bedrock.api.aws.EventBridge;
import emk.bedrock.api.exceptions.CustomException;
import emk.bedrock.api.exceptions.ExceptionCode;
import emk.bedrock.api.model.*;
import emk.bedrock.api.util.DataMapping;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

/**
 * Lambda handler
 */
public class ChatRequestHandler implements com.amazonaws.services.lambda.runtime.RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {

    private final static Logger LOGGER = LoggerFactory.getLogger(ChatRequestHandler.class);
    private final static String DYNAMODB_TABLE = Optional.ofNullable(System.getenv("DYNAMODB_TABLE"))
            .orElseThrow(() -> new CustomException("DYNAMODB_TABLE environment variable is not set", ExceptionCode.ENV));
    private final static DynamoDb dynamoDb;
    private final static EventBridge eventBridge;

    static {
        dynamoDb = new DynamoDb();
        eventBridge = new EventBridge();
        LOGGER.info("Static data initialization: {}", initOk() ? "OK" : "FAILED");
    }

    @Override
    public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context) {

        if (initOk()) {

            try {
                // Get Request from body
                long time = Instant.now().toEpochMilli();
                ChatRequest chatRequest = DataMapping.parseObjectStr(event.getBody(), ChatRequest.class);
                UUID uuid = UUID.randomUUID();
                String requestId = uuid.toString();
                LOGGER.info("Create requestId: {}", requestId);
                chatRequest.setRequestId(requestId);
                String status = RequestStatus.INIT.getValue();
                chatRequest.setStatus(status);
                chatRequest.setTime(time);

                // Store API request info in database
                dynamoDb.putChatRequestInTable(DYNAMODB_TABLE, chatRequest);

                // Send event to the EventBridge
                ChatRequestEvent chatRequestEvent = new ChatRequestEvent(
                        requestId,
                        status,
                        time,
                        chatRequest);
                eventBridge.sendEvent(this.getClass().getName(), chatRequest.getApp(), DataMapping.writeObjAsStr(chatRequestEvent));

                // Build and send response to the client
                ChatRequestResponse chatRequestResponse = new ChatRequestResponse(requestId, status,null, null,null);
                return AwsUtils.createApiGatewayV2HTTPResponse(200, chatRequestResponse);

            } catch (CustomException e) {
                LOGGER.error("ERROR: Exception: {}", e.getMessage());
                return AwsUtils.createApiResponseError("Exception: Failed to process request: " + e.getErrorCode()
                        + ". " + e.getMessage());
            }

        } else {
            return AwsUtils.createErrorResponse("Cannot initialize data");
        }
    }

    private static boolean initOk() {
        return dynamoDb.initOk() && eventBridge.initOk();
    }

}