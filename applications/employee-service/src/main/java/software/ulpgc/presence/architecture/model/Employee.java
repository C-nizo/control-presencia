package software.ulpgc.presence.architecture.model;

public record Employee(EmployeeId id, EmployeeName name, boolean active) {
    public static Employee registered(String id, String name) {
        return new Employee(new EmployeeId(id), new EmployeeName(name), true);
    }
}
