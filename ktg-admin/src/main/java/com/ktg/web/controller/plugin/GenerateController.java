package com.ktg.web.controller.plugin;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.collection.CollectionUtil;
import com.ktg.common.constant.UserConstants;
import com.ktg.common.core.controller.BaseController;
import com.ktg.common.core.domain.AjaxResult;
import com.ktg.common.utils.StringUtils;
import com.ktg.mes.md.domain.MdItem;
import com.ktg.mes.md.domain.MdItemBatchConfig;
import com.ktg.mes.md.domain.MdProductBom;
import com.ktg.mes.md.domain.MdWorkstation;
import com.ktg.mes.md.service.IMdItemBatchConfigService;
import com.ktg.mes.md.service.IMdItemService;
import com.ktg.mes.md.service.IMdProductBomService;
import com.ktg.mes.md.service.IMdWorkstationService;
import com.ktg.mes.pro.domain.*;
import com.ktg.mes.pro.service.*;
import com.ktg.mes.wm.utils.WmBarCodeUtil;
import com.ktg.system.strategy.AutoCodeUtil;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.stream.Collectors;

import static com.ktg.web.controller.plugin.DateUtil.*;

/**
 * swagger 用户测试方法
 * 
 * @author ruoyi
 */
@Api("用户信息管理")
@RestController
@RequestMapping("/devops/genData")
public class GenerateController extends BaseController
{
    @Autowired
    private IProWorkorderService proWorkorderService;

    @Autowired
    private IProWorkorderBomService proWorkorderBomService;

    @Autowired
    private IMdProductBomService mdProductBomService;

    @Autowired
    private IMdItemBatchConfigService mdItemBatchConfigService;

    @Autowired
    private IProTaskService proTaskService;

    @Autowired
    private WmBarCodeUtil wmBarCodeUtil;

    @Autowired
    private IProRouteProductService proRouteProductService;

    @Autowired
    private IProRouteProcessService proRouteProcessService;

    @Autowired
    private IMdWorkstationService mdWorkstationService;

    @Autowired
    private IMdItemService mdItemService;


