package schlauer_tanken;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

import jakarta.activation.DataHandler;
import jakarta.activation.FileDataSource;
import jakarta.mail.*;
import jakarta.mail.internet.*;

public class SendMail {

    private static final String BASE_PATH = AppValues.defaultPath;
    private static final DateTimeFormatter TIME_FORMAT =
            DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");

    // =========================
    // SMTP SESSION
    // =========================
    private Session createSession() {
        Properties props = new Properties();

        props.put("mail.smtp.host", "smtp.gmail.com");
        props.put("mail.smtp.port", "587");
        props.put("mail.smtp.auth", "true");
        props.put("mail.smtp.starttls.enable", "true");

        return Session.getInstance(props, new Authenticator() {
            protected PasswordAuthentication getPasswordAuthentication() {
                return new PasswordAuthentication(Main.username, Main.password);
            }
        });
    }

    // =========================
    // TEMPLATE LOADER
    // =========================
    private String loadTemplate(String fileName) throws IOException {
        Path path = Path.of(BASE_PATH + fileName);
        return Files.readString(path);
    }

    // =========================
    // PLACEHOLDER ENGINE
    // =========================
    private String applyPlaceholders(String template, Map<String, String> values) {
        String result = template;

        for (Map.Entry<String, String> entry : values.entrySet()) {
            result = result.replace("{{" + entry.getKey() + "}}", entry.getValue());
        }

        return result;
    }
    
