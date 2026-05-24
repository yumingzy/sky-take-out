package com.sky.service;

import com.sky.dto.ShoppingCartDTO;
import com.sky.entity.ShoppingCart;

import java.util.List;

public interface ShoppingCartService {
    /**
     * 添加购物车
     * @param shoppingCartDTO
     */
    void add(ShoppingCartDTO shoppingCartDTO);
    /**
     * 查看当前用户的购物车
     * @return
     */
    List<ShoppingCart> list(Long userId);
    /**
     * 清空购物车
     *
     */
    void delete(Long currentId);
    /**
     * 删除指定购物车商品
     *
     */
    void subtract(ShoppingCartDTO shoppingCartDTO);
}
