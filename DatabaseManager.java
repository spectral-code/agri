import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;

public class DatabaseManager {
    // The app uses a single local SQLite file in the project folder.
    private static final String DB_FILE = "agritwin.db";
    private static boolean initialized = false;
    private static boolean available = false;

    // Loads the SQLite JDBC driver once and makes sure the table exists.
    public static void initialize() {
        if (initialized) return;
        initialized = true;
        try {
            Class.forName("org.sqlite.JDBC");
        } catch (ClassNotFoundException ex) {
            available = false;
            return;
        }

        try (Connection connection = connect()) {
            available = connection != null;
            if (available) createTables(connection);
        } catch (SQLException ex) {
            available = false;
        }
    }

    private static Connection connect() throws SQLException {
        // Every database operation goes through the same local SQLite connection string.
        return DriverManager.getConnection("jdbc:sqlite:" + DB_FILE);
    }

    private static void createTables(Connection connection) throws SQLException {
        // One row represents one saved simulation snapshot.
        try (Statement stmt = connection.createStatement()) {
            stmt.executeUpdate("CREATE TABLE IF NOT EXISTS simulation_state ("
                    + "id INTEGER PRIMARY KEY AUTOINCREMENT,"
                    + "saved_at TEXT,"
                    + "month INTEGER,"
                    + "maize_prod REAL,"
                    + "maize_storage REAL,"
                    + "maize_moisture REAL,"
                    + "maize_price REAL,"
                    + "maize_loss REAL,"
                    + "maize_stock REAL,"
                    + "tomato_prod REAL,"
                    + "tomato_shelf INTEGER,"
                    + "tomato_storage TEXT,"
                    + "tomato_spoilage REAL,"
                    + "tomato_price REAL,"
                    + "tomato_temp REAL"
                    + ")");
        }
    }

    // Lets the rest of the app check database readiness without opening its own connection.
    public static boolean isAvailable() {
        initialize();
        return available;
    }

    // Helpful message for the UI when showing database status.
    public static String availabilityMessage() {
        initialize();
        return available ? "SQLite database ready" : "SQLite driver not available";
    }

    // Inserts a brand-new saved snapshot into the database.
    public static void saveState(Maize maize, Tomato tomato, int month) throws SQLException {
        if (!isAvailable()) throw new SQLException("SQLite is not available");
        try (Connection connection = connect();
             PreparedStatement stmt = connection.prepareStatement(
                     "INSERT INTO simulation_state (saved_at, month, maize_prod, maize_storage, maize_moisture, "
                             + "maize_price, maize_loss, maize_stock, tomato_prod, tomato_shelf, tomato_storage, "
                             + "tomato_spoilage, tomato_price, tomato_temp) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)")) {
            String ts = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
            stmt.setString(1, ts);
            stmt.setInt(2, month);
            stmt.setDouble(3, maize.getProductionVolume());
            stmt.setDouble(4, maize.getStorageCapacity());
            stmt.setDouble(5, maize.getMoistureLevel());
            stmt.setDouble(6, maize.getPricePerTon());
            stmt.setDouble(7, maize.getLossPercentagePerMonth());
            stmt.setDouble(8, maize.getCurrentStock());
            stmt.setDouble(9, tomato.getProductionVolume());
            stmt.setInt(10, tomato.getShelfLife());
            stmt.setString(11, tomato.getStorageType());
            stmt.setDouble(12, tomato.getSpoilageRate());
            stmt.setDouble(13, tomato.getMarketPricePerCrate());
            stmt.setDouble(14, tomato.getTemperatureCelsius());
            stmt.executeUpdate();
        }
    }

