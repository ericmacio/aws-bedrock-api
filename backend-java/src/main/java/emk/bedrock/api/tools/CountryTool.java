package emk.bedrock.api.tools;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import emk.bedrock.api.aws.AwsUtils;
import emk.bedrock.api.exceptions.CustomException;
import emk.bedrock.api.exceptions.ExceptionCode;
import emk.bedrock.api.model.ChatMessage;
import emk.bedrock.api.model.CountryInfo;
import emk.bedrock.api.util.DataMapping;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import software.amazon.awssdk.core.document.Document;
import software.amazon.awssdk.services.bedrockruntime.model.ToolInputSchema;
import software.amazon.awssdk.services.bedrockruntime.model.ToolSpecification;
import software.amazon.awssdk.services.s3.S3Client;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.*;

public class CountryTool extends CustomTool {

    private final static Logger LOGGER = LoggerFactory.getLogger(CountryTool.class);
    private final static String REGION = Optional.ofNullable(System.getenv("REGION")).orElse("eu-west-3");
    private final static String S3_BUCKET = Optional.ofNullable(System.getenv("S3_BUCKET_TOOL"))
            .orElseThrow(() -> new CustomException("S3_BUCKET_TOOL environment variable is not set", ExceptionCode.ENV));
    private final static String COUNTRY_INFO_FILENAME = "country/country_info.json";
    private static S3Client s3Client;
    private static List<CountryInfo> countryInfoList;

    static {
        getS3client();
        getCountryInfoList();
    }

    @Override
    public ToolSpecification getToolSpec() {
        Map<String, Document> nameMap = new HashMap<>();
        nameMap.put("type", Document.fromString("string"));
        nameMap.put("description", Document.fromString("Name of the country"));

        // Create the "properties" object
        Map<String, Document> propertiesMap = new HashMap<>();
        propertiesMap.put("name", Document.fromMap(nameMap));

        // Create the "required" array
        List<Document> requiredList = new ArrayList<>();
        requiredList.add(Document.fromString("name"));

        // Create the root object
        Map<String, Document> rootMap = new HashMap<>();
        rootMap.put("type", Document.fromString("object"));
        rootMap.put("properties", Document.fromMap(propertiesMap));
        rootMap.put("required", Document.fromList(requiredList));

        // Now create the Document representing the JSON schema
        Document document = Document.fromMap(rootMap);

        return ToolSpecification.builder()
                .name("Country_Tool")
                .description("Get information about a country based on its name.")
                .inputSchema(ToolInputSchema.builder()
                        .json(document)
                        .build())
                .build();

    }

    @Override
    public Document invoke(Map<String, Document> inputData) {

        String inputName = String.valueOf(inputData.get("name"));
        String name = inputName.replace("\"", "");
        LOGGER.info("name: {}", name);
        CountryInfo countryInfo = countryInfoList.stream()
                .filter(country -> country.name().equals(name))
                .findAny()
                .orElseThrow(() -> new CustomException("Country not found: " + name, ExceptionCode.BAD_REQUEST));

        Map<String, Document> resultMap = new HashMap<>();
        resultMap.put("number of inhabitants", Document.fromNumber(countryInfo.inhabitants()));
        resultMap.put("capital", Document.fromString(countryInfo.capital()));
        resultMap.put("area", Document.fromString(countryInfo.area()));
        resultMap.put("pseudo", Document.fromString(countryInfo.pseudo()));
        resultMap.put("president", Document.fromString(countryInfo.president()));

        return Document.fromMap(resultMap);
    }

    private static void getCountryInfoList() {
        if(countryInfoList == null) {
            LOGGER.info("Read facts from S3");
            String countryInfoListStr = AwsUtils.readDataFromS3(s3Client, S3_BUCKET, COUNTRY_INFO_FILENAME);
            countryInfoList = buildCountryInfoListFromStr(countryInfoListStr);
        }
    }

    private static List<CountryInfo> buildCountryInfoListFromStr(String countryInfoListStr) {
        byte[] jsonData = countryInfoListStr.getBytes(StandardCharsets.UTF_8);
        List<CountryInfo> countryInfoList;
        try {
            ObjectMapper objectMapper = new ObjectMapper();
            countryInfoList = objectMapper.readValue(jsonData, new TypeReference<>() {});
        } catch (IOException e) {
            LOGGER.error("ERROR: buildCountryInfoListFromStr exception: objectMapper.readValue");
            throw new CustomException("Cannot map data to CountryInfo class. Exception: " + e.getMessage(), ExceptionCode.PARSING);
        }
        return countryInfoList;
    }

    private static void getS3client() {
        if(s3Client == null) {
            LOGGER.info("S3Client is null. Get a new one");
            s3Client = AwsUtils.getS3Client(REGION);
        }
    }
}
