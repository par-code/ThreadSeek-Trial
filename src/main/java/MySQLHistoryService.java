
import java.sql.PreparedStatement;
import java.util.List;
import java.util.ArrayList;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.DriverManager;
import java.sql.SQLException;

import model.SearchCriteria;

public class MySQLHistoryService implements HistoryService {

    private static final String URL =
            "jdbc:mysql://localhost:3306/threadseek";

    private static final String USER = "root";

    // Read the password from an environment variable.
    private static final String PASSWORD =
            System.getenv("THREADSEEK_DB_PASSWORD");

    private Connection getConnection() throws SQLException {
        if (PASSWORD == null || PASSWORD.isEmpty()) {
            throw new SQLException("Database password is not configured.");
        }

        return DriverManager.getConnection(URL, USER, PASSWORD);
    }

    @Override
    public void save(SearchCriteria criteria, int totalFound, double seconds) {

        String sql = "INSERT INTO search_history " +
                "(search_name, extension, location, total_found, time_taken_seconds) " +
                "VALUES (?, ?, ?, ?, ?)";

        try (Connection con = getConnection();
             PreparedStatement pst = con.prepareStatement(sql)) {

            pst.setString(1, criteria.getKeyword());
            pst.setString(2, criteria.getExtension());

            String location = criteria.getRoots().isEmpty()
                    ? ""
                    : criteria.getRoots().get(0).getAbsolutePath();

            pst.setString(3, location);
            pst.setInt(4, totalFound);
            pst.setDouble(5, seconds);

            pst.executeUpdate();

            System.out.println("Search history saved successfully!");

        } catch (SQLException e) {
            System.out.println("Error saving search history: " + e.getMessage());
        }
    }

    @Override
    public List<String> getRecent(int limit) {

        List<String> history = new ArrayList<>();

        String sql = "SELECT search_name, extension, location, " +
                "total_found, time_taken_seconds, search_date " +
                "FROM search_history " +
                "ORDER BY search_date DESC LIMIT ?";

        try (Connection con = getConnection();
             PreparedStatement pst = con.prepareStatement(sql)) {

            pst.setInt(1, limit);

            try (ResultSet rs = pst.executeQuery()) {

                while (rs.next()) {

                    String record =
                            "Search: " + rs.getString("search_name") +
                            " | Extension: " + rs.getString("extension") +
                            " | Location: " + rs.getString("location") +
                            " | Files Found: " + rs.getInt("total_found") +
                            " | Time: " + rs.getDouble("time_taken_seconds") +
                            " seconds" +
                            " | Date: " + rs.getTimestamp("search_date");

                    history.add(record);
                }
            }

        } catch (SQLException e) {
            System.out.println("Error retrieving history: " + e.getMessage());
        }

        return history;
    }

    @Override
    public void clear() {

        String sql = "DELETE FROM search_history";

        try (Connection con = getConnection();
             PreparedStatement pst = con.prepareStatement(sql)) {

            int rowsDeleted = pst.executeUpdate();

            System.out.println(rowsDeleted + " history records deleted.");

        } catch (SQLException e) {
            System.out.println("Error clearing history: " + e.getMessage());
        }
    }
}
