/**
 * 文件：backend/inspire-core/src/main/java/com/inspire/platform/core/controller/InspireController.java
 * 所属模块：核心业务模块，负责灵感、评论、收藏、消息、系列、文件和通知
 * 主要职责：HTTP 接口控制器，负责参数接收、权限上下文和响应返回
 * 维护说明：注释解释文件边界和核心意图，具体业务规则以方法、组件和主文档说明为准。
 * INSPIRE_FILE_HEADER
 */
package com.inspire.platform.core.controller;

import com.inspire.platform.common.result.Result;
import com.inspire.platform.common.validation.InputValidation;
import com.inspire.platform.core.dto.*;
import com.inspire.platform.core.entity.CollectFolder;
import com.inspire.platform.core.entity.InspireMain;
import com.inspire.platform.core.service.ImageSuggestionService;
import com.inspire.platform.core.service.InspireService;
import com.inspire.platform.core.service.RecommendationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@Tag(name = "灵感核心", description = "灵感列表、详情、创建、收藏、点赞")
@RestController
@RequestMapping("/inspire")
@RequiredArgsConstructor
public class InspireController {

    private final InspireService inspireService;
    private final RecommendationService recommendationService;
    private final ImageSuggestionService imageSuggestionService;

    @Operation(summary = "公开灵感列表", description = "分页+分类筛选，支持按时间/热度排序")
    @GetMapping("/public/list")
    public Result<List<InspireVO>> listPublic(@Valid InspirePageQuery query,
            @RequestHeader(value = "X-User-Id", required = false) Long loginUserId,
            HttpServletResponse response) {
        if (loginUserId == null) {
            response.setHeader("Cache-Control", "public, max-age=30, stale-while-revalidate=60");
        } else {
            response.setHeader("Cache-Control", "private, no-store");
        }
        return Result.success(inspireService.listPublic(query, loginUserId));
    }

    @Operation(summary = "灵感详情", description = "返回完整信息，含正文、收藏/点赞状态，自动增加浏览量")
    @GetMapping("/public/{id}")
    public Result<InspireVO> detail(@PathVariable Long id,
            @RequestHeader(value = "X-User-Id", required = false) Long loginUserId) {
        return Result.success(inspireService.getDetail(id, loginUserId));
    }

    @Operation(summary = "系列详情", description = "返回系列信息与全部文章")
    @GetMapping("/public/series/{id}")
    public Result<SeriesVO> series(@PathVariable Long id,
            @RequestHeader(value = "X-User-Id", required = false) Long loginUserId) {
        return Result.success(inspireService.getSeries(id, loginUserId));
    }

    @Operation(summary = "我的系列列表", description = "返回当前用户的系列摘要，不展开全部文章")
    @GetMapping("/my/series")
    public Result<List<SeriesVO>> mySeries(
            @Parameter(hidden = true) @RequestHeader("X-User-Id") Long userId) {
        return Result.success(inspireService.listMySeries(userId));
    }

    @Operation(summary = "系列管理详情", description = "仅返回当前用户自己的系列与全部文章")
    @GetMapping("/my/series/{id}")
    public Result<SeriesVO> mySeriesDetail(@PathVariable Long id,
            @Parameter(hidden = true) @RequestHeader("X-User-Id") Long userId) {
        return Result.success(inspireService.getMySeries(userId, id));
    }

    @Operation(summary = "可加入系列的灵感", description = "当前用户尚未归入任何系列的已发布灵感")
    @GetMapping("/my/series/candidates")
    public Result<PageResult<InspireVO>> seriesCandidates(
            @Parameter(hidden = true) @RequestHeader("X-User-Id") Long userId,
            @RequestParam Long seriesId,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size) {
        return Result.success(inspireService.listSeriesCandidates(userId, seriesId, keyword, page, size));
    }

    @Operation(summary = "创建系列")
    @PostMapping("/series")
    public Result<SeriesVO> createSeries(
            @Parameter(hidden = true) @RequestHeader("X-User-Id") Long userId,
            @Valid @RequestBody SeriesSaveRequest request) {
        return Result.success("系列创建成功", inspireService.createSeries(userId, request));
    }

    @Operation(summary = "修改系列信息")
    @PutMapping("/series/{id}")
    public Result<SeriesVO> updateSeries(@PathVariable Long id,
            @Parameter(hidden = true) @RequestHeader("X-User-Id") Long userId,
            @Valid @RequestBody SeriesSaveRequest request) {
        return Result.success("系列修改成功", inspireService.updateSeries(userId, id, request));
    }

