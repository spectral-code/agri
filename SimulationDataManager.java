import java.io.*;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;

public class SimulationDataManager {
    // This class handles all persistence outside the live UI:
    // text save file, SQLite save/load, logs, and CSV export.

    private static final String DATA_FILE = "agritwin_save.txt";
    private static final String LOG_FILE  = "agritwin_log.txt";

    // Plain-text save file for lightweight persistence when the database is not needed.
    public static void saveSimulation(Maize maize, Tomato tomato, int currentMonth) {
        try (PrintWriter w = new PrintWriter(new FileWriter(DATA_FILE))) {
            String ts = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
            w.println("# AgriTwin-ZM Save File — " + ts);
            w.println("[META]");
            w.println("month=" + currentMonth);
            w.println("[MAIZE]");
            w.println("name="             + maize.getName());
            w.println("variety="          + maize.getVariety());
            w.println("region="           + maize.getRegion());
            w.println("production="       + maize.getProductionVolume());
            w.println("storage_capacity=" + maize.getStorageCapacity());
            w.println("moisture="         + maize.getMoistureLevel());
            w.println("price_per_ton="    + maize.getPricePerTon());
            w.println("loss_per_month="   + maize.getLossPercentagePerMonth());
            w.println("current_stock="    + maize.getCurrentStock());
            w.println("[TOMATO]");
            w.println("name="             + tomato.getName());
            w.println("variety="          + tomato.getVariety());
            w.println("region="           + tomato.getRegion());
            w.println("production="       + tomato.getProductionVolume());
            w.println("shelf_life="       + tomato.getShelfLife());
            w.println("storage_type="     + tomato.getStorageType());
            w.println("spoilage_rate="    + tomato.getSpoilageRate());
            w.println("price_per_crate="  + tomato.getMarketPricePerCrate());
            w.println("temperature="      + tomato.getTemperatureCelsius());
            appendLog("SAVE", "Simulation saved at month " + currentMonth);
        } catch (IOException e) { e.printStackTrace(); }
    }

    // Reads the text save file back into domain objects that the UI can consume immediately.
    public static SimulationState loadSimulation() {
        File f = new File(DATA_FILE);
        if (!f.exists()) return null;
        // These defaults are used first, then replaced by values found in the save file.
        String mName="Zambian White Maize", mVar="SC403", mReg="Lusaka Province";
        double mProd=1200, mCap=1800, mMoist=13.5, mPrice=2500, mLoss=3.0, mStock=1200;
        String tName="Local Roma Tomato", tVar="Roma", tReg="Lusaka", tStor="open";
        double tProd=400, tSpoi=8.0, tPrice=150, tTemp=28.0;
        int    tShelf=7, month=1;
        try (BufferedReader r = new BufferedReader(new FileReader(DATA_FILE))) {
            String line, section = "";
            while ((line = r.readLine()) != null) {
                line = line.trim();
                if (line.startsWith("#") || line.isEmpty()) continue;
                // Section headers like [MAIZE] decide where each key-value pair belongs.
                if (line.startsWith("[")) { section = line.substring(1, line.length()-1); continue; }
                String[] kv = line.split("=", 2);
                if (kv.length < 2) continue;
                String k = kv[0].trim(), v = kv[1].trim();
                switch (section) {
                    case "META"   -> { if (k.equals("month")) month = Integer.parseInt(v); }
                    case "MAIZE"  -> {
                        switch (k) {
                            case "name"             -> mName  = v;
                            case "variety"          -> mVar   = v;
                            case "region"           -> mReg   = v;
                            case "production"       -> mProd  = Double.parseDouble(v);
                            case "storage_capacity" -> mCap   = Double.parseDouble(v);
                            case "moisture"         -> mMoist = Double.parseDouble(v);
                            case "price_per_ton"    -> mPrice = Double.parseDouble(v);
                            case "loss_per_month"   -> mLoss  = Double.parseDouble(v);
                            case "current_stock"    -> mStock = Double.parseDouble(v);
                        }
                    }
                    case "TOMATO" -> {
                        switch (k) {
                            case "name"            -> tName  = v;
                            case "variety"         -> tVar   = v;
                            case "region"          -> tReg   = v;
                            case "production"      -> tProd  = Double.parseDouble(v);
                            case "shelf_life"      -> tShelf = Integer.parseInt(v);
                            case "storage_type"    -> tStor  = v;
                            case "spoilage_rate"   -> tSpoi  = Double.parseDouble(v);
                            case "price_per_crate" -> tPrice = Double.parseDouble(v);
                            case "temperature"     -> tTemp  = Double.parseDouble(v);
                        }
                    }
                }
            }
        } catch (IOException e) { return null; }
        // Rebuild domain objects from the persisted scalar values once parsing is complete.
        Maize  maize  = new Maize(mName, mVar, mReg, mProd, mCap, mMoist, mPrice, mLoss, 5, false);
        maize.setCurrentStock(mStock);
        Tomato tomato = new Tomato(tName, tVar, tReg, tProd, tShelf, tStor, tSpoi, tPrice, tTemp, false);
        appendLog("LOAD", "Simulation loaded from month " + month);
        return new SimulationState(maize, tomato, month);
    }

