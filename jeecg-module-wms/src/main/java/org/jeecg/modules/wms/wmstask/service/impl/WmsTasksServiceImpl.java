package org.jeecg.modules.wms.wmstask.service.impl;

import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.PageDTO;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.github.pagehelper.Page;
import com.github.pagehelper.PageHelper;
import org.jeecg.common.exception.JeecgBootException;
import org.jeecg.common.util.DateUtils;
import org.jeecg.common.util.RedisUtil;
import org.jeecg.modules.wms.config.WarehouseDictEnum;
import org.jeecg.modules.wms.inorder.entity.WmsStockInOrderItems;
import org.jeecg.modules.wms.inorder.entity.WmsStockInOrders;
import org.jeecg.modules.wms.inorder.service.IWmsStockInOrderItemsService;
import org.jeecg.modules.wms.inorder.service.IWmsStockInOrdersService;
import org.jeecg.modules.wms.inventory.service.impl.WmsInventoryTransByPutway;
import org.jeecg.modules.wms.inventory.service.impl.WmsInventoryTransByReceiving;
import org.jeecg.modules.wms.inventory.vo.WmsInventoryTransParam;
import org.jeecg.modules.wms.wmstask.entity.WmsTasks;
import org.jeecg.modules.wms.wmstask.entity.WmsTasksRecords;
import org.jeecg.modules.wms.wmstask.mapper.WmsTasksMapper;
import org.jeecg.modules.wms.wmstask.service.IWmsTasksRecordsService;
import org.jeecg.modules.wms.wmstask.service.IWmsTasksService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Date;
import java.util.List;

/**
 * @Description: 任务表
 * @Author: jeecg-boot
 * @Date:   2026-05-15
 * @Version: V1.0
 */
@Service
public class WmsTasksServiceImpl extends ServiceImpl<WmsTasksMapper, WmsTasks> implements IWmsTasksService {

    @Autowired
    private IWmsStockInOrdersService stockInOrdersService;

    @Autowired
    private IWmsStockInOrderItemsService stockInOrderItemsService;

    @Autowired
    private RedisUtil redisUtil;
    @Autowired
    private IWmsTasksRecordsService wmsTasksRecordsService;
    @Autowired
    private WmsInventoryTransByReceiving wmsInventoryTransByReceiving;
    @Autowired
    private WmsInventoryTransByPutway wmsInventoryExecByPutway;

