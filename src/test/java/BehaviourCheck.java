import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;

public class BehaviourCheck {
    public static void main(String[] args) throws IOException {
        if (args.length != 1) {
            System.out.println("usage: java -cp out BehaviourCheck OUTPUT_FILE");
            return;
        }
        AllTests.App a = new AllTests.App();
        StringBuilder out = new StringBuilder();
        out.append("=== US1 Registration ===\n");
        out.append(a.cli("1", "   ", "password1", "1", "ali", "short", "1", "ali", "", "1", " ali ", "password1", "1", "ali", "password1"));
        out.append("=== US2 Login ===\n");
        out.append(a.cli("2", "ali", "wrongpass1", "2", "nobody", "password1", "2", " ali ", "password1"));
        out.append("=== US3 Logout ===\n");
        out.append(a.cli("L", "5", "2", "ali", "password1"));
        out.append("=== US4 Create list ===\n");
        out.append(a.cli("1", "  ", "1", "xxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxx", "1", " Work ", "1", "Work", "1", "Home", "1", "Empty"));
        out.append("=== US5 View lists ===\n");
        out.append(a.cli("L", "1", "sara", "password1", "2", "sara", "password1", "2", "L", "2", "ali", "password1", "2"));
        out.append("=== US7 Add task ===\n");
        out.append(a.cli("4", "99", "4", "abc", "4", "1", " ", "LOW", "", "4", "1", "xxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxx", "LOW", "", "4", "1", "T", "urgent", "", "4", "1", "T", "low", "2027-02-30", "4", "1", "T", "low", "2027-01-01", "4", "1", "Milk", "high", "2027-01-15", "4", "1", "Milk", "low", "", "4", "2", "Rent", "medium", "2027-01-12", "4", "2", "Bills", "low", "2027-01-12"));
        out.append("=== US8 View tasks ===\n");
        out.append(a.cli("5", "1", "5", "3", "5", "99"));
        out.append("=== US9 Edit task ===\n");
        out.append(a.cli("6", "99", "6", "1", "New", "bad", "-", "6", "1", "New", "", "2000-01-01", "5", "1", "6", "2", "Bread", "HIGH", "2027-01-18", "6", "2", "", "", "-", "5", "1"));
        out.append("=== US10 Change status ===\n");
        out.append(a.cli("7", "1", "2", "7", "1", "1", "2", "7", "1", "1", "6", "1", "7", "1", "2", "7", "99", "7", "1", "7"));
        out.append("=== US6 Delete list ===\n");
        out.append(a.cli("3", "1", "3", "99", "3", "3", "2"));
        out.append("=== US11 Delete task ===\n");
        out.append(a.cli("8", "99", "8", "2", "n", "5", "1", "8", "2", "y", "7", "1", "1", "8", "1", "y", "5", "1", "3", "1"));
        out.append("=== US12 Overdue ===\n");
        out.append(a.cli("9", "1", "Study", "4", "4", "Exam", "high", "2027-01-11", "4", "4", "Tie", "low", "2027-01-12", "4", "4", "Done", "low", "2027-01-11", "7", "7", "1", "4", "4", "Today", "low", "2027-01-20", "4", "4", "NoDate", "low", ""));
        a.clock.day = java.time.LocalDate.of(2027, 1, 20);
        out.append(a.cli("9"));
        out.append("=== Ownership ===\n");
        out.append(a.cli("L", "2", "sara", "password1", "5", "2", "8", "3", "6", "3", "7", "3", "3", "2", "2", "9"));
        Files.writeString(Path.of(args[0]), out.toString().replace("\r\n", "\n"), StandardCharsets.UTF_8);
        System.out.println("written " + args[0]);
    }
}
