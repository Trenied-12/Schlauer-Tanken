package schlauer_tanken;

import java.awt.Color;
import java.awt.Graphics;
import java.awt.image.BufferedImage;

import javax.imageio.ImageIO;
import javax.swing.JPanel;

import java.io.File;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.TextStyle;
import java.util.Locale;
import java.util.stream.IntStream;

public class Graph {
	
	private String graphType;
	private GraphData graphData;
	
	public int graphWidth, graphHeight;
	
	Graph(String graphType, GraphData graphData) {
		
		this.graphData = graphData;
        this.graphType = graphType;
        
        saveGraphAsImage();
    }
	
	private boolean isValidData(double[] prices) {
	    if (prices == null || prices.length < 2) return false;
	    
	    for (double p : prices) {
	        if (p > 0) return true;
	    }

	    return false;
	}
	
	private void drawNoData(Graphics g, String title) {

	    g.setColor(Color.DARK_GRAY);
	    g.drawString(
	        title,
	        graphWidth / 2 - g.getFontMetrics().stringWidth(title) / 2,
	        20
	    );

	    g.setColor(Color.GRAY);
	    String msg = "Keine ausreichenden Daten vorhanden";

	    g.drawString(
	        msg,
	        graphWidth / 2 - g.getFontMetrics().stringWidth(msg) / 2,
	        graphHeight / 2
	    );
	}
	
    public void saveGraphAsImage() {
        graphWidth = 650;
        graphHeight = 450;

        BufferedImage image = new BufferedImage(graphWidth, graphHeight, BufferedImage.TYPE_INT_ARGB);
        Graphics g = image.getGraphics();
        
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, graphWidth, graphHeight);
        
        drawGraph(g);

        g.dispose();

        try {
            ImageIO.write(image, "png", new File(AppValues.defaultPath + "graph-" + graphType + ".png"));
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
    
    private void drawGraph(Graphics g) {
    		
    	g.setColor(Color.BLACK);
    	
        if ("today".equals(graphType)) {
            createGraphToday(g);

        } else if ("yesterday".equals(graphType)) {
            createGraphYesterday(g);

        } else if ("ereyesterday".equals(graphType)) {
            createGraphEreyesterday(g);

        } else if ("weekly".equals(graphType)) {
            createGraphWeekly(g);

        } else if ("monthly".equals(graphType)) {
            createGraphMonthly(g);

        } else if ("avgTimebased".equals(graphType)) {
            createGraphTimebased(g);

        } else if ("prediction".equals(graphType)) {
            createGraphPrediction(g);

        } else if ("heatmap".equals(graphType)) { 
            createGraphHeatmap(g);
        } else if ("avgWeekday".equals(graphType)) {
        	createAvgWeekly(g);
        } else {
            System.err.println("Unknown Graph: '" + graphType + "'");
        }
    }
    
	public JPanel contentPane = new JPanel() {
        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            drawGraph(g);
        }
    };

    private void createAvgWeekly(Graphics g) {
    	
        double[] prices = new double[7];
        String[] xAchse = new String[7];

        for (int i = 0; i < 7; i++) {

            DayOfWeek day = LocalDate.now().minusDays(6 - i).getDayOfWeek();

            xAchse[i] = day.getDisplayName(TextStyle.SHORT, Locale.GERMAN);

            Double price = graphData.weekdayPrices.get(day);

            prices[i] = price != null ? price : 0;
        }

        double lowest = getLowestRounded(prices);
        double highest = getHighestRounded(prices);

        drawBaseGraph(g, lowest, highest, xAchse);

        int leftMargin = 35;
        int bottomMargin = 25;
        int topMargin = 25;

        int contentWidth = graphWidth - leftMargin - 15;
        int contentHeight = graphHeight - topMargin - bottomMargin;

        double range = highest - lowest;
        
        String beschreibung = "Durchschnittlicher Preis Am Wochentag:";
        g.drawString(beschreibung, graphWidth / 2 - g.getFontMetrics().stringWidth(beschreibung) / 2, 15);
        g.setColor(Color.BLUE);

        for (int i = 0; i < prices.length - 1; i++) {

            int x1 = leftMargin + (int)(i * (contentWidth / (double)xAchse.length));
            int x2 = leftMargin + (int)((i + 1) * (contentWidth / (double)xAchse.length));

            int y1 = (int)(graphHeight - bottomMargin - ((prices[i] - lowest) / range) * contentHeight);
            int y2 = (int)(graphHeight - bottomMargin - ((prices[i + 1] - lowest) / range) * contentHeight);

            g.drawLine(x1, y1, x2, y2);
        }
    }
    
