package model;

import java.util.Objects;
import java.util.Optional;

public record TaskChanges(Optional<TaskTitle> title, Optional<Priority> priority, DueDateChange dueDate) {
    public TaskChanges {
        Objects.requireNonNull(title);
        Objects.requireNonNull(priority);
        Objects.requireNonNull(dueDate);
    }
}
