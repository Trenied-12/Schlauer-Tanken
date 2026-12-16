package schlauer_tanken;

import java.awt.BorderLayout;
import java.awt.Font;
import java.io.IOException;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

import javax.swing.BorderFactory;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;

public class Update {
	
	
	private static boolean sendMail = false;
    private static final ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor();
    public static JFrame programStatusFrame;
    public static JLabel statusLabel;
    private static volatile LocalDateTime lastUpdateTime;
    
    public static void start() {
    	App application = new App();
    	
    	if(Main.showProramStatus) {
    		createProgramStatusFrame();
    		checkProgramStatus();
    	}
    	
    	WebsiteReader wRe = new WebsiteReader();
    	
        scheduler.scheduleAtFixedRate(() -> {
        	
        	try {
	    		
	    		String[][] data = wRe.filterData();
    			DataAnalysis analysis = new DataAnalysis();
    			
    			System.err.println("1");
    			
    			if(Main.saveData) {
    				application.saveData(data);
    			}

    			System.err.println("2");
	    		
    			if(Main.saveGraphs) {
    				saveGraphs(analysis);
    			}

    			System.err.println("3");
    			
    			if(Main.analyseData) {
		    		userOutput(analysis, data);
    			}

    			System.err.println("4");
    			
    			if(Main.sendMails) {
		    		pushEMAILPreisbewertung(analysis, data);
    			}

    			System.err.println("5");
    			
    			if(Main.showProramStatus) {
    				updateProgramStatusScreen();
    			}

    			System.err.println("6");
	    		
        	} catch (IOException e) {
    			e.printStackTrace();
    		}
            
        }, 0, AppValues.updateIntervall, TimeUnit.MINUTES);
    }
    
    private static LocalDateTime lastPush = null;

