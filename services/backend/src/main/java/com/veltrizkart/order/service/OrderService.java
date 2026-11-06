package com.veltrizkart.order.service;

import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import com.veltrizkart.cart.entity.Cart;
import com.veltrizkart.cart.entity.CartItem;
import com.veltrizkart.cart.repository.CartItemRepository;
import com.veltrizkart.cart.repository.CartRepository;
import com.veltrizkart.commission.repository.PlatformSettingRepository;
import com.veltrizkart.customer.entity.Address;
import com.veltrizkart.customer.repository.AddressRepository;
import com.veltrizkart.order.dto.OrderDetailResponse;
import com.veltrizkart.order.dto.CourierAssignmentDetailResponse;
import com.veltrizkart.order.dto.OrderItemResponse;
import com.veltrizkart.order.dto.OrderRequest;
import com.veltrizkart.order.dto.OrderResponse;
import com.veltrizkart.order.entity.Order;
import com.veltrizkart.order.entity.OrderItem;
import com.veltrizkart.order.repository.OrderItemRepository;
import com.veltrizkart.order.repository.OrderRepository;
import com.veltrizkart.payment.entity.Payment;
import com.veltrizkart.payment.entity.Payment.RefundStatus;
import com.veltrizkart.payment.repository.PaymentRepository;
import com.veltrizkart.product.image.entity.ProductImage;
import com.veltrizkart.product.image.entity.ProductImage.ImageStatus;
import com.veltrizkart.product.image.repository.ProductImageRepository;
import com.veltrizkart.product.entity.Product;
import com.veltrizkart.product.entity.Product.ProductStatus;
import com.veltrizkart.product.repository.ProductRepository;
import com.veltrizkart.seller.entity.Seller;
import com.veltrizkart.seller.repository.SellerRepository;
import com.veltrizkart.user.entity.User;
import com.veltrizkart.user.repository.UserRepository;
import com.veltrizkart.notification.service.SellerNotificationService;
import com.veltrizkart.notification.service.NotificationService;
import com.veltrizkart.notification.service.OrderPlaced;
import com.veltrizkart.courier.service.CourierDispatchService;
import com.veltrizkart.courier.repository.CourierAssignmentRepository;

@Service
@Transactional
public class OrderService {
    private final UserRepository userRepository;
    private final AddressRepository addressRepository;
    private final CartRepository cartRepository;
    private final CartItemRepository cartItemRepository;
    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;
    private final PlatformSettingRepository platformSettingRepository;
    private final SellerRepository sellerRepository;
    private final ProductRepository productRepository;
    private final PaymentRepository paymentRepository;
    private final ProductImageRepository productImageRepository;
    private final SellerNotificationService sellerNotificationService;
    private final NotificationService notificationService;
    private final ApplicationEventPublisher eventPublisher;
    private final String frontendUrl;
    private final CourierDispatchService courierDispatchService;
    private final CourierAssignmentRepository courierAssignmentRepository;

    public OrderService(UserRepository userRepository, AddressRepository addressRepository,
            CartRepository cartRepository, CartItemRepository cartItemRepository,
            OrderRepository orderRepository, OrderItemRepository orderItemRepository,
            PlatformSettingRepository platformSettingRepository,
            SellerRepository sellerRepository,
            ProductRepository productRepository,
            PaymentRepository paymentRepository,
            ProductImageRepository productImageRepository,
            SellerNotificationService sellerNotificationService,
            NotificationService notificationService,
            ApplicationEventPublisher eventPublisher,
            @Value("${app.frontend.url:http://localhost:3000}") String frontendUrl,
            CourierDispatchService courierDispatchService,
            CourierAssignmentRepository courierAssignmentRepository) {
        this.userRepository = userRepository; this.addressRepository = addressRepository;
        this.cartRepository = cartRepository; this.cartItemRepository = cartItemRepository;
        this.orderRepository = orderRepository; this.orderItemRepository = orderItemRepository;
        this.platformSettingRepository = platformSettingRepository;
        this.sellerRepository = sellerRepository;
        this.productRepository = productRepository;
        this.paymentRepository = paymentRepository;
        this.productImageRepository = productImageRepository;
        this.sellerNotificationService = sellerNotificationService;
        this.notificationService = notificationService;
        this.eventPublisher = eventPublisher;
        this.frontendUrl = frontendUrl.replaceAll("/+$", "");
        this.courierDispatchService = courierDispatchService;
        this.courierAssignmentRepository = courierAssignmentRepository;
    }

