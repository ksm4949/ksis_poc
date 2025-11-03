package com.back.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;
import java.util.List;

@Getter
@Setter
@AllArgsConstructor
public class FieldCandidateResponse {
    private String repeatSelector;
    private List<String> fieldCandidates;
}