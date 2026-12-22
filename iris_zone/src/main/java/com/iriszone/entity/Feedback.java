package com.iriszone.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Getter
@Setter
@NoArgsConstructor
public class Feedback {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String citizenName;
    private String contactInfo;

    @Column(nullable = false)
    private String category;

    private String complaintId;

    @Column(nullable = false)
    private int rating;

    @Column(nullable = false, length = 3000)
    private String comments;

    @Column(nullable = false)
    private boolean reviewed;

    private LocalDateTime createdAt;

    @PrePersist
    void create() {
        createdAt = LocalDateTime.now();
    }
}
