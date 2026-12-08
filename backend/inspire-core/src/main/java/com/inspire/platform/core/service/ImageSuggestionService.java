/**
 * 文件：backend/inspire-core/src/main/java/com/inspire/platform/core/service/ImageSuggestionService.java
 * 所属模块：核心业务模块，负责灵感、评论、收藏、消息、系列、文件和通知
 * 主要职责：根据真实内容关键词调用配图服务，并将外部图片缓存到 MinIO
 * 维护说明：AI 配图接口和演示数据生成共用同一链路，避免两套取图逻辑不一致。
 * INSPIRE_FILE_HEADER
 */
package com.inspire.platform.core.service;

import com.inspire.platform.core.config.MinioConfig;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import io.minio.StatObjectArgs;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.io.ByteArrayInputStream;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 真实配图建议服务。
 *
 * <p>配置 Unsplash Access Key 时按内容关键词搜索图片；没有配置或外部服务失败时，
 * 使用稳定 seed 的占位图作为降级，不让接口整体失效。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ImageSuggestionService {

    private static final HttpClient HTTP_CLIENT = HttpClient.newBuilder()
            .version(HttpClient.Version.HTTP_1_1)
            .connectTimeout(Duration.ofSeconds(8))
            .build();

    private final MinioClient minioClient;
    private final MinioConfig minioConfig;
    private final ImageVariantService imageVariantService;
    private final Map<String, List<String>> contentCandidateCache = new ConcurrentHashMap<>();

    @Value("${inspire.unsplash.access-key:}")
    private String unsplashAccessKey;

    @Value("${inspire.image.cdn-domain:https://img.20sherry.com}")
    private String cdnDomain;

    @Cacheable(value = "suggestImages", key = "#keyword + ':' + #page")
    public List<String> suggest(String keyword, int page) {
        String cleanKeyword = cleanKeyword(keyword);
        List<String> urls = searchUnsplash(cleanKeyword, page);
        if (urls.isEmpty()) {
            int seed = (cleanKeyword.hashCode() & 0x7fffffff) + page * 131;
            for (int i = 0; i < 6; i++) {
                urls.add("https://picsum.photos/seed/" + (seed + i) + "/400/300");
            }
        }

        List<String> cached = urls.parallelStream()
                .map(this::cacheRemoteImage)
                .filter(Objects::nonNull)
                .toList();
        if (!cached.isEmpty()) return cached;

        return urls.stream()
                .map(url -> "/api/file/poster-cover?url="
                        + URLEncoder.encode(url, StandardCharsets.UTF_8))
                .toList();
    }

    /**
     * 演示数据生成入口：以“分类 + 子分类”为检索关键词，再用标题稳定选择其中一张。
     * 同一子分类只请求一次真实配图服务，避免 1000 条灵感触发 1000 次外部调用。
     */
    public String firstForContent(String title, String tag, String topic, long seed) {
        String keyword = (tag + " " + topic).trim();
        List<String> candidates = contentCandidateCache.computeIfAbsent(
                cleanKeyword(keyword), key -> searchUnsplash(key, 1));
        if (candidates.isEmpty()) {
            String fallbackKeyword = cleanKeyword(tag);
            candidates = contentCandidateCache.computeIfAbsent(
                    fallbackKeyword, key -> searchUnsplash(key, 1));
        }
        if (candidates.isEmpty()) return "";
        int index = Math.floorMod(Objects.hash(title, seed), candidates.size());
        String cached = cacheRemoteImage(candidates.get(index), false);
        return cached == null ? "" : cached;
    }

    private List<String> searchUnsplash(String keyword, int page) {
        List<String> urls = new ArrayList<>();
        if (unsplashAccessKey == null || unsplashAccessKey.isBlank()) {
            log.info("AI 配图未配置 Unsplash，使用稳定占位图: keyword={}", keyword);
            return urls;
        }
        try {
            String encoded = URLEncoder.encode(keyword, StandardCharsets.UTF_8).replace("+", "%20");
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create("https://api.unsplash.com/search/photos?query="
                            + encoded + "&per_page=6&page=" + page))
                    .timeout(Duration.ofSeconds(15))
                    .header("Authorization", "Client-ID " + unsplashAccessKey)
                    .header("User-Agent", "Mozilla/5.0 (compatible; InspireAI/1.0)")
                    .GET()
                    .build();
            HttpResponse<String> response = HTTP_CLIENT.send(
                    request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) {
                log.warn("Unsplash 配图请求失败: keyword={}, page={}, status={}, body={}",
                        keyword, page, response.statusCode(), abbreviate(response.body()));
                return urls;
            }
            com.fasterxml.jackson.databind.JsonNode root =
                    new com.fasterxml.jackson.databind.ObjectMapper().readTree(response.body());
            com.fasterxml.jackson.databind.JsonNode results = root.get("results");
            if (results != null && results.isArray()) {
                for (com.fasterxml.jackson.databind.JsonNode item : results) {
                    com.fasterxml.jackson.databind.JsonNode node = item.get("urls");
                    if (node != null && node.get("small") != null) {
                        urls.add(node.get("small").asText());
                    }
                }
            }
        } catch (Exception e) {
            log.warn("Unsplash 配图请求异常: keyword={}, page={}, error={}",
                    keyword, page, e.getMessage());
        }
        return urls;
    }

    private String cleanKeyword(String keyword) {
        String source = String.valueOf(keyword == null ? "" : keyword).trim();
        if (source.length() > 80) source = source.substring(0, 80);
        String cleaned = source.replaceAll("[^\\u4e00-\\u9fa5a-zA-Z0-9 ]", " ")
                .replaceAll("\\s+", " ")
                .trim();
        return cleaned.isEmpty() ? "inspiration" : cleaned;
    }

    private String cacheRemoteImage(String sourceUrl) {
        return cacheRemoteImage(sourceUrl, true);
    }

    private String cacheRemoteImage(String sourceUrl, boolean withVariants) {
        try {
            String hash = HexFormat.of().formatHex(
                    MessageDigest.getInstance("SHA-256")
                            .digest(sourceUrl.getBytes(StandardCharsets.UTF_8))
            ).substring(0, 40);
            String key = "upload/ai-suggest/" + hash + ".jpg";
            String cdnUrl = cdnDomain.replaceAll("/+$", "") + "/" + key;

            try {
                minioClient.statObject(StatObjectArgs.builder()
                        .bucket(minioConfig.getBucket())
                        .object(key)
                        .build());
                return cdnUrl;
            } catch (Exception ignored) {
                // 尚未缓存，继续下载。
            }

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(sourceUrl))
                    .timeout(Duration.ofSeconds(15))
                    .header("User-Agent", "Mozilla/5.0 (compatible; InspireAI/1.0)")
                    .GET()
                    .build();
            HttpResponse<byte[]> response = HTTP_CLIENT.send(
                    request, HttpResponse.BodyHandlers.ofByteArray());
            if (response.statusCode() != 200 || response.body() == null || response.body().length == 0) {
                return null;
            }

            byte[] bytes = response.body();
            minioClient.putObject(PutObjectArgs.builder()
                    .bucket(minioConfig.getBucket())
                    .object(key)
                    .stream(new ByteArrayInputStream(bytes), bytes.length, -1)
                    .contentType("image/jpeg")
                    .build());
            if (!withVariants) return cdnUrl;
            Map<Integer, String> variants = imageVariantService.uploadMinioVariants(key, bytes);
            return variants.getOrDefault(800, cdnUrl);
        } catch (Exception e) {
            log.warn("AI 配图缓存失败: url={}, error={}", sourceUrl, e.getMessage());
            return null;
        }
    }

    private String abbreviate(String body) {
        if (body == null || body.isBlank()) return "";
        return body.length() > 500 ? body.substring(0, 500) + "..." : body;
    }
}
