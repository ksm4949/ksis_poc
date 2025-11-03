package com.back.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@AllArgsConstructor
public class CrawlResult {
    private String title;
    private String date;
    private String content;
    private String link;
}