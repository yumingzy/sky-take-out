package com.sky.service.impl;

import com.alibaba.fastjson.JSON;
import com.github.pagehelper.Page;
import com.github.pagehelper.PageHelper;
import com.sky.constant.MessageConstant;
import com.sky.context.BaseContext;
import com.sky.dto.*;
import com.sky.entity.AddressBook;
import com.sky.entity.OrderDetail;
import com.sky.entity.Orders;
import com.sky.entity.ShoppingCart;
import com.sky.exception.AddressBookBusinessException;
import com.sky.exception.OrderBusinessException;
import com.sky.exception.ShoppingCartBusinessException;
import com.sky.mapper.*;
import com.sky.result.PageResult;
import com.sky.service.OrdersService;
import com.sky.utils.WeChatPayUtil;
import com.sky.vo.OrderStatisticsVO;
import com.sky.vo.OrderSubmitVO;
import com.sky.vo.OrderVO;
import com.sky.websocket.WebSocketServer;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@Slf4j
public class OrdersServiceImpl implements OrdersService {
    @Autowired
    AddressBookMapper addressBookMapper;
    @Autowired
    ShoppingCartMapper shoppingCartMapper;
    @Autowired
    OrdersMapper ordersMapper;
    @Autowired
    OrderDetailsMapper orderDetailsMapper;
    @Autowired
    private WeChatPayUtil weChatPayUtil;
    @Autowired
    private WebSocketServer webSocketServer;

    @Transactional
    public OrderSubmitVO submitOrder(OrdersSubmitDTO ordersSubmitDTO) {
        //异常情况的处理（收货地址为空、超出配送范围、购物车为空）
        AddressBook addressBook = addressBookMapper.getById(ordersSubmitDTO.getAddressBookId());
        if(addressBook==null){
            throw new AddressBookBusinessException(MessageConstant.ADDRESS_BOOK_IS_NULL);
        }
        Long userId = BaseContext.getCurrentId();
        ShoppingCart shoppingCart=new ShoppingCart();
        shoppingCart.setUserId(userId);

        //查看购物车是否为空
        List<ShoppingCart> shoppingCartList = shoppingCartMapper.list(shoppingCart);
        if(shoppingCartList==null){
            throw new ShoppingCartBusinessException(MessageConstant.SHOPPING_CART_IS_NULL);
        }
        //构造订单数据
        Orders order=new Orders();
        BeanUtils.copyProperties(ordersSubmitDTO,order);
        order.setOrderTime(LocalDateTime.now());
        order.setAddress(addressBook.getDetail());
        order.setPhone(addressBook.getPhone());
        order.setConsignee(addressBook.getConsignee());
        order.setNumber(String.valueOf(System.currentTimeMillis()));
        order.setUserId(userId);
        order.setStatus(Orders.PENDING_PAYMENT);
        order.setPayStatus(Orders.UN_PAID);
        //向订单表插入一条数据
        ordersMapper.insert(order);

        //向订单中的商品插入购物车中的商品数据,以及将当前订单的Id赋给每个商品,建立联系
        List<OrderDetail> orderDetailList=new ArrayList<>();
        for (ShoppingCart cart : shoppingCartList) {
            OrderDetail orderDetail=new OrderDetail();
            BeanUtils.copyProperties(cart,orderDetail);
            orderDetail.setOrderId(order.getId());
            orderDetailList.add(orderDetail);
        }

        //向订单中的商品明细表中插入n条数据
        orderDetailsMapper.insertBatch(orderDetailList);

        //清空购物车
        shoppingCartMapper.delete(shoppingCart);

        //向前端返回,回显数据
        OrderSubmitVO orderSubmitVO=OrderSubmitVO.builder()
                .id(userId)
                .orderTime(order.getOrderTime())
                .orderAmount(order.getAmount())
                .orderNumber(order.getNumber())
                .build();

        return orderSubmitVO;
    }
    /**
     * 历史订单查询
     * @param ordersPageQueryDTO
     * @return
     */
    @Override
    public PageResult historyOrdersQuery(OrdersPageQueryDTO ordersPageQueryDTO) {
        PageHelper.startPage(ordersPageQueryDTO.getPage(),ordersPageQueryDTO.getPageSize());
        ordersPageQueryDTO.setUserId(BaseContext.getCurrentId());
        Page<Orders> page= ordersMapper.pageQuery(ordersPageQueryDTO);
        List<OrderVO> orderVOList=new ArrayList<>();
        if(page!=null&&page.size()!=0){
            for (Orders order : page) {
                List<OrderDetail> orderDetailList=orderDetailsMapper.getByOrderId(order.getId());
                OrderVO orderVO=new OrderVO();
                BeanUtils.copyProperties(order,orderVO);
                orderVO.setOrderDetailList(orderDetailList);
                orderVOList.add(orderVO);
            }

        }
        return new PageResult(page.getTotal(),orderVOList);
    }