    /**
     * 收货
     * @param wmsTasksRecords
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void receive(WmsTasksRecords wmsTasksRecords) {
        //执行收货任务 向任务表更新收货数量，如果收货完成更新状态为收货完成，记录收货记录
        WmsTasks wmsTasks = execute(wmsTasksRecords);
        // 更新入库单明细中的收货数量及不良品数量，当良品数量加不良品数量等采购数量，更新状态为收货完成
        stockInOrderItemsService.updateReceivedStatus(wmsTasks.getStockInOrderItemId());
        // 更新入库单中收货总数量，如果所有明细的状态为收货完成则么入库单的状态为收货完成
        String inOrderStatus = stockInOrdersService.updateReceivedStatus(wmsTasks.getStockInOrderId());

        //库存属性
        String inventoryAttribute = wmsTasksRecords.getInventoryAttribute();
        //向库存表中添加库存记录
        WmsInventoryTransParam inventoryTransParam = new WmsInventoryTransParam();
        inventoryTransParam.setProductId(wmsTasksRecords.getProductId());
        inventoryTransParam.setExecQuantity(wmsTasksRecords.getExecQuantity());
        inventoryTransParam.setWarehouseId(wmsTasksRecords.getTargetWarehouseId());
        inventoryTransParam.setTargetLocationCode(wmsTasksRecords.getTargetLocationCode());
        inventoryTransParam.setBatchNumber(wmsTasksRecords.getBatchNumber());
        inventoryTransParam.setExpiryDate(wmsTasksRecords.getExpiryDate());
        inventoryTransParam.setTransactionType(WarehouseDictEnum.INVENTORY_RECEIVING.getCode());
        //保质期到期日
        inventoryTransParam.setExpiryDate(wmsTasksRecords.getExpiryDate());
        //入库时间
        inventoryTransParam.setOperationTime(wmsTasksRecords.getOperationTime());
        //库存属性为良品则可售
        if(WarehouseDictEnum.INVENTORY_ATTRIBUTE_GOOD.getCode().equals(inventoryAttribute)){
            inventoryTransParam.setIsSellable("1");
        }else{
            inventoryTransParam.setIsSellable("0");
        }
        wmsInventoryTransByReceiving.transfer(inventoryTransParam);
        //如果收货完成则创建上架任务
        //如果入库单收货完成则创建上架任务,根据收货记录创建上架任务
        if(inOrderStatus.equals(WarehouseDictEnum.INBOUND_RECEIVED.getCode())){
            createPutawayTask(wmsTasks.getStockInOrderId());
        }

    }

    /**
     * 上架
     * @param wmsTasksRecords
     */
    @Transactional(rollbackFor = Exception.class)
    @Override
    public void putaway(WmsTasksRecords wmsTasksRecords) {
        //执行任务
        WmsTasks wmsTasks = execute(wmsTasksRecords);
        //将完成数量更新至入库单明细
        stockInOrderItemsService.updatePutawayStatus(wmsTasks.getStockInOrderItemId());
        //更新入库单状态为上架完成或上架中
        String inOrderStatus = stockInOrdersService.updatePutawayStatus(wmsTasks.getStockInOrderId());

        //向库存表中添加库存记录
//        wmsInventoryService.createInventoryByPutaway(wmsTasksRecords);
        WmsInventoryTransParam inventoryTransParam = new WmsInventoryTransParam();
        inventoryTransParam.setProductId(wmsTasksRecords.getProductId());
        inventoryTransParam.setExecQuantity(wmsTasksRecords.getExecQuantity());
        inventoryTransParam.setSourceLocationCode(wmsTasksRecords.getSourceLocationCode());
        inventoryTransParam.setTargetLocationCode(wmsTasksRecords.getTargetLocationCode());
        inventoryTransParam.setWarehouseId(wmsTasksRecords.getTargetWarehouseId());
        inventoryTransParam.setBatchNumber(wmsTasksRecords.getBatchNumber());
        inventoryTransParam.setExpiryDate(wmsTasksRecords.getExpiryDate());
        inventoryTransParam.setRemarks("上架,入库单:"+wmsTasksRecords.getStockInOrderId());
        inventoryTransParam.setTransactionType(WarehouseDictEnum.INVENTORY_PUTAWAY.getCode());
        //上架时间
        inventoryTransParam.setOperationTime(wmsTasksRecords.getOperationTime());
        wmsInventoryExecByPutway.transfer(inventoryTransParam);

    }

    /**
     * 执行任务
     */
    @Transactional(rollbackFor = Exception.class)
    public WmsTasks execute(WmsTasksRecords wmsTasksRecords) {
        String taskId = wmsTasksRecords.getTaskId();
        WmsTasks wmsTask = getById(taskId);
        //wmsTask是否为null或空
        if(wmsTask == null){
            throw new JeecgBootException("收货任务不存在");
        }
        Integer completedQuantity = wmsTask.getCompletedQuantity();
        Integer quantity = wmsTask.getQuantity();
        if(wmsTasksRecords.getExecQuantity() + completedQuantity > quantity){
            throw new JeecgBootException("执行数量不能大于计划数量");
        }

        //添加任务执行记录
        //仓库id
        wmsTasksRecords.setTargetWarehouseId(wmsTask.getTargetWarehouseId());
        //入库单id
        wmsTasksRecords.setStockInOrderId(wmsTask.getStockInOrderId());
        //入库单明细id
        wmsTasksRecords.setStockInOrderItemId(wmsTask.getStockInOrderItemId());
        //波次id 用于波次管理
        wmsTasksRecords.setWaveOrderId(wmsTask.getWaveOrderId());
        //波次拣货明细id 用于波次管理
        wmsTasksRecords.setWaveSkuSummaryId(wmsTask.getWaveSkuSummaryId());
        //任务id
        wmsTasksRecords.setTaskId(wmsTask.getId());
        //商品 id
        wmsTasksRecords.setProductId(wmsTask.getProductId());
        //任务编码
        wmsTasksRecords.setTaskNumber(wmsTask.getTaskNumber());
        //任务类型
        wmsTasksRecords.setTaskType(wmsTask.getTaskType());
        //执行时间
        wmsTasksRecords.setOperationTime(new Date());
        //执行人
        wmsTasksRecords.setOperator(wmsTask.getOperator());
        //添加执行任务记录
        boolean save = wmsTasksRecordsService.save(wmsTasksRecords);
        if(!save){
            throw new JeecgBootException("添加任务执行记录失败!");
        }

        //更新任务表的完成收货数量
        LambdaUpdateWrapper<WmsTasks> wmsTasksUpdateWrapper = new LambdaUpdateWrapper<>();
        wmsTasksUpdateWrapper.setSql("completed_quantity = completed_quantity + " + wmsTasksRecords.getExecQuantity())
                .eq(WmsTasks::getId, taskId)
                .le(WmsTasks::getCompletedQuantity, wmsTask.getQuantity() - wmsTasksRecords.getExecQuantity());
        int update = getBaseMapper().update(null, wmsTasksUpdateWrapper);
        if(update <= 0){
            throw new JeecgBootException("执行数量不能大于计划数量!");
        }
        //更新任务状态
        wmsTask = getById(taskId);
        if(wmsTask.getCompletedQuantity().equals(wmsTask.getQuantity())){
            wmsTask.setTaskStatus(WarehouseDictEnum.TASK_STATUS_COMPLETED.getCode());
            boolean b = updateById(wmsTask);
            if(!b){
                throw new JeecgBootException("更新任务状态失败!");
            }
        }
        return wmsTask;
    }


