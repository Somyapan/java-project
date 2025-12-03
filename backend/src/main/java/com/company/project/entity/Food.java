package com.company.project.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import com.fasterxml.jackson.annotation.JsonIgnore;

import java.time.LocalDateTime;
import java.util.Objects;

@Entity
@Table(
    name = "foods",
    indexes = {
        @Index(name = "idx_food_city", columnList = "city"),
        @Index(name = "idx_food_country", columnList = "country"),
        @Index(name = "idx_food_submittedAt", columnList = "submittedAt"),
        @Index(name = "idx_food_coordinates", columnList = "latitude, longitude")
    }
)
public class Food {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank
    @Size(max = 100)
    @Column(nullable = false, length = 100)
    private String name;

    @Min(0)
    @Column
    private Double price;

    @Size(max = 50)
    @Column(length = 50)
    private String city;

    @Size(max = 50)
    @Column(length = 50)
    private String state;

    @Size(max = 50)
    @Column(length = 50)
    private String country;

    // === Geolocation Fields ===
    @DecimalMin("-90.0")
    @DecimalMax("90.0")
    @Column
    private Double latitude;

    @DecimalMin("-180.0")
    @DecimalMax("180.0")
    @Column
    private Double longitude;

    @Size(max = 255)
    @Column(length = 255)
    private String street; // Full street address from Google Maps

    @Min(0)
    @Column(nullable = false)
    private int likes = 0;

    @Column(nullable = false, updatable = false)
    private LocalDateTime submittedAt = LocalDateTime.now();

    @JsonIgnore
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User submittedBy;

    public Food() {}

    public Food(String name, Double price, String city, String state, String country, User submittedBy) {
        this.name = name;
        this.price = price;
        this.city = city;
        this.state = state;
        this.country = country;
        this.submittedBy = submittedBy;
        this.submittedAt = LocalDateTime.now();
        this.likes = 0;
    }

    // === Getters & Setters ===
    public Long getId() { return id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public Double getPrice() { return price; }
    public void setPrice(Double price) { this.price = price; }

    public String getCity() { return city; }
    public void setCity(String city) { this.city = city; }

    public String getState() { return state; }
    public void setState(String state) { this.state = state; }

    public String getCountry() { return country; }
    public void setCountry(String country) { this.country = country; }

    public int getLikes() { return likes; }
    public void setLikes(int likes) { this.likes = likes; }
    public void addLike() { this.likes++; }

    public LocalDateTime getSubmittedAt() { return submittedAt; }
    public void setSubmittedAt(LocalDateTime submittedAt) { this.submittedAt = submittedAt; }

    public User getSubmittedBy() { return submittedBy; }
    public void setSubmittedBy(User submittedBy) { this.submittedBy = submittedBy; }

    public Double getLatitude() { return latitude; }
    public void setLatitude(Double latitude) { this.latitude = latitude; }

    public Double getLongitude() { return longitude; }
    public void setLongitude(Double longitude) { this.longitude = longitude; }

    public String getStreet() { return street; }
    public void setStreet(String street) { this.street = street; }

    // === Business Logic ===
    public boolean hasLocation() {
        return latitude != null && longitude != null;
    }

    public String getLocationString() {
        if (!hasLocation()) return "No location";
        return String.format("%.6f, %.6f", latitude, longitude);
    }

    // === Equality & HashCode ===
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Food)) return false;
        Food other = (Food) o;
        return id != null && id.equals(other.id);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(id);
    }
}
