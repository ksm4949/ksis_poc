package com.back.dto;

import lombok.Getter;
import lombok.Setter;
import java.util.Map;

@Getter
@Setter
public class CrawlMappingRequest {
    private String url;
    private String repeatSelector; // 반복되는 게시물 단위
    private Map<String, String> fields; // 예: { "title": ".title", "date": ".date" }

    private PaginationInfo pagination;  // 추가
}