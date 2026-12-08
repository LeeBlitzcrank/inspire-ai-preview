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
import java.io.InputStream;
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

    private static final int SOURCE_IMAGE_WIDTH = 1200;
    private static final int SOURCE_IMAGE_QUALITY = 78;
    private static final int PREVIEW_IMAGE_MAX_BYTES = 3 * 1024;
    private static final int MAX_SOURCE_IMAGE_BYTES = 8 * 1024 * 1024;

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

    @Cacheable(value = "suggestImages", key = "'v4:' + #keyword + ':' + #page")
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
        String cached = cacheRemoteImage(candidates.get(index));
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
                    String optimized = optimizedUnsplashUrl(node);
                    if (!optimized.isBlank()) {
                        urls.add(optimized);
                    }
                }
            }
        } catch (Exception e) {
            log.warn("Unsplash 配图请求异常: keyword={}, page={}, error={}",
                    keyword, page, e.getMessage());
        }
        return urls;
    }

    /**
     * Unsplash 的 raw 地址支持通过 CDN 参数缩放和压缩。
     * 先限制为 1200px、JPEG q78，并额外生成 3KB 以内的缩略图。
     */
    private String optimizedUnsplashUrl(com.fasterxml.jackson.databind.JsonNode urls) {
        if (urls == null) return "";
        com.fasterxml.jackson.databind.JsonNode source = urls.get("raw");
        if (source == null || source.asText().isBlank()) {
            source = urls.get("small");
        }
        if (source == null || source.asText().isBlank()) {
            source = urls.get("regular");
        }
        if (source == null || source.asText().isBlank()) return "";
        String url = source.asText()
                .replaceAll("([?&])(w|q|fm|fit|crop)=[^&]*", "")
                .replace("?&", "?")
                .replaceAll("&&+", "&")
                .replaceAll("[?&]$", "");
        String separator = url.contains("?") ? "&" : "?";
        return url + separator
                + "w=" + SOURCE_IMAGE_WIDTH
                + "&q=" + SOURCE_IMAGE_QUALITY
                + "&fm=jpg"
                + "&fit=max";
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
        try {
            String hash = HexFormat.of().formatHex(
                    MessageDigest.getInstance("SHA-256")
                            .digest(sourceUrl.getBytes(StandardCharsets.UTF_8))
            ).substring(0, 40);
            String fullKey = "upload/ai-suggest/v4/" + hash + "-full.jpg";
            String previewKey = "upload/ai-suggest/v4/" + hash + "-thumb.webp";
            String fullCdnUrl = cdnDomain.replaceAll("/+$", "") + "/" + fullKey;

            try {
                minioClient.statObject(StatObjectArgs.builder()
                        .bucket(minioConfig.getBucket())
                        .object(fullKey)
                        .build());
                minioClient.statObject(StatObjectArgs.builder()
                        .bucket(minioConfig.getBucket())
                        .object(previewKey)
                        .build());
                return fullCdnUrl;
            } catch (Exception ignored) {
                // 尚未缓存，继续下载。
            }

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(sourceUrl))
                    .timeout(Duration.ofSeconds(15))
                    .header("User-Agent", "Mozilla/5.0 (compatible; InspireAI/1.0)")
                    .GET()
                    .build();
            HttpResponse<InputStream> response = HTTP_CLIENT.send(
                    request, HttpResponse.BodyHandlers.ofInputStream());
            if (response.statusCode() != 200 || response.body() == null) return null;
            byte[] bytes;
            try (InputStream input = response.body()) {
                bytes = input.readNBytes(MAX_SOURCE_IMAGE_BYTES + 1);
            }
            if (bytes.length == 0 || bytes.length > MAX_SOURCE_IMAGE_BYTES) {
                log.warn("AI 配图超过大小限制或内容为空: url={}, bytes={}",
                        sourceUrl, bytes.length);
                return null;
            }
            byte[] preview = imageVariantService.compressWebpUnder(bytes, PREVIEW_IMAGE_MAX_BYTES);
            if (preview == null || preview.length == 0) {
                log.warn("AI 配图缩略图压缩失败: url={}", sourceUrl);
                return null;
            }
            minioClient.putObject(PutObjectArgs.builder()
                    .bucket(minioConfig.getBucket())
                    .object(fullKey)
                    .stream(new ByteArrayInputStream(bytes), bytes.length, -1)
                    .contentType("image/jpeg")
                    .build());
            minioClient.putObject(PutObjectArgs.builder()
                    .bucket(minioConfig.getBucket())
                    .object(previewKey)
                    .stream(new ByteArrayInputStream(preview), preview.length, -1)
                    .contentType("image/webp")
                    .build());
            log.info("AI 配图已缓存: full={}KB, preview={}KB",
                    bytes.length / 1024, preview.length / 1024);
            return fullCdnUrl;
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