    @ApiOperation("创建订单")
    @GetMapping("/order")
    public AjaxResult autoOrder() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 10; i++) {
            order();
        }
        return AjaxResult.success("已执行10次", "已生成随机十条工单");
    }


    public AjaxResult order() {
        //初始化配置
        //订单随机范围
        int minQuantity = 1;
        int maxQuantity = 100;
        Random random2 = new Random();
        int quantity = random2.nextInt(maxQuantity - minQuantity + 1) + minQuantity;
        //订单日期范围

        //初始化日期 当前日期三个月内
        //随机ProWorkorder
        ProWorkorder proWorkorder = new ProWorkorder();
        //默认0
        proWorkorder.setParentId(0l);
        //工单编码
        do{
            proWorkorder.setWorkorderCode(getAutoCode("WORKORDER_CODE", null));
        } while (UserConstants.NOT_UNIQUE.equals(proWorkorderService.checkWorkorderCodeUnique(proWorkorder)));

        //工单类型
        proWorkorder.setWorkorderType("SELF");
        //来源类型
        proWorkorder.setOrderSource("STORE");
        //产品编号 随机选择产品
        //TODO
//        MdItem mdItem = new MdItem();
//        mdItem.setEnableFlag("Y");
//        List<MdItem> mdItemList = mdItemService.selectMdItemList(mdItem);
//        List<MdItem> productList = mdItemList.stream().filter(x-> org.apache.commons.lang3.StringUtils.equalsIgnoreCase(x.getItemOrProduct(),"PRODUCT")).collect(Collectors.toList());
//        Random random = new Random();
//        int randomIndex = random.nextInt(productList.size());
        //获取 生效的工艺路线，取随机工艺路线以及关联的产品
        ProRoute proRoute = new ProRoute();
        proRoute.setEnableFlag("Y");
        List<ProRoute> proRouteList = proRouteService.selectProRouteList(proRoute);
        Random random = new Random();
        int randomIndex = random.nextInt(proRouteList.size());
        ProRoute proRouteSelected = proRouteList.get(randomIndex);

        ProRouteProduct proRouteProduct = new ProRouteProduct();
        proRouteProduct.setRouteId(proRouteSelected.getRouteId());
        //根据工艺路线获取 关联的产品
        List<ProRouteProduct> productList = proRouteProductService.selectProRouteProductList(proRouteProduct);

        //取随机产品
        Random random3 = new Random();
        int randomIndex2 = random3.nextInt(proRouteList.size());
        ProRouteProduct product = productList.get(randomIndex2);


        proWorkorder.setProductCode(product.getItemCode());
        proWorkorder.setProductId(product.getItemId());
        proWorkorder.setProductName(product.getItemName());
        proWorkorder.setUnitName(product.getUnitName());
        proWorkorder.setUnitOfMeasure(org.apache.commons.lang3.StringUtils.defaultIfBlank(product.getUnitOfMeasure(), "PCS"));

        //订单时间
        Date productDate = randomDate("2026-1-04", "2026-02-4");
        //工单名称TODO  产品+数量+日期
        proWorkorder.setQuantity(new BigDecimal(quantity));
        proWorkorder.setWorkorderName(product.getItemName() + "-"+ quantity + product.getUnitName() +  "-"+ getDateStr(productDate));
        proWorkorder.setRequestDate(productDate);

        //默认创建日期为需求日期 (7,30)天
        // 标记为默认 工单持续时间

//        int workDays = getRandom(7,30);
//        proWorkorder.setCreateTime(getCreatDate(productDate, workDays));

        //工单状态
        proWorkorder.setStatus("PREPARE");

        //效验产品的批次属性是否有客户，有则客户必选
        MdItemBatchConfig batchConfig = mdItemBatchConfigService.getMdItemBatchConfigByItemId(proWorkorder.getProductId());
//        if(StringUtils.isNotNull(batchConfig) && UserConstants.YES.equals(batchConfig.getClientFlag()) && StringUtils.isNull(proWorkorder.getClientId())){
//            return AjaxResult.error("当前生产工单的产品批次属性包含客户信息，客户必选！");
//        }

        if(proWorkorder.getParentId()==null || proWorkorder.getParentId()==0){
            proWorkorder.setAncestors("0");
        }
        proWorkorderService.insertProWorkorder(proWorkorder);

        Long workorderId = proWorkorder.getWorkorderId();
        generateBomLine(workorderId);
        proWorkorder.setCreateBy(getUsername());
        wmBarCodeUtil.generateBarCode(UserConstants.BARCODE_TYPE_WORKORDER,proWorkorder.getWorkorderId(),proWorkorder.getWorkorderCode(),proWorkorder.getWorkorderName());


        //确认提交
        proWorkorder.setStatus(UserConstants.ORDER_STATUS_CONFIRMED);
        confirmed(proWorkorder);


        //工艺流程 倒序排列，根据需求日期 反排工期
        List<ProRouteProcess>  processList = listProductProcess(proWorkorder.getProductId());

        // 按工艺编码 倒序排列
        processList = processList.stream().sorted(Comparator.comparing(ProRouteProcess::getProcessCode).reversed()).collect(Collectors.toList());
        // 初始开始时间 //工单开始后随机7天内开始
        Date lastProcessDate = getLastEndDate(getCreatDate(proWorkorder.getRequestDate(),  getRandom(2,5)), (long) getRandom(0,2));
        Date nextProcessStartTime = null;
        for (ProRouteProcess process : processList) {
            ProTask proTask = new ProTask();
            proTask.setColorCode("#00AEF3");


            //设定为  8 16 24
            proTask.setDuration((long) getRandom(1,3));

            if(lastProcessDate != null ){
                proTask.setEndTime(lastProcessDate);
                lastProcessDate = null;
            }else {
                proTask.setEndTime(nextProcessStartTime);
            }

            proTask.setStartTime(cacEndTime(proTask.getEndTime(), -1 * proTask.getDuration()));
            // 增加工时x8
            proTask.setQuantity(proWorkorder.getQuantity());
            proTask.setRouteId(process.getRouteId());
            proTask.setWorkorderId(workorderId);


            //查询工作站
            MdWorkstation mdWorkstation = new MdWorkstation();
            mdWorkstation.setProcessId(process.getProcessId());
            List<MdWorkstation> list = mdWorkstationService.selectMdWorkstationList(mdWorkstation);


            proTask.setWorkstationId(list.get(0).getWorkstationId());
            proTask.setWorkstationCode(list.get(0).getWorkstationCode());
            proTask.setWorkstationName(list.get(0).getWorkstationName());
            proTask.setProcessId(process.getProcessId());
            addTask(proTask);

            //设置为下一站的开始时间
            nextProcessStartTime = proTask.getStartTime();

        }




        ProWorkorder proWorkOderUpdate= new ProWorkorder();
        proWorkOderUpdate.setWorkorderId(workorderId);
        int workDays = getRandom(3,14);
        //3-14天 开始生产工单
        //TODO 时分秒随机
        Calendar randomCal = Calendar.getInstance();
        randomCal.setTime(getCreatDate(nextProcessStartTime, workDays));


        randomCal.set(Calendar.HOUR_OF_DAY, getRandom(8,20));
        randomCal.set(Calendar.MINUTE, getRandom(0,60));
        randomCal.set(Calendar.SECOND, getRandom(0,60));

        proWorkOderUpdate.setCreateTime(randomCal.getTime());
        proWorkOderUpdate.setUpdateTime(proWorkOderUpdate.getCreateTime());
        proWorkorderService.updateProWorkorder(proWorkOderUpdate);



        //完成工单
//        if(step == 3){
//        //将此工单下所有的生产任务状态设置为已完成
//        ProTask param = new ProTask();
//        param.setWorkorderId(workorderId);
//        List<ProTask> tasks = proTaskService.selectProTaskList(param);
//        if(!CollectionUtils.isEmpty(tasks)){
//            for (ProTask task:tasks
//            ) {
//                task.setStatus(UserConstants.ORDER_STATUS_FINISHED);
//                task.setFinishDate(new Date());
//                proTaskService.updateProTask(task);
//            }
//        }
//
//        proWorkorder.setStatus(UserConstants.ORDER_STATUS_FINISHED); //更新工单的状态
//        proWorkorder.setFinishDate(new Date());
//        proWorkorderService.updateProWorkorder(proWorkorder);
//        }


        ProTask proTaskParam = new ProTask();
        proTaskParam.setWorkorderId(workorderId);
        List<ProTask> taskList =  proTaskService.selectProTaskList(proTaskParam);
        for (ProTask proTask2 : taskList) {
            //报工
            ProFeedback proFeedback = new ProFeedback();
            proFeedback.setFeedbackTime(proTask2.getEndTime());
            proFeedback.setCreateTime(proTask2.getEndTime());
            //TODO 暂定统一自动报工，在本工序结束后的XX小时
            proFeedback.setFeedbackType("UNI");
            proFeedback.setIsCheck("N");
            proFeedback.setItemCode(product.getItemCode());
            proFeedback.setItemId(product.getItemId());
            proFeedback.setItemName(product.getItemName());
            //TODO 获取随机进行报工
            proFeedback.setNickName("若依");
            proFeedback.setProcessCode(proTask2.getProcessCode());
            proFeedback.setProcessId(proTask2.getProcessId());
            proFeedback.setProcessName(proTask2.getProcessName());
            proFeedback.setQuantityFeedback(proTask2.getQuantity());
            proFeedback.setQuantityLaborScrap(BigDecimal.ZERO);
            proFeedback.setQuantityMaterialScrap(BigDecimal.ZERO);
            proFeedback.setQuantityOtherScrap(BigDecimal.ZERO);
            proFeedback.setQuantityQualified(proTask2.getQuantity());
            proFeedback.setQuantityUnquanlified(BigDecimal.ZERO);

            // 设置固定报工审核员
            proFeedback.setRecordNick("报工审核员");
            //TODO 需要确认每个平台固定为test，或者改为对应的报工人
            proFeedback.setRecordUser("test");
            proFeedback.setRouteId(proTask2.getRouteId());
            proFeedback.setRouteCode(proTask2.getRouteCode());


            //TODO 完结“FINISHED”
            proFeedback.setStatus("FINISHED");
//            proFeedback.setStatus("PREPARE");

            //获取工单编号，再获取任务
//            ProWorkorder createdProOrder = proWorkorderService.selectProWorkorderByWorkorderId(workorderId);

            proFeedback.setTaskCode(proTask2.getTaskCode());
            proFeedback.setTaskId(proTask2.getTaskId());
            proFeedback.setUnitName(proTask2.getUnitName());
            proFeedback.setUnitOfMeasure(proTask2.getUnitOfMeasure());

            //TODO 用户修改
            proFeedback.setUserName("admin");
            proFeedback.setWorkorderCode(proTask2.getWorkorderCode());
            proFeedback.setWorkorderId(proTask2.getWorkorderId());
            proFeedback.setWorkorderName(proTask2.getWorkorderName());
            proFeedback.setWorkstationCode(proTask2.getWorkstationCode());
            proFeedback.setWorkstationId(proTask2.getWorkstationId());
            proFeedback.setWorkstationName(proTask2.getWorkstationName());
            addWorkHour(proFeedback);
        }


        return AjaxResult.success(workorderId);
    }

    /**
     * 提交
     */
    public AjaxResult confirmed(ProWorkorder proWorkorder)
    {
        if(UserConstants.NOT_UNIQUE.equals(proWorkorderService.checkWorkorderCodeUnique(proWorkorder))){
            return AjaxResult.error("生产工单编号已存在！");
        }

        //效验产品的批次属性是否有客户，有则客户必选
        MdItemBatchConfig batchConfig = mdItemBatchConfigService.getMdItemBatchConfigByItemId(proWorkorder.getProductId());
        if(StringUtils.isNotNull(batchConfig) && UserConstants.YES.equals(batchConfig.getClientFlag()) && StringUtils.isNull(proWorkorder.getClientId())){
            return AjaxResult.error("当前生产工单的产品批次属性包含客户信息，客户必选！");
        }

        ProWorkorder workorder = proWorkorderService.selectProWorkorderByWorkorderId(proWorkorder.getWorkorderId());

        int ret =proWorkorderService.updateProWorkorder(proWorkorder);
        //如果是产品和数量发生变化则需要重新生成BOM组成
        if(ret >0){
            if(workorder.getProductId().longValue() != proWorkorder.getProductId().longValue() ||
                    workorder.getQuantity().compareTo(proWorkorder.getQuantity())!=0){
                removeBomLine(proWorkorder.getWorkorderId());
                generateBomLine(proWorkorder.getWorkorderId());
            }
        }

        return toAjax(ret);
    }

    //获取产品工艺
    public List<ProRouteProcess> listProductProcess(@PathVariable("productId") Long productId){
        ProRouteProduct proRouteProduct = new ProRouteProduct();
        proRouteProduct.setItemId(null);
        List<ProRouteProduct> products = proRouteProductService.selectProRouteProductList(proRouteProduct);
        if(CollUtil.isNotEmpty(products)){
            ProRouteProduct product = products.get(0);
            ProRouteProcess param = new ProRouteProcess();
            param.setRouteId(product.getRouteId());
            return proRouteProcessService.selectProRouteProcessList(param);
        }
        return null;
    }

    /**
     * 删除当前工单下所有BOM组成
     * @param workorderId
     */
    private void removeBomLine(Long workorderId){
        ProWorkorderBom param = new ProWorkorderBom();
        param.setWorkorderId(workorderId);
        proWorkorderBomService.deleteProWorkorderBomByWorkorderId(workorderId);
    }

    @Autowired
    private AutoCodeUtil autoCodeUtil;

    public String getAutoCode(String ruleCode, String inputCharacter){
        return autoCodeUtil.genSerialCode(ruleCode,inputCharacter);
    }
    /**
     * 根据生产工单中的产品生成BOM物料行
     * @param workorderId
     */
    private void generateBomLine(Long workorderId){
        //先根据ID找到对应的产品
        ProWorkorder workorder = proWorkorderService.selectProWorkorderByWorkorderId(workorderId);

        //根据产品找到BOM组成
        MdProductBom param = new MdProductBom();
        param.setItemId(workorder.getProductId());
        List<MdProductBom> boms = mdProductBomService.selectMdProductBomList(param);

        //生成BOM数据
        BigDecimal orderQuantitiy = workorder.getQuantity();
        if(CollUtil.isNotEmpty(boms)){
            for (MdProductBom bom:boms
            ) {
                ProWorkorderBom workorderBom = new ProWorkorderBom();
                workorderBom.setWorkorderId(workorderId);
                workorderBom.setItemId(bom.getBomItemId());
                workorderBom.setItemCode(bom.getBomItemCode());
                workorderBom.setItemName(bom.getBomItemName());
                workorderBom.setItemSpc(bom.getBomItemSpec());
                workorderBom.setItemOrProduct(bom.getItemOrProduct());
                workorderBom.setUnitOfMeasure(bom.getUnitOfMeasure());
                workorderBom.setUnitName(bom.getUnitName());
                workorderBom.setQuantity(orderQuantitiy.multiply(bom.getQuantity()));
                proWorkorderBomService.insertProWorkorderBom(workorderBom);
            }
        }
    }

    @Autowired
    private IProRouteService proRouteService;

    @Autowired
    private IProProcessService proProcessService;

    private int addTask(ProTask proTask)
    {
        if(proTask.getQuantity().compareTo(BigDecimal.ZERO) !=1){
//            return AjaxResult.error("排产数量必须大于0！");
            return 0;
        }

        if(!StringUtils.isNotNull(proTask.getWorkstationId())){
//            return AjaxResult.error("请选择工作站！");
            return 0;
        }

        if(proTask.getDuration()<=0){
//            return AjaxResult.error("生产时长必须大于0！");
            return 0;
        }

        //生产工单
        ProWorkorder order = proWorkorderService.selectProWorkorderByWorkorderId(proTask.getWorkorderId());
        proTask.setWorkorderCode(order.getWorkorderCode());
        proTask.setWorkorderName(order.getWorkorderName());
        proTask.setItemId(order.getProductId());
        proTask.setItemCode(order.getProductCode());
        proTask.setItemName(order.getProductName());
        proTask.setSpecification(order.getProductSpc());
        proTask.setUnitOfMeasure(order.getUnitOfMeasure());
        proTask.setUnitName(order.getUnitName());
        proTask.setClientId(order.getClientId());
        proTask.setClientCode(order.getClientCode());
        proTask.setClientName(order.getClientName());

        //工艺信息
        if(StringUtils.isNotNull(proTask.getRouteId())){
            ProRoute route = proRouteService.selectProRouteByRouteId(proTask.getRouteId());
            if(StringUtils.isNotNull(route)){
                proTask.setRouteCode(route.getRouteCode());
            }else {
//                return AjaxResult.error("当前生产任务对应的工艺路线信息无效！"+proTask.getRouteId());
                return 0;
            }
        }
        //工序信息
        ProProcess process = proProcessService.selectProProcessByProcessId(proTask.getProcessId());
        if(StringUtils.isNotNull(process)){
            proTask.setProcessId(process.getProcessId());
            proTask.setProcessCode(process.getProcessCode());
            proTask.setProcessName(process.getProcessName());
        }else{
//            return AjaxResult.error("当前生产任务对应的工序信息无效！"+proTask.getProcessId());
            return 0;
        }

        //自动生成任务编号和名称
        proTask.setTaskCode(autoCodeUtil.genSerialCode(UserConstants.TASK_CODE,null));
        proTask.setTaskName(new StringBuilder().append(proTask.getItemName()).append("【").append(proTask.getQuantity().toString()).append("】").append(proTask.getUnitOfMeasure()).toString());

        return proTaskService.insertProTask(proTask);
    }


    private int getRandom(int min, int max){
        Random random = new Random();
        return random.nextInt(max - min + 1) + min;
    }

    //工时间计算
    private static Date cacEndTime(Date date, Long hours){
        Calendar calendar = Calendar.getInstance();
        calendar.setTime(date);
        //统一八点开始工作
//        calendar.set(Calendar.HOUR_OF_DAY, 8);
//        calendar.set(Calendar.MINUTE, 0);
//        calendar.set(Calendar.SECOND, 0);
//        calendar.set(Calendar.MILLISECOND, 0);
        //工时 x 8h 为结束时间
        calendar.add(Calendar.HOUR_OF_DAY, (int) ((hours) * 8));
        return calendar.getTime();
    }

    //工时间计算
    private static Date getLastEndDate(Date date, Long hours){
        Calendar calendar = Calendar.getInstance();
        calendar.setTime(date);
        //统一八点开始工作
        calendar.set(Calendar.HOUR_OF_DAY, 0);
        calendar.set(Calendar.MINUTE, 0);
        calendar.set(Calendar.SECOND, 0);
        calendar.set(Calendar.MILLISECOND, 0);
        //工时 x 8h 为结束时间
        calendar.add(Calendar.HOUR_OF_DAY, (int) (hours * 8));
        return calendar.getTime();
    }

    public static void main(String[] args) {
        Calendar calendar = Calendar.getInstance();
        System.out.println("当前时间: " + new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(calendar.getTime()));

        System.out.println(new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(cacEndTime(calendar.getTime(),1l)));
    }


    @Autowired
    private IProFeedbackService proFeedbackService;
    //报工
    private AjaxResult addWorkHour(ProFeedback proFeedback)
    {
        MdWorkstation workstation = mdWorkstationService.selectMdWorkstationByWorkstationId(proFeedback.getWorkstationId());
        if(StringUtils.isNotNull(workstation)){
            proFeedback.setProcessId(workstation.getProcessId());
            proFeedback.setProcessCode(workstation.getProcessCode());
            proFeedback.setProcessName(workstation.getProcessName());
        }else {
            return AjaxResult.error("当前生产任务对应的工作站不存在！");
        }
        //检查对应的工艺路线和工序配置
        if(StringUtils.isNotNull(proFeedback.getRouteId())&& StringUtils.isNotNull(proFeedback.getProcessId())){
            ProRouteProcess param = new ProRouteProcess();
            param.setRouteId(proFeedback.getRouteId());
            param.setProcessId(proFeedback.getProcessId());
            List<ProRouteProcess> processes = proRouteProcessService.selectProRouteProcessList(param);
            if(CollectionUtil.isEmpty(processes)){
                return AjaxResult.error("未找到生产任务对应的工艺工序配置！");
            }
        }else {
            return AjaxResult.error("当前生产任务对应的工艺工序配置无效！");
        }

        ProWorkorder workorder = proWorkorderService.selectProWorkorderByWorkorderId(proFeedback.getWorkorderId());

        ProTask task = proTaskService.selectProTaskByTaskId(proFeedback.getTaskId());

        if(UserConstants.ORDER_STATUS_FINISHED.equals(task.getStatus()) || UserConstants.ORDER_STATUS_FINISHED.equals(workorder.getStatus())){
            return AjaxResult.error("当前生产任务的状态为已完成，不能继续报工！");
        }

        //检查数量
        if(UserConstants.YES.equals(proFeedback.getIsCheck())){
            if(!StringUtils.isNotNull(proFeedback.getQuantityFeedback()) || proFeedback.getQuantityFeedback().compareTo(BigDecimal.ZERO) <= 0 ){
                return AjaxResult.error("报工数量必须大于0!");
            }
        }else {
            if(!StringUtils.isNotNull(proFeedback.getQuantityQualified()) || !StringUtils.isNotNull(proFeedback.getQuantityUnquanlified()) || proFeedback.getQuantityQualified().add(proFeedback.getQuantityUnquanlified()).compareTo(BigDecimal.ZERO) <= 0){
                return AjaxResult.error("请输入合格品和不良品数量！");
            }
        }
        String feedbackCode = autoCodeUtil.genSerialCode(UserConstants.FEEDBACK_CODE,"");
        proFeedback.setFeedbackCode(feedbackCode);
        proFeedback.setCreateBy(getUsername());
        return toAjax(proFeedbackService.insertProFeedback(proFeedback));
    }
}
