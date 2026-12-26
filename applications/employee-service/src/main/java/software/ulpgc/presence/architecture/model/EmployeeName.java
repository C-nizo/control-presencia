package software.ulpgc.presence.architecture.model;

public record EmployeeName(String value) {
    private static final int MAXIMUM_LENGTH = 80;

    public EmployeeName {
        value = value.strip();
        if (value.isEmpty() || value.length() > MAXIMUM_LENGTH) throw new IllegalArgumentException("Invalid employee name");
    }
}
