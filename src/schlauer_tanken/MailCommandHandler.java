package schlauer_tanken;

import java.util.HashMap;
import java.util.Map;

public class MailCommandHandler {

    private static SendMail mailService = new SendMail();

    // Nutzer -> Sprittyp
    public static Map<String, String> userFuelType = new HashMap<>();

    // =========================
    // ENTRY POINT
    // =========================
    public static void handle(String from, String subject, String content) {

        String cleanMail = extractMail(from);
        String cmd = (subject + " " + content).toLowerCase();

        System.out.println("COMMAND erkannt von " + cleanMail + ": " + cmd);

        try {

            // =========================
            // ADD
            // =========================
            if (cmd.contains("add")) {

                if (!AppValues.targetEmailAdresses.contains(cleanMail)) {
                    AppValues.targetEmailAdresses.add(cleanMail);
                    userFuelType.put(cleanMail, "E5");

                    mailService.sendAddAffirmation(cleanMail);
                }

                return;
            }

            // =========================
            // REMOVE
            // =========================
            if (cmd.contains("remove")) {

                AppValues.targetEmailAdresses.remove(cleanMail);
                userFuelType.remove(cleanMail);

                mailService.sendRemoveAffirmation(cleanMail);
                return;
            }

            // =========================
            // HELP
            // =========================
            if (cmd.contains("help")) {
                mailService.sendHelpMail(cleanMail);
                return;
            }

            // =========================
            // STATUS (VOLLANALYSE)
            // =========================
            if (cmd.contains("status")) {

                DataAnalysis analysis = new DataAnalysis();
                String[][] data = new WebsiteReader().filterData();

                mailService.sendStatusMail(cleanMail, analysis, data);
                return;
            }

            // =========================
            // CURRENT (JETZT)
            // =========================
            if (cmd.contains("current") || cmd.contains("jetzt")) {

                DataAnalysis analysis = new DataAnalysis();
                String[][] data = new WebsiteReader().filterData();

                mailService.sendCurrentMail(analysis, data, cleanMail);
                return;
            }

            // =========================
            // VORHERSAGE
            // =========================
            if (cmd.contains("vorhersage") || cmd.contains("forecast")) {

                DataAnalysis analysis = new DataAnalysis();

                mailService.sendVorhersageMail(cleanMail, analysis);
                return;
            }

            // =========================
            // SET FUEL
            // =========================
            if (cmd.contains("set")) {

                if (cmd.contains("diesel")) {
                    userFuelType.put(cleanMail, "Diesel");
                    mailService.sendSetAffirmation(cleanMail, "Diesel");
                }
                else if (cmd.contains("e5")) {
                    userFuelType.put(cleanMail, "E5");
                    mailService.sendSetAffirmation(cleanMail, "E5");
                }
                else if (cmd.contains("e10")) {
                    userFuelType.put(cleanMail, "E10");
                    mailService.sendSetAffirmation(cleanMail, "E10");
                }

                return;
            }

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    // =========================
    // CLEAN MAIL
    // =========================
    private static String extractMail(String raw) {

        if (raw.contains("<") && raw.contains(">")) {
            return raw.substring(raw.indexOf("<") + 1, raw.indexOf(">"));
        }

        return raw.trim();
    }
}