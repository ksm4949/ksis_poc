package com.back.dto;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CrawlRequest {
    private String url;
    private String postAreaSelector;
    private PaginationInfo pagination;  // 추가
}