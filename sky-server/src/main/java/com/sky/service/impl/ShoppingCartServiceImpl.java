package com.sky.service.impl;

import com.sky.context.BaseContext;
import com.sky.dto.ShoppingCartDTO;
import com.sky.entity.Dish;
import com.sky.entity.ShoppingCart;
import com.sky.mapper.DishMapper;
import com.sky.mapper.SetmealMapper;
import com.sky.mapper.ShoppingCartMapper;
import com.sky.service.ShoppingCartService;
import com.sky.vo.SetmealVO;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class ShoppingCartServiceImpl implements ShoppingCartService {
    @Autowired
    private ShoppingCartMapper shoppingCartMapper;
    @Autowired
    private DishMapper dishMapper;
    @Autowired
    private SetmealMapper setmealMapper;
    /**
     * 添加购物车
     * @param shoppingCartDTO
     */
    public void add(ShoppingCartDTO shoppingCartDTO) {
        //先确认是哪个用户的购物车
        ShoppingCart shoppingCart=new ShoppingCart();
        BeanUtils.copyProperties(shoppingCartDTO,shoppingCart);
        shoppingCart.setUserId(BaseContext.getCurrentId());
        //判断购物车中是否已存在该商品
        List<ShoppingCart> shoppingCartList=shoppingCartMapper.list(shoppingCart);

        //如果已经存在就数量加1
        if(shoppingCartList!=null&&shoppingCartList.size()==1){
            shoppingCart=shoppingCartList.get(0);
            shoppingCart.setNumber(shoppingCart.getNumber()+1);
            shoppingCartMapper.updateNumberById(shoppingCart);
        }else {
            //如果不存在就插入数据,数量是1

            //判断当前添加的是菜品还是套餐,并将其基本数据插入进购物车表
            if(shoppingCart.getDishId()!=null){
                //添加的是菜品
                Dish dish = dishMapper.getById(shoppingCart.getDishId());
                shoppingCart.setName(dish.getName());
                shoppingCart.setImage(dish.getImage());
                shoppingCart.setAmount(dish.getPrice());
            }else {
                //添加的是套餐
                SetmealVO setmeal = setmealMapper.getById(shoppingCart.getSetmealId());
                shoppingCart.setAmount(setmeal.getPrice());
                shoppingCart.setImage(setmeal.getImage());
                shoppingCart.setName(setmeal.getName());
            }
            shoppingCart.setNumber(1);
            shoppingCart.setCreateTime(LocalDateTime.now());
            shoppingCartMapper.insert(shoppingCart);


        }
    }
    /**
     * 查看当前用户的购物车
     * @return
     */
    @Override
    public List<ShoppingCart> list(Long userId) {
        ShoppingCart shoppingCart=ShoppingCart.builder()
                .userId(userId)
                .build();
        return shoppingCartMapper.list(shoppingCart);
    }
    /**
     * 清空购物车
     *
     */
    @Override
    public void delete(Long currentId) {
        ShoppingCart shoppingCart=ShoppingCart.builder()
                .userId(currentId)
                .build();

        shoppingCartMapper.delete(shoppingCart);
    }
    /**
     * 删除指定购物车商品
     *
     */
    @Override
    public void subtract(ShoppingCartDTO shoppingCartDTO) {
        Long currentId = BaseContext.getCurrentId();
        ShoppingCart shoppingCart=new ShoppingCart();
        BeanUtils.copyProperties(shoppingCartDTO,shoppingCart);
        shoppingCart.setUserId(currentId);

        //判段当前要删除的商品的数量是否已经只剩1个
        List<ShoppingCart> shoppingCartList = shoppingCartMapper.list(shoppingCart);
        shoppingCart=shoppingCartList.get(0);
        Integer number = shoppingCart.getNumber();
        if(number==1){
            //是,则直接删除
            shoppingCartMapper.delete(shoppingCart);
        }else {
            //否,则数字减1
            shoppingCart.setNumber(shoppingCart.getNumber()-1);
            shoppingCartMapper.updateNumberById(shoppingCart);
        }
    }
}
