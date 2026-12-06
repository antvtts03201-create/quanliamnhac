package com.poly.quanlyamnhac.register;

import java.io.IOException;
import java.net.CookieManager;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Map;
import java.util.StringJoiner;

/** Trình duyệt giả lập: giữ cookie (phiên), tự theo chuyển hướng, trả về trang cuối cùng. */
final class AppClient {

    /** Kết quả cuối cùng sau khi đã theo chuyển hướng. */
    record Resp(int status, String path, String body) {}

    private final HttpClient http = HttpClient.newBuilder()
            .cookieHandler(new CookieManager())
            .followRedirects(HttpClient.Redirect.NORMAL)
            .connectTimeout(Duration.ofSeconds(5))
            .build();

    Resp get(String path) throws IOException, InterruptedException {
        HttpRequest req = HttpRequest.newBuilder(URI.create(TestEnv.BASE_URL + path))
                .timeout(Duration.ofSeconds(20)).GET().build();
        return toResp(http.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8)));
    }

    /** Gửi form như trình duyệt (application/x-www-form-urlencoded, UTF-8). Giá trị null = không gửi tham số. */
    Resp postForm(String path, Map<String, String> form) throws IOException, InterruptedException {
        StringJoiner sj = new StringJoiner("&");
        for (Map.Entry<String, String> e : form.entrySet()) {
            if (e.getValue() == null) continue;
            sj.add(URLEncoder.encode(e.getKey(), StandardCharsets.UTF_8) + "="
                    + URLEncoder.encode(e.getValue(), StandardCharsets.UTF_8));
        }
        HttpRequest req = HttpRequest.newBuilder(URI.create(TestEnv.BASE_URL + path))
                .timeout(Duration.ofSeconds(20))
                .header("Content-Type", "application/x-www-form-urlencoded; charset=UTF-8")
                .POST(HttpRequest.BodyPublishers.ofString(sj.toString(), StandardCharsets.UTF_8))
                .build();
        return toResp(http.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8)));
    }

    private static Resp toResp(HttpResponse<String> r) {
        return new Resp(r.statusCode(), r.uri().getPath(), r.body());
    }
}