    public OrderResponse place(String email, OrderRequest request) {
        User user = user(email);
        Address address = addressRepository.findByIdAndUser(request.shippingAddressId(), user)
                .orElseThrow(() -> new IllegalArgumentException("Shipping address not found"));
        Cart cart = cartRepository.findByUserId(user.getId())
                .orElseThrow(() -> new IllegalStateException("Cart is empty"));
        // FIX: was cartItemRepository.findAll() which scanned the entire table
        List<CartItem> cartItems = cartItemRepository.findByCartId(cart.getId());
        if (cartItems.isEmpty()) throw new IllegalStateException("Cart is empty");

        Order order = new Order(); order.setUser(user); order.setShippingAddress(address);
        order.setStatus(Order.OrderStatus.PLACED);
        order.setTotalAmount(BigDecimal.ZERO);
        order.setCommissionRate(BigDecimal.ZERO);
        order.setCommissionAmount(BigDecimal.ZERO);
        order.setSellerPayout(BigDecimal.ZERO);
        BigDecimal total = BigDecimal.ZERO;
        Order saved = orderRepository.save(order);
        for (CartItem cartItem : cartItems) {
            Product product = productRepository
                    .findByIdAndStatusAndActiveTrue(cartItem.getProduct().getId(), ProductStatus.APPROVED)
                    .orElseThrow(() -> new IllegalStateException("Product is no longer available for purchase"));
            BigDecimal line = product.getPrice().multiply(BigDecimal.valueOf(cartItem.getQuantity()));
            OrderItem item = new OrderItem(); item.setOrder(saved); item.setProduct(product);
            item.setProductName(product.getName()); item.setUnitPrice(product.getPrice());
            item.setQuantity(cartItem.getQuantity()); item.setLineTotal(line);
            item.setSellerId(product.getSeller().getId());
            orderItemRepository.save(item);
            total = total.add(line); cartItemRepository.delete(cartItem);
        }
        saved.setTotalAmount(total);
        BigDecimal rate = platformSettingRepository.findFirstByOrderByIdAsc()
            .orElseThrow(() -> new IllegalStateException("Commission setting not found"))
            .getCommissionRate();
        BigDecimal commission = total.multiply(rate).divide(BigDecimal.valueOf(100), 2, java.math.RoundingMode.HALF_UP);
        saved.setCommissionRate(rate); saved.setCommissionAmount(commission); saved.setSellerPayout(total.subtract(commission));
        orderRepository.save(saved);
        notificationService.orderPlaced(saved);
        String shippingAddress = Stream.of(
                address.getAddressLine1(),
                address.getAddressLine2(),
                address.getCity(),
                address.getState(),
                address.getPostalCode(),
                address.getCountry())
                .filter(StringUtils::hasText)
                .collect(Collectors.joining(", "));
        String customerName = (user.getFirstName() + " "
                + (user.getLastName() == null ? "" : user.getLastName())).trim();
        eventPublisher.publishEvent(new OrderPlaced(
                saved.getId(),
                user.getEmail(),
                customerName,
                saved.getTotalAmount(),
                shippingAddress,
                frontendUrl + "/orders/" + saved.getId()));
        return response(saved);
    }


    @Transactional(readOnly = true)
    public List<OrderDetailResponse> getMine(String email) {
        return orderRepository.findByUserIdOrderByIdDesc(user(email).getId()).stream()
                .map(this::detail).toList();
    }

        @Transactional(readOnly = true)
        public OrderDetailResponse getMineById(String email, Long orderId) {
        Order order = orderRepository.findByIdAndUserId(orderId, user(email).getId())
            .orElseThrow(() -> new IllegalArgumentException("Order not found"));
        return detail(order);
        }

        public OrderResponse cancel(String email, Long orderId) {
            Order order = orderRepository.findByIdAndUserId(orderId, user(email).getId())
                .orElseThrow(() -> new IllegalArgumentException("Order not found"));
            if (order.getStatus() != Order.OrderStatus.PLACED && order.getStatus() != Order.OrderStatus.CONFIRMED) {
                throw new IllegalStateException("Order cannot be cancelled at this stage");
            }
            order.setStatus(Order.OrderStatus.CANCELLED);
            Order cancelledOrder = orderRepository.save(order);
            paymentRepository.findByOrderId(cancelledOrder.getId()).ifPresent(payment -> {
                if (payment.getStatus() == Payment.PaymentStatus.SUCCESS
                        && payment.getRefundStatus() == RefundStatus.NONE) {
                    payment.setRefundStatus(RefundStatus.REQUESTED);
                    payment.setRefundAmount(payment.getAmount());
                    payment.setRefundRequestedAt(java.time.OffsetDateTime.now());
                    paymentRepository.save(payment);
                }
            });
            sellerNotificationService.notifyOrderCancelled(cancelledOrder);
            Payment cancelledPayment = paymentRepository.findByOrderId(cancelledOrder.getId()).orElse(null);
            notificationService.orderCancelled(
                    cancelledOrder,
                    cancelledPayment == null ? "PENDING" : cancelledPayment.getStatus().name(),
                    cancelledPayment == null ? "NONE" : cancelledPayment.getRefundStatus().name(),
                    cancelledPayment == null ? null : cancelledPayment.getRefundAmount());
            return response(cancelledOrder);
        }

