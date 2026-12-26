package ui.utils;

/** The languages of the interface, each named in itself. */
public enum Language {
    SYSTEM(null, null),
    ENGLISH("en", "English"),
    PORTUGUESE("pt", "Português"),
    SPANISH("es", "Español"),
    FRENCH("fr", "Français");

    private final String code;
    private final String label;

    Language(String code, String label) {
        this.code = code;
        this.label = label;
    }

    /** ISO code, or null to follow the system. */
    public String code() {
        return code;
    }

    /** Name in its own language; the one of SYSTEM is translated instead. */
    public String label() {
        return label != null ? label : I18n.t("language.system");
    }
}
