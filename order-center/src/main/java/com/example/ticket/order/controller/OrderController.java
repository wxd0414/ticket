package com.example.ticket.order.controller;

import com.example.ticket.order.entity.Order;
import com.example.ticket.order.service.OrderService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import jakarta.servlet.http.HttpServletRequest;
import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 订单控制器
 */
@Slf4j
@RestController
@RequestMapping("/api/orders")
public class OrderController {

    @Autowired
    private OrderService orderService;

    /**
     * 创建订单
     */
    @PostMapping
    public ResponseEntity<Map<String, Object>> createOrder(
            @RequestBody CreateOrderRequest request,
            @RequestHeader(value = "X-User-Id", required = false) Long userIdFromHeader,
            HttpServletRequest httpRequest) {
        
        Map<String, Object> response = new HashMap<>();
        try {
            // 优先从请求头获取用户ID(网关传递),如果没有则使用请求体中的
            Long userId = userIdFromHeader != null ? userIdFromHeader : request.getUserId();
            
            if (userId == null) {
                response.put("success", false);
                response.put("message", "未提供用户ID");
                return ResponseEntity.badRequest().body(response);
            }
            
            log.info("📝 创建订单 - 用户ID: {}, 产品: {}", userId, request.getProductName());
            
            Order order = orderService.createOrder(
                    userId,
                    request.getProductName(),
                    request.getQuantity(),
                    request.getPrice()
            );
            response.put("success", true);
            response.put("message", "订单创建成功");
            response.put("data", order);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", "订单创建失败: " + e.getMessage());
            return ResponseEntity.badRequest().body(response);
        }
    }

    /**
     * 根据ID查询订单
     */
    @GetMapping("/{id}")
    public ResponseEntity<Map<String, Object>> getOrderById(@PathVariable Long id) {
        Map<String, Object> response = new HashMap<>();
        Order order = orderService.getOrderById(id);
        if (order != null) {
            response.put("success", true);
            response.put("data", order);
            return ResponseEntity.ok(response);
        } else {
            response.put("success", false);
            response.put("message", "订单不存在");
            return ResponseEntity.notFound().build();
        }
    }

    /**
     * 根据订单号查询订单
     */
    @GetMapping("/no/{orderNo}")
    public ResponseEntity<Map<String, Object>> getByOrderNo(@PathVariable String orderNo) {
        Map<String, Object> response = new HashMap<>();
        Order order = orderService.getByOrderNo(orderNo);
        if (order != null) {
            response.put("success", true);
            response.put("data", order);
            return ResponseEntity.ok(response);
        } else {
            response.put("success", false);
            response.put("message", "订单不存在");
            return ResponseEntity.notFound().build();
        }
    }

    /**
     * 根据用户ID查询订单列表
     */
    @GetMapping("/user/{userId}")
    public ResponseEntity<Map<String, Object>> getOrdersByUserId(@PathVariable Long userId) {
        Map<String, Object> response = new HashMap<>();
        List<Order> orders = orderService.getOrdersByUserId(userId);
        response.put("success", true);
        response.put("data", orders);
        response.put("count", orders.size());
        return ResponseEntity.ok(response);
    }

    /**
     * 根据状态查询订单列表
     */
    @GetMapping("/status/{status}")
    public ResponseEntity<Map<String, Object>> getOrdersByStatus(@PathVariable Integer status) {
        Map<String, Object> response = new HashMap<>();
        List<Order> orders = orderService.getOrdersByStatus(status);
        response.put("success", true);
        response.put("data", orders);
        response.put("count", orders.size());
        return ResponseEntity.ok(response);
    }

    /**
     * 查询所有订单(支持条件查询)
     */
    @GetMapping
    public ResponseEntity<Map<String, Object>> getAllOrders(
            @RequestParam(required = false) String orderNo,
            @RequestParam(required = false) Long userId,
            @RequestParam(required = false) Integer status,
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer size,
            @RequestHeader(value = "X-User-Id", required = false) Long userIdFromHeader,
            HttpServletRequest request) {
        
        // 检测是否通过网关访问
        String gatewaySource = request.getHeader("X-Gateway-Source");
        String isFromGateway = request.getParameter("gateway");
        
        if (gatewaySource != null || "true".equals(isFromGateway)) {
            log.info("✅ 请求来自API网关! Source: {}, Gateway参数: {}", gatewaySource, isFromGateway);
        } else {
            log.info("❌ 请求直接访问,未经过网关");
        }
        
        // 如果请求头中有用户ID(网关传递),且请求参数中没有指定userId,则使用当前用户ID
        if (userIdFromHeader != null && userId == null) {
            userId = userIdFromHeader;
            log.info("🔍 自动查询当前用户订单 - 用户ID: {}", userId);
        }
        
        log.info("客户端IP: {}, URI: {}", request.getRemoteAddr(), request.getRequestURI());
        log.info("查询条件 - orderNo: {}, userId: {}, status: {}, page: {}, size: {}", 
                orderNo, userId, status, page, size);
        
        Map<String, Object> response = new HashMap<>();
        
        // 使用条件查询
        List<Order> orders = orderService.getOrdersByCondition(orderNo, userId, status, page, size);
        Long total = orderService.countOrdersByCondition(orderNo, userId, status);
        
        response.put("success", true);
        response.put("data", orders);
        response.put("total", total);
        response.put("page", page);
        response.put("size", size);
        response.put("count", orders.size());
        return ResponseEntity.ok(response);
    }

