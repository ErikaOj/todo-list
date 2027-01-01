package ui;

import java.io.BufferedReader;
import java.io.Console;
import java.io.IOException;
import java.io.PrintStream;
import java.io.UncheckedIOException;

public final class ConsoleIO {
    static final class InputClosed extends RuntimeException { }

    private final BufferedReader in;
    private final PrintStream out;
    private final Console console;

    public ConsoleIO(BufferedReader in, PrintStream out, Console console) {
        this.in = in;
        this.out = out;
        this.console = console;
    }

    void println(String text) { out.println(text); }

    String ask(String prompt) {
        out.print(prompt + ": ");
        out.flush();
        try {
            String line = console != null ? console.readLine() : in.readLine();
            if (line == null) throw new InputClosed();
            return line;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    char[] askPassword(String prompt) {
        if (console == null) return ask(prompt).toCharArray();
        out.flush();
        char[] password = console.readPassword("%s: ", prompt);
        if (password == null) throw new InputClosed();
        return password;
    }
}