    protected void createGraphToday(Graphics g) {
    	
    	double[] prices = graphData.todayPrices;

    	if (!isValidData(prices)) {
            drawNoData(g, "Preisentwicklung Heute:");
            return;
        }
    	
        double lowest = getLowestRounded(prices);
        double highest = getHighestRounded(prices);

        String[] xAchse = IntStream.range(0, prices.length) //TODO - Uhrzeit (x koord) des Eintrags aus .txt entnehmen, nicht "Errechnen" - weniger Fehleranfällig
                .mapToObj(i -> {
                    int totalMinutes = i * 15;
                    int hours = totalMinutes / 60;
                    int minutes = totalMinutes % 60;
                    return String.format("%d:%02d", hours, minutes);
                })
                .toArray(String[]::new);
        
        drawBaseGraph(g, lowest, highest, xAchse);
        
        int leftMargin = 35;
        int bottomMargin = 25;
        int topMargin = 25;

        int contentWidth = graphWidth - leftMargin - 15;
        int contentHeight = graphHeight - topMargin - bottomMargin;

        double range = highest - lowest;
        
        String beschreibung = "Preisentwicklung 00:00 Uhr Bis Jetzt:";
        g.drawString(beschreibung, graphWidth / 2 - g.getFontMetrics().stringWidth(beschreibung) / 2, 15);
        g.setColor(Color.BLUE);
        
        for (int i = 0; i < prices.length - 1; i++) {

            int x1 = leftMargin + (int)(i * (contentWidth / (double)xAchse.length));
            int x2 = leftMargin + (int)((i + 1) * (contentWidth / (double)xAchse.length));

            int y1 = (int)(graphHeight - bottomMargin - ((prices[i] - lowest) / range) * contentHeight);
            int y2 = (int)(graphHeight - bottomMargin - ((prices[i + 1] - lowest) / range) * contentHeight);

            g.drawLine(x1, y1, x2, y2);
        }
    	
    }

    protected void createGraphYesterday(Graphics g) {
        
    	double[] prices = graphData.yesterdayPrices;
    	
        if (!isValidData(prices)) {
            drawNoData(g, "Preisentwicklung Gestern:");
            return;
        }
    	
        double lowest = getLowestRounded(prices);
        double highest = getHighestRounded(prices);

        String[] xAchse = IntStream.range(0, prices.length)
                .mapToObj(String::valueOf)
                .toArray(String[]::new);
        
        drawBaseGraph(g, lowest, highest, xAchse);

        int leftMargin = 35;
        int bottomMargin = 25;
        int topMargin = 25;

        int contentWidth = graphWidth - leftMargin - 15;
        int contentHeight = graphHeight - topMargin - bottomMargin;

        double range = highest - lowest;
        
        String beschreibung = "Preisentwicklung Gestern:";
        g.drawString(beschreibung, graphWidth / 2 - g.getFontMetrics().stringWidth(beschreibung) / 2, 15);
        g.setColor(Color.BLUE);

        for (int i = 0; i < prices.length - 1; i++) {

            int x1 = leftMargin + (int)(i * (contentWidth / (double)xAchse.length));
            int x2 = leftMargin + (int)((i + 1) * (contentWidth / (double)xAchse.length));

            int y1 = (int)(graphHeight - bottomMargin - ((prices[i] - lowest) / range) * contentHeight);
            int y2 = (int)(graphHeight - bottomMargin - ((prices[i + 1] - lowest) / range) * contentHeight);

            g.drawLine(x1, y1, x2, y2);
        }
    	
    }

