package com.medibridge.model.health;

import java.util.List;

public class SimpleExplanation {
    private final String oneLiner;
    private final String whatItMeans;
    private final List<String> whatToDo;
    private final boolean fromAi;

    public SimpleExplanation(String oneLiner, String whatItMeans, List<String> whatToDo, boolean fromAi) {
        this.oneLiner = oneLiner;
        this.whatItMeans = whatItMeans;
        this.whatToDo = whatToDo != null ? whatToDo : List.of();
        this.fromAi = fromAi;
    }

    public String getOneLiner() { return oneLiner; }
    public String getWhatItMeans() { return whatItMeans; }
    public List<String> getWhatToDo() { return whatToDo; }
    public boolean isFromAi() { return fromAi; }
}
