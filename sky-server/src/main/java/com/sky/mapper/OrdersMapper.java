package com.sky.mapper;

import com.github.pagehelper.Page;
import com.sky.dto.GoodsSalesDTO;
import com.sky.dto.OrdersPageQueryDTO;
import com.sky.entity.Orders;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Mapper
public interface OrdersMapper {
    /**
     * 插入订单数据
     * @param order
     */
    void insert(Orders order);

    /**
     * 根据订单号查询订单
     * @param orderNumber
     */
    @Select("select * from orders where number = #{orderNumber}")
    Orders getByNumber(String orderNumber);

    /**
     * 修改订单信息
     * @param orders
     */
    void update(Orders orders);
    /**
     * 历史订单查询
     * @param ordersPageQueryDTO
     * @return
     */
    Page<Orders> pageQuery(OrdersPageQueryDTO ordersPageQueryDTO);

    Orders getById(Orders orders);

    /**
     * 查询所有订单
     * @return
     */
    @Select("select * from orders;")
    List<Orders> getAll();

    List<Orders> getByStatusAndOrdertimeGT(Integer pendingPayment, LocalDateTime time);
    /**
     * 根据动态条件统计营业额
     * @param map
     */
    Double sumByMap(Map map);
    /**
     * 订单统计接口
     * @param beginTimeOnOneDay
     * @param endTimeOnOneDay
     * @return
     */
    Integer getOrdersCount(LocalDateTime beginTimeOnOneDay, LocalDateTime endTimeOnOneDay, Integer status);

    List<GoodsSalesDTO> getSalesTop10(LocalDateTime beginTimeOnOneDay, LocalDateTime endTimeOnOneDay);
}
