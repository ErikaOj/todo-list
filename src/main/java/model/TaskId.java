package model;

public record TaskId(long value) implements Comparable<TaskId> {
    public TaskId {
        if (value <= 0) throw new DomainException.ValidationException("ID must be positive.");
    }

    @Override public int compareTo(TaskId other) { return Long.compare(value, other.value); }
}
