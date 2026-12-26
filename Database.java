import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * JDBC persistence for confirmed bookings.
 * Default: SQLite file "bookings.db" (needs sqlite-jdbc jar on the classpath).
 * Override with -Ddb.url=... -Ddb.user=... -Ddb.password=... for MySQL/PostgreSQL etc.
 */
public class Database {
    private static final String DEFAULT_URL = "jdbc:sqlite:bookings.db";

    private final Connection conn;

    public Database() throws SQLException {
        String url = System.getProperty("db.url", DEFAULT_URL);
        String user = System.getProperty("db.user");
        String pass = System.getProperty("db.password");
        conn = (user == null) ? DriverManager.getConnection(url)
                              : DriverManager.getConnection(url, user, pass);
        createTables();
        System.out.println("Database connected: " + url);
    }

    private void createTables() throws SQLException {
        try (Statement st = conn.createStatement()) {
            st.executeUpdate(
                "CREATE TABLE IF NOT EXISTS bookings ("
                + " trip_key VARCHAR(200) NOT NULL,"
                + " seat_id VARCHAR(10) NOT NULL,"
                + " passenger_name VARCHAR(100) NOT NULL,"
                + " booked_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,"
                + " PRIMARY KEY (trip_key, seat_id))");
        }
    }

    /** Returns false if the seat is already stored as booked for this trip. */
    public synchronized boolean saveBooking(String tripKey, String seatId, String name) {
        String sql = "INSERT INTO bookings (trip_key, seat_id, passenger_name) VALUES (?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, tripKey);
            ps.setString(2, seatId);
            ps.setString(3, name);
            ps.executeUpdate();
            return true;
        } catch (SQLException e) {
            System.err.println("[DB] saveBooking failed: " + e.getMessage());
            return false;
        }
    }

    /** seatId -> passengerName for every booked seat of a trip. */
    public synchronized Map<String, String> loadBookings(String tripKey) {
        Map<String, String> result = new LinkedHashMap<>();
        String sql = "SELECT seat_id, passenger_name FROM bookings WHERE trip_key = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, tripKey);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    result.put(rs.getString(1), rs.getString(2));
                }
            }
        } catch (SQLException e) {
            System.err.println("[DB] loadBookings failed: " + e.getMessage());
        }
        return result;
    }

    public synchronized void close() {
        try { conn.close(); } catch (SQLException ignored) { }
    }
}
