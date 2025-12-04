package emk.bedrock.api.aws;

import emk.bedrock.api.exceptions.CustomException;
import emk.bedrock.api.exceptions.ExceptionCode;

import emk.bedrock.api.tools.CustomTool;
import emk.bedrock.api.tools.ToolResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import software.amazon.awssdk.core.client.config.ClientOverrideConfiguration;
import software.amazon.awssdk.core.document.Document;
import software.amazon.awssdk.core.retry.RetryMode;
import software.amazon.awssdk.http.async.SdkAsyncHttpClient;
import software.amazon.awssdk.http.nio.netty.NettyNioAsyncHttpClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.bedrockruntime.BedrockRuntimeAsyncClient;
import software.amazon.awssdk.services.bedrockruntime.BedrockRuntimeClient;
import software.amazon.awssdk.services.bedrockruntime.model.*;

import java.time.Duration;
import java.util.*;

public class BedrockRuntime {

    private final static Logger LOGGER = LoggerFactory.getLogger(BedrockRuntime.class);
    private final static String REGION = Optional.ofNullable(System.getenv("REGION")).orElse("eu-west-3");
    private final static int MAX_TOKENS = Integer.parseInt(Optional.ofNullable(System.getenv("MAX_TOKENS")).orElse("100"));
    private final static float TEMPERATURE = Float.parseFloat(Optional.ofNullable(System.getenv("TEMPERATURE")).orElse("0.5F"));

    private static volatile BedrockRuntimeClient bedrockRuntimeClient;
    private static volatile BedrockRuntimeAsyncClient bedrockRuntimeAsyncClient;
    private final String bedrockModelId;

    static {
        getBedrockRuntimeClient();
        getBedrockRuntimeAsyncClient();
    }

    public BedrockRuntime(String bedrockModelId) {
        this.bedrockModelId = bedrockModelId;
    }

    public boolean initOk() {
        return  bedrockRuntimeAsyncClient != null;
    }

    public ConverseResponse sendSyncRequest(List<Message> messageList, String systemPrompt, ToolSpecification toolSpec) {

        ConverseResponse converseResponse;

        ConverseRequest request = buildConverseRequest(messageList, systemPrompt, toolSpec);
        try {
            LOGGER.info("Send sync request to Bedrock");
            converseResponse = bedrockRuntimeClient.converse(request);
        } catch (Exception e) {
            LOGGER.error("ERROR: Exception bedrockRuntimeClient.converse: {}", e.getMessage());
            throw new CustomException(e.getMessage(), ExceptionCode.BEDROCK);
        }

        return converseResponse;
    }

    public ConverseResponse sendAsyncRequest(List<Message> messageList, String systemPrompt, ToolSpecification toolSpec) {

        ConverseResponse converseResponse;

        ConverseRequest request = buildConverseRequest(messageList, systemPrompt, toolSpec);
        try {
            LOGGER.info("Send async request to Bedrock");
            converseResponse = bedrockRuntimeAsyncClient.converse(request).join();
        } catch (Exception e) {
            LOGGER.error("ERROR: Exception bedrockRuntimeAsyncClient.converse: {}", e.getMessage());
            throw new CustomException(e.getMessage(), ExceptionCode.BEDROCK);
        }

        return converseResponse;
    }

    public Message getMessageFromConverseResponse(ConverseResponse converseResponse) {
        return converseResponse.output().message();
    }

    public String getTextFromConverseResponse(ConverseResponse converseResponse) {
        return converseResponse.output().message().content().getFirst().text();
    }

