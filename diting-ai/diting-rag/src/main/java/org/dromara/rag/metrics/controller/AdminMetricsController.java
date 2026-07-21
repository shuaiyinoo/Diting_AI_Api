package org.dromara.rag.metrics.controller;

import org.dromara.system.api.model.LoginUser;

import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.common.core.domain.R;
import org.dromara.common.log.annotation.Log;
import org.dromara.rag.metrics.model.enums.StatsPeriod;
import org.dromara.rag.metrics.model.vo.MetricsOverviewVO;
import org.dromara.rag.metrics.model.vo.UsageRankItemVO;
import org.dromara.rag.metrics.model.vo.UsageStatsVO;
import org.dromara.rag.metrics.service.LlmUsageStatisticsService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/rag/admin/metrics")
public class AdminMetricsController {

    private final LlmUsageStatisticsService statisticsService;

    public AdminMetricsController(
                                  LlmUsageStatisticsService statisticsService) {
        this.statisticsService = statisticsService;
    }

    /** 仪表盘概览 */
    @GetMapping("/overview")
    public R<MetricsOverviewVO> getOverview() {
        LoginHelper.getLoginUser();
        return R.ok(statisticsService.getOverview());
    }

    /** 平台整体统计 */
    @GetMapping("/platform")
    public R<UsageStatsVO> getPlatformStats(
            @RequestParam(defaultValue = "TODAY") StatsPeriod period) {
        LoginHelper.getLoginUser();
        return R.ok(statisticsService.getPlatformStats(period));
    }

    /** 用户级别统计 */
    @GetMapping("/user/{userId}")
    public R<UsageStatsVO> getUserStats(
            @PathVariable Long userId,
            @RequestParam(defaultValue = "TODAY") StatsPeriod period) {
        LoginHelper.getLoginUser();
        return R.ok(statisticsService.getUserStats(userId, period));
    }

    /** 群组级别统计 */
    @GetMapping("/group/{groupId}")
    public R<UsageStatsVO> getGroupStats(
            @PathVariable Long groupId,
            @RequestParam(defaultValue = "TODAY") StatsPeriod period) {
        LoginHelper.getLoginUser();
        return R.ok(statisticsService.getGroupStats(groupId, period));
    }

    /** 趋势数据（用于图表） */
    @GetMapping("/trend")
    public R<List<MetricsOverviewVO.DailyStats>> getTrend(
            @RequestParam(defaultValue = "LAST_30_DAYS") StatsPeriod period,
            @RequestParam(required = false) String module) {
        LoginHelper.getLoginUser();
        return R.ok(statisticsService.getDailyTrend(period, module));
    }

    /** 用户排行 */
    @GetMapping("/rank/users")
    public R<List<UsageRankItemVO>> getUserRank(
            @RequestParam(defaultValue = "LAST_30_DAYS") StatsPeriod period,
            @RequestParam(defaultValue = "20") int limit) {
        LoginHelper.getLoginUser();
        return R.ok(statisticsService.getUserRank(period, limit));
    }

    /** 群组排行 */
    @GetMapping("/rank/groups")
    public R<List<UsageRankItemVO>> getGroupRank(
            @RequestParam(defaultValue = "LAST_30_DAYS") StatsPeriod period,
            @RequestParam(defaultValue = "20") int limit) {
        LoginHelper.getLoginUser();
        return R.ok(statisticsService.getGroupRank(period, limit));
    }
}
