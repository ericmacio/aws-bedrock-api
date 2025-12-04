package emk.bedrock.api.aws;

import emk.bedrock.api.exceptions.CustomException;
import emk.bedrock.api.exceptions.ExceptionCode;
import emk.bedrock.api.util.Utils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.eventbridge.EventBridgeClient;
import software.amazon.awssdk.services.eventbridge.model.*;

import java.util.Optional;

public class EventBridge {

    private final static Logger LOGGER = LoggerFactory.getLogger(EventBridge.class);
    private final static String REGION = Optional.ofNullable(System.getenv("REGION")).orElse("eu-west-3");

    private static final EventBridgeClient eventBridgeClient;

    static {
        eventBridgeClient = getEventBridgeClient();
    }

    public boolean initOk() {
        return  eventBridgeClient != null;
    }

    public void sendEvent(String source, String detailType, String jsonDetail) {

        PutEventsRequestEntry entry = PutEventsRequestEntry.builder()
                .source(source)
                .detailType(detailType)
                .detail(jsonDetail)
                .build();

        PutEventsRequest eventsRequest = PutEventsRequest.builder()
                .entries(entry)
                .build();

        try {
            PutEventsResponse result = eventBridgeClient.putEvents(eventsRequest);
            for (PutEventsResultEntry resultEntry : result.entries()) {
                if (resultEntry.eventId() != null) {
                    LOGGER.info("Event Id: {}", resultEntry.eventId());
                } else {
                    String err = "Injection failed with Error Code: " + resultEntry.errorCode();
                    Utils.logErr(err);
                    throw new CustomException(err, ExceptionCode.EVENTBRIDGE);
                }
            }
            LOGGER.info("Event was successfully sent");
        } catch (EventBridgeException e) {
            String err = "Exception eventBridgeClient.putEvents: " + e.getMessage() ;
            Utils.logErr(err);
            throw new CustomException(err, ExceptionCode.EVENTBRIDGE);
        }
    }

    private static EventBridgeClient getEventBridgeClient() {
        return EventBridgeClient.builder()
                .region(Region.of(REGION))
                .build();
    }

}
