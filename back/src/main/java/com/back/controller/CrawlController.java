package com.back.controller;

import com.back.dto.*;
import com.back.service.CrawlService;
import lombok.RequiredArgsConstructor;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.springframework.web.bind.annotation.*;

import java.time.Duration;
import java.util.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/crawl")
@CrossOrigin(origins = "*")
public class CrawlController {

    private final CrawlService crawlService;

    /** 공통 WebDriver 생성 */
    private WebDriver createDriver() {
        ChromeOptions options = new ChromeOptions();
        options.addArguments("--headless=new"); // 창 안 띄우기
        options.addArguments("--no-sandbox");
        options.addArguments("--disable-dev-shm-usage");
        options.addArguments("--disable-gpu");
        options.addArguments("--window-size=1920,1080");
        options.addArguments("--remote-allow-origins=*");

        WebDriver driver = new ChromeDriver(options);
        driver.manage().timeouts().implicitlyWait(Duration.ofSeconds(5));
        return driver;
    }

    // ① 영역 분석 (유사 패턴 + 필드 후보 찾기)
    @PostMapping("/analyze")
    public FieldCandidateResponse analyze(@RequestBody CrawlRequest request) {
        return crawlService.analyze(request.getUrl(), request.getPostAreaSelector());
    }

    // ② 사용자 매핑 기반으로 데이터 추출
//    @PostMapping("/extract")
//    public List<CrawlResult> extract(@RequestBody CrawlMappingRequest request) {
//        return crawlService.extract(request);
//    }

    // ③ 게시물 영역에서 상세 링크만 추출
    @PostMapping("/extract-links")
    public List<String> extractLinks(@RequestBody Map<String, String> params) {
        String url = params.get("url");
        String postAreaSelector = params.get("postAreaSelector");
        String linkSelector = params.get("linkSelector");

        WebDriver driver = new ChromeDriver();
        List<String> links = new ArrayList<>();
        try {
            driver.get(url);
            WebElement postArea = driver.findElement(By.cssSelector(postAreaSelector));
            List<WebElement> linkElements = postArea.findElements(By.cssSelector(linkSelector));
            for (WebElement linkElement : linkElements) {
                String href = linkElement.getAttribute("href");
                if (href != null && !href.isEmpty()) {
                    links.add(href);
                }
            }
        } finally {
            driver.quit();
        }
        return links;
    }

    // ④ 상세페이지의 첫 링크에서 필드 후보 추출 + id까지 포함
    @PostMapping("/analyze-detail")
    public Map<String, List<String>> analyzeDetail(@RequestBody Map<String, String> params) {
        String detailUrl = params.get("url");

        WebDriver driver = new ChromeDriver();
        Map<String, List<String>> candidates = new HashMap<>();
        try {
            driver.get(detailUrl);

            List<String> fieldCandidates = new ArrayList<>();
            List<WebElement> elements = driver.findElements(By.cssSelector("h1, h2, h3, div, p"));

            Set<String> seen = new HashSet<>();
            for (WebElement el : elements) {
                String id = el.getAttribute("id");
                if (id != null && !id.isEmpty()) {
                    String selector = "#" + id.trim();
                    if (!seen.contains(selector)) {
                        fieldCandidates.add(selector);
                        seen.add(selector);
                    }
                }

                String className = el.getAttribute("class");
                if (className != null && !className.isEmpty()) {
                    // 클래스가 여러 개일 수 있으니 공백은 점(.)으로 변경
                    String selector = "." + className.trim().replace(" ", ".");
                    if (!seen.contains(selector)) {
                        fieldCandidates.add(selector);
                        seen.add(selector);
                    }
                }
            }
            candidates.put("fieldCandidates", fieldCandidates);
        } finally {
            driver.quit();
        }
        return candidates;
    }

