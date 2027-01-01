package model;

import java.util.Objects;

public sealed interface DueDateChange {
    record Keep() implements DueDateChange { }
    record Remove() implements DueDateChange { }
    record SetTo(DueDate date) implements DueDateChange {
        public SetTo { Objects.requireNonNull(date); }
    }
}
