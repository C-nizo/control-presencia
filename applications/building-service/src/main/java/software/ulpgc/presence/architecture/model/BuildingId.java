package software.ulpgc.presence.architecture.model;

public record BuildingId(String value) {
    public BuildingId {
        if (!value.matches("[A-Z0-9-]{2,20}")) throw new IllegalArgumentException("Invalid building id");
    }
}
