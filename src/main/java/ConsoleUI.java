
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Collections;
import java.util.List;
import java.util.Scanner;
import java.text.SimpleDateFormat;
import java.util.Date;
import model.FileResult;
import model.SearchCriteria;
import model.SearchStats;
import service.SearchService;
import service.ConcurrentSearchService;

public class ConsoleUI {

    // ---------- COLORS ----------
    private static final String RESET = "\u001B[0m";
    private static final String CYAN = "\u001B[36m";
    private static final String BRIGHT_CYAN = "\u001B[96m";
    private static final String GREEN = "\u001B[32m";
    private static final String YELLOW = "\u001B[33m";
    private static final String RED = "\u001B[31m";
    private static final String WHITE = "\u001B[97m";
    private static final String GRAY = "\u001B[90m";
    private static final String BOLD = "\u001B[1m";

    private static final boolean COLOR =
            !"false".equalsIgnoreCase(
                    System.getProperty("threadseek.color", "true"));

    private Scanner scanner = new Scanner(System.in);

    private SearchService searchService;
    private HistoryService historyService;

    // Current demo constructor
    public ConsoleUI() {
        this.searchService = null;
        this.historyService = null;
    }

    // Constructor for final team integration
    public ConsoleUI(SearchService searchService,
                     HistoryService historyService) {
        this.searchService = searchService;
        this.historyService = historyService;
    }

    // ---------- COLOR HELPER ----------
    private String color(String text, String code) {
        if (!COLOR) {
            return text;
        }
        return code + text + RESET;
    }

    // ---------- START APPLICATION ----------
    public void start() {

        showWelcome();

        while (true) {
            showMenu();

            System.out.print(color("\n  Select an option  > ", BRIGHT_CYAN));

            String choice = scanner.nextLine().trim();

            switch (choice) {
                case "1":
                    searchFiles();
                    break;

                case "2":
                    viewHistory();
                    break;

                case "3":
                    showHelp();
                    break;

                case "4":
                    exitApplication();
                    return;

                default:
                    error("Invalid option. Please select 1, 2, 3 or 4.");
            }

            pause();
        }
    }

    // ---------- WELCOME SCREEN ----------
    private void showWelcome() {

        System.out.println();
        System.out.println(color(
                "  ╔══════════════════════════════════════════════════╗",
                CYAN));

        System.out.println(color(
                "  ║                                                  ║",
                CYAN));

        System.out.println(color(
                "  ║              T H R E A D S E E K                 ║",
                BRIGHT_CYAN + BOLD));

        System.out.println(color(
                "  ║                                                  ║",
                CYAN));

        System.out.println(color(
                "  ║           SMART FILE DISCOVERY SYSTEM            ║",
                WHITE));

        System.out.println(color(
                "  ║                                                  ║",
                CYAN));

        System.out.println(color(
                "  ╚══════════════════════════════════════════════════╝",
                CYAN));

        System.out.println();
        System.out.println(color(
                "  SYSTEM STATUS : READY",
                GREEN + BOLD));

        System.out.println(color(
                "  VERSION       : 1.0",
                GRAY));

        System.out.println(color(
                "  MODE          : CONSOLE",
                GRAY));

        System.out.println();
    }

    // ---------- MAIN MENU ----------
    private void showMenu() {

        line();
        System.out.println(color(
                "                     MAIN MENU",
                BRIGHT_CYAN + BOLD));
        line();

        System.out.println();
        System.out.println(color("    [1]", CYAN) +
                color("  Search Files", WHITE));

        System.out.println(color("    [2]", CYAN) +
                color("  View Search History", WHITE));

        System.out.println(color("    [3]", CYAN) +
                color("  Help & Information", WHITE));

        System.out.println(color("    [4]", RED) +
                color("  Exit Application", WHITE));

        System.out.println();
        line();
    }