    // Saves one simulation snapshot to SQLite.
    // Sends the current state to SQLite and returns whether the operation succeeded.
    public static boolean saveSimulationToDatabase(Maize maize, Tomato tomato, int currentMonth) {
        DatabaseManager.initialize();
        if (!DatabaseManager.isAvailable()) return false;
        try {
            DatabaseManager.saveState(maize, tomato, currentMonth);
            appendLog("DBSAVE", "Simulation saved to SQLite database at month " + currentMonth);
            return true;
        } catch (SQLException ex) {
            ex.printStackTrace();
            return false;
        }
    }

    // Loads only the newest snapshot from SQLite.
    // Loads the latest available SQLite snapshot for quick restore in the UI.
    public static SimulationState loadSimulationFromDatabase() {
        DatabaseManager.initialize();
        if (!DatabaseManager.isAvailable()) return null;
        try {
            SimulationState state = DatabaseManager.loadLatestState();
            if (state != null) appendLog("DBLOAD", "Simulation loaded from SQLite database at month " + state.month);
            return state;
        } catch (SQLException ex) {
            ex.printStackTrace();
            return null;
        }
    }

    public static boolean isDatabaseReady() {
        // Screens use this to decide whether to show database actions as ready or unavailable.
        DatabaseManager.initialize();
        return DatabaseManager.isAvailable();
    }

    public static String getDatabaseStatus() {
        // This gives a user-friendly status line instead of exposing low-level connection details.
        DatabaseManager.initialize();
        return DatabaseManager.availabilityMessage();
    }

    // Appends a timestamped line to the text log for debugging and audit history.
    public static void appendLog(String type, String msg) {
        try (PrintWriter w = new PrintWriter(new FileWriter(LOG_FILE, true))) {
            String ts = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
            w.printf("[%s] [%s] %s%n", ts, type, msg);
        } catch (IOException ignored) {}
    }

    // Export simulation history in a spreadsheet-friendly format.
    public static void exportCSV(ArrayList<SupplyDemandEngine.SupplyResult> maizeHist,
                                  ArrayList<SupplyDemandEngine.SupplyResult> tomatoHist,
                                  int startMonth) throws IOException {
        try (PrintWriter w = new PrintWriter(new FileWriter("agritwin_history.csv"))) {
            w.println("Month,Maize_Supply,Maize_Demand,Maize_Surplus,Maize_Shortage,Maize_Waste,Maize_Revenue,Maize_Price," +
                      "Tomato_Supply,Tomato_Demand,Tomato_Surplus,Tomato_Shortage,Tomato_Waste,Tomato_Revenue,Tomato_Price");
            String[] months = {"Jan","Feb","Mar","Apr","May","Jun","Jul","Aug","Sep","Oct","Nov","Dec"};
            int n = Math.min(maizeHist.size(), tomatoHist.size());
            for (int i = 0; i < n; i++) {
                SupplyDemandEngine.SupplyResult mr = maizeHist.get(i);
                SupplyDemandEngine.SupplyResult tr = tomatoHist.get(i);
                int mo = (startMonth - 1 + i) % 12;
                w.printf("%s,%.2f,%.2f,%.2f,%.2f,%.2f,%.2f,%.2f,%.2f,%.2f,%.2f,%.2f,%.2f,%.2f,%.2f%n",
                        months[mo], mr.supply, mr.demand, mr.surplus, mr.shortage, mr.waste, mr.revenue, mr.adjustedPrice,
                        tr.supply, tr.demand, tr.surplus, tr.shortage, tr.waste, tr.revenue, tr.adjustedPrice);
            }
        }
    }

    // Small transport object used to move a saved state between persistence and UI layers.
    public static class SimulationState {
        // Simple container used when loading a snapshot back into the UI.
        public final Maize maize; public final Tomato tomato; public final int month;
        public SimulationState(Maize m, Tomato t, int mo) { maize=m; tomato=t; month=mo; }
    }
}