    private static void pushEMAILPreisbewertung(DataAnalysis analysis, String[][] data) {
    	
        try {
        	
        	if(sendMail) {
        		LocalTime now = LocalTime.now();
            	if (!now.isBefore(LocalTime.of(11, 0)) && !now.isAfter(LocalTime.of(11, 45))) {
            		
            		System.out.println("GUTER ZEITPUNKT ERKANNT -> Mail wird gesendet");
            		
                    SendMail mail = new SendMail();
                    mail.sendCurrentMail(analysis, data, null);
                    
                    lastPush = LocalDateTime.now();

            		sendMail = false;
            		return;
            	}
        	}
        	
            double currentPrice = Double.parseDouble(data[0][0]);
            
            double avg = analysis.getOptAverageNow(data);
            
            double lowestToday = analysis.getLowestPriceToday();
            double lowestWeek = analysis.getLowestPriceThisWeek();

            double trend = analysis.averagePriceChangeBetweenIntervals();
            int score = analysis.preisbewertung(analysis, avg);

            double[] hourlyAvg = analysis.averagePriceForHoursLast30Days();
            int currentHour = LocalDateTime.now().getHour();
            double currentHourAvg = hourlyAvg[currentHour];

            // =========================
            // 1. SPAM SCHUTZ (Cooldown)
            // =========================
            if (lastPush != null) {
                long minutes = java.time.Duration.between(lastPush, LocalDateTime.now()).toMinutes();

                if (minutes < 120) { // 2h Cooldown
                    return;
                }
            }

            // =========================
            // 2. HARTE FILTER (MUSS ERFÜLLT SEIN)
            // =========================
            
            System.out.println(score);
            
            // Preis muss wirklich gut sein
            if (score < 70) return;
            
            if (currentPrice > lowestToday * 1.01 && currentPrice > lowestWeek * 1.02) return;
            
            // =========================
            // 3. WEICHE BEWERTUNG (Score-System)
            // =========================

            double rating = 0;

            // Preis vs Durchschnitt
            rating += (avg - currentPrice) * 120;

            // Nähe zum Tief
            rating += (lowestToday - currentPrice) * 200;
            rating += (lowestWeek - currentPrice) * 100;

            // Trend (steigend = gut)
            rating += trend * 25;

            // Uhrzeit Vorteil
            if (currentHourAvg > 0) {
                rating += (currentHourAvg - currentPrice) * 80;
            }

            // Score einbeziehen
            rating += score * 0.8;

            // =========================
            // 4. FINAL DECISION
            // =========================
            
            if (rating > 25) {
            	
            	//Wenn es zwischen 11:00 Uhr und 11:45 Uhr ist (12-Uhr Sprit Gesetz):
            	LocalTime now = LocalTime.now();
            	if (!now.isBefore(LocalTime.of(11, 0)) && !now.isAfter(LocalTime.of(11, 45))) {
            		
            		System.out.println("GUTER ZEITPUNKT ERKANNT -> Mail wird gesendet");
                    System.out.println("Score: " + score + " | Rating: " + rating);

                    SendMail mail = new SendMail();
                    mail.sendCurrentMail(analysis, data, null);

                    lastPush = LocalDateTime.now();
            		
            	} else {
            		
            		sendMail = true;
            		
            	}
            	
            } else {
            	
            	System.out.println("KEIN GUTER ZEITPUNKT -> Mail wird NICHT gesendet");
                System.out.println("Score: " + score + " | Rating: " + rating);
            	
            }

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

	private static final DateTimeFormatter formatter =
            DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm:ss");

    public static void createProgramStatusFrame() {
        SwingUtilities.invokeLater(() -> {
            programStatusFrame = new JFrame("Schlauer Tanken - Status");
            programStatusFrame.setSize(350, 150);
            programStatusFrame.setResizable(false);
            programStatusFrame.setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
            programStatusFrame.setLocationRelativeTo(null);

            statusLabel = new JLabel();
            statusLabel.setHorizontalAlignment(SwingConstants.CENTER);
            statusLabel.setFont(new Font("Segoe UI", Font.PLAIN, 14));

            JPanel panel = new JPanel(new BorderLayout());
            panel.setBorder(BorderFactory.createEmptyBorder(20, 10, 20, 10));
            panel.add(statusLabel, BorderLayout.CENTER);

            programStatusFrame.add(panel);
            programStatusFrame.setVisible(true);

            updateProgramStatusScreen();
        });
    }
    
    public static void checkProgramStatus() {
    	
    	ScheduledExecutorService watchdog = Executors.newSingleThreadScheduledExecutor();

    	watchdog.scheduleAtFixedRate(() -> {
    	    if (lastUpdateTime == null) return;

    	    LocalDateTime now = LocalDateTime.now();
    	    long minutes = java.time.Duration.between(lastUpdateTime, now).toMinutes();

    	    if (minutes > 20) {
                programStatusFrame.setSize(350, 200);
    	        SwingUtilities.invokeLater(() -> {
    	            String html = "<html>" +
    	                    "<div style='text-align: center;'>" +
    	                    "<b style='color: red;'>Programm reagiert nicht!</b><br><br>" +
    	                    "Letztes Update vor:<br>" +
    	                    "<b>" + minutes + " Minuten</b><br>" +
    	                    "am:<br>" +
    	                    "<b>" + lastUpdateTime.format(formatter) + "</b><br>" +
    	                    "</div></html>";

    	            statusLabel.setText(html);
    	        });
    	    }
    	    
    	    if(minutes > 30 && Main.errorMailSend == false) {
    	    	
    	    	SendMail mail = new SendMail();
    			
    			mail.sendErrorMail(
    					"<html>" +
	                    "<div style='text-align: center;'>" +
	                    "<b style='color: red;'>Programm aufgehängt! Bitte Status prüfen!</b><br><br>" +
	                    "Letzte Aktualisierung:<br>" +
	                    "<b>" + lastUpdateTime.format(formatter) + "</b><br>" +
	                    "</div></html>"
    					);
    			
    	    	Main.errorMailSend = true;
    			
    	    }

    	}, 0, 1, TimeUnit.MINUTES);
    	
    }
    
    public static void updateProgramStatusScreen() {
        SwingUtilities.invokeLater(() -> {
        	System.out.println("Updated");
        	lastUpdateTime = LocalDateTime.now();
        	
            String currentTime = LocalDateTime.now().format(formatter);

            String html = "<html>" +
                    "<div style='text-align: center;'>" +
                    "<b style='color: green;'> Programm läuft</b><br><br>" +
                    "Letztes Update:<br>" +
                    "<b>" + currentTime + "</b>" +
                    "</div></html>";

            statusLabel.setText(html);
        });
    }

	private static void saveGraphs(DataAnalysis analysis) {
    	
    	LocalDateTime current = LocalDateTime.now();
    	
    	GraphData graphData = new GraphData();
    	graphData.hourlyPrices = analysis.averagePriceForHoursLast30Days(); // timebased
    	graphData.weekdayPrices = analysis.averagePricePerWeekdayLast28Days(); // avgWeekday
    	
    	graphData.todayPrices = analysis.getAveragePricesBetween(LocalDate.now().atStartOfDay(), current); // today
    	
    	LocalDate yesterday = LocalDate.now().minusDays(1);
    	graphData.yesterdayPrices = analysis.getAveragePricesBetween(yesterday.atStartOfDay(), yesterday.atTime(23, 59, 59)); // yesterday
    	
    	LocalDate ereyesterday = LocalDate.now().minusDays(2);
    	graphData.ereyesterdayPrices = analysis.getAveragePricesBetween(ereyesterday.atStartOfDay(), ereyesterday.atTime(23, 59, 59)); // ereyesterday
    	
    	graphData.weeklyPrices = analysis.getAveragePricesBetween(current.minusDays(7).withHour(0).withMinute(0).withSecond(0), current); // weekly
    	
    	graphData.montlyPrices = analysis.getAveragePricesBetween(current.minusDays(30).withHour(0).withMinute(0).withSecond(0), current); // monthly
    	
    	graphData.predictionPrices = analysis.predictNext24Hours();
    	
    	new Graph("heatmap", graphData);
    	new Graph("today", graphData);
    	new Graph("yesterday", graphData);
    	new Graph("ereyesterday", graphData);
    	new Graph("weekly", graphData);
    	new Graph("monthly", graphData);
    	new Graph("avgTimebased", graphData);
    	new Graph("avgWeekday", graphData);
    	new Graph("prediction", graphData);
		
	}

	private static void userOutput(DataAnalysis analysis, String[][] data) {
    	
    	System.out.println("Aktuelle E5 Preise: ");
    	for(int y = 0; y < data.length; y ++) {
    		System.out.println((y+1) + ". Preis: " + data[y][0] + " € | " + data[y][1] + " | " + data[y][3] + ", " + data[y][2]);
    	}
    	System.out.println("\nDie Top 5 durchschnittlich günstigsten Tankstellen:");
    	
    	List<Map.Entry<String, Double>> cheapestStations = analysis.getAveragePricePerStation(30);
    	int count = 0;
    	for (Map.Entry<String, Double> entry : cheapestStations) {
    	    System.out.println((count+1) + ". " + entry.getKey() + " -> " + String.format("%.3f", entry.getValue()) + " €");
    	    count++;
    	    if (count >= 5) break;
    	}

    	System.out.println("\nDie Top 3 günstigsten Tankzeiten:");
    	
    	double[] avgPerHour = analysis.averagePriceForHoursLast30Days();
    	for (int k = 0; k < 3; k++) {

		    int bestHour = -1;
		    double bestPrice = Double.MAX_VALUE;

		    for (int i = 0; i < avgPerHour.length; i++) {

		        if (avgPerHour[i] == 0) continue;

		        if (avgPerHour[i] < bestPrice) {
		            bestPrice = avgPerHour[i];
		            bestHour = i;
		        }
		    }

		    if (bestHour != -1) {
		        System.out.println("Top " + (k+1) + " Tankzeit: " + bestHour + ":00 (" + String.format("%.3f", bestPrice) + " €)");
		        avgPerHour[bestHour] = Double.MAX_VALUE;
		    }
		}

    	System.out.println("\nWochentage & deren durchschnittlicher Tankpreis:");
    	
    	Map<DayOfWeek, Double> avgWeekdays = analysis.averagePricePerWeekdayLast28Days();
    	for (DayOfWeek day : DayOfWeek.values()) {
    	    System.out.println(day + " -> " + String.format("%.3f", avgWeekdays.get(day)) + " €");
    	}
    	
    	System.out.println("\n===================================\n");
    	
	}

	private static void analyseData(DataAnalysis analysis, String[][] data) {
    	 
    	double currentPrice = Double.parseDouble(data[0][0]);
    	
    	double avgLowest = analysis.getAverageLowestPrice();
		double avgAll = analysis.getAveragePrice(); 
		
		double lowestToday = analysis.getLowestPriceToday();
		double lowestWeek = analysis.getLowestPriceThisWeek();
		double lowestMonth = analysis.getLowestPriceThisMonth();
		
		double[] avgPerHour = analysis.averagePriceForHoursLast30Days();
    	
		System.out.println("Aktueller günstigster Preis: " + currentPrice + " €\n");
		System.out.println("Durchschnittlich günstigster Preis: " + String.format("%.3f", avgLowest) + " €");
		System.out.println("Durchschnittlich Preis: " + String.format("%.3f", avgAll) + " €\n");
		
		System.out.println("Lowest price today: " + lowestToday + " €");
		System.out.println("Lowest price this week: " + lowestWeek + " €");
		System.out.println("Lowest price this month: " + lowestMonth + " €\n");
		
		//Wie viel prozent ist der aktuelle spritpreis günstiger als der durchschnittliche günstigste
    	if(currentPrice < avgLowest) {
			double prozentSatz = (1 - currentPrice / avgLowest) * 100;
			System.out.println(String.format("%.3f", prozentSatz) + "% günstiger als durchschnittlicher günstigster Preis (" + String.format("%.3f", avgLowest) + ")");
		}
    	
    	//ist der aktuelle spritpreis <= dem tagestief ?
    	if(currentPrice <= lowestToday) {
    	
	    	//ist der aktuelle spritpreis <= dem wochen-tiefspreis ?
	    	if(currentPrice <= lowestWeek) {
	    	
		    	//ist der aktuelle spritpreis <= dem Monats-tiefspreis ?
		    	if(currentPrice <= lowestMonth) {
		    		double prozentSatz = (1 - currentPrice / lowestMonth) * 100;
					System.out.println(String.format("%.3f", prozentSatz) + "% günstiger als Monats-Tiefst Preis (" + String.format("%.3f", lowestMonth) + " €)");
		    	} else {
		    		double prozentSatz = (1 - currentPrice / lowestWeek) * 100;
					System.out.println(String.format("%.3f", prozentSatz) + "% günstiger als Wochen-Tiefst Preis (" + String.format("%.3f", lowestWeek) + " €)");
		    	}
	    	} else {
				double prozentSatz = (1 - currentPrice / lowestToday) * 100;
				System.out.println(String.format("%.3f", prozentSatz) + "% günstiger als Tages-Tiefst Preis (" + String.format("%.3f", lowestToday) + " €)");
	    	}
    	}
		
    	System.out.println();
    	
    	double avgChang = analysis.averagePriceChangeBetweenIntervals();
		String strAvgChangePercent = String.format("%.3f", avgChang);
		if(avgChang>0) {
			strAvgChangePercent = "+" + strAvgChangePercent;
			System.out.println("Average price change in the last hour: " + strAvgChangePercent + " Cent -> Preise steigend. Schnell tanken.\n");
		} else if (avgChang == 0) {
			System.out.println("Average price change in the last hour: " + strAvgChangePercent + " Cent -> Preise stabil.\n");
		} else {
			System.out.println("Average price change in the last hour: " + strAvgChangePercent + " Cent -> Preise fallend. Eventuell warten.\n");
		}
		
		for (int k = 0; k < 3; k++) {

		    int bestHour = -1;
		    double bestPrice = Double.MAX_VALUE;

		    for (int i = 0; i < avgPerHour.length; i++) {

		        if (avgPerHour[i] == 0) continue;

		        if (avgPerHour[i] < bestPrice) {
		            bestPrice = avgPerHour[i];
		            bestHour = i;
		        }
		    }

		    if (bestHour != -1) {
		        System.out.println("Top " + (k+1) + " Tankzeit: " + bestHour + ":00 (" + String.format("%.3f", bestPrice) + " €)");
		        avgPerHour[bestHour] = Double.MAX_VALUE;
		    }
		}
		
		System.out.println();
		
		double[] avgPriceEveryHour = analysis.averagePriceForHoursLast30Days();
		
		for (int i = 0; i < 24; i++) {
		    System.out.println(i + ":00 - " + String.format("%.3f", avgPriceEveryHour[i]) + " €");
		}
		
        System.out.println("===================================================");
    	
	}

	public static void printData(DataAnalysis analysis) {
		
    	double avgLowest = analysis.getAverageLowestPrice();
		double avgHighest = analysis.getAverageHighestPrice();
		double avgAll = analysis.getAveragePrice();

		System.out.println("Average lowest price: " + avgLowest);
		System.out.println("Average highest price: " + avgHighest);
		System.out.println("Average of all prices: " + avgAll);
		
		double lowestToday = analysis.getLowestPriceToday();
		double lowestWeek = analysis.getLowestPriceThisWeek();
		double lowestMonth = analysis.getLowestPriceThisMonth();

		System.out.println("Lowest price today: " + lowestToday);
		System.out.println("Lowest price this week: " + lowestWeek);
		System.out.println("Lowest price this month: " + lowestMonth);
		
		double avgChangePercent = analysis.averagePriceChangeBetweenIntervals();
		String strAvgChangePercent = String.format("%.2f", avgChangePercent);
		if(avgChangePercent>0) {
			strAvgChangePercent = "+" + strAvgChangePercent;
		}
		System.out.println("Average price change in the last hour: " + strAvgChangePercent + " Cent\n");
		
		// Alle historischen Daten
		double[] avgPerHour = analysis.averagePriceForHoursLast30Days();
		
		for (int i = 0; i < 24; i++) {
		    System.out.println(i + ":00 - " + String.format("%.3f", avgPerHour[i]) + " €");
		}
		
        System.out.println("===================================================");
    }

    public static void stop() {
        scheduler.shutdown();
    }
}