    // Returns the newest saved simulation row so the app can restore the latest session quickly.
    public static SimulationDataManager.SimulationState loadLatestState() throws SQLException {
        if (!isAvailable()) throw new SQLException("SQLite is not available");
        // The main app loads the most recent save by default.
        try (Connection connection = connect();
             Statement stmt = connection.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT * FROM simulation_state ORDER BY id DESC LIMIT 1")) {
            if (!rs.next()) return null;
            // Rehydrate the latest row back into the domain objects used everywhere else in the app.
            Maize maize = new Maize(
                    "Zambian White Maize",
                    rs.getDouble("maize_prod"),
                    rs.getDouble("maize_storage"),
                    rs.getDouble("maize_moisture"),
                    rs.getDouble("maize_price"),
                    rs.getDouble("maize_loss")
            );
            maize.setCurrentStock(rs.getDouble("maize_stock"));
            Tomato tomato = new Tomato(
                    "Local Roma Tomato",
                    "Roma",
                    "Lusaka",
                    rs.getDouble("tomato_prod"),
                    rs.getInt("tomato_shelf"),
                    rs.getString("tomato_storage"),
                    rs.getDouble("tomato_spoilage"),
                    rs.getDouble("tomato_price"),
                    rs.getDouble("tomato_temp"),
                    false
            );
            return new SimulationDataManager.SimulationState(maize, tomato, rs.getInt("month"));
        }
    }

    // Returns every saved row for the database viewer screen.
    public static ArrayList<DatabaseRecord> loadAllStates() throws SQLException {
        if (!isAvailable()) throw new SQLException("SQLite is not available");
        ArrayList<DatabaseRecord> records = new ArrayList<>();
        // Used by the spreadsheet-style viewer to show every saved record.
        try (Connection connection = connect();
             Statement stmt = connection.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT * FROM simulation_state ORDER BY id DESC")) {
            while (rs.next()) {
                records.add(new DatabaseRecord(
                        rs.getInt("id"),
                        rs.getString("saved_at"),
                        rs.getInt("month"),
                        rs.getDouble("maize_prod"),
                        rs.getDouble("maize_storage"),
                        rs.getDouble("maize_moisture"),
                        rs.getDouble("maize_price"),
                        rs.getDouble("maize_loss"),
                        rs.getDouble("maize_stock"),
                        rs.getDouble("tomato_prod"),
                        rs.getInt("tomato_shelf"),
                        rs.getString("tomato_storage"),
                        rs.getDouble("tomato_spoilage"),
                        rs.getDouble("tomato_price"),
                        rs.getDouble("tomato_temp")
                ));
            }
        }
        return records;
    }

    // Lightweight row model for the database viewer in the JavaFX app.
    public static class DatabaseRecord {
        // Immutable row snapshot for the JavaFX table view and detail panel.
        public final int id;
        public final String savedAt;
        public final int month;
        public final double maizeProd;
        public final double maizeStorage;
        public final double maizeMoisture;
        public final double maizePrice;
        public final double maizeLoss;
        public final double maizeStock;
        public final double tomatoProd;
        public final int tomatoShelf;
        public final String tomatoStorage;
        public final double tomatoSpoilage;
        public final double tomatoPrice;
        public final double tomatoTemp;

        public DatabaseRecord(int id, String savedAt, int month,
                              double maizeProd, double maizeStorage, double maizeMoisture,
                              double maizePrice, double maizeLoss, double maizeStock,
                              double tomatoProd, int tomatoShelf, String tomatoStorage,
                              double tomatoSpoilage, double tomatoPrice, double tomatoTemp) {
            // The viewer reads these fields directly, so the record stays as a simple transparent data holder.
            this.id = id;
            this.savedAt = savedAt;
            this.month = month;
            this.maizeProd = maizeProd;
            this.maizeStorage = maizeStorage;
            this.maizeMoisture = maizeMoisture;
            this.maizePrice = maizePrice;
            this.maizeLoss = maizeLoss;
            this.maizeStock = maizeStock;
            this.tomatoProd = tomatoProd;
            this.tomatoShelf = tomatoShelf;
            this.tomatoStorage = tomatoStorage;
            this.tomatoSpoilage = tomatoSpoilage;
            this.tomatoPrice = tomatoPrice;
            this.tomatoTemp = tomatoTemp;
        }
    }
}