    @Override
    @Transactional(rollbackFor = Exception.class)
    public void createPutawayTask(String orderId) {
        //***根据入库单的收货记录创建上架任务***
        //查询入库单
        WmsStockInOrders stockInOrders = stockInOrdersService.getById(orderId);
        //如果非收货完成状态则不创建上架任务
        if(!stockInOrders.getStatus().equals(WarehouseDictEnum.INBOUND_RECEIVED.getCode())){
            return;
        }

        //查询入库单的收货记录
        WmsTasksRecords wmsTasksRecords = new WmsTasksRecords();
        wmsTasksRecords.setStockInOrderId(orderId);
        IPage<WmsTasksRecords> pageList = wmsTasksRecordsService.pageList(wmsTasksRecords, 1, 1000);
        //遍历收货记录创建上架任务,只将收货商品为良品的创建上架任务
        for (WmsTasksRecords wmsTasksRecords1 : pageList.getRecords()) {
            //库存属性
            String inventoryAttribute = wmsTasksRecords1.getInventoryAttribute();
            if(!WarehouseDictEnum.INVENTORY_ATTRIBUTE_GOOD.getCode().equals(inventoryAttribute)){
                continue;
            }
            WmsTasks wmsTasks = new WmsTasks();
            wmsTasks.setTaskNumber(generateTaskCode());//任务编号
            wmsTasks.setTaskType(WarehouseDictEnum.TASK_TYPE_PUTAWAY.getCode());//上架任务
            wmsTasks.setTaskStatus(WarehouseDictEnum.TASK_STATUS_CREATED.getCode());//已创建
            wmsTasks.setCreateTime(new Date());
            wmsTasks.setStockInOrderId(wmsTasksRecords1.getStockInOrderId());
            wmsTasks.setStockInOrderItemId(wmsTasksRecords1.getStockInOrderItemId());
            wmsTasks.setProductId(wmsTasksRecords1.getProductId());
            wmsTasks.setQuantity(wmsTasksRecords1.getExecQuantity());//待上架数量为收货完成数量
            wmsTasks.setCompletedQuantity(0);
            wmsTasks.setSourceLocationCode(wmsTasksRecords1.getTargetLocationCode());//来源储位编码为收货目标储位编码
            wmsTasks.setSourceContainerCode(wmsTasksRecords1.getTargetContainerCode());//来源容器编码为收货目标容器编码
            wmsTasks.setTargetWarehouseId(wmsTasksRecords1.getTargetWarehouseId());
            wmsTasks.setBatchNumber(wmsTasksRecords1.getBatchNumber()); //批次号
            wmsTasks.setExpiryDate(wmsTasksRecords1.getExpiryDate());//保质期
            wmsTasks.setOperator(wmsTasksRecords1.getOperator()); //执行人
            save(wmsTasks);
        }
    }