        @Transactional(readOnly = true)
        public List<OrderDetailResponse> getAllForAdmin() {
        return orderRepository.findAllByOrderByIdDesc().stream()
            .map(this::detail)
            .toList();
        }

        private OrderDetailResponse detail(Order order) {
        List<OrderItemResponse> items = orderItemRepository.findByOrderIdOrderByIdAsc(order.getId())
            .stream()
            .map(item -> new OrderItemResponse(
                item.getProduct().getId(), item.getProductName(), item.getUnitPrice(),
                item.getQuantity(), item.getLineTotal(), getProductImage(item.getProduct().getId())))
            .toList();
        String address = formatAddress(order.getShippingAddress());
        User customer = order.getUser();
        String customerName = (customer.getFirstName() != null ? customer.getFirstName() : "")
            + (customer.getLastName() != null ? " " + customer.getLastName() : "");
        Payment payment = paymentRepository.findByOrderId(order.getId()).orElse(null);
        String paymentStatus = payment == null ? "PENDING" : payment.getStatus().name();
        return new OrderDetailResponse(order.getId(), order.getStatus(), order.getTotalAmount(),
            order.getCommissionRate(), order.getCommissionAmount(), order.getSellerPayout(), address, items,
            customerName.trim(), customer.getEmail(), customer.getPhone(), order.getCreatedAt(), paymentStatus,
            payment == null ? "NONE" : payment.getRefundStatus().name(),
            payment == null ? null : payment.getRefundAmount(),
            payment == null ? null : payment.getRefundFailureReason(),
            null,
            null);
        }

        @Transactional(readOnly = true)
        public List<OrderDetailResponse> getSellerOrders(String email) {
        Seller seller = sellerRepository.findByUserId(user(email).getId())
            .orElseThrow(() -> new IllegalStateException("Seller account not found"));
        return orderItemRepository.findByProductSellerId(seller.getId()).stream()
            .map(OrderItem::getOrder)
            .distinct()
            .map(order -> {
                List<OrderItemResponse> sellerItems = orderItemRepository.findByOrderIdOrderByIdAsc(order.getId()).stream()
                    .filter(item -> item.getProduct().getSeller().getId().equals(seller.getId()))
                    .map(item -> new OrderItemResponse(
                        item.getProduct().getId(),
                        item.getProduct().getName(),
                        item.getUnitPrice(),
                        item.getQuantity(),
                        item.getLineTotal(),
                        getProductImage(item.getProduct().getId())
                    ))
                    .toList();
                if (order.getStatus() == Order.OrderStatus.READY_FOR_PICKUP) {
                    courierDispatchService.dispatchSellerOrder(order.getId(), seller.getId());
                }
                User customer = order.getUser();
                String custName = (customer.getFirstName() != null ? customer.getFirstName() : "")
                    + (customer.getLastName() != null ? " " + customer.getLastName() : "");
                Payment sellerOrderPayment = paymentRepository.findByOrderId(order.getId()).orElse(null);
                var courierAssignment = courierAssignmentRepository
                        .findByOrderIdAndSellerId(order.getId(), seller.getId());
                return new OrderDetailResponse(
                    order.getId(),
                    order.getStatus(),
                    order.getTotalAmount(),
                    order.getCommissionRate(),
                    order.getCommissionAmount(),
                    order.getSellerPayout(),
                    formatAddress(order.getShippingAddress()),
                    sellerItems,
                    custName.trim(),
                    customer.getEmail(),
                    customer.getPhone(),
                    order.getCreatedAt(),
                    sellerOrderPayment == null ? "PENDING" : sellerOrderPayment.getStatus().name(),
                    sellerOrderPayment == null ? "NONE" : sellerOrderPayment.getRefundStatus().name(),
                    sellerOrderPayment == null ? null : sellerOrderPayment.getRefundAmount(),
                    sellerOrderPayment == null ? null : sellerOrderPayment.getRefundFailureReason(),
                    courierAssignment
                            .map(assignment -> assignment.getDeliveryPayoutAmount())
                            .orElse(BigDecimal.ZERO),
                    courierAssignment
                            .map(assignment -> {
                                var courier = assignment.getCourierPartner();
                                if (courier == null) {
                                    return null;
                                }
                                var courierUser = courier.getUser();
                                return new CourierAssignmentDetailResponse(
                                        courier.getContactName(),
                                        courier.getBusinessName(),
                                        courier.getPhone(),
                                        courierUser.getEmail(),
                                        courier.getServiceAddress(),
                                        assignment.getPickedUpAt(),
                                        assignment.getOutForDeliveryAt(),
                                        assignment.getDeliveredAt());
                            })
                            .orElse(null)
                );
            })
            .toList();
        }


