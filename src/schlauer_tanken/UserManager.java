package schlauer_tanken;

import java.util.HashMap;
import java.util.Map;

public class UserManager {

    // email -> fuel type
    private static Map<String, String> users = new HashMap<>();

    // =========================
    // ADD USER
    // =========================
    public static void addUser(String mail) {

        if (!users.containsKey(mail)) {
            users.put(mail, "E5"); // default
            AppValues.targetEmailAdresses.add(mail);
        }

        System.out.println("User hinzugefügt: " + mail);
    }

    // =========================
    // REMOVE USER
    // =========================
    public static void removeUser(String mail) {

        users.remove(mail);
        AppValues.targetEmailAdresses.remove(mail);

        System.out.println("User entfernt: " + mail);
    }

    // =========================
    // SET FUEL TYPE
    // =========================
    public static void setFuelType(String mail, String type) {

        if (users.containsKey(mail)) {
            users.put(mail, type);
        }
    }

    public static String getFuelType(String mail) {
        return users.getOrDefault(mail, "E5");
    }

    public static Map<String, String> getAllUsers() {
        return users;
    }
}