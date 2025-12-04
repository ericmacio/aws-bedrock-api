package emk.bedrock.api.model;

import emk.bedrock.api.app.App;
import emk.bedrock.api.prompt.CountryPrompt;

public class CountryApp extends App {

    private final CountryPrompt prompt;

    public CountryApp() {
        this.prompt = new CountryPrompt();
    }

    @Override
    public String buildPrompt() {
        return prompt.build();
    }
}
