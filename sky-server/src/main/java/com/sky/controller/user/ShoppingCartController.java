package com.sky.controller.user;

import com.sky.context.BaseContext;
import com.sky.dto.ShoppingCartDTO;
import com.sky.entity.ShoppingCart;
import com.sky.result.Result;
import com.sky.service.ShoppingCartService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@Api(tags = "用户购物车相关接口")
@Slf4j
@RequestMapping("/user/shoppingCart")
public class ShoppingCartController {
    @Autowired
    private ShoppingCartService shoppingCartService;
    /**
     * 添加购物车商品
     * @param shoppingCartDTO
     * @return
     */
    @PostMapping("/add")
    @ApiOperation("添加购物车")
    public Result add(@RequestBody ShoppingCartDTO shoppingCartDTO){
        log.info("添加购物车{}",shoppingCartDTO);
        shoppingCartService.add(shoppingCartDTO);
        return Result.success();
    }

    /**
     * 查看当前用户的购物车
     * @return
     */
    @GetMapping("/list")
    @ApiOperation("查看当前用户的购物车")
    public Result<List<ShoppingCart>> list(){
        Long userId = BaseContext.getCurrentId();
        log.info("查看当前用户:{}的购物车",userId);
        List<ShoppingCart> shoppingCartList=shoppingCartService.list(userId);
        return Result.success(shoppingCartList);
    }

    /**
     * 清空购物车
     * @return
     */
    @DeleteMapping("/clean")
    @ApiOperation("清空购物车")
    public Result clean(){
        Long currentId = BaseContext.getCurrentId();
        shoppingCartService.delete(currentId);
        return Result.success();
    }

    /**
     * 删除指定购物车商品
     * @return
     */
    @PostMapping("/sub")
    @ApiOperation("删除指定购物车商品")
    public Result subtract(@RequestBody ShoppingCartDTO shoppingCartDTO){
        shoppingCartService.subtract(shoppingCartDTO);
        return Result.success();
    }
}
