package emk.bedrock.api;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import emk.bedrock.api.aws.AwsUtils;
import emk.bedrock.api.exceptions.CustomException;
import emk.bedrock.api.exceptions.ExceptionCode;
import emk.bedrock.api.model.ServerResponse;
import emk.bedrock.api.model.ChatMessage;
import emk.bedrock.api.util.DataMapping;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import software.amazon.awssdk.services.s3.S3Client;

import java.util.List;
import java.util.Optional;

/**
 * Lambda handler
 */
public class GetChatHandler implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {

    private final static Logger LOGGER = LoggerFactory.getLogger(GetChatHandler.class);
    private final static String REGION = Optional.ofNullable(System.getenv("REGION")).orElse("eu-west-3");
    private static S3Client s3Client;

    static {
        getS3Client();
        LOGGER.info("Static data initialization: {}", dataOk() ? "OK" : "FAILED");
    }

    @Override
    public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context) {

        if (initDone()) {

            try {
                String s3Bucket = Optional.ofNullable(System.getenv("S3_BUCKET_CONVERSATION"))
                        .orElseThrow(() -> new CustomException("S3_BUCKET_CONVERSATION environment variable is not set", ExceptionCode.ENV));

                // Get session id from request
                if(event.getPathParameters() == null || event.getPathParameters().get("id") == null) {
                    LOGGER.error("ERROR: cannot get session id from request");
                    throw new CustomException("Exception: Session id parameter is not set in request", ExceptionCode.BAD_REQUEST);
                }
                String sessionId = event.getPathParameters().get("id");
                LOGGER.info("sessionId: {}", sessionId);

                // Get twin messages from S3
                List<ChatMessage> chatMessages = AwsUtils.getChatMessagesFromS3(s3Client, s3Bucket, getS3Key(sessionId));

                // Build response message
                LOGGER.info("Successfully get chat messages");
                ServerResponse serverResponse = new ServerResponse(200, DataMapping.writeObjAsStr(chatMessages), sessionId, null);

                // Send response back to the client
                return AwsUtils.createApiGatewayV2HTTPResponse(200, serverResponse);

            } catch (CustomException e) {
                LOGGER.error("ERROR: Exception: {}", e.getMessage());
                return AwsUtils.createErrorResponse("Exception: Failed to process request: " + e.getErrorCode()
                        + ". " + e.getMessage());
            }

        } else {
            return AwsUtils.createErrorResponse("Cannot initialize data");
        }

    }

    private static String getS3Key(String sessionId) {
        return sessionId + ".json";
    }

    private static void getS3Client() {
        if(s3Client == null) {
            s3Client = AwsUtils.getS3Client(REGION);
            if (s3Client != null) {
                LOGGER.info("S3Client created");
            } else {
                LOGGER.error("ERROR: S3Client creation failed");
            }
        }
    }

    private static boolean dataOk() {
        return s3Client != null;
    }

    private static boolean initDone() {
        int nbRetry = 0;
        int maxRetry = 3;
        while (!dataOk() && nbRetry++ < maxRetry) {
            //We lost some data. Try to reinitialize
            getS3Client();
        }
        return dataOk();
    }

}