        public OrderResponse updateSellerStatus(String email, Long orderId, Order.OrderStatus status) {
        Seller seller = sellerRepository.findByUserId(user(email).getId())
            .orElseThrow(() -> new IllegalStateException("Seller account not found"));
        boolean ownsOrder = orderItemRepository.findByProductSellerId(seller.getId()).stream()
            .anyMatch(item -> item.getOrder().getId().equals(orderId));
        if (!ownsOrder) {
            throw new IllegalArgumentException("Order not found");
        }
        Order order = orderRepository.findById(orderId)
            .orElseThrow(() -> new IllegalArgumentException("Order not found"));
        Payment payment = paymentRepository.findByOrderId(orderId).orElse(null);
        if (payment == null || payment.getStatus() != Payment.PaymentStatus.SUCCESS) {
            throw new IllegalStateException("Seller fulfillment can begin only after successful payment.");
        }
        if (status == Order.OrderStatus.DELIVERED) {
            throw new IllegalStateException("Only the assigned courier can confirm delivery to the customer.");
        }
        if (!isAllowedSellerTransition(order.getStatus(), status)) {
            throw new IllegalStateException("Invalid seller order status transition");
        }
        if (status == Order.OrderStatus.READY_FOR_PICKUP) {
            courierDispatchService.dispatchSellerOrder(orderId, seller.getId());
            var assignment = courierAssignmentRepository.findByOrderIdAndSellerId(orderId, seller.getId())
                .filter(item -> item.getCourierPartner() != null)
                .orElseThrow(() -> new IllegalStateException(
                    "No available approved courier serves the seller's city and state. Check the seller address and retry when a local courier is available."));
            if (assignment.getDeliveryPayoutAmount() == null) {
                throw new IllegalStateException(
                    "Set the delivery fee paid directly to the courier before marking the order ready for pickup.");
            }
        }
        if (status == Order.OrderStatus.SHIPPED) {
            throw new IllegalStateException("Only the assigned courier can confirm pickup after seller payout.");
        }
        order.setStatus(status);
        Order updated = orderRepository.save(order);
        String paymentStatus = payment.getStatus().name();
        notificationService.orderStatusChanged(updated, status.name(), paymentStatus);
        if (status == Order.OrderStatus.READY_FOR_PICKUP) {
            courierDispatchService.notifySellerReadyForPickup(orderId, seller.getId());
        }
        return response(updated);
        }

