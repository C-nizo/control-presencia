package software.ulpgc.presence.architecture.model;

public record Building(BuildingId id, BuildingName name, boolean active) {
    public static Building registered(String id, String name) {
        return new Building(new BuildingId(id), new BuildingName(name), true);
    }
}