    /**
     * 取消订单
     */
    @PutMapping("/{id}/cancel")
    public ResponseEntity<Map<String, Object>> cancelOrder(@PathVariable Long id) {
        Map<String, Object> response = new HashMap<>();
        try {
            Order order = orderService.cancelOrder(id);
            if (order != null) {
                response.put("success", true);
                response.put("message", "订单已取消");
                response.put("data", order);
                return ResponseEntity.ok(response);
            } else {
                response.put("success", false);
                response.put("message", "订单不存在");
                return ResponseEntity.notFound().build();
            }
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", "取消订单失败: " + e.getMessage());
            return ResponseEntity.badRequest().body(response);
        }
    }

    /**
     * 支付订单
     */
    @PutMapping("/{id}/pay")
    public ResponseEntity<Map<String, Object>> payOrder(@PathVariable Long id) {
        Map<String, Object> response = new HashMap<>();
        try {
            Order order = orderService.payOrder(id);
            if (order != null) {
                response.put("success", true);
                response.put("message", "订单支付成功");
                response.put("data", order);
                return ResponseEntity.ok(response);
            } else {
                response.put("success", false);
                response.put("message", "订单不存在");
                return ResponseEntity.notFound().build();
            }
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", "支付失败: " + e.getMessage());
            return ResponseEntity.badRequest().body(response);
        }
    }

    /**
     * 完成订单
     */
    @PutMapping("/{id}/complete")
    public ResponseEntity<Map<String, Object>> completeOrder(@PathVariable Long id) {
        Map<String, Object> response = new HashMap<>();
        try {
            Order order = orderService.completeOrder(id);
            if (order != null) {
                response.put("success", true);
                response.put("message", "订单已完成");
                response.put("data", order);
                return ResponseEntity.ok(response);
            } else {
                response.put("success", false);
                response.put("message", "订单不存在");
                return ResponseEntity.notFound().build();
            }
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", "完成订单失败: " + e.getMessage());
            return ResponseEntity.badRequest().body(response);
        }
    }

    /**
     * 删除订单
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, Object>> deleteOrder(@PathVariable Long id) {
        Map<String, Object> response = new HashMap<>();
        try {
            orderService.deleteOrder(id);
            response.put("success", true);
            response.put("message", "订单删除成功");
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", "删除订单失败: " + e.getMessage());
            return ResponseEntity.badRequest().body(response);
        }
    }

    /**
     * 获取所有有效订单号（供布隆过滤器刷新使用）
     */
    @GetMapping("/all-order-nos")
    public ResponseEntity<String[]> getAllOrderNos() {
        try {
            List<Order> allOrders = orderService.getAllOrders();
            String[] orderNos = allOrders.stream()
                    .map(Order::getOrderNo)
                    .toArray(String[]::new);
            log.debug("返回 {} 个订单号", orderNos.length);
            return ResponseEntity.ok(orderNos);
        } catch (Exception e) {
            log.error("获取订单号失败", e);
            return ResponseEntity.internalServerError().body(new String[0]);
        }
    }

    /**
     * 获取最近N小时的新增订单号（供增量同步使用）
     */
    @GetMapping("/recent-order-nos")
    public ResponseEntity<String[]> getRecentOrderNos(@RequestParam(defaultValue = "1") Integer hours) {
        try {
            // 简单实现：返回所有订单号
            // 实际项目中应该根据 create_time 过滤
            List<Order> allOrders = orderService.getAllOrders();
            String[] orderNos = allOrders.stream()
                    .map(Order::getOrderNo)
                    .toArray(String[]::new);
            log.debug("返回 {} 个最近订单号（{}小时内）", orderNos.length, hours);
            return ResponseEntity.ok(orderNos);
        } catch (Exception e) {
            log.error("获取最近订单号失败", e);
            return ResponseEntity.internalServerError().body(new String[0]);
        }
    }

    /**
     * 创建订单请求DTO
     */
    static class CreateOrderRequest {
        private Long userId;
        private String productName;
        private Integer quantity;
        private BigDecimal price;

        public Long getUserId() {
            return userId;
        }

        public void setUserId(Long userId) {
            this.userId = userId;
        }

        public String getProductName() {
            return productName;
        }

        public void setProductName(String productName) {
            this.productName = productName;
        }

        public Integer getQuantity() {
            return quantity;
        }

        public void setQuantity(Integer quantity) {
            this.quantity = quantity;
        }

        public BigDecimal getPrice() {
            return price;
        }

        public void setPrice(BigDecimal price) {
            this.price = price;
        }
    }
}
