package software.ulpgc.presence.architecture.model;

public record EmployeeId(String value) {
    public EmployeeId {
        if (!value.matches("[A-Z0-9-]{2,20}")) throw new IllegalArgumentException("Invalid employee id");
    }
}