    public void sendErrorMail(String errorText) {

        try {
            Session session = createSession();

            Message message = new MimeMessage(session);
            message.setFrom(new InternetAddress(Main.username));
            message.setRecipients(
                    Message.RecipientType.TO,
                    InternetAddress.parse(Main.adminMail)
            );

            message.setSubject("ERROR: Schlauer Tanken");
            
            message.setContent(errorText, "text/html; charset=utf-8");

            Transport.send(message);

            System.out.println("ERROR-Mail gesendet!");

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    // =========================
    // CORE SEND METHOD
    // =========================
    private void sendMail(
            String receiver,
            String subject,
            String templateFile,
            Map<String, String> placeholders,
            Map<String, String> inlineImages // cid -> filepath
    ) {

        try {
            Session session = createSession();

            Message message = new MimeMessage(session);
            message.setFrom(new InternetAddress(Main.username));
            message.setRecipients(
                    Message.RecipientType.TO,
                    InternetAddress.parse(receiver)
            );
            message.setSubject(subject);

            // TEMPLATE LADEN
            String html = loadTemplate(templateFile);

            // PLACEHOLDER ERSETZEN
            html = applyPlaceholders(html, placeholders);

            // HTML PART
            MimeBodyPart htmlPart = new MimeBodyPart();
            htmlPart.setContent(html, "text/html; charset=utf-8");

            Multipart multipart = new MimeMultipart("related");
            multipart.addBodyPart(htmlPart);

            // INLINE IMAGES
            if (inlineImages != null) {
                for (Map.Entry<String, String> entry : inlineImages.entrySet()) {

                    File file = new File(entry.getValue());
                    if (!file.exists()) continue;

                    MimeBodyPart imagePart = new MimeBodyPart();
                    FileDataSource fds = new FileDataSource(file);

                    imagePart.setDataHandler(new DataHandler(fds));
                    imagePart.setHeader("Content-ID", "<" + entry.getKey() + ">");
                    imagePart.setDisposition(MimeBodyPart.INLINE);

                    multipart.addBodyPart(imagePart);
                }
            }

            message.setContent(multipart);

            Transport.send(message);

            System.out.println("Mail gesendet an: " + receiver);

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    // =========================
    // BROADCAST (an alle User)
    // =========================
    private void sendToAll(
            String subject,
            String template,
            Map<String, String> placeholders,
            Map<String, String> images
    ) {
        for (String mail : AppValues.targetEmailAdresses) {
            sendMail(mail, subject, template, placeholders, images);
        }
    }

    // =========================================================
    // ==================== MAIL TYPEN ==========================
    // =========================================================

    public void sendHelpMail(String receiver) {

        Map<String, String> values = new HashMap<>();

        values.put("time", now());
        values.put("systemMail", Main.username);

        sendMail(
                receiver,
                "Hilfe & Befehle",
                ".help_msg.html",
                values,
                null
        );
    }

    public void sendAddAffirmation(String receiver) {

        Map<String, String> values = new HashMap<>();

        values.put("time", now());
        values.put("systemMail", Main.username); // WICHTIG für Button-Link

        sendMail(
                receiver,
                "Willkommen bei Schlauer Tanken",
                ".welcome_msg.html",
                values,
                null
        );
    }

    public void sendRemoveAffirmation(String receiver) {

        Map<String, String> values = new HashMap<>();
        values.put("time", now());
        values.put("systemMail", Main.username);

        sendMail(
                receiver,
                "Abmeldung erfolgreich",
                ".removed_msg.html",
                values,
                null
        );
    }

    public void sendSetAffirmation(String receiver, String fuelType) {

        Map<String, String> values = new HashMap<>();
        values.put("fuel", fuelType);
        values.put("time", now());
        values.put("systemMail", Main.username);

        sendMail(
                receiver,
                "Einstellungen aktualisiert",
                ".set_acc_msg.html",
                values,
                null
        );
    }

    // =========================
    // STATUS (VOLLE ANALYSE)
    // =========================
    public void sendStatusMail(String receiver, DataAnalysis analysis, String[][] data) {

        Map<String, String> values = new HashMap<>();

        values.put("avgPrice", format(analysis.getAveragePrice()));
        values.put("avgLow", format(analysis.getAverageLowestPrice()));
        values.put("avgHigh", format(analysis.getAverageHighestPrice()));
        values.put("time", now());

        values.put("todayLow", format(analysis.getLowestPriceToday()));
        values.put("weekLow", format(analysis.getLowestPriceThisWeek()));
        values.put("monthLow", format(analysis.getLowestPriceThisMonth()));

        double trend = analysis.averagePriceChangeBetweenIntervals();
        if(trend > 0) {
            values.put("trend", "+" + String.format("%.3f", trend));
        } else {
            values.put("trend", String.format("%.3f", trend));
        }

        String trendText = "";
        if (trend > 0) trendText = "Steigend -> schnell tanken!";
        else if (trend < 0) trendText = "Fallend -> warten lohnt sich";
        else trendText = "- Stabil";

        values.put("trendText", trendText);

        // =========================
        // BESTE TANKZEITEN
        // =========================
        double[] avgHours = analysis.averagePriceForHoursLast30Days();

        StringBuilder bestTimes = new StringBuilder();

        for (int k = 0; k < 3; k++) {
            int bestHour = -1;
            double bestPrice = Double.MAX_VALUE;

            for (int i = 0; i < avgHours.length; i++) {
                if (avgHours[i] == 0) continue;

                if (avgHours[i] < bestPrice) {
                    bestPrice = avgHours[i];
                    bestHour = i;
                }
            }

            if (bestHour != -1) {
                bestTimes.append("Top ").append(k + 1)
                        .append(": ").append(bestHour).append(":00 -> ")
                        .append(format(bestPrice)).append("\n");

                avgHours[bestHour] = Double.MAX_VALUE;
            }
        }

        values.put("bestTimes", bestTimes.toString());

        // =========================
        // ALLE STUNDEN
        // =========================
        double[] hoursFull = analysis.averagePriceForHoursLast30Days();
        StringBuilder hourTable = new StringBuilder();

        for (int i = 0; i < 24; i++) {
            hourTable.append(i).append(":00 -> ")
                    .append(format(hoursFull[i]))
                    .append("\n");
        }

        values.put("hourTable", hourTable.toString());

        // =========================
        // WOCHENTAGE
        // =========================
        Map<java.time.DayOfWeek, Double> weekdays = analysis.averagePricePerWeekdayLast28Days();

        StringBuilder weekdayTable = new StringBuilder();

        for (java.time.DayOfWeek d : java.time.DayOfWeek.values()) {
            weekdayTable.append(d)
                    .append(" -> ")
                    .append(format(weekdays.get(d)))
                    .append("\n");
        }

        values.put("weekdayTable", weekdayTable.toString());

        // =========================
        // TOP STATIONS
        // =========================
        List<Map.Entry<String, Double>> topStations = analysis.getAveragePricePerStation(30);

        StringBuilder topBuilder = new StringBuilder();
        for (int i = 0; i < topStations.size(); i++) {

            Map.Entry<String, Double> entry = topStations.get(i);

            String[] parts = entry.getKey().split("\\|");
            String loc = String.join(", ", parts[0], parts[2]);

            topBuilder.append(i + 1)
                    .append(". Ø ")
                    .append(format(entry.getValue()))
                    .append(" | ")
                    .append(loc)
                    .append("\n");
        }

        values.put("topStations", topBuilder.toString());

        // =========================
        // CURRENT PRICES
        // =========================
        StringBuilder currentBuilder = new StringBuilder();

        for (int i = 0; i < data.length; i++) {
            currentBuilder.append(i + 1)
                    .append(". ")
                    .append(data[i][0].replace(".", ","))
                    .append(" € | ")
                    .append(data[i][1])
                    .append(", ")
                    .append(data[i][3])
                    .append("\n");
        }

        values.put("currentPrices", currentBuilder.toString());
        values.put("systemMail", Main.username);

        // =========================
        // IMAGES (ALLE!)
        // =========================
        Map<String, String> images = new HashMap<>();

        images.put("heatmap", BASE_PATH + "graph-heatmap.png");
        images.put("today", BASE_PATH + "graph-today.png");
        images.put("yesterday", BASE_PATH + "graph-yesterday.png");
        images.put("ereyesterday", BASE_PATH + "graph-ereyesterday.png");
        images.put("weekly", BASE_PATH + "graph-weekly.png");
        images.put("monthly", BASE_PATH + "graph-monthly.png");
        images.put("avgTime", BASE_PATH + "graph-avgTimebased.png");
        images.put("avgWeekday", BASE_PATH + "graph-avgWeekday.png");
        images.put("prediction", BASE_PATH + "graph-prediction.png");

        sendMail(
                receiver,
                "Vollanalyse – Schlauer Tanken",
                ".status_msg.html",
                values,
                images
        );
    }

    // =========================
    // CURRENT (PUSH)
    // =========================
    public void sendCurrentMail(DataAnalysis analysis, String[][] data, String oneReceiver) {

        Map<String, String> values = new HashMap<>();
        
        int score = analysis.preisbewertung(analysis, analysis.getOptAverageNow(data));
        Map<String, String> dynamic = buildDynamicMailContent(score);
        values.putAll(dynamic);
        
        double trend = analysis.averagePriceChangeBetweenIntervals();

        String trendString = (trend > 0 ? "+" : "") + String.format("%.3f", trend);
        values.put("trend", trendString);

        String trendText;
        if (trend > 0) trendText = "Steigend -> eher jetzt tanken";
        else if (trend < 0) trendText = "Fallend -> evtl. warten";
        else trendText = "Stabil";

        values.put("trendText", trendText);
        
        values.put("avgPriceNow", format(analysis.getAveragePriceNow(data)));
        values.put("avgPrice", format(analysis.getAveragePrice()));
        values.put("time", now());
        values.put("systemMail", Main.username);
        
        List<Map.Entry<String, Double>> topStations = analysis.getAveragePricePerStation(30);

        StringBuilder topBuilder = new StringBuilder();
        for (int i = 0; i < Math.min(5, topStations.size()); i++) {

            Map.Entry<String, Double> entry = topStations.get(i);

            String[] parts = entry.getKey().split("\\|");
            String loc = String.join(", ", parts[0], parts[2]);

            topBuilder.append(i + 1)
                    .append(". Ø ")
                    .append(format(entry.getValue()))
                    .append(" | ")
                    .append(loc)
                    .append("\n");
        }

        values.put("topStations", topBuilder.toString());

        // =========================
        // CURRENT
        // =========================
        StringBuilder currentBuilder = new StringBuilder();

        for (int i = 0; i < data.length; i++) {
            currentBuilder.append(i + 1)
                    .append(". ")
                    .append(data[i][0].replace(".", ","))
                    .append(" € | ")
                    .append(data[i][1])
                    .append(", ")
                    .append(data[i][3])
                    .append("\n");
        }

        values.put("currentPrices", currentBuilder.toString());
        
        Map<String, String> images = new HashMap<>();
        images.put("heatmap", BASE_PATH + "graph-heatmap.png");
        images.put("today", BASE_PATH + "graph-today.png");
        images.put("prediction", BASE_PATH + "graph-prediction.png");
        
        String subject = dynamic.get("headline");
        
        if(oneReceiver == null) {
        	
        	sendToAll(
                    subject,
                    ".report_msg.html",
                    values,
                    images
            );
        	
        } else {
        	
        	sendMail(
        			oneReceiver,
        			subject,
                    ".report_msg.html",
                    values,
                    images
            );
        	
        }
        
    }
    
    private Map<String, String> buildDynamicMailContent(int score) {
    	
        Map<String, String> map = new HashMap<>();

        String headerColor1, headerColor2, headline, subline;
        String scoreColor, scoreGlow, scoreText;

        if (score >= 70) {
            headerColor1 = "#10b981";
            headerColor2 = "#065f46";
            headline = "Sehr gute Sprit-Preise!";
            subline = "Jetzt ist ein idealer Zeitpunkt zum Tanken";

            scoreColor = "#10b981";
            scoreGlow = "rgba(16,185,129,0.6)";
            scoreText = "Sehr günstig – klare Empfehlung!";
        }
        else if (score >= 40) {
            headerColor1 = "#f59e0b";
            headerColor2 = "#92400e";
            headline = "Durchschnittliche Sprit-Preise";
            subline = "Tanken ist okay – aber nicht optimal";

            scoreColor = "#f59e0b";
            scoreGlow = "rgba(245,158,11,0.6)";
            scoreText = "Mittelfeld – beobachten oder bald tanken";
        }
        else {
            headerColor1 = "#ef4444";
            headerColor2 = "#7f1d1d";
            headline = "Hohe Sprit-Preise!";
            subline = "Wenn möglich lieber warten";

            scoreColor = "#ef4444";
            scoreGlow = "rgba(239,68,68,0.6)";
            scoreText = "Zu teuer – besser später tanken";
        }

        map.put("score", String.valueOf(score));
        map.put("scoreText", scoreText);

        map.put("headerColor1", headerColor1);
        map.put("headerColor2", headerColor2);
        map.put("headline", headline);
        map.put("subline", subline);

        map.put("scoreColor", scoreColor);
        map.put("scoreGlow", scoreGlow);

        return map;
    }

    // =========================
    // VORHERSAGE
    // =========================
    public void sendVorhersageMail(String receiver, DataAnalysis analysis) {

        Map<String, String> values = new HashMap<>();
        values.put("time", now());
        values.put("systemMail", Main.username); // wichtig für Buttons

        Map<String, String> images = new HashMap<>();
        images.put("prediction", BASE_PATH + "graph-prediction.png");
        
        sendMail(
                receiver,
                "24h Preisvorhersage",
                ".vorhersage_msg.html", // RICHTIGES TEMPLATE
                values,
                images
        );
    }

    // =========================
    // HELPERS
    // =========================
    private String now() {
        return LocalDateTime.now().format(TIME_FORMAT);
    }

    private String format(double val) {
        return String.format("%.3f €", val);
    }
}