package ua.sumdu.traveler.web.form;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.format.annotation.DateTimeFormat;
import ua.sumdu.traveler.service.model.LocationCommand;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class LocationForm {
    @NotBlank(message = "Вкажіть назву локації")
    @Size(max = 200, message = "Назва не довша за 200 символів")
    private String name;

    @Size(max = 500, message = "Адреса не довша за 500 символів")
    private String address;

    @DecimalMin(value = "-90", message = "Широта від -90 до 90")
    @DecimalMax(value = "90", message = "Широта від -90 до 90")
    @Digits(integer = 2, fraction = 6, message = "Широта: до 6 знаків після коми")
    private BigDecimal latitude;

    @DecimalMin(value = "-180", message = "Довгота від -180 до 180")
    @DecimalMax(value = "180", message = "Довгота від -180 до 180")
    @Digits(integer = 3, fraction = 6, message = "Довгота: до 6 знаків після коми")
    private BigDecimal longitude;

    @DateTimeFormat(pattern = "yyyy-MM-dd'T'HH:mm")
    private LocalDateTime arrival;

    @DateTimeFormat(pattern = "yyyy-MM-dd'T'HH:mm")
    private LocalDateTime departure;

    @DecimalMin(value = "0.00", message = "Витрати не можуть бути від'ємними")
    @Digits(integer = 8, fraction = 2, message = "Витрати: до 8 цифр і 2 знаки після коми")
    private BigDecimal budget;

    @Size(max = 2000, message = "Нотатки не довші за 2000 символів")
    private String notes;

    private Integer version;

    public LocationCommand toCommand() {
        return new LocationCommand(name, address, latitude, longitude, arrival, departure, budget, notes);
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = address;
    }

    public BigDecimal getLatitude() {
        return latitude;
    }

    public void setLatitude(BigDecimal latitude) {
        this.latitude = latitude;
    }

    public BigDecimal getLongitude() {
        return longitude;
    }

    public void setLongitude(BigDecimal longitude) {
        this.longitude = longitude;
    }

    public LocalDateTime getArrival() {
        return arrival;
    }

    public void setArrival(LocalDateTime arrival) {
        this.arrival = arrival;
    }

    public LocalDateTime getDeparture() {
        return departure;
    }

    public void setDeparture(LocalDateTime departure) {
        this.departure = departure;
    }

    public BigDecimal getBudget() {
        return budget;
    }

    public void setBudget(BigDecimal budget) {
        this.budget = budget;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    public Integer getVersion() {
        return version;
    }

    public void setVersion(Integer version) {
        this.version = version;
    }
}