    @Override
    public OrderVO getHistoryOrdersDetail(Long id) {
        Orders orders=new Orders();
        orders.setUserId(BaseContext.getCurrentId());
        orders.setId(id);

        orders= ordersMapper.getById(orders);
        List<OrderDetail> orderDetails = orderDetailsMapper.getByOrderId(orders.getId());
        OrderVO orderVO=new OrderVO();
        BeanUtils.copyProperties(orders,orderVO);
        orderVO.setOrderDetailList(orderDetails);
        return orderVO;
    }

    @Override
    public void cancelOrders(Long id) {
        Orders orders=new Orders();
        orders.setUserId(BaseContext.getCurrentId());
        orders.setId(id);
        orders.setStatus(Orders.CANCELLED);
        orders.setCancelTime(LocalDateTime.now());
        ordersMapper.update(orders);
    }

    @Transactional
    public void ordersOneMore(Long id) {
        Orders orders=new Orders();
        orders.setId(id);
        orders.setUserId(BaseContext.getCurrentId());
        orders= ordersMapper.getById(orders);
        List<OrderDetail> orderDetails = orderDetailsMapper.getByOrderId(orders.getId());
        List<ShoppingCart> shoppingCartList = orderDetails.stream().map(x -> {
            ShoppingCart shoppingCart = new ShoppingCart();
            BeanUtils.copyProperties(x, shoppingCart, "id");
            shoppingCart.setUserId(BaseContext.getCurrentId());
            shoppingCart.setCreateTime(LocalDateTime.now());
            return shoppingCart;
        }).collect(Collectors.toList());
        shoppingCartMapper.insertBatch(shoppingCartList);

    }
    /**
     * 订单查询
     * @param ordersPageQueryDTO
     * @return
     */
    @Override
    public PageResult conditionSearch(OrdersPageQueryDTO ordersPageQueryDTO) {
        PageHelper.startPage(ordersPageQueryDTO.getPage(),ordersPageQueryDTO.getPageSize());
        Page<Orders> page = ordersMapper.pageQuery(ordersPageQueryDTO);
        List<OrderVO> orderVOList = getOrderVOList(page);
        return new PageResult(page.getTotal(),orderVOList);
    }
    /**
     * 各个状态的订单数量统计
     * @return
     */
    @Override
    public OrderStatisticsVO statusStatistics() {
        List<Orders> ordersList=ordersMapper.getAll();
        Integer toBeConfirmed=0;
        Integer confirmed=0;
        Integer deliveryInProgress=0;
        for (Orders orders : ordersList) {
            Integer status=orders.getStatus();
            if(status==Orders.TO_BE_CONFIRMED) toBeConfirmed++;
            if(status==Orders.CONFIRMED) confirmed++;
            if(status==Orders.DELIVERY_IN_PROGRESS) deliveryInProgress++;
        }
        OrderStatisticsVO orderStatisticsVO = new OrderStatisticsVO();
        orderStatisticsVO.setToBeConfirmed(toBeConfirmed);
        orderStatisticsVO.setConfirmed(confirmed);
        orderStatisticsVO.setDeliveryInProgress(deliveryInProgress);
        return orderStatisticsVO;
    }
    /**
     * 查询订单详情
     * @param id
     * @return
     */
    @Override
    public OrderVO getOrderDetails(Long id) {
        Orders orders=new OrderVO();
        orders.setId(id);
        orders = ordersMapper.getById(orders);
        List<OrderDetail> orderDetails = orderDetailsMapper.getByOrderId(orders.getId());
        OrderVO orderVO=new OrderVO();
        BeanUtils.copyProperties(orders,orderVO);
        orderVO.setOrderDetailList(orderDetails);
        return orderVO;
    }
    /**
     * 接单
     * @param ordersConfirmDTO
     */
    @Override
    public void orderConfirm(OrdersConfirmDTO ordersConfirmDTO) {
        Orders orders=new Orders();
        BeanUtils.copyProperties(ordersConfirmDTO,orders);
        orders.setStatus(Orders.CONFIRMED);
        ordersMapper.update(orders);
    }
    /**
     * 拒单
     * @param ordersRejectionDTO
     */

