package com.veltrizkart.cart.service;

import java.math.BigDecimal;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.veltrizkart.cart.dto.CartItemRequest;
import com.veltrizkart.cart.dto.CartItemResponse;
import com.veltrizkart.cart.dto.CartResponse;
import com.veltrizkart.cart.entity.Cart;
import com.veltrizkart.cart.entity.CartItem;
import com.veltrizkart.cart.repository.CartItemRepository;
import com.veltrizkart.cart.repository.CartRepository;
import com.veltrizkart.product.entity.Product;
import com.veltrizkart.product.entity.Product.ProductStatus;
import com.veltrizkart.product.repository.ProductRepository;
import com.veltrizkart.user.entity.User;
import com.veltrizkart.user.repository.UserRepository;

@Service
@Transactional
public class CartService {
    private final CartRepository cartRepository;
    private final CartItemRepository itemRepository;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;

    public CartService(CartRepository cartRepository, CartItemRepository itemRepository,
            ProductRepository productRepository, UserRepository userRepository) {
        this.cartRepository = cartRepository;
        this.itemRepository = itemRepository;
        this.productRepository = productRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public CartResponse get(String email) { return toResponse(getCart(email)); }

    public CartResponse add(String email, CartItemRequest request) {
        Cart cart = getCart(email);
        Product product = approvedProduct(request.productId());
        CartItem item = itemRepository.findByCartIdAndProductId(cart.getId(), product.getId())
                .orElseGet(() -> { CartItem created = new CartItem(); created.setCart(cart); created.setProduct(product); created.setQuantity(0); return created; });
        item.setQuantity(item.getQuantity() + request.quantity());
        itemRepository.save(item);
        return toResponse(cart);
    }

    public CartResponse update(String email, Long itemId, int quantity) {
        if (quantity < 1) throw new IllegalArgumentException("Quantity must be at least 1");
        Cart cart = getCart(email);
        CartItem item = itemRepository.findByIdAndCartId(itemId, cart.getId())
                .orElseThrow(() -> new IllegalArgumentException("Cart item not found"));
        approvedProduct(item.getProduct().getId());
        item.setQuantity(quantity);
        itemRepository.save(item);
        return toResponse(cart);
    }

    public void remove(String email, Long itemId) {
        Cart cart = getCart(email);
        CartItem item = itemRepository.findByIdAndCartId(itemId, cart.getId())
                .orElseThrow(() -> new IllegalArgumentException("Cart item not found"));
        itemRepository.delete(item);
    }

    public void clear(String email) {
        Cart cart = getCart(email);
        itemRepository.deleteAll(itemRepository.findByCartId(cart.getId()));
    }

    private Cart getCart(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));
        return cartRepository.findByUserId(user.getId()).orElseGet(() -> {
            Cart cart = new Cart(); cart.setUser(user); return cartRepository.save(cart);
        });
    }

    private Product approvedProduct(Long id) {
        return productRepository.findByIdAndStatusAndActiveTrue(id, ProductStatus.APPROVED)
                .orElseThrow(() -> new IllegalStateException("Product is not available for purchase"));
    }

    private CartResponse toResponse(Cart cart) {
        List<CartItemResponse> items = itemRepository.findByCartId(cart.getId()).stream()
                .map(item -> new CartItemResponse(item.getId(), item.getProduct().getId(), item.getProduct().getName(), item.getProduct().getPrice(), item.getQuantity(), item.getProduct().getPrice().multiply(BigDecimal.valueOf(item.getQuantity()))))
                .toList();
        BigDecimal total = items.stream().map(CartItemResponse::lineTotal).reduce(BigDecimal.ZERO, BigDecimal::add);
        return new CartResponse(items, total);
    }
}