    protected void createGraphEreyesterday(Graphics g) {
        
    	double[] prices = graphData.ereyesterdayPrices;
    	
        if (!isValidData(prices)) {
            drawNoData(g, "Preisentwicklung Vorgestern:");
            return;
        }
    	
        double lowest = getLowestRounded(prices);
        double highest = getHighestRounded(prices);

        String[] xAchse = IntStream.range(0, prices.length)
                .mapToObj(String::valueOf)
                .toArray(String[]::new);
        
        drawBaseGraph(g, lowest, highest, xAchse);

        int leftMargin = 35;
        int bottomMargin = 25;
        int topMargin = 25;

        int contentWidth = graphWidth - leftMargin - 15;
        int contentHeight = graphHeight - topMargin - bottomMargin;

        double range = highest - lowest;
        
        String beschreibung = "Preisentwicklung Vorgestern:";
        g.drawString(beschreibung, graphWidth / 2 - g.getFontMetrics().stringWidth(beschreibung) / 2, 15);
        g.setColor(Color.BLUE);

        for (int i = 0; i < prices.length - 1; i++) {

            int x1 = leftMargin + (int)(i * (contentWidth / (double)xAchse.length));
            int x2 = leftMargin + (int)((i + 1) * (contentWidth / (double)xAchse.length));

            int y1 = (int)(graphHeight - bottomMargin - ((prices[i] - lowest) / range) * contentHeight);
            int y2 = (int)(graphHeight - bottomMargin - ((prices[i + 1] - lowest) / range) * contentHeight);

            g.drawLine(x1, y1, x2, y2);
        }
    	
    }

    protected void createGraphWeekly(Graphics g) {
    	
    	double[] prices = graphData.weeklyPrices;

    	if (!isValidData(prices)) {
            drawNoData(g, "Preisentwicklung Der Letzten 7 Tage:");
            return;
        }
    	
        double lowest = getLowestRounded(prices);
        double highest = getHighestRounded(prices);

        String[] xAchse = IntStream.range(0, prices.length)
                .mapToObj(String::valueOf)
                .toArray(String[]::new);
        
        drawBaseGraph(g, lowest, highest, xAchse);

        int leftMargin = 35;
        int bottomMargin = 25;
        int topMargin = 25;

        int contentWidth = graphWidth - leftMargin - 15;
        int contentHeight = graphHeight - topMargin - bottomMargin;

        double range = highest - lowest;
        
        String beschreibung = "Preisentwicklung Der Letzten 7 Tage:";
        g.drawString(beschreibung, graphWidth / 2 - g.getFontMetrics().stringWidth(beschreibung) / 2, 15);
        g.setColor(Color.BLUE);

        for (int i = 0; i < prices.length - 1; i++) {

            int x1 = leftMargin + (int)(i * (contentWidth / (double)xAchse.length));
            int x2 = leftMargin + (int)((i + 1) * (contentWidth / (double)xAchse.length));

            int y1 = (int)(graphHeight - bottomMargin - ((prices[i] - lowest) / range) * contentHeight);
            int y2 = (int)(graphHeight - bottomMargin - ((prices[i + 1] - lowest) / range) * contentHeight);

            g.drawLine(x1, y1, x2, y2);
        }
    	
    }