    @Operation(summary = "删除系列")
    @DeleteMapping("/series/{id}")
    public Result<Void> deleteSeries(@PathVariable Long id,
            @Parameter(hidden = true) @RequestHeader("X-User-Id") Long userId) {
        inspireService.deleteSeries(userId, id);
        return Result.success("系列删除成功", null);
    }

    @Operation(summary = "添加系列文章")
    @PostMapping("/series/{id}/articles")
    public Result<SeriesVO> addSeriesArticle(@PathVariable Long id,
            @Parameter(hidden = true) @RequestHeader("X-User-Id") Long userId,
            @Valid @RequestBody SeriesArticleRequest request) {
        return Result.success("已加入系列", inspireService.addSeriesArticle(userId, id, request.getInspireId()));
    }

    @Operation(summary = "移除系列文章")
    @DeleteMapping("/series/{id}/articles/{inspireId}")
    public Result<SeriesVO> removeSeriesArticle(@PathVariable Long id,
            @PathVariable Long inspireId,
            @Parameter(hidden = true) @RequestHeader("X-User-Id") Long userId) {
        return Result.success("已移出系列", inspireService.removeSeriesArticle(userId, id, inspireId));
    }

    @Operation(summary = "调整系列文章顺序")
    @PutMapping("/series/{id}/order")
    public Result<SeriesVO> reorderSeriesArticles(@PathVariable Long id,
            @Parameter(hidden = true) @RequestHeader("X-User-Id") Long userId,
            @Valid @RequestBody SeriesOrderRequest request) {
        return Result.success("顺序已更新", inspireService.reorderSeriesArticles(userId, id, request.getArticleIds()));
    }

