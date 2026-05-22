package org.jeecg.modules.wms.wmstask.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import org.jeecg.modules.wms.wmstask.entity.WmsTasks;
import com.baomidou.mybatisplus.extension.service.IService;
import org.jeecg.modules.wms.wmstask.entity.WmsTasksRecords;

/**
 * @Description: 任务表
 * @Author: jeecg-boot
 * @Date:   2026-05-15
 * @Version: V1.0
 */
public interface IWmsTasksService extends IService<WmsTasks> {

    /**
     * 创建收货任务
     * @param inOrderId 入库单id
     * @param operator 执行人
     */
    public void createReceiveTask(String inOrderId,String operator);

    /**
     * 查询待办理任务列表
     * @param wmsTasks
     * @return
     */
    public IPage<WmsTasks> list(WmsTasks wmsTasks, Integer pageNo, Integer pageSize);

    /**
     * 收货方法
     */
    public void receive(WmsTasksRecords wmsTasksRecords);

    /**
     * 执行任务
     */
    public WmsTasks execute(WmsTasksRecords wmsTasksRecords);

    /**
     * 上架
     */
    void putaway(WmsTasksRecords wmsTasksRecords);

    /**
     * 创建上架任务
     * @param orderId
     */
    public void createPutawayTask(String orderId);
}
