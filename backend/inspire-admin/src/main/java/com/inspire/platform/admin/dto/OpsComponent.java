/**
 * 文件：backend/inspire-admin/src/main/java/com/inspire/platform/admin/dto/OpsComponent.java
 * 所属模块：后台管理模块，负责管理员鉴权、内容审核和运营配置
 * 主要职责：统一运维平台组件状态
 * INSPIRE_FILE_HEADER
 */
package com.inspire.platform.admin.dto;

public record OpsComponent(
        String key,
        String name,
        String category,
        String status,
        String detail,
        String externalUrl,
        String internalUrl
) {
}
