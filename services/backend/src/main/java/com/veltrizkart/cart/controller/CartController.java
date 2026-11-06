package com.veltrizkart.cart.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import com.veltrizkart.cart.dto.CartItemRequest;
import com.veltrizkart.cart.dto.CartResponse;
import com.veltrizkart.cart.service.CartService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/cart")
public class CartController {
    private final CartService cartService;
    public CartController(CartService cartService) { this.cartService = cartService; }

    @GetMapping
    public ResponseEntity<CartResponse> get(Authentication auth) { return ResponseEntity.ok(cartService.get(auth.getName())); }

    @PostMapping("/items")
    public ResponseEntity<CartResponse> add(Authentication auth, @Valid @RequestBody CartItemRequest request) { return ResponseEntity.ok(cartService.add(auth.getName(), request)); }

    @PutMapping("/items/{itemId}")
    public ResponseEntity<CartResponse> update(Authentication auth, @PathVariable Long itemId, @RequestParam int quantity) { return ResponseEntity.ok(cartService.update(auth.getName(), itemId, quantity)); }

    @DeleteMapping("/items/{itemId}")
    public ResponseEntity<Void> remove(Authentication auth, @PathVariable Long itemId) { cartService.remove(auth.getName(), itemId); return ResponseEntity.noContent().build(); }

    @DeleteMapping
    public ResponseEntity<Void> clear(Authentication auth) { cartService.clear(auth.getName()); return ResponseEntity.noContent().build(); }
}
