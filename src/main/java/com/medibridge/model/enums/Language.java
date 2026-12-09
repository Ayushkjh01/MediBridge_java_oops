package com.medibridge.model.enums;

/**
 * Supported languages across MediBridge (English, Hindi, Kannada, Tamil, Telugu).
 */
public enum Language {
    EN("en", "English", "simple, clear English"),
    HI("hi", "हिन्दी", "Hindi (Devanagari script)"),
    KN("kn", "ಕನ್ನಡ", "Kannada (Kannada script)"),
    TA("ta", "தமிழ்", "Tamil (Tamil script)"),
    TE("te", "తెలుగు", "Telugu (Telugu script)");

    private final String code;
    private final String nativeLabel;
    private final String promptName;

    Language(String code, String nativeLabel, String promptName) {
        this.code = code;
        this.nativeLabel = nativeLabel;
        this.promptName = promptName;
    }

    public String getCode() {
        return code;
    }

    public String getNativeLabel() {
        return nativeLabel;
    }

    public String getPromptName() {
        return promptName;
    }

    public static Language fromCode(String code) {
        if (code == null) return EN;
        for (Language lang : values()) {
            if (lang.code.equalsIgnoreCase(code.trim())) {
                return lang;
            }
        }
        return EN;
    }
}
