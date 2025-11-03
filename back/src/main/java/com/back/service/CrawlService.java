package com.back.service;

import com.back.dto.*;
import org.openqa.selenium.*;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.springframework.stereotype.Service;
import java.util.*;
import java.util.concurrent.TimeUnit;

@Service
public class CrawlService {

    private WebDriver initDriver() {
        ChromeOptions options = new ChromeOptions();
        options.addArguments("--headless=new");
        options.addArguments("--disable-gpu");
        options.addArguments("--no-sandbox");
        WebDriver driver = new ChromeDriver(options);
        driver.manage().timeouts().implicitlyWait(5, TimeUnit.SECONDS);
        return driver;
    }

    // ① 게시물 영역 분석
    public FieldCandidateResponse analyze(String url, String postAreaSelector) {
        WebDriver driver = initDriver();
        List<String> fieldCandidates = new ArrayList<>();
        String repeatSelector = "";

        try {
            driver.get(url);
            WebElement area = driver.findElement(By.cssSelector(postAreaSelector));

            // 자식 구조 탐색
            List<WebElement> children = area.findElements(By.xpath("./*"));
            Map<String, Integer> patternCount = new HashMap<>();

            for (WebElement child : children) {
                String tag = child.getTagName() + "." + child.getAttribute("class");
                patternCount.put(tag, patternCount.getOrDefault(tag, 0) + 1);
            }

            // 가장 많이 반복된 구조를 반복요소로 지정
            repeatSelector = patternCount.entrySet().stream()
                    .max(Map.Entry.comparingByValue())
                    .map(Map.Entry::getKey)
                    .orElse("");

            // 반복요소 내부의 필드 후보 탐색
            if (!repeatSelector.isEmpty()) {
                List<WebElement> firstItem = area.findElements(By.cssSelector(repeatSelector));
                if (!firstItem.isEmpty()) {
                    List<WebElement> innerElements = firstItem.get(0).findElements(By.xpath(".//*"));
                    for (WebElement el : innerElements) {
                        String cls = el.getAttribute("class");
                        if (cls != null && !cls.isEmpty()) {
                            fieldCandidates.add("." + cls);
                        } else {
                            fieldCandidates.add(el.getTagName());
                        }
                    }
                }
            }

        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            driver.quit();
        }

        return new FieldCandidateResponse(repeatSelector, fieldCandidates);
    }

    // ② 매핑된 필드 기반으로 데이터 추출
    public List<CrawlResult> extract(CrawlMappingRequest request) {
        WebDriver driver = initDriver();
        List<CrawlResult> results = new ArrayList<>();

        try {
            // 그냥 추출
//            driver.get(request.getUrl());
//            List<WebElement> items = driver.findElements(By.cssSelector(request.getRepeatSelector()));
//
//            for (WebElement item : items) {
//                String title = safeText(item, request.getFields().get("title"));
//                String date = safeText(item, request.getFields().get("date"));
//                String content = safeText(item, request.getFields().get("content"));
//                String link = safeAttr(item, request.getFields().get("link"), "href");
//                results.add(new CrawlResult(title, date, content, link));
//            }

            // 페이지네이션 추가
            String baseUrl = request.getUrl();
            PaginationInfo pagination = request.getPagination();

            int maxPage = (pagination != null) ? pagination.getMaxPage() : 1;
            String pageParam = (pagination != null) ? pagination.getParamName() : "";

            for (int page = 1; page <= maxPage; page++) {
                String pageUrl = baseUrl;

                // 페이지 파라미터가 있으면 URL 교체 또는 추가
                if (pageParam != null && !pageParam.isEmpty()) {
                    if (pageUrl.contains(pageParam + "=")) {
                        pageUrl = pageUrl.replaceAll(pageParam + "=\\d+", pageParam + "=" + page);
                    } else if (pageUrl.contains("?")) {
                        pageUrl += "&" + pageParam + "=" + page;
                    } else {
                        pageUrl += "?" + pageParam + "=" + page;
                    }
                }

                driver.get(pageUrl);
                List<WebElement> items = driver.findElements(By.cssSelector(request.getRepeatSelector()));

                for (WebElement item : items) {
                    String title = safeText(item, request.getFields().get("title"));
                    String date = safeText(item, request.getFields().get("date"));
                    String content = safeText(item, request.getFields().get("content"));
                    String link = safeAttr(item, request.getFields().get("link"), "href");

                    results.add(new CrawlResult(title, date, content, link));
                }
            }

        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            driver.quit();
        }

        return results;
    }

    private String safeText(WebElement parent, String selector) {
        try {
            return parent.findElement(By.cssSelector(selector)).getText();
        } catch (Exception e) {
            return "";
        }
    }

    private String safeAttr(WebElement parent, String selector, String attr) {
        try {
            return parent.findElement(By.cssSelector(selector)).getAttribute(attr);
        } catch (Exception e) {
            return "";
        }
    }
}