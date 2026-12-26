package software.ulpgc.presence.infrastructure.adapters.out;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import software.ulpgc.presence.architecture.model.*;

import java.time.LocalDate;
import java.util.List;

import static java.time.DayOfWeek.FRIDAY;
import static java.time.DayOfWeek.MONDAY;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class JsonScheduleSerializerTest {
    private static final ScheduleId ID = new ScheduleId("schedule-1");
    private final JsonScheduleSerializer serializer = new JsonScheduleSerializer();

    @Test
    void serializesEachScheduleType() {
        Workdays week = Workdays.between(MONDAY, FRIDAY);
        assertRoundTrip(new ContinuousSchedule(week, TimeSlot.between("08:00", "16:00")));
        assertRoundTrip(new SplitSchedule(week, List.of(TimeSlot.between("09:00", "13:00"), TimeSlot.between("16:00", "20:00"))));
        assertRoundTrip(RotatingSchedule.startingOn(LocalDate.of(2027, 1, 4)).shift(TimeSlot.between("22:00", "06:00")).guard(TimeSlot.between("08:00", "08:00")).rest().build());
    }

    @Test
    void writesADocumentedFormat() {
        NamedSchedule guards = new NamedSchedule(ID, "Guards", true, RotatingSchedule.startingOn(LocalDate.of(2027, 1, 4)).guard(TimeSlot.between("08:00", "08:00")).rest().build());
        assertEquals("""
                {"id":"schedule-1","name":"Guards","type":"ROTATING","worksOnHolidays":true,"cycleStart":"2027-01-04","cycle":[{"type":"GUARD","start":"08:00","end":"08:00"},{"type":"REST"}]}""", serializer.serialize(guards));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "", "null", "[]", "{", "{}",
            "{'name':'A','type':'OTHER'}",
            "{'name':'A','type':'CONTINUOUS'}",
            "{'type':'CONTINUOUS','workdays':['MONDAY'],'slots':[{'start':'08:00','end':'16:00'}]}",
            "{'name':' ','type':'CONTINUOUS','workdays':['MONDAY'],'slots':[{'start':'08:00','end':'16:00'}]}",
            "{'name':'A','type':'CONTINUOUS','workdays':[],'slots':[{'start':'08:00','end':'16:00'}]}",
            "{'name':'A','type':'CONTINUOUS','workdays':['LUNES'],'slots':[{'start':'08:00','end':'16:00'}]}",
            "{'name':'A','type':'CONTINUOUS','workdays':['MONDAY'],'slots':[{'start':'8','end':'16:00'}]}",
            "{'name':'A','type':'CONTINUOUS','workdays':['MONDAY'],'slots':[{'start':'08:00'}]}",
            "{'name':'A','type':'CONTINUOUS','workdays':['MONDAY'],'slots':[null]}",
            "{'name':'A','type':'CONTINUOUS','workdays':['MONDAY'],'slots':[{'start':'08:00','end':'12:00'},{'start':'13:00','end':'16:00'}]}",
            "{'name':'A','type':'SPLIT','workdays':['MONDAY'],'slots':[{'start':'08:00','end':'12:00'},{'start':'11:00','end':'16:00'}]}",
            "{'name':'A','type':'ROTATING','cycleStart':'2027-01-04','cycle':[]}",
            "{'name':'A','type':'ROTATING','cycleStart':'2027-02-30','cycle':[{'type':'GUARD','start':'08:00','end':'08:00'}]}",
            "{'name':'A','type':'ROTATING','cycleStart':'2027-01-04','cycle':[{'type':'NAP','start':'08:00','end':'08:00'}]}"
    })
    void rejectsInvalidSchedules(String text) {
        assertThrows(IllegalArgumentException.class, () -> serializer.deserialize(ID, text));
    }

    private void assertRoundTrip(Schedule schedule) {
        NamedSchedule named = new NamedSchedule(ID, "Name", true, schedule);
        assertEquals(named, serializer.deserialize(ID, serializer.serialize(named)));
    }
}
