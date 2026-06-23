package com.example.ticket.gateway.task;

import com.example.ticket.gateway.bloom.RedisBloomFilter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.util.Arrays;
import java.util.List;

/**
 * 布隆过滤器离线全量刷新任务
 * 
 * 功能：
 * 1. 每日凌晨2点全量刷新布隆过滤器数据
 * 2. 从 order-center 服务获取所有有效订单号
 * 3. 重建布隆过滤器，确保数据准确性
 * 
 * 注意：
 * - 布隆过滤器不支持删除，需定期重建
 * - 使用双缓冲策略（new → 替换），避免服务中断
 */
@Slf4j
@Component
public class BloomFilterRefreshTask {

    private final RedisBloomFilter bloomFilter;
    private final RestTemplate restTemplate;

    // order-center 服务地址（生产环境应使用服务发现）
    private static final String ORDER_SERVICE_URL = "http://localhost:8080";

    public BloomFilterRefreshTask(RedisBloomFilter bloomFilter) {
        this.bloomFilter = bloomFilter;
        this.restTemplate = new RestTemplateBuilder()
                .setConnectTimeout(java.time.Duration.ofSeconds(5))
                .setReadTimeout(java.time.Duration.ofSeconds(30))
                .build();
    }

    /**
     * 每日凌晨2点执行全量刷新
     * Cron 表达式：秒 分 时 日 月 周
     */
    @Scheduled(cron = "0 0 2 * * ?")
    public void dailyFullRefresh() {
        log.info("========== 开始每日布隆过滤器全量刷新 ==========");
        
        try {
            // 1. 从订单服务获取所有有效订单号
            List<String> allOrderNos = fetchAllValidOrderNos();
            
            if (allOrderNos == null || allOrderNos.isEmpty()) {
                log.warn("未获取到订单数据，跳过刷新");
                return;
            }
            
            log.info("获取到 {} 个有效订单号", allOrderNos.size());
            
            // 2. 重建布隆过滤器
            bloomFilter.rebuildOrderBloomFilter(allOrderNos);
            
            log.info("========== 布隆过滤器全量刷新完成 ==========");
            
        } catch (Exception e) {
            log.error("布隆过滤器全量刷新失败", e);
        }
    }

    /**
     * 每小时执行一次增量同步（可选）
     */
    @Scheduled(cron = "0 0 * * * ?")
    public void hourlyIncrementalSync() {
        log.debug("========== 开始每小时增量同步 ==========");
        
        try {
            // 获取最近1小时的新增订单
            List<String> newOrderNos = fetchRecentOrderNos(1);
            
            if (newOrderNos != null && !newOrderNos.isEmpty()) {
                bloomFilter.addOrders(newOrderNos);
                log.info("增量同步完成，添加 {} 个新订单号", newOrderNos.size());
            } else {
                log.debug("无新增订单");
            }
            
        } catch (Exception e) {
            log.error("增量同步失败", e);
        }
    }

    /**
     * 手动触发全量刷新（供 Actuator 端点调用）
     */
    public void manualFullRefresh() {
        log.info("========== 手动触发布隆过滤器全量刷新 ==========");
        dailyFullRefresh();
    }

    /**
     * 从订单服务获取所有有效订单号
     *
     * @return 订单号列表
     */
    private List<String> fetchAllValidOrderNos() {
        try {
            // 调用订单服务接口（需要在 order-center 中实现此接口）
            String url = ORDER_SERVICE_URL + "/api/orders/all-order-nos";
            String[] orderNos = restTemplate.getForObject(url, String[].class);
            
            return orderNos != null ? Arrays.asList(orderNos) : List.of();
        } catch (Exception e) {
            log.error("获取订单号失败", e);
            return List.of();
        }
    }

    /**
     * 获取最近N小时的新增订单号
     *
     * @param hours 小时数
     * @return 订单号列表
     */
    private List<String> fetchRecentOrderNos(int hours) {
        try {
            String url = ORDER_SERVICE_URL + "/api/orders/recent-order-nos?hours=" + hours;
            String[] orderNos = restTemplate.getForObject(url, String[].class);
            
            return orderNos != null ? Arrays.asList(orderNos) : List.of();
        } catch (Exception e) {
            log.error("获取最近订单号失败", e);
            return List.of();
        }
    }
}