        public BigDecimal updateSellerCourierPayout(String email, Long orderId, BigDecimal amount) {
        if (amount == null) {
            throw new IllegalArgumentException("Courier payout amount is required.");
        }
        Seller seller = sellerRepository.findByUserId(user(email).getId())
            .orElseThrow(() -> new IllegalStateException("Seller account not found"));
        List<OrderItem> sellerItems = orderItemRepository.findByProductSellerId(seller.getId()).stream()
            .filter(item -> item.getOrder().getId().equals(orderId))
            .toList();
        if (sellerItems.isEmpty()) {
            throw new IllegalArgumentException("Order not found");
        }
        Order order = orderRepository.findById(orderId)
            .orElseThrow(() -> new IllegalArgumentException("Order not found"));
        Payment payment = paymentRepository.findByOrderId(orderId).orElse(null);
        if (payment == null || payment.getStatus() != Payment.PaymentStatus.SUCCESS) {
            throw new IllegalStateException("Courier payout can be set only after successful payment.");
        }
        if (order.getStatus() == Order.OrderStatus.READY_FOR_PICKUP
                || order.getStatus() == Order.OrderStatus.SHIPPED
                || order.getStatus() == Order.OrderStatus.DELIVERED
                || order.getStatus() == Order.OrderStatus.CANCELLED) {
            throw new IllegalStateException("Courier payout cannot be changed after pickup is ready.");
        }
        BigDecimal gross = sellerItems.stream().map(OrderItem::getLineTotal)
            .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal maximumPayout = gross.multiply(BigDecimal.valueOf(90))
            .divide(BigDecimal.valueOf(100), 2, java.math.RoundingMode.HALF_UP);
        if (amount.signum() < 0 || amount.compareTo(maximumPayout) > 0) {
            throw new IllegalArgumentException("Delivery fee must be between 0 and " + maximumPayout);
        }
        courierDispatchService.dispatchSellerOrder(orderId, seller.getId());
        var assignment = courierAssignmentRepository.findByOrderIdAndSellerId(orderId, seller.getId())
            .orElseThrow(() -> new IllegalStateException(
                "A courier must be assigned before the delivery fee can be set."));
        if (assignment.getOrder().getStatus() == Order.OrderStatus.DELIVERED) {
            throw new IllegalStateException("Courier payout cannot be changed after delivery.");
        }
        assignment.setDeliveryPayoutAmount(amount.setScale(2, java.math.RoundingMode.HALF_UP));
        courierAssignmentRepository.save(assignment);
        return assignment.getDeliveryPayoutAmount();
        }

    public void retrySellerCourierAssignment(String email, Long orderId) {
        Seller seller = sellerRepository.findByUserId(user(email).getId())
                .orElseThrow(() -> new IllegalStateException("Seller account not found"));
        boolean ownsOrder = orderItemRepository.findByProductSellerId(seller.getId()).stream()
                .anyMatch(item -> item.getOrder().getId().equals(orderId));
        if (!ownsOrder) {
            throw new IllegalArgumentException("Order not found");
        }
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new IllegalArgumentException("Order not found"));
        if (order.getStatus() != Order.OrderStatus.READY_FOR_PICKUP) {
            throw new IllegalStateException("Courier assignment can be retried only for orders ready for pickup.");
        }
        courierDispatchService.dispatchSellerOrder(orderId, seller.getId());
        if (courierAssignmentRepository.findByOrderIdAndSellerId(orderId, seller.getId()).isEmpty()) {
            throw new IllegalStateException(
                    "No available approved courier serves the seller's city and state. Retry when a local courier is available.");
        }
        if (courierAssignmentRepository.findByOrderIdAndSellerId(orderId, seller.getId())
                .filter(assignment -> assignment.getCourierPartner() != null)
                .isEmpty()) {
            throw new IllegalStateException(
                    "No available approved courier serves the seller's city and state. Retry when a local courier is available.");
        }
        courierDispatchService.notifySellerReadyForPickup(orderId, seller.getId());
    }

        private boolean isAllowedSellerTransition(Order.OrderStatus current, Order.OrderStatus next) {
        return (current == Order.OrderStatus.PLACED && next == Order.OrderStatus.CONFIRMED)
            || (current == Order.OrderStatus.CONFIRMED && next == Order.OrderStatus.PACKING)
            || (current == Order.OrderStatus.PACKING && next == Order.OrderStatus.READY_FOR_PICKUP);
        }

    private OrderResponse response(Order order) {
        return new OrderResponse(order.getId(), order.getStatus(), order.getTotalAmount(),
                order.getCommissionRate(), order.getCommissionAmount(), order.getSellerPayout());
    }

    private String formatAddress(Address address) {
        if (address == null) return "No address provided";
        return address.getFullName() + ", " + address.getPhone() + " | " + 
               address.getAddressLine1() + 
               (address.getAddressLine2() != null && !address.getAddressLine2().isBlank() ? ", " + address.getAddressLine2() : "") +
               ", " + address.getCity() + ", " + address.getState() + " - " + address.getPostalCode();
    }

    private String getProductImage(Long productId) {
        return productImageRepository.findByProductIdAndStatusOrderByCreatedAtAsc(productId, ImageStatus.VERIFIED)
            .stream()
            .findFirst()
            .map(image -> image.getMarketplaceUrl() != null && !image.getMarketplaceUrl().isBlank()
                    ? image.getMarketplaceUrl() : image.getOriginalUrl())
            .orElse(null);
    }

    private User user(String email) { return userRepository.findByEmail(email).orElseThrow(() -> new IllegalArgumentException("User not found")); }
}
