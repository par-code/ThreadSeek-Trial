import service.ConcurrentSearchService;
import service.SearchService;

public class Main {

    public static void main(String[] args) {

        // Create the file searching service
        SearchService searchService = new ConcurrentSearchService();

        // Create the MySQL history service
        HistoryService historyService = new MySQLHistoryService();

        // Connect both services to the Console UI
        ConsoleUI ui = new ConsoleUI(searchService, historyService);

        // Start the application
        ui.start();
    }
}