    protected void createGraphMonthly(Graphics g) {
    	
    	double[] prices = graphData.montlyPrices;
    	
    	if (!isValidData(prices)) {
            drawNoData(g, "Preisentwicklung Der Letzten 4 Wochen:");
            return;
        }
    	
        double lowest = getLowestRounded(prices);
        double highest = getHighestRounded(prices);

        String[] xAchse = IntStream.range(0, prices.length)
                .mapToObj(String::valueOf)
                .toArray(String[]::new);
        
        drawBaseGraph(g, lowest, highest, xAchse);

        int leftMargin = 35;
        int bottomMargin = 25;
        int topMargin = 25;

        int contentWidth = graphWidth - leftMargin - 15;
        int contentHeight = graphHeight - topMargin - bottomMargin;

        double range = highest - lowest;
        
        String beschreibung = "Preisentwicklung Der Letzten 4 Wochen:";
        g.drawString(beschreibung, graphWidth / 2 - g.getFontMetrics().stringWidth(beschreibung) / 2, 15);
        g.setColor(Color.BLUE);

        for (int i = 0; i < prices.length - 1; i++) {

            int x1 = leftMargin + (int)(i * (contentWidth / (double)xAchse.length));
            int x2 = leftMargin + (int)((i + 1) * (contentWidth / (double)xAchse.length));

            int y1 = (int)(graphHeight - bottomMargin - ((prices[i] - lowest) / range) * contentHeight);
            int y2 = (int)(graphHeight - bottomMargin - ((prices[i + 1] - lowest) / range) * contentHeight);

            g.drawLine(x1, y1, x2, y2);
        }
    	
    }

    protected void createGraphTimebased(Graphics g) {

        double[] prices = graphData.hourlyPrices;
        
        if (!isValidData(prices)) {
            drawNoData(g, "Durchschnittlicher Preis Zur Uhrzeit:");
            return;
        }
        
        double lowest = getLowestRounded(prices);
        double highest = getHighestRounded(prices);

        String[] xAchse = IntStream.range(0, 24)
                .mapToObj(String::valueOf)
                .toArray(String[]::new);

        drawBaseGraph(g, lowest, highest, xAchse);

        int leftMargin = 35;
        int bottomMargin = 25;
        int topMargin = 25;

        int contentWidth = graphWidth - leftMargin - 15;
        int contentHeight = graphHeight - topMargin - bottomMargin;

        double range = highest - lowest;
        
        String beschreibung = "Durchschnittlicher Preis Zur Uhrzeit:";
        g.drawString(beschreibung, graphWidth / 2 - g.getFontMetrics().stringWidth(beschreibung) / 2, 15);
        g.setColor(Color.BLUE);

        for (int i = 0; i < prices.length - 1; i++) {

            int x1 = leftMargin + (int)(i * (contentWidth / (double)xAchse.length));
            int x2 = leftMargin + (int)((i + 1) * (contentWidth / (double)xAchse.length));

            int y1 = (int)(graphHeight - bottomMargin - ((prices[i] - lowest) / range) * contentHeight);
            int y2 = (int)(graphHeight - bottomMargin - ((prices[i + 1] - lowest) / range) * contentHeight);

            g.drawLine(x1, y1, x2, y2);
        }
    }

    protected void createGraphPrediction(Graphics g) {

        double[] prices = graphData.predictionPrices;
        
        if (!isValidData(prices)) {
            drawNoData(g, "24h Preisvorhersage:");
            return;
        }
        
        if (prices == null || prices.length == 0) {
            g.drawString("Keine Vorhersagedaten vorhanden", 50, 50);
            return;
        }

        double lowest = getLowestRounded(prices);
        double highest = getHighestRounded(prices);

        String[] xAchse = new String[prices.length];

        LocalDateTime now = LocalDateTime.now();

        for (int i = 0; i < prices.length; i++) {
            LocalDateTime time = now.plusHours(i);
            xAchse[i] = String.format("%02d:%02d", time.getHour(), time.getMinute());
        }

        drawBaseGraph(g, lowest, highest, xAchse);

        int leftMargin = 35;
        int bottomMargin = 25;
        int topMargin = 25;

        int contentWidth = graphWidth - leftMargin - 15;
        int contentHeight = graphHeight - topMargin - bottomMargin;

        double range = highest - lowest;

        String beschreibung = "24h Preisvorhersage:";
        g.drawString(
                beschreibung,
                graphWidth / 2 - g.getFontMetrics().stringWidth(beschreibung) / 2,
                15
        );

        g.setColor(Color.RED);

        for (int i = 0; i < prices.length - 1; i++) {

            int x1 = leftMargin + (int)(i * (contentWidth / (double)xAchse.length));
            int x2 = leftMargin + (int)((i + 1) * (contentWidth / (double)xAchse.length));

            int y1 = (int)(graphHeight - bottomMargin - ((prices[i] - lowest) / range) * contentHeight);
            int y2 = (int)(graphHeight - bottomMargin - ((prices[i + 1] - lowest) / range) * contentHeight);

            g.drawLine(x1, y1, x2, y2);
        }
    }
    
