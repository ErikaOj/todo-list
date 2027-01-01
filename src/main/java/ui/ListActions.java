package ui;

import java.util.*;
import model.*;
import service.*;

final class ListActions {
    private final ConsoleIO io;
    private final TodoListService lists;

    ListActions(ConsoleIO io, TodoListService lists) {
        this.io = io;
        this.lists = lists;
    }

    Map<String, Runnable> commands() {
        return Map.of(
                "1", () -> io.println("List created with ID " + lists.createList(io.ask("List name")) + "."),
                "2", this::viewLists,
                "3", () -> { lists.deleteList(Input.askId(io, "List ID")); io.println("List deleted."); });
    }

    private void viewLists() {
        List<ListSummary> summaries = lists.viewLists();
        if (summaries.isEmpty()) io.println("You have no lists.");
        for (ListSummary s : summaries) {
            io.println("[%d] %s - unfinished tasks: %d".formatted(s.id().value(), s.name().value(), s.remainingCount()));
        }
    }
}