    // ---------- SEARCH FILES ----------
    private void searchFiles() {

        heading("NEW FILE SEARCH");

        System.out.println(color(
                "  Enter the details below to configure your search.",
                GRAY));

        System.out.println();

        // File name
        String name;

        while (true) {
            System.out.print(color("  File name / keyword : ", CYAN));
            name = scanner.nextLine().trim();

            if (!name.isEmpty()) {
                break;
            }

            error("File name cannot be empty.");
        }

        // Extension
        System.out.print(color(
                "  File extension      : ", CYAN));

        String extension = scanner.nextLine().trim();

        if (extension.startsWith(".")) {
            extension = extension.substring(1);
        }

        // Location
        Path searchPath;

        while (true) {

            System.out.print(color(
                    "  Search location     : ", CYAN));

            String location = scanner.nextLine().trim();

            if (location.isEmpty()) {
                error("Location cannot be empty.");
                continue;
            }

            try {
                searchPath = Paths.get(location)
                        .toAbsolutePath()
                        .normalize();

                if (!Files.exists(searchPath)) {
                    error("The specified location does not exist.");
                    continue;
                }

                if (!Files.isDirectory(searchPath)) {
                    error("Please enter a folder or directory.");
                    continue;
                }

                break;

            } catch (Exception e) {
                error("Invalid location. Please try again.");
            }
        }

        // Minimum file size
        long minSizeMB = readSize(
                "Minimum file size (MB, 0 for no minimum): ");

        // Maximum file size
        long maxSizeMB = readSize(
                "Maximum file size (MB, 0 for no maximum): ");

        if (maxSizeMB != 0 && maxSizeMB < minSizeMB) {
            error("Maximum size cannot be smaller than minimum size.");
            return;
        }

        long minSize = minSizeMB * 1024L * 1024L;

        long maxSize = maxSizeMB == 0
                ? Long.MAX_VALUE
                : maxSizeMB * 1024L * 1024L;


        // Create search criteria
        SearchCriteria criteria = new SearchCriteria();

        criteria.setKeyword(name);
        criteria.setExtension(extension);
        criteria.setMinSize(minSize);
        criteria.setMaxSize(maxSize);
        criteria.addRoot(searchPath.toFile());

        // Search configuration preview
        showSearchConfiguration(name, extension, searchPath,
                minSizeMB, maxSizeMB);

        if (searchService == null) {
            System.out.println();
            warning("Search service is not connected yet.");
            System.out.println(color(
                    "  Your search configuration is ready.",
                    GRAY));
            System.out.println(color(
                    "  Actual file searching will begin after integration.",
                    GRAY));
            return;
        }

        // ---------- EXECUTE SEARCH ----------
        System.out.println();
        heading("SEARCH IN PROGRESS");

        System.out.println(color(
                "  Initializing search service...",
                CYAN));

        SearchStats stats = new SearchStats();

        List<FileResult> results;

        try {
        results = searchService.search(criteria, stats);

        if (results == null) {
                results = Collections.emptyList();
        }

        } catch (Exception e) {
        error("Search failed: " + e.getMessage());
        return;
        }

        success("Search completed successfully.");

        // ---------- DISPLAY RESULTS ----------
        displayResults(results);

        // ---------- DISPLAY STATISTICS ----------
        displayStatistics(stats, results.size());

        // ---------- SAVE HISTORY ----------
        if (historyService != null) {
            try {
                historyService.save(
                        criteria,
                        results.size(),
                        stats.getTimeTaken() / 1000.0);

                success("Search saved to history.");

            } catch (Exception e) {
                warning("Could not save search history.");
            }
        }
    }

    // ---------- READ FILE SIZE ----------
    private long readSize(String message) {

        while (true) {

            System.out.print(color("  " + message, CYAN));

            String input = scanner.nextLine().trim();

            try {
                long value = Long.parseLong(input);

                if (value < 0 || value > Long.MAX_VALUE / (1024L * 1024L)) {
                    error("Enter a valid non-negative size.");
                    continue;
                }

                return value;

            } catch (NumberFormatException e) {
                error("Please enter a valid whole number.");
            }
        }
    }

    // ---------- SEARCH CONFIGURATION ----------
    private void showSearchConfiguration(
            String name,
            String extension,
            Path location,
            long minSize,
            long maxSize) {

        heading("SEARCH CONFIGURATION");

        System.out.println(color(
                "  Keyword       : ", GRAY) + color(name, WHITE));

        System.out.println(color(
                "  Extension     : ", GRAY) +
                color(extension.isEmpty() ? "All files" : extension,
                        WHITE));

        System.out.println(color(
                "  Location      : ", GRAY) +
                color(location.toString(), WHITE));

        System.out.println(color(
                "  Minimum size  : ", GRAY) +
                color(minSize + " MB", WHITE));

        System.out.println(color(
                "  Maximum size  : ", GRAY) +
                color(maxSize == 0 ? "No limit" : maxSize + " MB",
                        WHITE));

        line();
    }

    // ---------- DISPLAY RESULTS ----------
    private void displayResults(List<FileResult> results) {

        heading("SEARCH RESULTS");

        if (results.isEmpty()) {
            warning("No matching files found.");
            return;
        }

        System.out.println(color(
                "  Total matches: " + results.size(),
                GREEN + BOLD));

        System.out.println();

        int count = 1;

        for (FileResult file : results) {

        System.out.println(color(
                "  [" + count + "] " + file.getFileName(),
                BRIGHT_CYAN + BOLD));

        System.out.println(color(
                "      Path     : " + file.getFilePath(),
                GRAY));

        System.out.println(color(
                "      Size     : " + formatSize(file.getFileSize()),
                WHITE));

        String date = new SimpleDateFormat(
                "dd MMM yyyy, hh:mm a")
                .format(new Date(file.getLastModified()));

        System.out.println(color(
                "      Modified : " + date,
                GRAY));

        System.out.println();

        count++;
        }
    }