    private Color getHeatmapColor(double value, double min, double max) {

        if (value == 0) {
            return Color.GRAY;
        }

        double ratio = (value - min) / (max - min);

        if (ratio >= 0.75) {
            return new Color(220, 40, 40); // sehr teuer -> Rot
        }
        else if (ratio >= 0.50) {
            return new Color(255, 210, 0); // okay -> Gelb
        }
        else if (ratio >= 0.25) {
            return new Color(0, 180, 0); // billig -> Grün
        }
        else {
            return new Color(150, 0, 200); // sehr billig -> Lila
        }
    }
    
    protected void createGraphHeatmap(Graphics g) {

        int leftMargin = 30;
        int topMargin = 30;
        int bottomMargin = 30;
        int rightMargin = 30;

        int contentWidth = graphWidth - leftMargin - rightMargin;
        int contentHeight = graphHeight - topMargin - bottomMargin;

        double[] hourPrices = graphData.hourlyPrices;
        double[] weekdayPrices = new double[7];

        for (int i = 0; i < 7; i++) {
            DayOfWeek day = LocalDate.now().minusDays(6 - i).getDayOfWeek();
            Double price = graphData.weekdayPrices.get(day);
            weekdayPrices[i] = price != null ? price : 0;
        }

        double[][] heatMap = new double[7][24];

        double min = Double.MAX_VALUE;
        double max = Double.MIN_VALUE;

        int minX = 0;
        int minY = 0;

        // Werte berechnen + günstigste Zelle merken
        for (int y = 0; y < 7; y++) {
            for (int x = 0; x < 24; x++) {

                heatMap[y][x] = (hourPrices[x] + weekdayPrices[y]) / 2;

                if (heatMap[y][x] < min && heatMap[y][x] > 0) {
                    min = heatMap[y][x];
                    minX = x;
                    minY = y;
                }

                max = Math.max(max, heatMap[y][x]);
            }
        }

        int cellWidth = contentWidth / 24;
        int cellHeight = contentHeight / 7;

        // Zellen zeichnen
        for (int y = 0; y < 7; y++) {
            for (int x = 0; x < 24; x++) {

                double value = heatMap[y][x];

                int drawX = leftMargin + x * cellWidth;
                int drawY = topMargin + y * cellHeight;

                // günstigste Zelle
                if (x == minX && y == minY) {
                    g.setColor(new Color(250, 0, 180));
                } else {
                    g.setColor(getHeatmapColor(value, min, max));
                }

                g.fill3DRect(drawX, drawY, cellWidth, cellHeight, true);
            }
        }

        g.setColor(Color.BLACK);

        // Stunden X-Achse
        for (int h = 0; h < 24; h++) {
            int x = leftMargin + h * cellWidth + cellWidth / 2;
            g.drawString(h + "", x - g.getFontMetrics().stringWidth(h + "") / 2, graphHeight - 18);
        }

        // Wochentage Y-Achse
        for (int d = 0; d < 7; d++) {

            String label = DayOfWeek.of(d + 1)
                    .getDisplayName(TextStyle.SHORT, Locale.GERMAN);

            int y = topMargin + d * cellHeight + cellHeight / 2;

            g.drawString(label, 5, y);
        }

        String beschreibung = "Heatmap: Preis nach Wochentag & Uhrzeit";
        g.drawString(
                beschreibung,
                graphWidth / 2 - g.getFontMetrics().stringWidth(beschreibung) / 2,
                20
        );
    }
    
