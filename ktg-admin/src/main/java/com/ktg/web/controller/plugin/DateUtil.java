package com.ktg.web.controller.plugin;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;

public class DateUtil {

    /**
     * 生成随机时间
     *
     * @param beginDate
     * @param endDate
     * @return
     */
    public static Date randomDate(String beginDate, String endDate) {
        try {
            SimpleDateFormat format = new SimpleDateFormat("yyyy-MM-dd");
            Date start = format.parse(beginDate);// 构造开始日期
            Date end = format.parse(endDate);// 构造结束日期
            // getTime()表示返回自 1970 年 1 月 1 日 00:00:00 GMT 以来此 Date 对象表示的毫秒数。
            if (start.getTime() >= end.getTime()) {
                return null;
            }
            long date = random(start.getTime(), end.getTime());
            return new Date(date);
        } catch (Exception e) {
            e.printStackTrace();
        }
        return null;
    }

    public static long random(long begin, long end) {
        long rtn = begin + (long) (Math.random() * (end - begin));
        // 如果返回的是开始时间和结束时间，则递归调用本函数查找随机值
        if (rtn == begin || rtn == end) {
            return random(begin, end);
        }
        return rtn;
    }

    public static String getDateStr(Date date){
        SimpleDateFormat format = new SimpleDateFormat("yyyy-MM-dd");
        return format.format(date);
    }

    public static void main(String[] args) {
        Date randomDate = randomDate("2010-09-20", "2010-09-22");
        SimpleDateFormat format = new SimpleDateFormat("yyyy-MM-dd hh:mm:ss");
        String result = format.format(randomDate);
        System.out.println(result);
    }

    public static Date getCreatDate(Date date, int ducedays) {
        // 1. 获取当前日期

        // 2. 创建 Calendar 实例
        Calendar calendar = Calendar.getInstance();
        calendar.setTime(date); // 设置为当前日期


        // 3. 减去 7 天 (参数 -7 表示减去)
        calendar.add(Calendar.DATE, - ducedays);

        // 4. 获取减去后的日期
        Date sevenDaysAgo = calendar.getTime();

//        // 5. 格式化输出 (可选)
//        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
//        sdf.format(sevenDaysAgo);
        return sevenDaysAgo;
    }
}