    public Message buildMessageFromToolResponse(ConverseOutput converseOutput, CustomTool customTool) {

        LOGGER.debug("converseOutput: {}", converseOutput);
        List<ContentBlock> contentBlockList = new ArrayList<>();

        // The model's response can consist of multiple content blocks
        for (ContentBlock contentBlock : converseOutput.message().content()) {

            ToolUseBlock toolUseBlock = contentBlock.toolUse();
            if (toolUseBlock != null) {

                LOGGER.info("contentBlock.toolUse: {}", toolUseBlock);

                // Invoke tool with toolUse input
                ToolResponse toolResponse = invokeTool(customTool, toolUseBlock);
                LOGGER.info("ToolResponse content: {}", toolResponse.getContent());
                LOGGER.info("ToolResponse toolUsedId: {}", toolResponse.getToolUseId());

                // Add the tool use ID and the tool's response to the list of results
//                List<ToolResultContentBlock> toolResultContentBlockList = new ArrayList<>();
                ToolResultContentBlock toolResultContentBlock = ToolResultContentBlock.builder()
                        .json(toolResponse.getContent())
                        .build();
//                toolResultContentBlockList.add(toolResultContentBlock);

                ToolResultBlock toolResultBlock = ToolResultBlock.builder()
                        .toolUseId(toolUseBlock.toolUseId())
                        .content(toolResultContentBlock)
                        .build();

                ContentBlock toolContentBlock = ContentBlock.builder()
                        .toolResult(toolResultBlock)
                        .build();

                contentBlockList.add(toolContentBlock);

            } else {
                LOGGER.info("contentBlock.toolUse is null");
            }
        }

        LOGGER.info("contentBlockList: {}", contentBlockList);

        return Message.builder()
                .role(ConversationRole.USER)
                .content(contentBlockList)
                .build();


    }
    private ToolResponse invokeTool(CustomTool customTool, ToolUseBlock payload) {

        LOGGER.debug("payload: {}", payload);
        String toolName = payload.name();

        // Invoke tool with the input data provided
        LOGGER.info("Invoking tool: {} ...", toolName);
        Map<String, Document> inputData = payload.input().asMap();
        Document toolDocResponse = customTool.invoke(inputData);

        ToolResponse toolResponse = new ToolResponse();
        toolResponse.setContent(toolDocResponse);
        toolResponse.setToolUseId(payload.toolUseId());

        return toolResponse;

    }


    private ConverseRequest buildConverseRequest(List<Message> messageList, String systemPrompt, ToolSpecification toolSpec) {

        ToolConfiguration toolConfiguration = null;

        if(toolSpec != null) {
            LOGGER.info("Build Tool Configuration");
            // Build Tool list
            List<Tool> toolList = new ArrayList<>();
            Tool tool = Tool.builder()
                    .toolSpec(toolSpec)
                    .build();
            toolList.add(tool);

            // Build Tool configuration
            toolConfiguration = ToolConfiguration.builder()
                    .tools(toolList)
                    .build();
        }

        // Build inference configuration
        InferenceConfiguration config = InferenceConfiguration.builder()
                .maxTokens(MAX_TOKENS)
                .temperature(TEMPERATURE)
                .build();

        SystemContentBlock systemContentBlock = SystemContentBlock.builder()
                .text(systemPrompt)
                .build();

        return ConverseRequest.builder()
                .modelId(this.bedrockModelId)
                .messages(messageList)
                .inferenceConfig(config)
                .system(systemContentBlock)
                .toolConfig(toolConfiguration)
                .build();
    }

    private static void getBedrockRuntimeAsyncClient() {

        if(bedrockRuntimeAsyncClient == null) {

            LOGGER.info("bedrockRuntimeAsyncClient is null. Build a new one");

         /*
            The `NettyNioAsyncHttpClient` class is part of the AWS SDK for Java, version 2,
            and it is designed to provide a high-performance, asynchronous HTTP client for interacting with AWS services.
             It uses the Netty framework to handle the underlying network communication and the Java NIO API to
             provide a non-blocking, event-driven approach to HTTP requests and responses.
             */

            SdkAsyncHttpClient httpClient = NettyNioAsyncHttpClient.builder()
                    .maxConcurrency(50)  // Adjust as needed.
                    .connectionTimeout(Duration.ofSeconds(180))  // Set the connection timeout.
                    .readTimeout(Duration.ofSeconds(180))  // Set the read timeout.
                    .writeTimeout(Duration.ofSeconds(180))  // Set the write timeout.
                    .build();

            ClientOverrideConfiguration overrideConfig = ClientOverrideConfiguration.builder()
                    .apiCallTimeout(Duration.ofMinutes(5))  // Set the overall API call timeout.
                    .apiCallAttemptTimeout(Duration.ofSeconds(300))  // Set the individual call attempt timeout.
                    .retryStrategy(RetryMode.STANDARD)
                    .build();

            bedrockRuntimeAsyncClient = BedrockRuntimeAsyncClient.builder()
                    .region(Region.of(REGION))
                    .httpClient(httpClient)
                    .overrideConfiguration(overrideConfig)
                    .build();
        }
    }


    private static void getBedrockRuntimeClient() {
        if (bedrockRuntimeClient == null) {
            LOGGER.info("bedrockRuntimeClient is null. Build a new one");
            bedrockRuntimeClient =  BedrockRuntimeClient.builder()
                    .region(Region.of(REGION))
                    .build();
        }
    }

}
