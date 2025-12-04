package emk.bedrock.api.app;

import emk.bedrock.api.prompt.TwinPrompt;

public class TwinApp extends App {

    private final TwinPrompt prompt;

    public TwinApp() {
        this.prompt = new TwinPrompt();
    }

    @Override
    public String buildPrompt() {
        return prompt.build();
    }
}
