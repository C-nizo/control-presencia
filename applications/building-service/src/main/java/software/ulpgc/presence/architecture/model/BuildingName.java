package software.ulpgc.presence.architecture.model;

public record BuildingName(String value) {
    private static final int MAXIMUM_LENGTH = 80;

    public BuildingName {
        value = value.strip();
        if (value.isEmpty() || value.length() > MAXIMUM_LENGTH) throw new IllegalArgumentException("Invalid building name");
    }
}