    // ---------- DISPLAY STATISTICS ----------
    private void displayStatistics(SearchStats stats, int totalFound) {

        heading("SEARCH STATISTICS");

        System.out.println(color(
                "  Files scanned       : ", GRAY) +
                color(String.valueOf(stats.getFilesScanned()), WHITE));

        System.out.println(color(
                "  Matching files      : ", GRAY) +
                color(String.valueOf(stats.getFilesMatched()), GREEN + BOLD));

        System.out.println(color(
                "  Errors encountered  : ", GRAY) +
                color(String.valueOf(stats.getErrors()), WHITE));

        int threadsUsed = searchService instanceof ConcurrentSearchService
                ? ((ConcurrentSearchService) searchService).getThreadCount()
                : 0;

        System.out.println(color(
                "  Threads used        : ", GRAY) +
                color(String.valueOf(threadsUsed), WHITE));

        System.out.println(color(
                "  Execution time      : ", GRAY) +
                color(String.format("%.3f seconds",
                        stats.getTimeTaken() / 1000.0), BRIGHT_CYAN));

        line();
        }

    // ---------- SEARCH HISTORY ----------
    private void viewHistory() {

        heading("SEARCH HISTORY");

        if (historyService == null) {
            warning("History service is not connected yet.");
            System.out.println(color(
                    "  History will be available after database integration.",
                    GRAY));
            return;
        }

        try {
            List<String> history = historyService.getRecent(10);

            if (history == null || history.isEmpty()) {
                warning("No search history available.");
                return;
            }

            int count = 1;

            for (String entry : history) {
                System.out.println(
                        color("  " + count + ". ", CYAN) +
                        color(entry, WHITE));
                count++;
            }

        } catch (Exception e) {
            error("Unable to retrieve search history.");
        }
    }

    // ---------- HELP ----------
    private void showHelp() {

        heading("HELP & INFORMATION");

        System.out.println(color(
                "  THREADSEEK - SMART FILE DISCOVERY SYSTEM",
                BRIGHT_CYAN + BOLD));

        System.out.println();

        System.out.println(color(
                "  1. Search Files",
                CYAN + BOLD));

        System.out.println(
                "     Search for files using a name, extension and location.");

        System.out.println();

        System.out.println(color(
                "  2. Search History",
                CYAN + BOLD));

        System.out.println(
                "     View your recently performed searches.");

        System.out.println();

        System.out.println(color(
                "  3. Search Filters",
                CYAN + BOLD));

        System.out.println(
                "     Set minimum and maximum file sizes.");

        System.out.println();

        System.out.println(color(
                "  4. Exit",
                CYAN + BOLD));

        System.out.println(
                "     Close the ThreadSeek application.");

        System.out.println();

        line();

        System.out.println(color(
                "  TIP: Enter a valid folder path for better search results.",
                YELLOW));
    }

    // ---------- EXIT ----------
    private void exitApplication() {

        System.out.println();

        System.out.println(color(
                "  ╔══════════════════════════════════════════╗",
                CYAN));

        System.out.println(color(
                "  ║        THREADSEEK SESSION CLOSED         ║",
                BRIGHT_CYAN + BOLD));

        System.out.println(color(
                "  ║           Thank you for using us!        ║",
                WHITE));

        System.out.println(color(
                "  ╚══════════════════════════════════════════╝",
                CYAN));

        System.out.println();
    }

    // ---------- UI HELPERS ----------
    private void heading(String title) {

        System.out.println();

        line();

        System.out.println(color(
                "  >> " + title,
                BRIGHT_CYAN + BOLD));

        line();

        System.out.println();
    }

    private void line() {
        System.out.println(color(
                "  ──────────────────────────────────────────────────",
                CYAN));
    }

    private void success(String message) {
        System.out.println(color(
                "\n  [SUCCESS] " + message,
                GREEN + BOLD));
    }

    private void warning(String message) {
        System.out.println(color(
                "\n  [WARNING] " + message,
                YELLOW + BOLD));
    }

    private void error(String message) {
        System.out.println(color(
                "\n  [ERROR] " + message,
                RED + BOLD));
    }

    private String formatSize(long bytes) {

        if (bytes < 1024) {
            return bytes + " B";
        }

        if (bytes < 1024L * 1024L) {
            return String.format("%.2f KB", bytes / 1024.0);
        }

        if (bytes < 1024L * 1024L * 1024L) {
            return String.format("%.2f MB",
                    bytes / (1024.0 * 1024.0));
        }

        return String.format("%.2f GB",
                bytes / (1024.0 * 1024.0 * 1024.0));
    }

    private void pause() {

        System.out.println();

        System.out.print(color(
                "  Press ENTER to continue...",
                GRAY));

        scanner.nextLine();
    }
}
