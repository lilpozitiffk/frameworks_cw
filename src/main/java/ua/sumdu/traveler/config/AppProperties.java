package ua.sumdu.traveler.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app")
public record AppProperties(String timeZone, Account admin, Account demoUser, boolean demoData) {
    public record Account(String username, String password) {
    }
}
