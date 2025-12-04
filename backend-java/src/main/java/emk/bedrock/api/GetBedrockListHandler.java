package emk.bedrock.api;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import emk.bedrock.api.aws.AwsUtils;
import emk.bedrock.api.aws.Bedrock;
import emk.bedrock.api.exceptions.CustomException;
import emk.bedrock.api.model.Model;
import emk.bedrock.api.model.ServerResponse;
import emk.bedrock.api.util.DataMapping;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import software.amazon.awssdk.services.bedrock.model.FoundationModelSummary;

import java.util.List;

/**
 * Lambda handler
 */
public class GetBedrockListHandler implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {

    private final static Logger LOGGER = LoggerFactory.getLogger(GetBedrockListHandler.class);

    @Override
    public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context) {

        try {

            List<FoundationModelSummary> foundationModelSummaries = Bedrock.listFoundationModels();

            // Create model list for serialization
            List<Model> models = foundationModelSummaries.stream()
                    .map(fms -> new Model(fms.modelId(), fms.providerName(), fms.modelName()))
                    .toList();

            // Build response message
            ServerResponse serverResponse = new ServerResponse(200, DataMapping.writeObjAsStr(models), null, null);

            // Send response back to the client
            return AwsUtils.createApiGatewayV2HTTPResponse(200, serverResponse);

        } catch (CustomException e) {
            LOGGER.error("ERROR: Exception: {}", e.getMessage());
            return AwsUtils.createErrorResponse("Exception: Failed to process request: " + e.getErrorCode()
                    + ". " + e.getMessage());
        }

    }

}