package emk.bedrock.api.tools;

import software.amazon.awssdk.core.document.Document;
import software.amazon.awssdk.services.bedrockruntime.model.ToolSpecification;

import java.util.Map;

public abstract class CustomTool {
    public abstract ToolSpecification getToolSpec();
    public abstract Document invoke(Map<String, Document> inputData);
}
