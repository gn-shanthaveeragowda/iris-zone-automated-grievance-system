package com.iriszone.entity;
import jakarta.persistence.*; import lombok.*; import java.time.*;
@Entity @Getter @Setter @NoArgsConstructor
public class ComplaintStatusHistory { @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id; @ManyToOne(optional=false) private Complaint complaint; @Enumerated(EnumType.STRING) private ComplaintStatus oldStatus; @Enumerated(EnumType.STRING) private ComplaintStatus newStatus; @Column(length=1000) private String remarks; private LocalDateTime changedAt; @PrePersist void create(){changedAt=LocalDateTime.now();} }
