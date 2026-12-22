package com.iriszone.entity;
import jakarta.persistence.*; import lombok.*; import java.time.*;
@Entity @Getter @Setter @NoArgsConstructor
public class Councillor { @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id; @Column(nullable=false) private String name; @Column(unique=true,nullable=false) private String email; private String phone; @Column(nullable=false) private String password; private boolean active=true; @OneToOne private Ward ward; private LocalDateTime createdAt; @PrePersist void create(){createdAt=LocalDateTime.now();} }
