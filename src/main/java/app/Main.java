package app;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.PrintStream;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import service.*;
import ui.*;

public final class Main {
    public static void main(String[] args) {
        InMemoryStore store = new InMemoryStore();
        AuthService auth = new AuthService(store, new Pbkdf2PasswordHasher(Pbkdf2PasswordHasher.DEFAULT_ITERATIONS));
        TodoListService lists = new TodoListService(store, auth);
        TaskService tasks = new TaskService(store, lists, Clock.systemDefaultZone());

        Charset charset = Charset.forName(System.getProperty("stdin.encoding", Charset.defaultCharset().name()));
        ConsoleIO io = new ConsoleIO(new BufferedReader(new InputStreamReader(System.in, charset)),
                new PrintStream(System.out, true, StandardCharsets.UTF_8),
                System.console());
        new CommandLineInterface(io, auth, lists, tasks).run();
    }
}
