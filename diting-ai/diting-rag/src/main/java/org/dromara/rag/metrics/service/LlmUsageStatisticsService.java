package org.dromara.rag.metrics.service;

import org.dromara.rag.metrics.mapper.LlmUsageRecordMapper;
import org.dromara.rag.metrics.model.enums.StatsPeriod;
import org.dromara.rag.metrics.model.vo.MetricsOverviewVO;
import org.dromara.rag.metrics.model.vo.UsageRankItemVO;
import org.dromara.rag.metrics.model.vo.UsageStatsVO;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;

@Service
public class LlmUsageStatisticsService {

    private final LlmUsageRecordMapper llmUsageRecordMapper;

    public LlmUsageStatisticsService(LlmUsageRecordMapper llmUsageRecordMapper) {
        this.llmUsageRecordMapper = llmUsageRecordMapper;
    }

    /**
     * 构建一个全零的默认统计对象，用于表为空或查询返回 null 时的兜底。
     */
    private UsageStatsVO emptyStats() {
        UsageStatsVO vo = new UsageStatsVO();
        vo.setTotalPromptTokens(0L);
        vo.setTotalCompletionTokens(0L);
        vo.setTotalTokens(0L);
        vo.setTotalCost(BigDecimal.ZERO);
        vo.setTotalRequests(0L);
        vo.setSuccessRequests(0L);
        vo.setFailedRequests(0L);
        vo.setSuccessRate(BigDecimal.ZERO);
        vo.setAvgLatencyMs(BigDecimal.ZERO);
        vo.setAvgRpm(BigDecimal.ZERO);
        vo.setAvgTpm(BigDecimal.ZERO);
        return vo;
    }

    /** 用户级别统计 */
    public UsageStatsVO getUserStats(Long userId, StatsPeriod period) {
        UsageStatsVO stats = llmUsageRecordMapper.selectUsageStats(userId, null, period.getStartTime());
        return stats != null ? stats : emptyStats();
    }

    /** 群组级别统计 */
    public UsageStatsVO getGroupStats(Long groupId, StatsPeriod period) {
        UsageStatsVO stats = llmUsageRecordMapper.selectUsageStats(null, groupId, period.getStartTime());
        return stats != null ? stats : emptyStats();
    }

    /** 平台级别统计（管理员） */
    public UsageStatsVO getPlatformStats(StatsPeriod period) {
        UsageStatsVO stats = llmUsageRecordMapper.selectUsageStats(null, null, period.getStartTime());
        return stats != null ? stats : emptyStats();
    }

    /** 仪表盘概览 */
    public MetricsOverviewVO getOverview() {
        MetricsOverviewVO overview = new MetricsOverviewVO();

        // 今日统计
        UsageStatsVO todayStats = getPlatformStats(StatsPeriod.TODAY);
        overview.setTodayRequests(todayStats.getTotalRequests());
        overview.setTodayTokens(todayStats.getTotalTokens());
        overview.setTodayCost(todayStats.getTotalCost());
        overview.setTodaySuccessRate(todayStats.getSuccessRate());

        // 30天趋势
        List<MetricsOverviewVO.DailyStats> trend = llmUsageRecordMapper.selectDailyTrend(
                StatsPeriod.LAST_30_DAYS.getStartTime(), null);
        overview.setDailyTrend(trend != null ? trend : List.of());

        return overview;
    }

    /** 每日趋势数据 */
    public List<MetricsOverviewVO.DailyStats> getDailyTrend(StatsPeriod period, String module) {
        List<MetricsOverviewVO.DailyStats> trend = llmUsageRecordMapper.selectDailyTrend(period.getStartTime(), module);
        return trend != null ? trend : List.of();
    }

    /** 用户排行 */
    public List<UsageRankItemVO> getUserRank(StatsPeriod period, int limit) {
        List<UsageRankItemVO> rank = llmUsageRecordMapper.selectUserRank(period.getStartTime(), limit);
        return rank != null ? rank : List.of();
    }

    /** 群组排行 */
    public List<UsageRankItemVO> getGroupRank(StatsPeriod period, int limit) {
        List<UsageRankItemVO> rank = llmUsageRecordMapper.selectGroupRank(period.getStartTime(), limit);
        return rank != null ? rank : List.of();
    }
}