    @Operation(summary = "我的发布", description = "当前用户已公开发布的灵感列表")
    @GetMapping("/my")
    public Result<PageResult<InspireVO>> myPublished(
            @Parameter(hidden = true) @RequestHeader("X-User-Id") Long userId,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "5") int size,
            @RequestParam(required = false) String cursor) {
        return Result.success(inspireService.listMyPublished(userId, page, size, cursor));
    }

    @Operation(summary = "我的草稿", description = "当前用户未发布的草稿列表")
    @GetMapping("/my/drafts")
    public Result<PageResult<InspireVO>> myDrafts(
            @Parameter(hidden = true) @RequestHeader("X-User-Id") Long userId,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "5") int size,
            @RequestParam(required = false) String cursor) {
        return Result.success(inspireService.listMyDrafts(userId, page, size, cursor));
    }

    @Operation(summary = "我的收藏", description = "当前用户收藏的灵感列表")
    @GetMapping("/my/collects")
    public Result<PageResult<InspireVO>> myCollects(
            @Parameter(hidden = true) @RequestHeader("X-User-Id") Long userId,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "5") int size) {
        return Result.success(inspireService.listMyCollects(userId, page, size));
    }

    @Operation(summary = "创建灵感", description = "status=0保存草稿，status=1直接发布，命中敏感词自动设为待审核")
    @PostMapping
    public Result<InspireMain> create(
            @Parameter(hidden = true) @RequestHeader("X-User-Id") Long userId,
            @Valid @RequestBody InspireCreateRequest req) {
        InspireMain result = inspireService.create(req, userId);
        String msg = result.getStatus() == 2 ? "内容已提交审核，请等待管理员审核通过后发布" : "创建成功";
        return Result.success(msg, result);
    }

    @Operation(summary = "修改灵感", description = "只传需要修改的字段即可")
    @PutMapping("/{id}")
    public Result<InspireMain> update(@PathVariable Long id,
            @Parameter(hidden = true) @RequestHeader("X-User-Id") Long userId,
            @Valid @RequestBody InspireUpdateRequest req) {
        return Result.success("修改成功", inspireService.update(id, req, userId));
    }

    @Operation(summary = "删除灵感", description = "逻辑删除，仅限本人")
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id,
            @Parameter(hidden = true) @RequestHeader("X-User-Id") Long userId) {
        inspireService.deleteById(id, userId);
        return Result.success("删除成功", null);
    }

    @Operation(summary = "收藏灵感", description = "不可重复收藏，分表 user_id%10 路由")
    @PostMapping("/{id}/collect")
    public Result<Void> collect(@PathVariable("id") Long inspireId,
            @Parameter(hidden = true) @RequestHeader("X-User-Id") Long userId) {
        inspireService.collect(userId, inspireId);
        return Result.success("收藏成功", null);
    }

    @Operation(summary = "取消收藏", description = "取消后收藏数-1")
    @DeleteMapping("/{id}/collect")
    public Result<Void> uncollect(@PathVariable("id") Long inspireId,
            @Parameter(hidden = true) @RequestHeader("X-User-Id") Long userId) {
        inspireService.uncollect(userId, inspireId);
        return Result.success("取消收藏", null);
    }

    @Operation(summary = "点赞灵感", description = "不可重复点赞，分表 inspire_id%10 路由")
    @PostMapping("/{id}/like")
    public Result<Void> like(@PathVariable("id") Long inspireId,
            @Parameter(hidden = true) @RequestHeader("X-User-Id") Long userId) {
        inspireService.like(userId, inspireId);
        return Result.success("点赞成功", null);
    }

    @Operation(summary = "推荐灵感", description = "基于热度的推荐列表（未来可按用户偏好个性化）")
    @GetMapping("/public/recommend")
    public Result<List<InspireVO>> recommend(
            @RequestHeader(value = "X-User-Id", required = false) Long userId,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size,
            HttpServletResponse response) {
        if (userId == null) {
            response.setHeader("Cache-Control", "public, max-age=60");
        } else {
            response.setHeader("Cache-Control", "private, no-store");
        }
        return Result.success(inspireService.recommend(userId, page, size));
    }

    @Operation(summary = "首页固定精选灵感", description = "返回项目内置的前 100 条固定灵感，供首页高清图片轮播")
    @GetMapping("/public/featured")
    public Result<List<InspireVO>> featured(
            @RequestHeader(value = "X-User-Id", required = false) Long userId,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size,
            HttpServletResponse response) {
        response.setHeader("Cache-Control", userId == null
                ? "public, max-age=300"
                : "private, no-store");
        return Result.success(inspireService.listFeatured(page, size, userId));
    }

    @Operation(summary = "记录推荐反馈", description = "记录曝光、点击、收藏和跳过等推荐行为")
    @PostMapping("/recommend/event")
    public Result<Void> recommendEvent(
            @Parameter(hidden = true) @RequestHeader("X-User-Id") Long userId,
            @Valid @RequestBody RecommendEventRequest request) {
        recommendationService.recordEvent(
                userId, request.inspireId(), request.eventType(), request.reasonCode(),
                request.experimentId(), request.variant(), request.durationMs(), request.pushId());
        return Result.success();
    }

    @Operation(summary = "推荐实验指标", description = "按实验分组查看曝光、点击、收藏、跳过和停留指标")
    @GetMapping("/admin/recommend/metrics")
    public Result<List<Map<String, Object>>> recommendMetrics(
            @RequestHeader(value = "X-User-Role", required = false) String role,
            @RequestParam(defaultValue = "7") int days) {
        if (!"admin".equals(role)) return Result.forbidden();
        return Result.success(recommendationService.metrics(days));
    }

    @Operation(summary = "取消点赞", description = "取消后点赞数-1")
    @DeleteMapping("/{id}/like")
    public Result<Void> unlike(@PathVariable("id") Long inspireId,
            @Parameter(hidden = true) @RequestHeader("X-User-Id") Long userId) {
        inspireService.unlike(userId, inspireId);
        return Result.success("取消点赞", null);
    }

    @Operation(summary = "分享灵感", description = "记录分享行为，分享数+1")
    @PostMapping("/{id}/share")
    public Result<Void> share(@PathVariable("id") Long inspireId,
            @Parameter(hidden = true) @RequestHeader("X-User-Id") Long userId) {
        inspireService.share(userId, inspireId);
        return Result.success("分享成功", null);
    }

    @Operation(summary = "灵感版本列表")
    @GetMapping("/{id}/versions")
    public Result<java.util.List<java.util.Map<String, Object>>> listVersions(@PathVariable Long id) {
        return Result.success(inspireService.listVersions(id));
    }

    @Operation(summary = "灵感版本详情")
    @GetMapping("/{id}/versions/{versionId}")
    public Result<java.util.Map<String, Object>> getVersion(@PathVariable Long id, @PathVariable Long versionId) {
        return Result.success(inspireService.getVersion(versionId));
    }

    @PostMapping("/collect/folder")
    @Operation(summary = "创建收藏文件夹")
    public Result<CollectFolder> createFolder(@Valid @RequestBody CollectFolderCreateRequest body,
                                               HttpServletRequest request) {
        Long userId = getUserId(request);
        if (userId == null) {
            return Result.error(401, "未登录");
        }
        String name = InputValidation.normalizeRequiredText(body.getName(), "收藏夹名称", 20);
        String icon = InputValidation.normalizeOptionalText(body.getIcon(), "收藏夹图标", 20);
        return Result.success(inspireService.createCollectFolder(userId, name, icon));
    }

    @GetMapping("/collect/folders")
    @Operation(summary = "收藏文件夹列表")
    public Result<List<CollectFolder>> folders(HttpServletRequest request) {
        Long userId = getUserId(request);
        if (userId == null) {
            return Result.error(401, "未登录");
        }
        return Result.success(inspireService.getCollectFolders(userId));
    }

    @DeleteMapping("/collect/folder/{id}")
    @Operation(summary = "删除收藏文件夹")
    public Result<Void> deleteFolder(@PathVariable("id") Long id, HttpServletRequest request) {
        Long userId = getUserId(request);
        if (userId == null) {
            return Result.error(401, "未登录");
        }
        inspireService.deleteCollectFolder(userId, id);
        return Result.success();
    }

    @PutMapping("/collect/folder/{id}")
    @Operation(summary = "重命名收藏文件夹")
    public Result<Void> renameFolder(@PathVariable("id") Long id,
                                      @Valid @RequestBody CollectFolderRenameRequest body,
                                      HttpServletRequest request) {
        Long userId = getUserId(request);
        if (userId == null) {
            return Result.error(401, "未登录");
        }
        String name = InputValidation.normalizeRequiredText(body.getName(), "收藏夹名称", 20);
        inspireService.renameCollectFolder(userId, id, name);
        return Result.success();
    }

    @PostMapping("/collect/{id}/folder")
    @Operation(summary = "收藏到指定文件夹")
    public Result<Void> collectToFolder(@PathVariable("id") Long inspireId,
                                         @Valid @RequestBody CollectFolderMoveRequest body,
                                         HttpServletRequest request) {
        Long userId = getUserId(request);
        if (userId == null) {
            return Result.error(401, "未登录");
        }
        Long folderId = body.getFolderId();
        inspireService.collectToFolder(userId, inspireId, folderId);
        return Result.success();
    }

    @GetMapping("/collect/list")
    @Operation(summary = "按文件夹获取收藏列表")
    public Result<PageResult<InspireVO>> collectList(@RequestParam(required = false) Long folderId,
                                                     @RequestParam(defaultValue = "1") int page,
                                                     @RequestParam(defaultValue = "20") int size,
                                                     HttpServletRequest request) {
        Long userId = getUserId(request);
        if (userId == null) {
            return Result.error(401, "未登录");
        }
        return Result.success(inspireService.listCollectsByFolder(userId, folderId, page, size));
    }



    private Long getUserId(HttpServletRequest request) {
        String userId = request.getHeader("X-User-Id");
        return userId != null ? Long.parseLong(userId) : null;
    }


    @PutMapping("/collect/{id}/move")
    @Operation(summary = "移动收藏到文件夹")
    public Result<Void> moveCollect(@PathVariable("id") Long inspireId,
                                     @Valid @RequestBody CollectFolderMoveRequest body,
                                     HttpServletRequest request) {
        Long userId = getUserId(request);
        if (userId == null) {
            return Result.error(401, "未登录");
        }
        Long folderId = body.getFolderId();
        inspireService.moveCollectToFolder(userId, inspireId, folderId);
        return Result.success();
    }


    @GetMapping("/public/hot-tags")
    @Operation(summary = "热门标签")
    public Result<java.util.List<java.util.Map<String, Object>>> hotTags() {
        return Result.success(inspireService.getHotTags());
    }


    @PostMapping("/public/suggest-images")
    @Operation(summary = "AI 配图建议", description = "配置了 Unsplash Access Key 则搜索真实图片，否则回退到 picsum 随机占位图")
    public Result<java.util.List<String>> suggestImages(@Valid @RequestBody ImageSuggestRequest body) {
        String keyword = InputValidation.normalizeRequiredText(
                body.getKeyword(), "配图关键词", 100);
        int page = body.getPage() == null ? 1 : body.getPage();
        return Result.success(imageSuggestionService.suggest(keyword, page));
    }

}
