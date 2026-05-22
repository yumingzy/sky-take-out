package com.sky.mapper;

import com.sky.annotation.AutoFill;
import com.sky.entity.SetmealDish;
import com.sky.enumeration.OperationType;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

@Mapper
public interface SetmealDishMapper {
    void insert(List<SetmealDish> setmealDishes);

    void deleteBySetmealIds(List<Long> ids);

    List<SetmealDish> getBySetmealId(Long id);

    void deleteBySetmealId(Long id);
}