    @Override
    @Transactional(rollbackFor = Exception.class)
    public void createReceiveTask(String inOrderId, String operator) {
        //查询入库单信息
        WmsStockInOrders stockInOrders = stockInOrdersService.getById(inOrderId);
        //仓库
        String warehouseId = stockInOrders.getWarehouseId();
        //入库单状态
        String status = stockInOrders.getStatus();
        //入库单状态非审核通过时不允许创建收货任务
        if(!WarehouseDictEnum.INBOUND_APPROVED.getCode().equals(status)){
            throw new JeecgBootException("入库单审核通过方可创建收货任务");
        }
        //根据入库单id查询入库单明细列表
        List<WmsStockInOrderItems> stockInOrderItems = stockInOrderItemsService.selectByMainId(inOrderId);

        //根据入库明细列表创建收货任务
        for (WmsStockInOrderItems stockInOrderItem : stockInOrderItems) {
            //创建收货任务
            WmsTasks wmsTasks = new WmsTasks();
            //任务类型,收货任务
            wmsTasks.setTaskType(WarehouseDictEnum.TASK_TYPE_RECEIVING.getCode());
            //任务状态，已创建
            wmsTasks.setTaskStatus(WarehouseDictEnum.TASK_STATUS_CREATED.getCode());
            //任务创建时间
            wmsTasks.setCreateTime(new Date());
            //任务号
            wmsTasks.setTaskNumber(generateTaskCode());
            //目的仓库
            wmsTasks.setTargetWarehouseId(warehouseId);
            //入库单id
            wmsTasks.setStockInOrderId(stockInOrderItem.getOrderId());
            //入库单明细id
            wmsTasks.setStockInOrderItemId(stockInOrderItem.getId());
            //商品id
            wmsTasks.setProductId(stockInOrderItem.getProductId());
            //商品采购数量
            wmsTasks.setQuantity(stockInOrderItem.getExpectedQuantity());
            //完成数量为0
            wmsTasks.setCompletedQuantity(0);
            //执行人
            wmsTasks.setOperator(operator);
            //创建任务
            save(wmsTasks);

        }
        //更新入库单状态为收货中
        WmsStockInOrders stockInOrdersUpdate = new WmsStockInOrders();
        stockInOrdersUpdate.setId(inOrderId);//入库单id
        stockInOrdersUpdate.setStatus(WarehouseDictEnum.INBOUND_RECEIVING.getCode());//收货中
        boolean b = stockInOrdersService.updateById(stockInOrdersUpdate);
        if(!b){
            throw new JeecgBootException("创建收货任务过程中更新入库单状态失败");
        }

        //根据入库单id更新入库单明细状态为收货中
        boolean update = stockInOrderItemsService.update(null,
                new LambdaUpdateWrapper<WmsStockInOrderItems>().eq(WmsStockInOrderItems::getOrderId, inOrderId)
                        .set(WmsStockInOrderItems::getStatus, WarehouseDictEnum.INBOUND_DETAIL_RECEIVING.getCode()));
        if(!update){
            throw new JeecgBootException("创建收货任务过程中更新入库单明细状态失败");
        }

    }

    @Override
    public IPage<WmsTasks> list(WmsTasks wmsTasks, Integer pageNo, Integer pageSize) {
        Page<WmsTasks> page = PageHelper.startPage(pageNo, pageSize);
        WmsTasksMapper mapper = this.getBaseMapper();
        List<WmsTasks> result = mapper.queryTaskList(wmsTasks);
        PageDTO<WmsTasks> wmsTasksPageDTO = new PageDTO<>();
        wmsTasksPageDTO.setRecords(result);
        wmsTasksPageDTO.setTotal(page.getTotal());
        wmsTasksPageDTO.setCurrent(page.getPageNum());
        wmsTasksPageDTO.setSize(page.getPageSize());
        wmsTasksPageDTO.setPages(page.getPages());
        return wmsTasksPageDTO;
    }

    /**
     * 生成任务编号
     * 规则: TSK+年月日+5位序号，序号使用redis自增序号实现
     */
    public String generateTaskCode() {
        //参考上边的代码实现
        String time = DateUtils.now().substring(0, 10).replace("-", "");
        String key = "tsk_number"+time;
        long incr = redisUtil.incr(key, 1);
        if(incr == 1){
            //设置过期时间，设置24小时+10秒的目的是避免并发产生订单号重复
            redisUtil.expire(key, 24*60*60+10);
        }
        //将incr组成4位字符串
        String incrStr = String.format("%05d", incr);
        String taskNumber = "TSK"+time+incrStr;

        return taskNumber;
    }
}
