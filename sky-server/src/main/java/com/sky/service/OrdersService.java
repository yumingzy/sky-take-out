package com.sky.service;

import com.sky.dto.*;
import com.sky.result.PageResult;
import com.sky.vo.OrderStatisticsVO;
import com.sky.vo.OrderSubmitVO;
import com.sky.vo.OrderVO;

public interface OrdersService {
    OrderSubmitVO submitOrder(OrdersSubmitDTO ordersSubmitDTO);
    /**
     * 历史订单查询
     * @param ordersPageQueryDTO
     * @return
     */
    PageResult historyOrdersQuery(OrdersPageQueryDTO ordersPageQueryDTO);

    OrderVO getHistoryOrdersDetail(Long id);

    void cancelOrders(Long id);

    void ordersOneMore(Long id);
    /**
     * 订单查询
     * @param ordersPageQueryDTO
     * @return
     */
    PageResult conditionSearch(OrdersPageQueryDTO ordersPageQueryDTO);

    OrderStatisticsVO statusStatistics();
    /**
     * 查询订单详情
     * @param id
     * @return
     */
    OrderVO getOrderDetails(Long id);
    /**
     * 接单
     * @param ordersConfirmDTO
     */
    void orderConfirm(OrdersConfirmDTO ordersConfirmDTO);
    /**
     * 拒单
     * @param ordersRejectionDTO
     */
    void orderRejection(OrdersRejectionDTO ordersRejectionDTO);
    /**
     * 取消订单
     * @param ordersCancelDTO
     */
    void orderCancel(OrdersCancelDTO ordersCancelDTO);
    /**
     * 派送订单
     * @param id
     */
    void orderDelivery(Long id);
    /**
     * 完成订单
     * @param id
     * @return
     */
    void orderComplete(Long id);
    /**
     * 用户催单
     * @param id
     */
    void reminder(Long id);
}
