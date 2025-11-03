package com.back.dto;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class PaginationInfo {
    private String paramName;  // 예: "cpage"
    private int maxPage;       // 예: 5
}