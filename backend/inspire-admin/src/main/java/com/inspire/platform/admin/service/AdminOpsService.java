/**
 * 文件：backend/inspire-admin/src/main/java/com/inspire/platform/admin/service/AdminOpsService.java
 * 所属模块：后台管理模块，负责管理员鉴权、内容审核和运营配置
 * 主要职责：并行检查业务服务、中间件、监控控制台和 AI 依赖状态
 * INSPIRE_FILE_HEADER
 */
package com.inspire.platform.admin.service;

import com.inspire.platform.admin.dto.OpsComponent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import javax.sql.DataSource;
import java.sql.Connection;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

@Slf4j
@Service
@RequiredArgsConstructor
public class AdminOpsService {

    private final DataSource dataSource;
    private final StringRedisTemplate redisTemplate;

    public List<OpsComponent> overview() {
        RestTemplate client = new RestTemplateBuilder()
                .setConnectTimeout(Duration.ofMillis(1500))
                .setReadTimeout(Duration.ofMillis(2000))
                .build();
        List<CompletableFuture<OpsComponent>> tasks = new ArrayList<>();
        tasks.add(async(() -> http("gateway", "网关服务", "业务服务",
                "http://inspire-gateway:8080/actuator/health", "http://127.0.0.1:8080", client)));
        tasks.add(async(() -> http("auth", "认证服务", "业务服务",
                "http://inspire-auth:8081/actuator/health", "http://127.0.0.1:8081", client)));
        tasks.add(async(() -> http("core", "核心服务", "业务服务",
                "http://inspire-core:8083/actuator/health", "http://127.0.0.1:8083", client)));
        tasks.add(async(() -> http("ai", "AI 服务", "业务服务",
                "http://inspire-ai:8082/actuator/health", "http://127.0.0.1:8082", client)));
        tasks.add(async(() -> http("search", "搜索服务", "业务服务",
                "http://inspire-search:8086/actuator/health", "http://127.0.0.1:8086", client)));
        tasks.add(async(() -> http("rag", "RAG 服务", "业务服务",
                "http://inspire-rag:8087/actuator/health", "http://127.0.0.1:8087", client)));
        tasks.add(async(() -> http("admin", "管理服务", "业务服务",
                "http://inspire-admin:8085/actuator/health", "http://127.0.0.1:8085", client)));

        tasks.add(async(() -> database()));
        tasks.add(async(() -> redis()));
        tasks.add(async(() -> http("elasticsearch", "Elasticsearch", "数据与中间件",
                "http://elasticsearch:9200/_cluster/health", "http://127.0.0.1:9200", client)));
        tasks.add(async(() -> http("minio", "MinIO", "数据与中间件",
                "http://minio:9000/minio/health/live", "http://127.0.0.1:9001", client)));
        tasks.add(async(() -> tcp("rocketmq", "RocketMQ NameServer", "数据与中间件",
                "rocketmq-namesrv", 9876, "http://127.0.0.1:9876")));

        tasks.add(async(() -> http("prometheus", "Prometheus", "监控控制台",
                "http://prometheus:9090/-/healthy", "http://127.0.0.1:9090", client)));
        tasks.add(async(() -> http("grafana", "Grafana", "监控控制台",
                "http://grafana:3000/api/health", "http://127.0.0.1:3000", client)));
        tasks.add(async(() -> http("kibana", "Kibana", "监控控制台",
                "http://kibana:5601/api/status", "http://127.0.0.1:5601", client)));
        tasks.add(async(() -> http("rocketmq-dashboard", "RocketMQ Dashboard", "监控控制台",
                "http://rocketmq-dashboard:8082", "http://127.0.0.1:8180", client)));
        tasks.add(async(() -> http("ollama", "Ollama", "AI 依赖",
                "http://host.docker.internal:11434/api/tags", "http://127.0.0.1:11434", client)));

        return tasks.stream().map(CompletableFuture::join).toList();
    }

    private CompletableFuture<OpsComponent> async(java.util.function.Supplier<OpsComponent> supplier) {
        return CompletableFuture.supplyAsync(supplier);
    }

    private OpsComponent http(String key, String name, String category,
                              String internalUrl, String externalUrl, RestTemplate client) {
        try {
            ResponseEntity<String> response = client.getForEntity(internalUrl, String.class);
            return new OpsComponent(key, name, category, "UP",
                    "HTTP " + response.getStatusCode().value(), externalUrl, internalUrl);
        } catch (Exception e) {
            return new OpsComponent(key, name, category, "OFFLINE",
                    readableError(e), externalUrl, internalUrl);
        }
    }

    private OpsComponent database() {
        try (Connection connection = dataSource.getConnection()) {
            boolean valid = connection.isValid(2);
            return new OpsComponent("mysql", "MySQL", "数据与中间件",
                    valid ? "UP" : "DOWN", valid ? "连接正常" : "连接无效",
                    null, "mysql:3306");
        } catch (Exception e) {
            return new OpsComponent("mysql", "MySQL", "数据与中间件",
                    "DOWN", readableError(e), null, "mysql:3306");
        }
    }

    private OpsComponent redis() {
        try {
            String pong = redisTemplate.getConnectionFactory().getConnection().ping();
            return new OpsComponent("redis", "Redis", "数据与中间件",
                    "UP", "PING " + pong, null, "redis:6379");
        } catch (Exception e) {
            return new OpsComponent("redis", "Redis", "数据与中间件",
                    "DOWN", readableError(e), null, "redis:6379");
        }
    }

    private OpsComponent tcp(String key, String name, String category,
                             String host, int port, String externalUrl) {
        try (java.net.Socket socket = new java.net.Socket()) {
            socket.connect(new java.net.InetSocketAddress(host, port), 1500);
            return new OpsComponent(key, name, category, "UP",
                    "TCP " + host + ":" + port, externalUrl, host + ":" + port);
        } catch (Exception e) {
            return new OpsComponent(key, name, category, "OFFLINE",
                    readableError(e), externalUrl, host + ":" + port);
        }
    }

    private String readableError(Exception e) {
        String message = e.getMessage();
        if (message == null || message.isBlank()) return e.getClass().getSimpleName();
        return message.length() > 180 ? message.substring(0, 180) : message;
    }
}