    private double getLowestRounded(double[] prices) {
        if (prices == null || prices.length == 0) {
            throw new IllegalArgumentException("Array darf nicht leer sein");
        }

        double min = prices[0];

        for (double price : prices) {
            if (price < min) {
                min = price;
            }
        }

        // Abrunden auf das nächste 0.1
        double rounded = Math.floor(min * 10) / 10;

        return rounded;
    }
    
    private double getHighestRounded(double[] prices) {
        if (prices == null || prices.length == 0) {
            throw new IllegalArgumentException("Array darf nicht leer sein");
        }

        double max = prices[0];

        for (double price : prices) {
            if (price > max) {
                max = price;
            }
        }

        // Aufrunden auf das nächste 0.1
        double rounded = Math.ceil(max * 10) / 10;

        return rounded;
    }
    
    private void drawBaseGraph(Graphics g, double lowest, double highest, String[] xAchse) {

        double range = highest - lowest;
        
        if (range == 0) {
            range = 0.01;
        }
        
        double step;

        if (range <= 0.2) step = 0.02;
        else if (range <= 0.5) step = 0.05;
        else if (range <= 1.0) step = 0.1;
        else step = 0.2;

        int yLines = (int)Math.ceil(range / step);

        int leftMargin = 35;
        int bottomMargin = 25;
        int topMargin = 25;

        int contentHeight = graphHeight - topMargin - bottomMargin;
        int contentWidth = graphWidth - leftMargin - 15;

        g.setColor(Color.BLACK);

        // X-Achse
        g.drawLine(leftMargin, graphHeight - bottomMargin, graphWidth - 15, graphHeight - bottomMargin);

        // Y-Achse
        g.drawLine(leftMargin, topMargin, leftMargin, graphHeight - bottomMargin);

        // Pfeile
        g.drawLine(graphWidth - 20, graphHeight - bottomMargin - 5, graphWidth - 15, graphHeight - bottomMargin);
        g.drawLine(graphWidth - 20, graphHeight - bottomMargin + 5, graphWidth - 15, graphHeight - bottomMargin);

        g.drawLine(leftMargin - 5, topMargin + 5, leftMargin, topMargin);
        g.drawLine(leftMargin + 5, topMargin + 5, leftMargin, topMargin);

        // Y-Hilfslinien
        for (int i = 0; i <= yLines; i++) {

            double value = lowest + i * step;

            if (value > highest) {
                value = highest;
            }

            double ratio = (value - lowest) / range;

            int y = (int)(graphHeight - bottomMargin - ratio * contentHeight);

            g.setColor(Color.GRAY);
            g.drawLine(leftMargin + 1, y, graphWidth - 15, y);

            g.setColor(Color.BLACK);
            g.drawString(String.format("%.2f€", value), 1, y + 5);
        }

        // X-Achsen Beschriftung
        g.setColor(Color.BLACK);

        int maxLabels = 12;
        int step1 = Math.max(1, xAchse.length / maxLabels);

        for (int i = 0; i < xAchse.length; i += step1) {

            int x = leftMargin + (int)(i * (contentWidth / (double)xAchse.length));

            String label = xAchse[i];

            g.drawString(
                    label,
                    x - (g.getFontMetrics().stringWidth(label) / 2),
                    graphHeight - 8
            );

            g.drawLine(
                    x,
                    graphHeight - bottomMargin - 3,
                    x,
                    graphHeight - bottomMargin + 3
            );
        }
    }
}