package emk.bedrock.api.aws;

import emk.bedrock.api.exceptions.CustomException;
import emk.bedrock.api.exceptions.ExceptionCode;
import emk.bedrock.api.model.*;
import emk.bedrock.api.app.App;
import emk.bedrock.api.app.TwinApp;
import emk.bedrock.api.app.WeatherApp;
import emk.bedrock.api.tools.CustomTool;
import emk.bedrock.api.tools.CountryTool;
import emk.bedrock.api.tools.WeatherTool;

import software.amazon.awssdk.services.bedrockruntime.model.*;

import java.util.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Lambda handler
 */
public class ChatService {

    private final static Logger LOGGER = LoggerFactory.getLogger(ChatService.class);
    private final static String BEDROCK_MODEL_ID = Optional.ofNullable(System.getenv("BEDROCK_MODEL_ID")).orElse("amazon.nova-lite-v1:0");

    private final static BedrockRuntime bedrockRuntime;
    private static String prompt;
    private final Conversation conversation;
    private String app;
    private final Map<String, CustomTool> customToolMap = new HashMap<>();
    private final Map<String, App> appMap = new HashMap<>();

    static {
        bedrockRuntime = new BedrockRuntime(BEDROCK_MODEL_ID);
    }

    public ChatService() {

        this.conversation =  new Conversation();
        this.customToolMap.put("weather", new WeatherTool());
        this.customToolMap.put("country", new CountryTool());
        this.appMap.put("twin", new TwinApp());
        this.appMap.put("weather", new WeatherApp());
        this.appMap.put("country", new CountryApp());
    }

    public ChatResponse processRequest(ChatRequest chatRequest) {

        // Init conversation with sessionId (must not be null)
        conversation.init(chatRequest.getSessionId());

        // Build app prompt
        String requestApp = chatRequest.getApp();
        if(requestApp != null) {
            // We need to build the prompt if null or app is different from previous invocation
            if (prompt == null || !requestApp.equals(app)) {
                LOGGER.info("Get prompt from map");
                prompt = appMap.get(requestApp).buildPrompt();
                if(prompt == null) {
                    LOGGER.error("ERROR: : prompt is null. App: {}", requestApp);
                    throw new CustomException("Cannot build prompt for app: " + requestApp, ExceptionCode.BAD_REQUEST);
                }
                LOGGER.debug("Prompt: {}", prompt);
            } else {
                LOGGER.info("Prompt is already build");
            }
            // Store app name for prompt build on next invocation
            app = requestApp;
        } else {
            LOGGER.error("ERROR: app is null");
            throw new CustomException("Bad request. app is not specified", ExceptionCode.BAD_REQUEST);
        }

        // Check tool from request
        String toolName = chatRequest.getTool();
        CustomTool customTool = null;
        ToolSpecification toolSpec = null;
        if(toolName != null) {
            LOGGER.info("toolName: {}", toolName);
            customTool = customToolMap.get(toolName);
            if(customTool == null) {
                LOGGER.error("ERROR: Bad tool name: {}", toolName);
                throw new CustomException("Tool with name " + " is not supported: " + toolName, ExceptionCode.BAD_REQUEST);
            } else {
                toolSpec = customTool.getToolSpec();
            }
        }

        // Create user message from request and add it to the conversation
        Message message = Message.builder()
                .role(ConversationRole.USER)
                .content(ContentBlock.fromText(chatRequest.getMessage()))
                .build();
        conversation.addMessage(message);

        // Send Bedrock request and get response
        LOGGER.info("Send request to Bedrock. Message: {}", message.content().getFirst().text());
//        ConverseResponse converseResponse = bedrockRuntime.sendAsyncRequest(conversation.getMessageList(), prompt, toolSpec);
        ConverseResponse converseResponse = bedrockRuntime.sendSyncRequest(conversation.getMessageList(), prompt, toolSpec);

        // Process converse response recursively if necessary
        return processConverseResponse(converseResponse, customTool, 0);

    }

    private ChatResponse processConverseResponse(ConverseResponse converseResponse, CustomTool customTool, int nbOfRecursion) {

        int maxRecursions = 5;
        LOGGER.info("nbOfRecursion: {}", nbOfRecursion);

        if (nbOfRecursion >= maxRecursions) {
            LOGGER.error("ERROR: Max recursions have been reached. Please try again");
            throw new CustomException("Cannot complete chat request. Max recursions have been reached.", ExceptionCode.BEDROCK);
        }

        String stopReason = converseResponse.stopReasonAsString();
        LOGGER.info("stopReason: {}", stopReason);

        // Add response message to the conversation
        conversation.addMessage(bedrockRuntime.getMessageFromConverseResponse(converseResponse));

        String responseText = bedrockRuntime.getTextFromConverseResponse(converseResponse);
        LOGGER.debug("responseText: {}", responseText);

        if (stopReason.compareTo("tool_use") == 0) {
            // Forward everything to the tool use handler
            if(customTool == null) {
                LOGGER.error("ERROR: tool is null whereas we must use tool");
                throw new CustomException("tool is null", ExceptionCode.BEDROCK);
            }
            return handleToolUse(converseResponse.output(), customTool, nbOfRecursion);

        } else if (stopReason.compareTo("end_turn") == 0) {
            // Save conversation
            conversation.saveMessageList();
            // Send response back to the client
            return new ChatResponse(responseText, conversation.getSessionId());

        } else {
            LOGGER.error("ERROR: Unknown stopReason: {}", stopReason);
            throw new CustomException("Abnormal response status. stopReason: " + stopReason, ExceptionCode.BEDROCK);
        }

    }

    private ChatResponse handleToolUse(ConverseOutput converseOutput, CustomTool customTool, int nbOfRecursion) {

        LOGGER.debug("converseOutput: {}", converseOutput);

        Message message = bedrockRuntime.buildMessageFromToolResponse(converseOutput, customTool);

        // Append the new message to the ongoing conversation
        conversation.addMessage(message);

        // Send the conversation to Amazon Bedrock
//        ConverseResponse converseResponse = bedrockRuntime.sendAsyncRequest(conversation.getMessageList(), prompt, customTool.getToolSpec());
        ConverseResponse converseResponse = bedrockRuntime.sendSyncRequest(conversation.getMessageList(), prompt, customTool.getToolSpec());

        // Recursively handle the model's response until the model has returned its final response or the recursion counter has reached max value
        return processConverseResponse(converseResponse, customTool, nbOfRecursion + 1);
    }

    public boolean initOk() {
        return conversation.initOk() && bedrockRuntime.initOk();
    }

}