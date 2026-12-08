/**
 * 文件：backend/inspire-core/src/main/java/com/inspire/platform/core/service/InspireService.java
 * 所属模块：核心业务模块，负责灵感、评论、收藏、消息、系列、文件和通知
 * 主要职责：业务服务接口，定义模块对外能力
 * 维护说明：注释解释文件边界和核心意图，具体业务规则以方法、组件和主文档说明为准。
 * INSPIRE_FILE_HEADER
 */
package com.inspire.platform.core.service;

import com.inspire.platform.core.dto.*;
import com.inspire.platform.core.entity.InspireMain;

import java.util.List;

public interface InspireService {

    /** 公开列表（分页+分类） */
    List<InspireVO> listPublic(InspirePageQuery query, Long loginUserId);
    List<InspireVO> recommend(Long userId, int page, int size);
    List<InspireVO> listFeatured(int page, int size, Long loginUserId);

    /** 公开详情 */
    InspireVO getDetail(Long id, Long loginUserId);
    SeriesVO getSeries(Long id, Long loginUserId);

    /** 当前用户的系列管理 */
    List<SeriesVO> listMySeries(Long userId);
    SeriesVO getMySeries(Long userId, Long seriesId);
    SeriesVO createSeries(Long userId, SeriesSaveRequest request);
    SeriesVO updateSeries(Long userId, Long seriesId, SeriesSaveRequest request);
    void deleteSeries(Long userId, Long seriesId);
    SeriesVO addSeriesArticle(Long userId, Long seriesId, Long inspireId);
    SeriesVO removeSeriesArticle(Long userId, Long seriesId, Long inspireId);
    SeriesVO reorderSeriesArticles(Long userId, Long seriesId, List<Long> articleIds);
    PageResult<InspireVO> listSeriesCandidates(Long userId, Long seriesId, String keyword, int page, int size);

    /** 我的发布（分页） */
    PageResult<InspireVO> listMyPublished(Long userId, int page, int size, String cursor);

    /** 我的草稿（分页） */
    PageResult<InspireVO> listMyDrafts(Long userId, int page, int size, String cursor);

    /** 创建 */
    InspireMain create(InspireCreateRequest req, Long userId);

    /** 更新 */
    InspireMain update(Long id, InspireUpdateRequest req, Long userId);

    /** 删除 */
    void deleteById(Long id, Long userId);

    /** 收藏 */
    void collect(Long userId, Long inspireId);
    void uncollect(Long userId, Long inspireId);

    /** 点赞 */
    void like(Long userId, Long inspireId);
    void unlike(Long userId, Long inspireId);

    /** 分享 */
    void share(Long userId, Long inspireId);

    /** 我的收藏（分页） */
    PageResult<InspireVO> listMyCollects(Long userId, int page, int size);

    /** 版本历史列表 */
    java.util.List<java.util.Map<String, Object>> listVersions(Long inspireId);

    /** 版本详情 */
    java.util.Map<String, Object> getVersion(Long versionId);

    /** 收藏文件夹 */
    List<com.inspire.platform.core.entity.CollectFolder> getCollectFolders(Long userId);
    com.inspire.platform.core.entity.CollectFolder createCollectFolder(Long userId, String name, String icon);
    void deleteCollectFolder(Long userId, Long folderId);
    void renameCollectFolder(Long userId, Long folderId, String name);
    void collectToFolder(Long userId, Long inspireId, Long folderId);
    void moveCollectToFolder(Long userId, Long inspireId, Long folderId);
    PageResult<InspireVO> listCollectsByFolder(Long userId, Long folderId, int page, int size);
    java.util.List<java.util.Map<String, Object>> getHotTags();
}
