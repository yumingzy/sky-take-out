package com.sky.service.impl;

import com.sky.entity.Orders;
import com.sky.mapper.OrdersMapper;
import com.sky.mapper.UserMapper;
import com.sky.service.ReportService;
import com.sky.vo.OrderReportVO;
import com.sky.vo.OrderStatisticsVO;
import com.sky.vo.TurnoverReportVO;
import com.sky.vo.UserReportVO;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Component
@Slf4j
public class ReportServiceImpl implements ReportService {

    @Autowired
    private OrdersMapper ordersMapper;
    @Autowired
    private UserMapper userMapper;
    /**
     * 根据时间区间统计营业额
     * @param begin
     * @param end
     * @return
     */

    public TurnoverReportVO getTurnover(LocalDate begin, LocalDate end) {
        List<LocalDate> dateList=new ArrayList<>();
        dateList.add(begin);
        while (!begin.equals(end)){
            begin=begin.plusDays(1);
            dateList.add(begin);
        }
        List<Double> turnoverList=new ArrayList<>();
        for (LocalDate localDate : dateList) {
            LocalDateTime beginTimeOnOneDay=LocalDateTime.of(localDate, LocalTime.MIN);
            LocalDateTime endTimeOnOneDay=LocalDateTime.of(localDate,LocalTime.MAX);
            Map map=new HashMap();
            map.put("status", Orders.COMPLETED);
            map.put("begin",beginTimeOnOneDay);
            map.put("end",endTimeOnOneDay);
            Double turnover=ordersMapper.sumByMap(map);
            log.info("单日营业额{}",turnover);
            turnover=turnover==null?0.0:turnover;
            turnoverList.add(turnover);
        }


        return TurnoverReportVO.builder()
                .dateList(StringUtils.join(dateList,","))
                .turnoverList(StringUtils.join(turnoverList,","))
                .build();
    }
    /**
     * 用户统计接口
     * @param begin
     * @param end
     * @return
     */
    @Override
    public UserReportVO getUserStatistics(LocalDate begin, LocalDate end) {
        List<LocalDate> dateList=new ArrayList<>();
        dateList.add(begin);
        while(!begin.equals(end)){
            begin=begin.plusDays(1);
            dateList.add(begin);
        }
        List<Integer> currentDayNewUsersList=new ArrayList<>();
        List<Integer> beforeAndCurrentDayAllUsersList=new ArrayList<>();
        for (LocalDate localDate : dateList) {
            LocalDateTime beginTimeOnOneDay=LocalDateTime.of(localDate,LocalTime.MIN);
            LocalDateTime endTimeOnOneDay=LocalDateTime.of(localDate,LocalTime.MAX);
            Map map=new HashMap<>();
            map.put("end",endTimeOnOneDay);
            Integer beforeAndCurrentDayAllUsers=userMapper.countByMap(map);
            map.put("begin",beginTimeOnOneDay);
            Integer currentDayNewUsers=userMapper.countByMap(map);
            currentDayNewUsersList.add(currentDayNewUsers);
            beforeAndCurrentDayAllUsersList.add(beforeAndCurrentDayAllUsers);
        }

        return UserReportVO.builder()
                .dateList(StringUtils.join(dateList,","))
                .newUserList(StringUtils.join(currentDayNewUsersList,","))
                .totalUserList(StringUtils.join(beforeAndCurrentDayAllUsersList,","))
                .build();
    }
    /**
     * 订单统计接口
     * @param begin
     * @param end
     * @return
     */
    @Override
    public OrderReportVO getOrdersStatistics(LocalDate begin, LocalDate end) {
        List<LocalDate> dateList=new ArrayList<>();
        dateList.add(begin);
        while(!begin.equals(end)){
            begin=begin.plusDays(1);
            dateList.add(begin);
        }
        List<Integer> todayOrdersList=new ArrayList<>();
        List<Integer> todayValidOrdersList=new ArrayList<>();
        for (LocalDate localDate : dateList) {
            LocalDateTime beginTimeOnOneDay=LocalDateTime.of(localDate,LocalTime.MIN);
            LocalDateTime endTimeOnOneDay=LocalDateTime.of(localDate,LocalTime.MAX);
            Integer todayOrders=ordersMapper.getOrdersCount(beginTimeOnOneDay,endTimeOnOneDay,null);
            Integer todayValidOrders=ordersMapper.getOrdersCount(beginTimeOnOneDay,endTimeOnOneDay,Orders.COMPLETED);
            todayOrdersList.add(todayOrders);
            todayValidOrdersList.add(todayValidOrders);
        }
        Integer totalOrders=todayOrdersList.stream().reduce(Integer::sum).get();
        Integer totalValidOrders = todayValidOrdersList.stream().reduce(Integer::sum).get();
        Double orderCompletionRate=0.0;
        if(totalOrders!=0){
            orderCompletionRate=totalValidOrders.doubleValue()/totalOrders;
        }
        return OrderReportVO.builder()
                .dateList(StringUtils.join(dateList,","))
                .orderCountList(StringUtils.join(todayOrdersList,","))
                .validOrderCountList(StringUtils.join(todayValidOrdersList,","))
                .totalOrderCount(totalOrders)
                .validOrderCount(totalValidOrders)
                .orderCompletionRate(orderCompletionRate)
                .build();
    }
}
