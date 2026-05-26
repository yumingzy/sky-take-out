package com.sky.mapper;

import com.sky.entity.ShoppingCart;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

@Mapper
public interface ShoppingCartMapper {
    /**
     * 查看购物车商品
     * @param shoppingCart
     * @return
     */
    List<ShoppingCart> list(ShoppingCart shoppingCart);
    /**
     * 减少购物车商品数量
     * @param shoppingCart
     * @return
     */
    void updateNumberById(ShoppingCart shoppingCart);
    /**
     * 删除购物车商品
     * @param shoppingCart
     */
    void insert(ShoppingCart shoppingCart);
    /**
     * 删除购物车商品
     * @param shoppingCart
     */
    void delete(ShoppingCart shoppingCart);

    void insertBatch(List<ShoppingCart> shoppingCartList);
}
