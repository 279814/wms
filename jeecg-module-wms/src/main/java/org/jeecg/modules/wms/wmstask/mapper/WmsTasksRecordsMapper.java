package org.jeecg.modules.wms.wmstask.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.jeecg.modules.wms.wmstask.entity.WmsTasksRecords;

import java.util.List;

/**
 * @Description: 任务执行记录表
 * @Author: jeecg-boot
 * @Date:   2026-05-15
 * @Version: V1.0
 */
public interface WmsTasksRecordsMapper extends BaseMapper<WmsTasksRecords> {
    /**
     * 任务记录列表
     */
    public List<WmsTasksRecords> queryList(WmsTasksRecords wmsTasksRecords);
}
