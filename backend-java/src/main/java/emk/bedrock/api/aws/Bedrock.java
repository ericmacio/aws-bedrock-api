package emk.bedrock.api.aws;

import emk.bedrock.api.exceptions.CustomException;
import emk.bedrock.api.exceptions.ExceptionCode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import software.amazon.awssdk.core.client.config.ClientOverrideConfiguration;
import software.amazon.awssdk.core.exception.SdkClientException;
import software.amazon.awssdk.core.retry.RetryMode;
import software.amazon.awssdk.http.async.SdkAsyncHttpClient;
import software.amazon.awssdk.http.nio.netty.NettyNioAsyncHttpClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.bedrock.BedrockClient;
import software.amazon.awssdk.services.bedrock.model.FoundationModelSummary;
import software.amazon.awssdk.services.bedrock.model.ListFoundationModelsResponse;
import software.amazon.awssdk.services.bedrockruntime.BedrockRuntimeAsyncClient;
import software.amazon.awssdk.services.bedrockruntime.BedrockRuntimeClient;
import software.amazon.awssdk.services.bedrockruntime.model.*;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class Bedrock {

    private final static Logger LOGGER = LoggerFactory.getLogger(Bedrock.class);
    private final static String REGION = Optional.ofNullable(System.getenv("REGION")).orElse("eu-west-3");

    private static BedrockClient bedrockClient;

    static {
        bedrockClient = getBedrockClient();
    }

    public static List<FoundationModelSummary> listFoundationModels() {

        try {
            ListFoundationModelsResponse response = getBedrockClient().listFoundationModels(r -> {});

            List<FoundationModelSummary> models = response.modelSummaries();

            if (models.isEmpty()) {
                LOGGER.warn("WARNING: No available foundation models in {}", REGION);
            } else {
                for (FoundationModelSummary model : models) {
                    LOGGER.info("Model ID: {}", model.modelId());
                    LOGGER.info("Provider: {}", model.providerName());
                    LOGGER.info("Name:     {}", model.modelName());
                }
            }

            return models;

        } catch (SdkClientException e) {
            LOGGER.error("ERROR: Exception bedrockClient.listFoundationModels: {}", e.getMessage());
            throw new CustomException(e.getMessage(), ExceptionCode.BEDROCK);
        }

    }


    private static BedrockClient getBedrockClient() {
        if (bedrockClient == null) {
            bedrockClient =  BedrockClient.builder()
                    .region(Region.of(REGION))
                    .build();
        }
        return bedrockClient;
    }

}
