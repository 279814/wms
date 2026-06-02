package org.jeecg.modules.wms.analysis.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.jeecg.modules.wms.wmstask.entity.WmsTasks;

import java.util.List;

/**
 * @Description: 大屏mapper
 * @Author: jeecg-boot
 * @Date:   2025-04-16
 * @Version: V1.0
 */
public interface BigscreenMapper extends BaseMapper<WmsTasks> {

    /**
     * 统计任务
     */
    List<WmsTasks> countTaskList(WmsTasks wmsTasks);

}