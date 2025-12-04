package emk.bedrock.api.app;

import emk.bedrock.api.prompt.WeatherPrompt;

public class WeatherApp extends App {

    private final WeatherPrompt prompt;

    public WeatherApp() {
        this.prompt = new WeatherPrompt();
    }

    @Override
    public String buildPrompt() {
        return prompt.build();
    }
}