    // ⑤ 상세페이지 링크들 돌면서 데이터 추출
    @PostMapping("/extract-detail")
    public List<Map<String, String>> extractDetail(@RequestBody Map<String, Object> params) {
        List<String> urls = (List<String>) params.get("urls");
        Map<String, String> fields = (Map<String, String>) params.get("fields");

        WebDriver driver = new ChromeDriver();
        List<Map<String, String>> results = new ArrayList<>();
        try {
            for (String url : urls) {
                driver.get(url);

                WebDriverWait wait = new WebDriverWait(driver, Duration.ofSeconds(10));

                Map<String, String> data = new HashMap<>();
                for (String key : fields.keySet()) {
                    String selector = fields.get(key);
                    try {
//                        WebElement el = driver.findElement(By.cssSelector(selector));
//                        data.put(key, el.getText());

                        WebElement el = wait.until(ExpectedConditions.visibilityOfElementLocated(By.cssSelector(selector)));
                        String text = el.getText();
                        if (text == null || text.isEmpty()) {
                            text = el.getAttribute("textContent");
                        }
                        data.put(key, text.trim());
                    } catch (Exception e) {
                        data.put(key, "");
                    }
                }
                results.add(data);
            }
        } finally {
            driver.quit();
        }
        return results;
    }

    @PostMapping("/extract-links-paging")
    public List<String> extractLinksPaging(@RequestBody Map<String, Object> params) {
        String baseUrl = (String) params.get("baseUrl"); // 예: "https://.../list?page={page}"
        String postAreaSelector = (String) params.get("postAreaSelector");
        String linkSelector = (String) params.get("linkSelector");
        Integer maxPage = (Integer) params.getOrDefault("maxPage", 1);

        WebDriver driver = new ChromeDriver();
        List<String> allLinks = new ArrayList<>();
        try {
            for (int page = 1; page <= maxPage; page++) {
                String pageUrl = baseUrl.replace("{page}", String.valueOf(page));
                driver.get(pageUrl);

                WebElement postArea = driver.findElement(By.cssSelector(postAreaSelector));
                List<WebElement> linkElements = postArea.findElements(By.cssSelector(linkSelector));
                for (WebElement linkElement : linkElements) {
                    String href = linkElement.getAttribute("href");
                    if (href != null && !href.isEmpty()) {
                        allLinks.add(href);
                    }
                }
            }
        } finally {
            driver.quit();
        }
        return allLinks;
    }

    // ⑥ 필드 선택하면서 하기
    @PostMapping("/api/extract")
    public Map<String, String> extractData(@RequestBody ExtractRequest request) {
        Map<String, String> result = new HashMap<>();

        WebDriver driver = createDriver();
        try {
            driver.get(request.getUrl());
            Thread.sleep(1000);

            for (ExtractRequest.Field field : request.getFields()) {
                try {
                    WebElement el = driver.findElement(By.cssSelector(field.getSelector()));
                    result.put(field.getName(), el.getText());
                } catch (Exception e) {
                    result.put(field.getName(), "(추출 실패)");
                }
            }
        } catch (Exception e) {
            result.put("error", e.getMessage());
        } finally {
            driver.quit();
        }

        return result;
    }

    /**
     * HTML 미리보기 API
     * url 파라미터 받아서 해당 페이지 HTML 반환
     */
    @GetMapping("/preview")
    public Map<String, String> preview(@RequestParam String url) {
        WebDriver driver = createDriver();
        Map<String, String> response = new HashMap<>();
        try {
            driver.get(url);
            Thread.sleep(1000); // 페이지 로딩 대기

            // body 태그 안의 html을 가져옴
            WebElement body = driver.findElement(By.tagName("body"));
            String html = body.getAttribute("innerHTML");

            response.put("html", html);
            response.put("status", "success");
        } catch (Exception e) {
            response.put("status", "error");
            response.put("message", e.getMessage());
        } finally {
            driver.quit();
        }
        return response;
    }

    // ⑦ 셀렉트 기반
    @PostMapping("/extractClick")
    public Map<String, String> extractData2(@RequestBody ExtractRequest request) {
        Map<String, String> result = new HashMap<>();
        WebDriver driver = createDriver();

        try {
            driver.get(request.getUrl());
            Thread.sleep(1000);

            for (ExtractRequest.Field field : request.getFields()) {
                try {
                    WebElement el = driver.findElement(By.cssSelector(field.getSelector()));
                    result.put(field.getName(), el.getText());
                } catch (Exception e) {
                    result.put(field.getName(), "(추출 실패)");
                }
            }
        } catch (Exception e) {
            result.put("error", e.getMessage());
        } finally {
            driver.quit();
        }
        return result;
    }
}