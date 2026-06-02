package com.ndt.ecommerce.cart.service;

import com.ndt.ecommerce.cart.dto.request.AddCartItemRequest;
import com.ndt.ecommerce.cart.dto.request.UpdateCartItemRequest;
import com.ndt.ecommerce.cart.entity.Cart;
import com.ndt.ecommerce.cart.entity.CartItem;
import com.ndt.ecommerce.cart.repository.CartItemRepository;
import com.ndt.ecommerce.cart.repository.CartRepository;
import com.ndt.ecommerce.common.exception.BadRequestException;
import com.ndt.ecommerce.common.exception.ResourceNotFoundException;
import com.ndt.ecommerce.product.entity.Product;
import com.ndt.ecommerce.product.enums.ProductStatus;
import com.ndt.ecommerce.product.repository.ProductRepository;
import com.ndt.ecommerce.security.SecurityUtils;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class CartServiceTest {

    @Mock
    private CartRepository cartRepository;
    @Mock
    private CartItemRepository cartItemRepository;
    @Mock
    private ProductRepository productRepository;

    @InjectMocks
    private CartService cartService;

    private MockedStatic<SecurityUtils> securityUtilsMock;
    private Cart testCart;
    private Product testProduct;

    @BeforeEach
    void setUp() {
        securityUtilsMock = mockStatic(SecurityUtils.class);
        securityUtilsMock.when(SecurityUtils::getCurrentUserId).thenReturn(1L);

        testCart = new Cart();
        testCart.setId(1L);

        testProduct = new Product();
        testProduct.setId(1L);
        testProduct.setStatus(ProductStatus.ACTIVE);
        testProduct.setStockQuantity(10);
    }

    @AfterEach
    void tearDown() {
        securityUtilsMock.close();
    }

    @Test
    void addItem_newProduct_shouldCreateCartItem() {
        AddCartItemRequest request = new AddCartItemRequest(1L, 2);
        when(cartRepository.findByUserId(1L)).thenReturn(Optional.of(testCart));
        when(productRepository.findById(1L)).thenReturn(Optional.of(testProduct));
        when(cartItemRepository.findByCartIdAndProductId(1L, 1L)).thenReturn(Optional.empty());

        cartService.addItem(request);

        verify(cartItemRepository).save(any(CartItem.class));
    }

    @Test
    void addItem_existingProduct_shouldIncreaseQuantity() {
        AddCartItemRequest request = new AddCartItemRequest(1L, 2);
        CartItem existingItem = new CartItem();
        existingItem.setQuantity(3);
        
        when(cartRepository.findByUserId(1L)).thenReturn(Optional.of(testCart));
        when(productRepository.findById(1L)).thenReturn(Optional.of(testProduct));
        when(cartItemRepository.findByCartIdAndProductId(1L, 1L)).thenReturn(Optional.of(existingItem));

        cartService.addItem(request);

        verify(cartItemRepository).save(existingItem);
        assert(existingItem.getQuantity() == 5);
    }

    @Test
    void addItem_quantityExceedsStock_shouldThrowBadRequestException() {
        AddCartItemRequest request = new AddCartItemRequest(1L, 15);
        when(cartRepository.findByUserId(1L)).thenReturn(Optional.of(testCart));
        when(productRepository.findById(1L)).thenReturn(Optional.of(testProduct));
        when(cartItemRepository.findByCartIdAndProductId(1L, 1L)).thenReturn(Optional.empty());

        assertThrows(BadRequestException.class, () -> cartService.addItem(request));
    }

    @Test
    void updateItem_quantityExceedsStock_shouldThrowBadRequestException() {
        UpdateCartItemRequest request = new UpdateCartItemRequest(15);
        CartItem existingItem = new CartItem();
        existingItem.setCart(testCart);
        existingItem.setProduct(testProduct);
        
        when(cartRepository.findByUserId(1L)).thenReturn(Optional.of(testCart));
        when(cartItemRepository.findByIdAndCartId(1L, 1L)).thenReturn(Optional.of(existingItem));

        assertThrows(BadRequestException.class, () -> cartService.updateItem(1L, request));
    }

    @Test
    void removeItem_notBelongToCurrentUserCart_shouldThrowResourceNotFoundException() {
        when(cartRepository.findByUserId(1L)).thenReturn(Optional.of(testCart));
        when(cartItemRepository.findByIdAndCartId(1L, 1L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> cartService.removeItem(1L));
    }
}
