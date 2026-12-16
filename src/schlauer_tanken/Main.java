package schlauer_tanken;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

public class Main {

	// Zugangsdaten und Empfaenger stehen nicht im Code, sondern in
	// C:\ProgramData\Schlauer Tanken\config.properties (Vorlage: config.example.properties).
	public static String username;
	public static String password;
	public static String adminMail;

	public static boolean saveData = true;
	public static boolean saveGraphs = true;
	public static boolean analyseData = true;
	public static boolean sendMails = true;

	public static boolean showProramStatus = true;

	public static boolean errorMailSend = false;

	public static void main(String[] args) {

		loadConfig();

		App application = new App();
		application.buildStructure();
		application.startUpdate();

		new Thread(() -> {
		    try {
		        new ReceiveMail().startListening();
		    } catch (Exception e) {
		        e.printStackTrace();
		    }
		}).start();

	}

	private static void loadConfig() {

		Path configFile = Path.of(AppValues.defaultPath, "config.properties");
		Properties config = new Properties();

		try (InputStream in = Files.newInputStream(configFile)) {
			config.load(in);
		} catch (IOException e) {
			System.err.println("Konfigurationsdatei nicht gefunden: " + configFile);
			System.err.println("Vorlage: config.example.properties");
			System.exit(1);
		}

		username = config.getProperty("mail.username");
		password = config.getProperty("mail.password");
		adminMail = config.getProperty("mail.admin", username);

		for (String mail : config.getProperty("mail.recipients", "").split(",")) {
			if (!mail.isBlank()) {
				AppValues.targetEmailAdresses.add(mail.trim());
			}
		}

	}
}
