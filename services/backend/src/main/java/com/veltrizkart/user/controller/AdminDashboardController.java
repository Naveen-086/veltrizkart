package com.veltrizkart.user.controller;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.transaction.annotation.Transactional;

import com.veltrizkart.order.repository.OrderRepository;
import com.veltrizkart.product.entity.Product.ProductStatus;
import com.veltrizkart.product.image.entity.ProductImage.ImageStatus;
import com.veltrizkart.product.image.repository.ProductImageRepository;
import com.veltrizkart.product.repository.ProductRepository;
import com.veltrizkart.seller.entity.Seller;
import com.veltrizkart.seller.repository.SellerApplicationRepository;
import com.veltrizkart.seller.repository.SellerRepository;
import com.veltrizkart.seller.service.SellerAdminService;
import com.veltrizkart.seller.service.SellerAdminService.AdminSellerResponse;
import com.veltrizkart.user.repository.UserRepository;

@RestController
@RequestMapping("/api/admin")
public class AdminDashboardController {

    private final OrderRepository orderRepository;
    private final ProductRepository productRepository;
    private final ProductImageRepository productImageRepository;
    private final SellerRepository sellerRepository;
    private final SellerApplicationRepository sellerApplicationRepository;
    private final UserRepository userRepository;
    private final SellerAdminService sellerAdminService;

    public AdminDashboardController(
            OrderRepository orderRepository,
            ProductRepository productRepository,
            ProductImageRepository productImageRepository,
            SellerRepository sellerRepository,
            SellerApplicationRepository sellerApplicationRepository,
            UserRepository userRepository,
            SellerAdminService sellerAdminService) {
        this.orderRepository = orderRepository;
        this.productRepository = productRepository;
        this.productImageRepository = productImageRepository;
        this.sellerRepository = sellerRepository;
        this.sellerApplicationRepository = sellerApplicationRepository;
        this.userRepository = userRepository;
        this.sellerAdminService = sellerAdminService;
    }

    @GetMapping("/dashboard")
    @Transactional(readOnly = true)
    public ResponseEntity<Map<String, Object>> dashboard() {
        long totalOrders = orderRepository.count();
        long totalProducts = productRepository.count();
        long totalSellers = sellerRepository.count();
        long totalCustomers = userRepository.countByRoleName("CUSTOMER");

        long pendingProducts = productRepository.countByStatus(ProductStatus.SUBMITTED_FOR_REVIEW);
        long pendingImages = productImageRepository.countByStatus(ImageStatus.UNDER_REVIEW);
        long pendingApplications = sellerApplicationRepository.countByStatus(
            com.veltrizkart.seller.entity.SellerApplication.ApplicationStatus.PENDING);

        BigDecimal totalRevenue = orderRepository.sumTotalAmount();
        BigDecimal totalCommission = orderRepository.sumCommissionAmount();

        if (totalRevenue == null) totalRevenue = BigDecimal.ZERO;
        if (totalCommission == null) totalCommission = BigDecimal.ZERO;

        long activeSellers = sellerRepository.countByStatus(Seller.SellerStatus.ACTIVE);

        java.util.Map<String, Object> response = new java.util.HashMap<>();
        response.put("totalRevenue", totalRevenue);
        response.put("totalCommission", totalCommission);
        response.put("totalOrders", totalOrders);
        response.put("totalProducts", totalProducts);
        response.put("totalSellers", totalSellers);
        response.put("activeSellers", activeSellers);
        response.put("totalCustomers", totalCustomers);
        response.put("pendingProducts", pendingProducts);
        response.put("pendingImages", pendingImages);
        response.put("pendingApplications", pendingApplications);
        response.put("revenueChart", getRevenueChart());
        List<Map<String, Object>> recentOrders = orderRepository.findTop5ByOrderByIdDesc().stream()
            .map(order -> {
                Map<String, Object> orderMap = new java.util.HashMap<>();
                orderMap.put("id", order.getId());
                orderMap.put("orderNumber", "#" + String.format("%06d", order.getId()));
                orderMap.put("userName", order.getUser().getFirstName() + " " + (order.getUser().getLastName() != null ? order.getUser().getLastName() : ""));
                orderMap.put("createdAt", order.getCreatedAt());
                orderMap.put("status", order.getStatus().name());
                orderMap.put("total", order.getTotalAmount());
                return orderMap;
            }).toList();
            
        response.put("recentOrders", recentOrders);
        return ResponseEntity.ok(response);
    }

    private List<Map<String, Object>> getRevenueChart() {
        YearMonth currentMonth = YearMonth.now();
        YearMonth firstMonth = currentMonth.minusMonths(11);
        OffsetDateTime startDate = firstMonth.atDay(1)
            .atStartOfDay(ZoneId.systemDefault())
            .toOffsetDateTime();
        Map<String, BigDecimal> monthlyRevenue = new HashMap<>();
        for (Object[] row : orderRepository.findMonthlyRevenueSince(startDate)) {
            monthlyRevenue.put((String) row[0], (BigDecimal) row[1]);
        }

        DateTimeFormatter monthLabel = DateTimeFormatter.ofPattern("MMM yyyy");
        DateTimeFormatter monthKey = DateTimeFormatter.ofPattern("yyyy-MM");
        List<Map<String, Object>> chart = new ArrayList<>(12);
        for (int monthOffset = 0; monthOffset < 12; monthOffset++) {
            YearMonth month = firstMonth.plusMonths(monthOffset);
            Map<String, Object> point = new HashMap<>();
            point.put("month", month.format(monthLabel));
            point.put("revenue", monthlyRevenue.getOrDefault(month.format(monthKey), BigDecimal.ZERO));
            chart.add(point);
        }
        return chart;
    }

    @GetMapping("/sellers")
    public ResponseEntity<List<AdminSellerResponse>> getAllSellers() {
        return ResponseEntity.ok(sellerAdminService.getSellers());
    }
}
