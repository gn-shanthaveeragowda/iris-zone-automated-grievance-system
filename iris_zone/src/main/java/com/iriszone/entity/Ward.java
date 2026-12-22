package com.iriszone.entity;
import jakarta.persistence.*; import jakarta.validation.constraints.*; import lombok.*;
@Entity @Getter @Setter @NoArgsConstructor
public class Ward { @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id; @Column(unique=true,nullable=false) @NotBlank private String wardNumber; @NotBlank private String wardName; @NotNull private Double latitude; @NotNull private Double longitude; }
