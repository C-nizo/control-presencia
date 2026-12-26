package software.ulpgc.presence.architecture.model;

import java.time.Duration;
import java.util.Comparator;
import java.util.List;
import java.util.stream.IntStream;
import java.util.stream.Stream;

record RepeatedSlots(List<List<TimeSlot>> days) {
    boolean overlap() {
        List<Span> spans = spans();
        Span repetition = spans.getFirst().delayedBy(Duration.ofDays(days.size()));
        return !areConsecutive(Stream.concat(spans.stream(), Stream.of(repetition)).toList());
    }

    private List<Span> spans() {
        return IntStream.range(0, days.size())
                .boxed()
                .flatMap(day -> days.get(day).stream().map(slot -> Span.of(day, slot)))
                .sorted(Comparator.comparing(Span::start))
                .toList();
    }

    private boolean areConsecutive(List<Span> spans) {
        return IntStream.range(1, spans.size())
                .allMatch(index -> spans.get(index - 1).endsBefore(spans.get(index)));
    }

    private record Span(Duration start, Duration end) {
        static Span of(int day, TimeSlot slot) {
            Duration start = Duration.ofDays(day).plusNanos(slot.start().toNanoOfDay());
            return new Span(start, start.plus(slot.duration()));
        }

        Span delayedBy(Duration delay) {
            return new Span(start.plus(delay), end.plus(delay));
        }

        boolean endsBefore(Span next) {
            return end.compareTo(next.start) <= 0;
        }
    }
}
