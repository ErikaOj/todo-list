package ui;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import model.*;
import service.*;

public final class CommandLineInterface {
    private final ConsoleIO io;
    private final AuthService auth;
    private final Map<String, Runnable> commands = new HashMap<>();

    public CommandLineInterface(ConsoleIO io, AuthService auth, TodoListService lists, TaskService tasks) {
        this.io = io;
        this.auth = auth;
        commands.putAll(new ListActions(io, lists).commands());
        commands.putAll(new TaskActions(io, lists, tasks).commands());
    }

    public void run() {
        boolean running = true;
        try {
            while (running) {
                try {
                    running = auth.isLoggedIn() ? userMenu() : guestMenu();
                } catch (DomainException e) {
                    io.println(e.getMessage());
                } catch (DataAccessException e) {
                    io.println("Data could not be accessed. Please try again.");
                }
            }
        } catch (ConsoleIO.InputClosed e) {
            io.println("");
        }
        io.println("Goodbye.");
    }

    private boolean guestMenu() {
        io.println("\n== Guest ==\n1) Register  2) Login  0) Exit");
        switch (io.ask("Choice").strip()) {
            case "1" -> withCredentials(auth::register, "Account created. You can now log in.");
            case "2" -> withCredentials(auth::login, "Logged in.");
            case "0" -> { return false; }
            default -> io.println("Unknown choice.");
        }
        return true;
    }

    private interface Credentials { void accept(String username, char[] password); }

    private void withCredentials(Credentials action, String success) {
        String username = io.ask("Username");
        char[] password = io.askPassword("Password");
        try {
            action.accept(username, password);
            io.println(success);
        } finally {
            Arrays.fill(password, '\0');
        }
    }

    private boolean userMenu() {
        io.println("""

                == %s ==
                Lists: 1) Create  2) View  3) Delete
                Tasks: 4) Add  5) View  6) Edit  7) Change status  8) Delete  9) Overdue
                L) Logout  0) Exit""".formatted(auth.currentUsername()));
        String choice = io.ask("Choice").strip();
        if (choice.equalsIgnoreCase("l")) { auth.logout(); io.println("Logged out."); }
        else if (choice.equals("0")) return false;
        else commands.getOrDefault(choice, () -> io.println("Unknown choice.")).run();
        return true;
    }
}
