package com.back.dto;

import lombok.Getter;
import lombok.Setter;
import java.util.List;

@Getter
@Setter
public class ExtractRequest {
    private String url;
    private List<Field> fields;

    @Getter
    @Setter
    public static class Field {
        private String name;      // 예: 제목, 본문, 날짜
        private String selector;  // 예: #sns_bbs_title, .view-body 등
    }
}