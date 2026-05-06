import java.util.ArrayList;

public class Tomato {
    // Tomato reacts more quickly to storage conditions, spoilage, and temperature.
    private String  name;
    private String  variety;
    private String  region;
    private double  productionVolume;
    private int     shelfLife;
    private String  storageType;
    private double  spoilageRate;
    private double  marketPricePerCrate;
    private double  currentStock;
    private double  temperatureCelsius;
    private boolean isGreenhouse;

    public static final double KG_PER_CRATE               = 20.0;
    public static final int    MAX_STORAGE_DAYS_OPEN       = 5;
    public static final int    MAX_STORAGE_DAYS_COLD       = 14;
    public static final double COLD_SPOILAGE_MULTIPLIER    = 0.4;
    public static final double PRICE_FLOOR_ZMW             = 80.0;
    public static final double PRICE_CEILING_ZMW           = 400.0;

    private ArrayList<Double> priceHistory    = new ArrayList<>();
    private ArrayList<Double> spoilageHistory = new ArrayList<>();
    private ArrayList<String> monthLabels     = new ArrayList<>();

    // Full constructor used when the app wants to control every tomato setting.
    public Tomato(String name, String variety, String region,
                  double productionVolume, int shelfLife,
                  String storageType, double spoilageRate,
                  double marketPricePerCrate, double temperatureCelsius,
                  boolean isGreenhouse) {
        this.name               = name;
        this.variety            = variety;
        this.region             = region;
        this.productionVolume   = sanitizeNonNegative(productionVolume);
        this.shelfLife          = Math.max(1, shelfLife);
        this.storageType        = sanitizeStorageType(storageType);
        this.spoilageRate       = clamp(spoilageRate, 0.0, 100.0);
        this.marketPricePerCrate= clamp(marketPricePerCrate, PRICE_FLOOR_ZMW, PRICE_CEILING_ZMW);
        this.currentStock       = this.productionVolume;
        this.temperatureCelsius = clamp(temperatureCelsius, -5.0, 60.0);
        this.isGreenhouse       = isGreenhouse;
    }

    // Short-form constructor used when only the market-facing tomato values are needed.
    public Tomato(String name, double productionVolume, int shelfLife,
                  String storageType, double spoilageRate, double marketPricePerCrate) {
        // Convenience constructor used by persistence/database code paths.
        this(name, "Roma", "Lusaka", productionVolume, shelfLife,
             storageType, spoilageRate, marketPricePerCrate,
             storageType.equalsIgnoreCase("cold") ? 8.0 : 28.0, false);
    }

    public double simulateSpoilage(int days) {
        // Open storage at high temperatures drives spoilage much faster than cold storage.
        double effectiveSpoilage = storageType.equals("cold")
                ? spoilageRate * COLD_SPOILAGE_MULTIPLIER : spoilageRate;
        if (!storageType.equals("cold") && temperatureCelsius > 30.0)
            effectiveSpoilage += (temperatureCelsius - 30.0) * 0.5;
        if (days > shelfLife) return 0.0;
        double remainingKg = productionVolume * 1000.0;
        // Spoilage is compounded day by day because each day operates on the remaining stock only.
        for (int d = 0; d < days; d++)
            remainingKg -= remainingKg * (effectiveSpoilage / 100.0);
        currentStock = remainingKg / 1000.0;
        return currentStock;
    }

    // Returns stock remaining for each day so charts can show how tomatoes decline over time.
    public double[] getSpoilageBreakdown(int days) {
        double effectiveSpoilage = storageType.equals("cold")
                ? spoilageRate * COLD_SPOILAGE_MULTIPLIER : spoilageRate;
        double[] result = new double[days + 1];
        result[0] = productionVolume;
        double rem = productionVolume * 1000.0;
        // The series always starts with day zero so tables and charts can show the initial baseline.
        for (int d = 1; d <= days && d <= shelfLife; d++) {
            rem -= rem * (effectiveSpoilage / 100.0);
            result[d] = rem / 1000.0;
        }
        return result;
    }

    // Simple nutrition model: the longer tomatoes sit, the more vitamin content is lost.
    public double nutritionalRetention(int days) {
        double vitCLossRate = storageType.equals("cold") ? 4.0 : 11.0;
        double vitC = 100.0;
        for (int d = 0; d < days; d++)
            vitC -= vitC * (vitCLossRate / 100.0);
        return Math.max(vitC, 0);
    }

    // Converts tomato weight in tons to the number of crates sold in the market.
    public double calculateCrates(double volumeTons) {
        return (volumeTons * 1000.0) / KG_PER_CRATE;
    }

    // Saves one chart snapshot for the current month label.
    public void recordSnapshot(String label) {
        // Histories are stored in parallel arrays to keep the chart helpers straightforward.
        priceHistory.add(marketPricePerCrate);
        spoilageHistory.add(spoilageRate);
        monthLabels.add(label);
    }

    // Keeps market price inside the policy limits defined for the simulator.
    public void enforcePriceControls() {
        marketPricePerCrate = Math.max(marketPricePerCrate, PRICE_FLOOR_ZMW);
        marketPricePerCrate = Math.min(marketPricePerCrate, PRICE_CEILING_ZMW);
    }

    // Getters & setters keep the crop model lightweight and easy to serialize.
    public String  getName()                       { return name; }
    public String  getVariety()                    { return variety; }
    public String  getRegion()                     { return region; }
    public double  getProductionVolume()           { return productionVolume; }
    public void    setProductionVolume(double v)   { this.productionVolume = sanitizeNonNegative(v); this.currentStock = Math.min(currentStock, this.productionVolume); }
    public int     getShelfLife()                  { return shelfLife; }
    public String  getStorageType()                { return storageType; }
    public void    setStorageType(String v)        { this.storageType = sanitizeStorageType(v); }
    public double  getSpoilageRate()               { return spoilageRate; }
    public double  getMarketPricePerCrate()        { return marketPricePerCrate; }
    public void    setMarketPricePerCrate(double v){ this.marketPricePerCrate = clamp(v, PRICE_FLOOR_ZMW, PRICE_CEILING_ZMW); }
    public double  getCurrentStock()               { return currentStock; }
    public double  getTemperatureCelsius()         { return temperatureCelsius; }
    public boolean isGreenhouse()                  { return isGreenhouse; }
    public ArrayList<Double> getPriceHistory()     { return priceHistory; }
    public ArrayList<Double> getSpoilageHistory()  { return spoilageHistory; }
    public ArrayList<String> getMonthLabels()      { return monthLabels; }

    // Shared validator for volume values and other non-negative tomato fields.
    private double sanitizeNonNegative(double value) {
        return Math.max(0.0, value);
    }

    // Shared clamp helper keeps values inside safe operating bounds.
    private double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }

    // Only the two supported storage modes are allowed through the model.
    private String sanitizeStorageType(String value) {
        return value != null && value.equalsIgnoreCase("cold") ? "cold" : "open";
    }
}
