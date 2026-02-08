package utils;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

/**
 * Configuration file reading utility class
 * This class is used to read configuration items from config.properties file
 */
public class configReader {
    private static final Properties props = new Properties();

    // Static block, loads the configuration file when the project starts
    static {
        try (InputStream input = configReader.class.getClassLoader().getResourceAsStream("config.properties")) {
            if (input == null) {
                throw new RuntimeException("Configuration file config.properties not found");
            }
            props.load(input);
        } catch (IOException e) {
            throw new RuntimeException("Failed to load configuration file", e);
        }
    }

    /**
     * Get string type configuration item
     * @param key Configuration item key name
     * @return Configuration item value
     */
    public static String getString(String key) {
        String value = props.getProperty(key);
        if (value == null || value.trim().isEmpty()) {
            throw new RuntimeException("Configuration item " + key + " does not exist or the value is empty");
        }
        return value.trim();
    }

    /**
     * Get integer type configuration item
     * @param key Configuration item key name
     * @return Configuration item value
     */
    public static int getInt(String key) {
        String value = getString(key);
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            throw new RuntimeException("The value " + value + " of configuration item " + key + " is not a valid integer", e);
        }
    }
}