package org.jeecg.modules.wms.wmstask.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import org.jeecg.modules.wms.wmstask.entity.WmsTasksRecords;

/**
 * @Description: 任务执行记录表
 * @Author: jeecg-boot
 * @Date:   2026-05-15
 * @Version: V1.0
 */
public interface IWmsTasksRecordsService extends IService<WmsTasksRecords> {
    /**
     * 收货记录查询
     */
    public IPage<WmsTasksRecords> pageList(WmsTasksRecords wmsTasksRecords,
                                           Integer pageNo,
                                           Integer pageSize);
}
