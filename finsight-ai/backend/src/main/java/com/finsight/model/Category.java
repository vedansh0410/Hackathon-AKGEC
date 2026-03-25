package com.finsight.model;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "categories")
@Data @NoArgsConstructor @AllArgsConstructor @Builder
public class Category {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 50)
    private String name;

    private String description;

    @Column(length = 50)
    private String icon;

    // Predefined categories
    public static final String FOOD        = "Food";
    public static final String TRAVEL      = "Travel";
    public static final String SHOPPING    = "Shopping";
    public static final String UTILITIES   = "Utilities";
    public static final String HEALTHCARE  = "Healthcare";
    public static final String ENTERTAINMENT = "Entertainment";
    public static final String EDUCATION   = "Education";
    public static final String OTHER       = "Other";
}
