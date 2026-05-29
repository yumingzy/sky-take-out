package com.sky.service.impl;

import com.sky.dto.GoodsSalesDTO;
import com.sky.entity.Orders;
import com.sky.mapper.OrdersMapper;
import com.sky.mapper.UserMapper;
import com.sky.service.ReportService;
import com.sky.service.WorkspaceService;
import com.sky.vo.*;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang.StringUtils;
import org.apache.poi.xssf.usermodel.XSSFRow;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import javax.servlet.ServletOutputStream;
import javax.servlet.http.HttpServletResponse;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Component
@Slf4j
public class ReportServiceImpl implements ReportService {

    @Autowired
    private OrdersMapper ordersMapper;
    @Autowired
    private UserMapper userMapper;
    @Autowired
    private WorkspaceService workspaceService;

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
            Map map=new HashMap<>();
            map.put("begin",beginTimeOnOneDay);
            map.put("end",endTimeOnOneDay);
            Integer todayOrders=ordersMapper.getOrdersCount(map);
            map.put("status",Orders.COMPLETED);
            Integer todayValidOrders=ordersMapper.getOrdersCount(map);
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
    /**
     * 查询销量排名top10接口
     * @param begin
     * @param end
     * @return
     */
    @Override
    public SalesTop10ReportVO getSalesTop10(LocalDate begin, LocalDate end) {
        LocalDateTime beginTimeOnOneDay=LocalDateTime.of(begin,LocalTime.MIN);
        LocalDateTime endTimeOnOneDay = LocalDateTime.of(end, LocalTime.MAX);
        List<GoodsSalesDTO> goodsSalesDTOList=ordersMapper.getSalesTop10(beginTimeOnOneDay,endTimeOnOneDay);

        String nameList=
                StringUtils.join(goodsSalesDTOList.stream().map(GoodsSalesDTO::getName).collect(Collectors.toList()),",");
        String numberList=
                StringUtils.join(goodsSalesDTOList.stream().map(GoodsSalesDTO::getNumber).collect(Collectors.toList()),",");
        return SalesTop10ReportVO.builder()
                .nameList(nameList)
                .numberList(numberList)
                .build();
    }
    /**
     * 导出近30天的运营数据报表"
     * @param response
     */
    @Override
    public void exportBusinessData(HttpServletResponse response) {
        LocalDate now = LocalDate.now();
        LocalDate begin = now.minusDays(30);
        LocalDate end = now.minusDays(1);
        LocalDateTime beginTime = LocalDateTime.of(begin, LocalTime.MIN);
        LocalDateTime endTime = LocalDateTime.of(end, LocalTime.MAX);
        BusinessDataVO businessData = workspaceService.getBusinessData(beginTime, endTime);


        try {
            FileInputStream in = new FileInputStream(new File("D:\\heima\\运营数据报表模板.xlsx"));
            XSSFWorkbook excel= new XSSFWorkbook(in);
            XSSFSheet sheet = excel.getSheetAt(0);
            XSSFRow row2 = sheet.getRow(1);
            row2.getCell(1).setCellValue(begin+"至"+end);
            XSSFRow row4 = sheet.getRow(3);
            row4.getCell(2).setCellValue(businessData.getTurnover());
            row4.getCell(4).setCellValue(businessData.getOrderCompletionRate());
            row4.getCell(6).setCellValue(businessData.getNewUsers());
            XSSFRow row5 = sheet.getRow(4);
            row5.getCell(2).setCellValue(businessData.getValidOrderCount());
            row5.getCell(4).setCellValue(businessData.getUnitPrice());
            XSSFRow row8 = sheet.getRow(7);
            for (int i = 0; i < 30; i++) {
                LocalDate todayDate=begin.plusDays(i);
                BusinessDataVO todayBusinessData = workspaceService.getBusinessData(LocalDateTime.of(todayDate, LocalTime.MIN),
                        LocalDateTime.of(todayDate, LocalTime.MAX));
                XSSFRow todayRow = sheet.getRow(7 + i);
                todayRow.getCell(1).setCellValue(todayDate.toString());
                todayRow.getCell(2).setCellValue(todayBusinessData.getTurnover());
                todayRow.getCell(3).setCellValue(todayBusinessData.getValidOrderCount());
                todayRow.getCell(4).setCellValue(todayBusinessData.getOrderCompletionRate());
                todayRow.getCell(5).setCellValue(todayBusinessData.getUnitPrice());
                todayRow.getCell(6).setCellValue(todayBusinessData.getNewUsers());


            }
            ServletOutputStream out = response.getOutputStream();
            excel.write(out);
            out.flush();
            out.close();
            excel.close();
        } catch (IOException e) {
            throw new RuntimeException(e);
        }

    }
}
