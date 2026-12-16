package schlauer_tanken;

import java.time.DayOfWeek;
import java.util.Map;

public class GraphData {

    // -------------------- TIME-BASED --------------------
    public double[] hourlyPrices;                 // 24 Stunden Durchschnittspreise der letzten 30 Tage
    public Map<DayOfWeek, Double> weekdayPrices;  // Durchschnittspreise pro Wochentag der letzten 28 Tage
    
    // -------------------- DAILY / HISTORICAL --------------------
    public double[] todayPrices;               // Preise heute
    public double[] yesterdayPrices;           // Preise gestern
    public double[] ereyesterdayPrices;        // Preise vorgestern
    
    // -------------------- WEEKLY / MONTHLY --------------------
    public double[] weeklyPrices;            		// Preise letzte 7 Tage
    public double[] montlyPrices;        	 		// Preise letzte 30 Tage
    
    // -------------------- PRICE CHANGE --------------------
    public double averagePriceChangePerHour;     // Durchschnittliche Preisänderung in Cent pro Stunde

    // -------------------- PREDICTION --------------------
    public double[] predictionPrices;
}