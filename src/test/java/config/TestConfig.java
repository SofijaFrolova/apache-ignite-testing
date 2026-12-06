package config;

import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;
import java.util.Properties;
import java.util.Set;
import java.util.stream.Collectors;

public final class TestConfig {

    private static final Properties PROPERTIES = loadProperties();

    private TestConfig() {
    }

    private static Properties loadProperties() {
        Properties properties = new Properties();

        try (InputStream input = TestConfig.class.getClassLoader().getResourceAsStream("test.properties")) {
            if (input == null) {
                throw new IllegalStateException("test.properties not found");
            }

            properties.load(input);
            return properties;
        } catch (IOException e) {
            throw new IllegalStateException("Failed to load test configuration", e);
        }
    }

    public static String getString(String key) {
        String value = System.getProperty(key, PROPERTIES.getProperty(key));

        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Missing configuration property: " + key);
        }

        return value.trim();
    }

    public static int getInt(String key) {
        return Integer.parseInt(getString(key));
    }

    public static long getLong(String key) {
        return Long.parseLong(getString(key));
    }

    public static String[] getArray(String key) {
        return Arrays.stream(getString(key).split(","))
                .map(String::trim)
                .toArray(String[]::new);
    }

    public static Set<String> getSet(String key) {
        return Arrays.stream(getArray(key))
                .collect(Collectors.toUnmodifiableSet());
    }
}