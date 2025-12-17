
public class Voice {
    private String voiceId;
    private String name;
    private String category;
    private String description;

    public Voice(String voiceId, String name, String category, String description) {
        this.voiceId = voiceId;
        this.name = name;
        this.category = category;
        this.description = description;
    }

    public String getVoiceId() {
        return voiceId;
    }

    public String getName() {
        return name;
    }

    public String getCategory() {
        return category;
    }

    public String getDescription() {
        return description;
    }

    @Override
    public String toString() {
        // For ComboBox display
        return name + " - " + description;
    }
}
