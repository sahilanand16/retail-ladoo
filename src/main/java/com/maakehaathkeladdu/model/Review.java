package com.maakehaathkeladdu.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Entity
@Table(indexes = @Index(columnList = "productId"))
@Getter
@Setter
@NoArgsConstructor
public class Review {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long productId;

    @Column(nullable = false, length = 80)
    private String author;

    private int rating;

    @Column(length = 500)
    private String comment;

    private Instant createdAt = Instant.now();
}
