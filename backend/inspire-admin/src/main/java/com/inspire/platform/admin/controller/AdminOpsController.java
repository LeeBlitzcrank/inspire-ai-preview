/**
 * 文件：backend/inspire-admin/src/main/java/com/inspire/platform/admin/controller/AdminOpsController.java
 * 所属模块：后台管理模块，负责管理员鉴权、内容审核和运营配置
 * 主要职责：提供统一运维平台状态接口
 * INSPIRE_FILE_HEADER
 */
package com.inspire.platform.admin.controller;

import com.inspire.platform.admin.dto.OpsComponent;
import com.inspire.platform.admin.service.AdminOpsService;
import com.inspire.platform.common.result.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "统一运维", description = "业务服务、中间件和监控控制台状态")
@RestController
@RequestMapping("/admin/ops")
@RequiredArgsConstructor
public class AdminOpsController {

    private final AdminOpsService opsService;

    @Operation(summary = "运维总览")
    @GetMapping("/overview")
    public Result<List<OpsComponent>> overview() {
        return Result.success(opsService.overview());
    }
}
