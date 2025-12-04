package emk.bedrock.api;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import emk.bedrock.api.aws.AwsUtils;
import emk.bedrock.api.aws.DynamoDb;
import emk.bedrock.api.exceptions.CustomException;
import emk.bedrock.api.exceptions.ExceptionCode;
import emk.bedrock.api.model.ChatRequest;
import emk.bedrock.api.model.ChatRequestResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Optional;

/**
 * Lambda handler
 */
public class ChatRequestResponseHandler implements com.amazonaws.services.lambda.runtime.RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {

    private final static Logger LOGGER = LoggerFactory.getLogger(ChatRequestResponseHandler.class);
    private final static String DYNAMODB_TABLE = Optional.ofNullable(System.getenv("DYNAMODB_TABLE"))
            .orElseThrow(() -> new CustomException("DYNAMODB_TABLE environment variable is not set", ExceptionCode.ENV));
    private final static DynamoDb dynamoDb;

    static {
        dynamoDb = new DynamoDb();
        LOGGER.info("Static data initialization: {}", initOk() ? "OK" : "FAILED");
    }

    @Override
    public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context) {

        if (initOk()) {

            try {
                // Get session id from request
                if(event.getPathParameters() == null || event.getPathParameters().get("id") == null) {
                    LOGGER.error("ERROR: cannot get requestId from request");
                    throw new CustomException("Exception: requestId parameter is not set in request", ExceptionCode.BAD_REQUEST);
                }
                String requestId = event.getPathParameters().get("id");
                LOGGER.info("requestId: {}", requestId);

                ChatRequest chatRequest = dynamoDb.getChatRequestFromTable(DYNAMODB_TABLE, requestId);

                ChatRequestResponse chatRequestResponse =
                        new ChatRequestResponse(requestId, chatRequest.getStatus(), chatRequest.getResponse(), chatRequest.getSessionId(), null);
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
        return dynamoDb.initOk();
    }

}