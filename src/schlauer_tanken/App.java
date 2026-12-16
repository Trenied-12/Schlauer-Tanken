package schlauer_tanken;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class App { 
	
	Path saveFile = Paths.get("C:\\ProgramData\\Schlauer Tanken\\log.txt");
	
	public void buildStructure() {
		
		Path folderPath = Paths.get("C:\\ProgramData\\Schlauer Tanken");

        try {
            Files.createDirectories(folderPath); 
        } catch (IOException e) {
            e.printStackTrace();
        }

        try {
            if (!Files.exists(saveFile)) {
                Files.createFile(saveFile);
                System.out.println("Datei erstellt: " + saveFile);
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
	}
	
	public String getDataAndTime() {

		LocalDateTime now = LocalDateTime.now();
		DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd.MM.yyyy|HH:mm|");
		String output = now.format(formatter);

		return output;
		
	}
	
	public void saveData(String[][] data) {
		
		buildStructure();
		
		try (BufferedWriter writer = Files.newBufferedWriter(saveFile, StandardOpenOption.CREATE, StandardOpenOption.APPEND)) {
			
			writer.write("#" + getDataAndTime() + data.length);
		    writer.newLine();
			
			for (int i = 0; i < data.length; i++) {

			    for (int k = 0; k < data[i].length; k++) {

			        writer.write(data[i][k]);

			        if (k < data[i].length - 1) {
			            writer.write("|");
			        }
			    }
			    writer.newLine();
			}
			
		} catch (IOException e) {
		    e.printStackTrace();
		}
		
	}
	
	public void startUpdate() {
		Update.start();
	}
	
	public void stopUpdate() {
        Update.stop();
    }

}