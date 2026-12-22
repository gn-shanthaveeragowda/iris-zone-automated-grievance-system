package com.iriszone.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class WardOption {
    private Long id;
    private String wardNumber;
    private String wardName;
    private String councillorName;
}