    public void orderRejection(OrdersRejectionDTO ordersRejectionDTO) {
        Orders orders=new Orders();
        BeanUtils.copyProperties(ordersRejectionDTO,orders);
        //只有订单存在,而且订单状态为未接单才可以拒单,否则报错
        Orders ordersDB = ordersMapper.getById(orders);
        if(ordersDB==null||!ordersDB.getStatus().equals(Orders.TO_BE_CONFIRMED)){
            throw new OrderBusinessException(MessageConstant.ORDER_STATUS_ERROR);
        }
        //商家拒单,如果用户已经支付需要退款,资质不够,用不了
//        Integer payStatus = ordersDB.getPayStatus();
//        if(payStatus.equals(Orders.PAID)){
//            //用户已支付，需要退款
//            String refund = weChatPayUtil.refund(
//                    ordersDB.getNumber(),
//                    ordersDB.getNumber(),
//                    new BigDecimal(0.01),
//                    new BigDecimal(0.01));
//            log.info("申请退款：{}", refund);
//        }
        orders.setStatus(Orders.CANCELLED);
        orders.setCancelTime(LocalDateTime.now());
        ordersMapper.update(orders);
    }
    /**
     * 取消订单
     * @param ordersCancelDTO
     */
    @Override
    public void orderCancel(OrdersCancelDTO ordersCancelDTO) {
        Orders orders=new Orders();
        BeanUtils.copyProperties(ordersCancelDTO,orders);
        Orders ordersDB = ordersMapper.getById(orders);
        if(ordersDB==null||!ordersDB.getStatus().equals(Orders.CONFIRMED)){
            throw new OrderBusinessException(MessageConstant.ORDER_STATUS_ERROR);
        }
        //商家取消订单,如果用户已经支付需要退款,资质不够,用不了
//        Integer payStatus = ordersDB.getPayStatus();
//        if(payStatus.equals(Orders.PAID)){
//            //用户已支付，需要退款
//            String refund = weChatPayUtil.refund(
//                    ordersDB.getNumber(),
//                    ordersDB.getNumber(),
//                    new BigDecimal(0.01),
//                    new BigDecimal(0.01));
//            log.info("申请退款：{}", refund);
//        }
        orders.setStatus(Orders.CANCELLED);
        orders.setCancelTime(LocalDateTime.now());
        ordersMapper.update(orders);
    }
    /**
     * 派送订单
     * @param id
     */
    @Override
    public void orderDelivery(Long id) {
        Orders orders=new Orders();
        orders.setId(id);
        Orders ordersDB = ordersMapper.getById(orders);
        if(ordersDB==null||!ordersDB.getStatus().equals(Orders.CONFIRMED)){
            throw new OrderBusinessException(MessageConstant.ORDER_STATUS_ERROR);
        }
        orders.setStatus(Orders.DELIVERY_IN_PROGRESS);
        ordersMapper.update(orders);
    }
    /**
     * 完成订单
     * @param id
     */
    @Override
    public void orderComplete(Long id) {
        Orders orders=new Orders();
        orders.setId(id);
        Orders ordersDB = ordersMapper.getById(orders);
        if(ordersDB==null||!ordersDB.getStatus().equals(Orders.DELIVERY_IN_PROGRESS)){
            throw new OrderBusinessException(MessageConstant.ORDER_STATUS_ERROR);
        }
        orders.setStatus(Orders.COMPLETED);
        orders.setDeliveryTime(LocalDateTime.now());
        ordersMapper.update(orders);
    }

    /**
     * 用户催单
     * @param id
     */
    public void reminder(Long id) {
        Orders orders=new Orders();
        orders.setId(id);
        Orders ordersDB = ordersMapper.getById(orders);
        if (ordersDB==null){
            throw new OrderBusinessException(MessageConstant.ORDER_NOT_FOUND);
        }
        Map map=new HashMap<>();
        map.put("type",2);////2代表用户催单
        map.put("orderId",ordersDB.getId());
        map.put("content","订单号:"+ordersDB.getNumber());
        webSocketServer.sendToAllClient(JSON.toJSONString(map));
    }

    /**
     * 将订单中的所有商品按,名字加数目的格式,转换成字符串,
     * 最后将所有商品的字符串列表变成一个字符串
     * @param orders
     * @return
     */
    private String getOrderDishes(Orders orders){
        List<OrderDetail> orderDetails = orderDetailsMapper.getByOrderId(orders.getId());
        List<String> stringList = orderDetails.stream().map(x -> {
            String orderDishes = x.getName() + "*" + x.getNumber() + ";";
            return orderDishes;
        }).collect(Collectors.toList());
        return String.join("",stringList);
    }

    /**
     * 将分页查询到的所有订单,转换成前端需要的VO
     * @param page
     * @return
     */
    private List<OrderVO> getOrderVOList(Page<Orders> page){
        List<Orders> ordersList = page.getResult();
        List<OrderVO> orderVOList=new ArrayList<>();
        if(!CollectionUtils.isEmpty(ordersList)){
            for (Orders orders : ordersList) {
                OrderVO orderVO=new OrderVO();
                BeanUtils.copyProperties(orders,orderVO);
                String orderDishes=getOrderDishes(orders);
                orderVO.setOrderDishes(orderDishes);
                orderVOList.add(orderVO);
            }
        }
        return orderVOList;
    }
}
