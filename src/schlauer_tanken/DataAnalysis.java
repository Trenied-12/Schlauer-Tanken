package schlauer_tanken;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class DataAnalysis {
	
    public Path saveFile = Path.of("C:\\ProgramData\\Schlauer Tanken\\log.txt");
    private static final DateTimeFormatter HEADER_FORMAT = DateTimeFormatter.ofPattern("dd.MM.yyyy|HH:mm");

    private static class PriceEntry {
        LocalDateTime dateTime;
        double price;

        PriceEntry(LocalDateTime dateTime, double price) {
            this.dateTime = dateTime;
            this.price = price;
        }
    }

    private List<PriceEntry> allPrices;

    public DataAnalysis() throws IOException {
        cleanDataFile();
        allPrices = parseFile();
        allPricesForGasStationRanking = parseFileForStationRanking();
    }
    
    private static class PriceEntryForGasStationRanking {
        LocalDateTime dateTime;
        double price;
        String stationName; 
        
        PriceEntryForGasStationRanking(LocalDateTime dateTime, double price, String stationName) {
            this.dateTime = dateTime;
            this.price = price;
            this.stationName = stationName;
        }
    }
    
    public double[] getAveragePricesBetween(LocalDateTime start, LocalDateTime end) {
        if (start == null) {
            throw new IllegalArgumentException("Startzeitpunkt darf nicht null sein");
        }
        // Endpunkt auf jetzt setzen, falls null
        final LocalDateTime finalEnd = (end == null) ? LocalDateTime.now() : end;

        // Gruppen nach Zeitstempel und nur die relevanten Zeitpunkte
        Map<LocalDateTime, List<PriceEntry>> grouped = allPrices.stream()
                .filter(p -> !p.dateTime.isBefore(start) && !p.dateTime.isAfter(finalEnd))
                .collect(Collectors.groupingBy(p -> p.dateTime));

        // Chronologische Sortierung der Zeitpunkte
        List<LocalDateTime> sortedTimes = new ArrayList<>(grouped.keySet());
        sortedTimes.sort(LocalDateTime::compareTo);

        // Durchschnittspreis pro Zeitstempel berechnen
        double[] averages = new double[sortedTimes.size()];
        for (int i = 0; i < sortedTimes.size(); i++) {
            LocalDateTime time = sortedTimes.get(i);
            List<PriceEntry> entries = grouped.get(time);
            double avg = entries.stream().mapToDouble(p -> p.price).average().orElse(Double.NaN);
            averages[i] = avg;
        }

        return averages;
    }
    
    private List<PriceEntryForGasStationRanking> allPricesForGasStationRanking;

    public List<Map.Entry<String, Double>> getAveragePricePerStation(int days) {
        LocalDateTime cutoff = LocalDateTime.now().minusDays(days);
        
        List<PriceEntryForGasStationRanking> filtered = allPricesForGasStationRanking.stream()
                .filter(p -> !p.dateTime.isBefore(cutoff))
                .collect(Collectors.toList());
        
        Map<String, List<PriceEntryForGasStationRanking>> grouped = filtered.stream()
                .collect(Collectors.groupingBy(p -> p.stationName));
        
        Map<String, Double> avgPerStation = grouped.entrySet().stream()
                .collect(Collectors.toMap(
                        Map.Entry::getKey,
                        e -> e.getValue().stream().mapToDouble(p -> p.price).average().orElse(Double.NaN)
                ));
        
        return avgPerStation.entrySet().stream()
                .sorted(Map.Entry.comparingByValue())
                .collect(Collectors.toList());
    }
    
    private List<PriceEntryForGasStationRanking> parseFileForStationRanking() throws IOException {
        List<PriceEntryForGasStationRanking> list = new ArrayList<>();
        List<String> lines = Files.readAllLines(saveFile);
        LocalDateTime currentHeaderTime = null;

        for (String line : lines) {
            line = line.trim();
            if (line.isEmpty()) continue;

            if (line.startsWith("#")) {
                String header = line.substring(1);
                String[] parts = header.split("\\|");
                if (parts.length < 2) throw new IllegalArgumentException("Invalid header: " + line);
                String dateTimeStr = parts[0] + "|" + parts[1];
                currentHeaderTime = LocalDateTime.parse(dateTimeStr, HEADER_FORMAT);
            } else {
                if (currentHeaderTime == null) throw new IllegalStateException("Data line without header: " + line);
                String[] fields = line.split("\\|");
                if (fields.length < 5) continue;

                try {
                    double price = Double.parseDouble(fields[0]);
                    String stationName = fields[1] + "|" + fields[2] + "|" + fields[3];
                    list.add(new PriceEntryForGasStationRanking(currentHeaderTime, price, stationName));
                } catch (NumberFormatException e) {
                	
                }
            }
        }

        return list;
    }
    
    public void cleanDataFile() throws IOException {

        List<String> validLines = new ArrayList<>();
        
        List<String> lines = Files.readAllLines(saveFile);

        for (String line : lines) {

            if (line.isBlank()) continue;

            // HEADER
            if (line.startsWith("#")) {

                String[] parts = line.substring(1).split("\\|");

                if (parts.length == 3) {
                    validLines.add(line);
                }

                continue;
            }

            // DATA LINE
            String[] parts = line.split("\\|");

            if (parts.length < 5) {
                continue; // ungültig
            }
            
            for(int i = 0; i < parts.length; i ++) {
            	if(parts[i].isEmpty()) {
            		continue;
            	}
            }

            try {
                Double.parseDouble(parts[0]);
                validLines.add(line);
            } catch (NumberFormatException e) {
                // Preis ungültig -> ignorieren
            }
        }

        Files.write(saveFile, validLines);
    }
    
    private List<PriceEntry> parseFile() throws IOException {
        List<PriceEntry> prices = new ArrayList<>();
        List<String> lines = Files.readAllLines(saveFile);
        LocalDateTime currentHeaderTime = null;

        for (String line : lines) {
            line = line.trim();
            if (line.isEmpty()) continue;

            if (line.startsWith("#")) {
                // Header-Zeile
                String header = line.substring(1);
                String[] parts = header.split("\\|");
                if (parts.length < 2) throw new IllegalArgumentException("Invalid header: " + line);
                String dateTimeStr = parts[0] + "|" + parts[1];
                currentHeaderTime = LocalDateTime.parse(dateTimeStr, HEADER_FORMAT);
            } else {
                // Tankstellenzeile
                if (currentHeaderTime == null) throw new IllegalStateException("Data line without header: " + line);
                String[] fields = line.split("\\|");
                if (fields.length < 2) throw new IllegalArgumentException("Invalid line: " + line);
                try {
                    double price = Double.parseDouble(fields[0]);
                    prices.add(new PriceEntry(currentHeaderTime, price));
                } catch (NumberFormatException e) {
                    throw new IllegalArgumentException("Invalid price in line: " + line);
                }
            }
        }

        return prices;
    }

    // -------------------- BASIC AVERAGES --------------------
    
    public double getAverageLowestPrice() {
        LocalDateTime cutoff = LocalDateTime.now().minusDays(30);

        return allPrices.stream()
                .filter(p -> !p.dateTime.isBefore(cutoff))
                .collect(Collectors.groupingBy(p -> p.dateTime))
                .values()
                .stream()
                .mapToDouble(list -> list.stream()
                        .mapToDouble(p -> p.price)
                        .min()
                        .orElse(Double.NaN))
                .average()
                .orElse(0);
    }

    public double getAverageHighestPrice() {
        LocalDateTime cutoff = LocalDateTime.now().minusDays(30);

        return allPrices.stream()
                .filter(p -> !p.dateTime.isBefore(cutoff))
                .collect(Collectors.groupingBy(p -> p.dateTime))
                .values()
                .stream()
                .mapToDouble(list -> list.stream()
                        .mapToDouble(p -> p.price)
                        .max()
                        .orElse(Double.NaN))
                .average()
                .orElse(0);
    }

    public double getAveragePrice() {
        LocalDateTime cutoff = LocalDateTime.now().minusDays(30);

        return allPrices.stream()
                .filter(p -> !p.dateTime.isBefore(cutoff))
                .mapToDouble(p -> p.price)
                .average()
                .orElse(0);
    }

    // -------------------- TIME-BASED LOWEST --------------------

    public double getLowestPriceToday() {
        LocalDate today = LocalDate.now();
        return allPrices.stream()
                .filter(p -> p.dateTime.toLocalDate().equals(today))
                .mapToDouble(p -> p.price)
                .min()
                .orElse(0);
    }

    public double getLowestPriceThisWeek() {
        LocalDate today = LocalDate.now();
        LocalDate startOfWeek = today.minusDays(today.getDayOfWeek().getValue() - 1);
        return allPrices.stream()
                .filter(p -> !p.dateTime.toLocalDate().isBefore(startOfWeek))
                .mapToDouble(p -> p.price)
                .min()
                .orElse(0);
    }

    public double getLowestPriceThisMonth() {
        LocalDate today = LocalDate.now();
        return allPrices.stream()
                .filter(p -> p.dateTime.getMonth() == today.getMonth() && p.dateTime.getYear() == today.getYear())
                .mapToDouble(p -> p.price)
                .min()
                .orElse(0);
    }

    // -------------------- PRICE CHANGE --------------------

    public double averagePriceChangeBetweenIntervals() {
        LocalDateTime oneHourAgo = LocalDateTime.now().minusHours(1);

        // Schritt 1: Gruppen nach Zeitstempel
        var groupedByTime = allPrices.stream()
                .filter(p -> !p.dateTime.isBefore(oneHourAgo))
                .collect(java.util.stream.Collectors.groupingBy(p -> p.dateTime));

        // Schritt 2: Sortiere die Zeitstempel chronologisch
        List<LocalDateTime> sortedTimes = new ArrayList<>(groupedByTime.keySet());
        sortedTimes.sort(LocalDateTime::compareTo);

        if (sortedTimes.size() < 2) return 0;

        // Schritt 3: Berechne Durchschnittspreis pro Zeitstempel
        List<Double> avgPrices = new ArrayList<>();
        for (LocalDateTime time : sortedTimes) {
            List<PriceEntry> prices = groupedByTime.get(time);
            double avg = prices.stream().mapToDouble(p -> p.price).average().orElse(0);
            avgPrices.add(avg);
        }

        // Schritt 4: Berechne durchschnittliche Änderung in Cent
        double totalChange = 0;
        for (int i = 1; i < avgPrices.size(); i++) {
            totalChange += (avgPrices.get(i) - avgPrices.get(i - 1)) * 100; // in Cent
        }

        return totalChange / (avgPrices.size() - 1);
    }

    public Map<DayOfWeek, Double> averagePricePerWeekdayLast28Days() {
        LocalDateTime cutoff = LocalDateTime.now().minusDays(28);
        
        Map<DayOfWeek, Double> sumMap = new EnumMap<>(DayOfWeek.class);
        Map<DayOfWeek, Integer> countMap = new EnumMap<>(DayOfWeek.class);
        
        for (DayOfWeek day : DayOfWeek.values()) {
            sumMap.put(day, 0.0);
            countMap.put(day, 0);
        }
        
        for (PriceEntry p : allPrices) {
            if (p.dateTime.isBefore(cutoff)) continue;

            DayOfWeek day = p.dateTime.getDayOfWeek();
            sumMap.put(day, sumMap.get(day) + p.price);
            countMap.put(day, countMap.get(day) + 1);
        }
        
        Map<DayOfWeek, Double> avgMap = new EnumMap<>(DayOfWeek.class);
        for (DayOfWeek day : DayOfWeek.values()) {
            int count = countMap.get(day);
            if (count > 0) {
                avgMap.put(day, sumMap.get(day) / count);
            } else {
                avgMap.put(day, Double.NaN);
            }
        }

        return avgMap;
    }
    
    // -------------------- AVERAGE PRICE PER HOUR --------------------

    public double[] averagePriceForHoursLast30Days() {
        double[] avg = new double[24];
        int[] counts = new int[24];

        LocalDateTime cutoff = LocalDateTime.now().minusDays(30);

        for (PriceEntry p : allPrices) {
            // nur Einträge der letzten 30 Tage berücksichtigen
            if (p.dateTime.isBefore(cutoff)) continue;

            int hour = p.dateTime.getHour();
            avg[hour] += p.price;
            counts[hour]++;
        }
        
        for (int i = 0; i < 24; i++) {
            if (counts[i] != 0) avg[i] /= counts[i];
        }

        return avg;
    }
    
    public double[] predictNext24Hours() {

        final int HOURS = 24;
        final double[] prediction = new double[HOURS];
        
        double[] hourlyAvg = averagePriceForHoursLast30Days();
        Map<DayOfWeek, Double> weekdayAvgMap = averagePricePerWeekdayLast28Days();

        LocalDateTime now = LocalDateTime.now();
        int currentHour = now.getHour();

        DayOfWeek today = now.getDayOfWeek();
        
        double fallbackAvg = getAveragePrice();

        double weekdayAvg = weekdayAvgMap.getOrDefault(today, fallbackAvg);
        
        double trendPerHour = averagePriceChangeBetweenIntervals() / 100.0;
        
        trendPerHour = clamp(trendPerHour, -0.03, 0.03);
        
        double noonSpike = estimateNoonSpike(hourlyAvg);
        
        for (int i = 0; i < HOURS; i++) {

            int hour = (currentHour + i) % 24;
            DayOfWeek day = today.plus((currentHour + i) / 24);

            double hourBase = safe(hourlyAvg, hour, fallbackAvg);
            double dayFactor = weekdayAvgMap.getOrDefault(day, weekdayAvg);
            
            double value = (hourBase * 0.65) + (dayFactor * 0.35);
            
            value += trendPerHour * i;
            
            value += applyLawAdjustment(hour, noonSpike);
            
            if (i > 0) {
                double prev = prediction[i - 1];
                double maxJump = 0.08;

                if (Math.abs(value - prev) > maxJump) {
                    value = prev + Math.signum(value - prev) * maxJump;
                }
            }
            
            value = clamp(value, 0.8, 3.0);

            prediction[i] = round(value, 3);
        }

        return prediction;
    }
    
    private double clamp(double val, double min, double max) {
        return Math.max(min, Math.min(max, val));
    }

    private double round(double val, int digits) {
        double factor = Math.pow(10, digits);
        return Math.round(val * factor) / factor;
    }

    private double safe(double[] arr, int index, double fallback) {
        if (arr == null || index < 0 || index >= arr.length) return fallback;
        if (arr[index] == 0) return fallback;
        return arr[index];
    }
    
    public double getAveragePriceNow(String[][] data) {
    	double sum = 0;
    	
    	for(int i = 0; i < data.length; i ++) {
    		sum += Double.parseDouble(data[i][0]);
    	}
    	
    	return sum / data.length;
	}
    
    public double getOptAverageNow(String[][] data) {
    	double sum = 0;
    	
    	for(int i = 0; i < data.length; i ++) {
    		sum += Double.parseDouble(data[i][0]);
    	}
    	
    	//Den Besten Preis 3x stärker gewichten:
    	sum+=Double.parseDouble(data[0][0])*3;
    	
    	return sum / (data.length + 3);
    }
    
    public int preisbewertung(DataAnalysis analysis, double current) {
    	
        double low = analysis.getAverageLowestPrice();
        double high = analysis.getAverageHighestPrice();

        if (high == low) return 50;
        
        double score = (high - current) / (high - low);

        int result = (int) Math.round(score * 100);
        
        if (result < 1) result = 1;
        if (result > 100) result = 100;
        
        return result;
    }
    
    private double applyLawAdjustment(int hour, double spike) {
    	
        if (hour == 12) {
            return spike;
        }
        
        if (hour > 12) {
            return -(hour - 12) * 0.004;
        }
        
        return -0.002 * hour;
    }
    
    private double estimateNoonSpike(double[] hourlyAvg) {

        if (hourlyAvg == null || hourlyAvg.length < 13) {
            return 0.04;
        }

        double before = hourlyAvg[11];
        double at = hourlyAvg[12];

        if (before == 0 || at == 0) {
            return 0.04;
        }

        double diff = at - before;
        
        if (diff > 0 && diff < 0.20) {
            return diff;
        }

        return 0.04;
    }
}