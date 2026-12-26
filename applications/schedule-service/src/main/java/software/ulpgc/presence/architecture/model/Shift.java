package software.ulpgc.presence.architecture.model;

public record Shift(ShiftType type, TimeSlot slot) {
    public static Shift regular(TimeSlot slot) {
        return new Shift(ShiftType.REGULAR, slot);
    }

    public static Shift guard(TimeSlot slot) {
        return new Shift(ShiftType.GUARD, slot);
    }
}
