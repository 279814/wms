package org.jeecg.modules.wms.inventory.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Param;
import org.jeecg.modules.wms.inventory.entity.WmsInventory;

import java.util.List;

/**
 * @Description: 库存表
 * @Author: jeecg-boot
 * @Date:   2026-05-21
 * @Version: V1.0
 */
public interface WmsInventoryMapper extends BaseMapper<WmsInventory> {

    /**
     * 分页查询库存列表（关联查询）
     */
    public List<WmsInventory> queryInventoryList(@Param("wmsInventory") WmsInventory wmsInventory);

    /**
     * 通过id查询库存详情（关联查询）
     */
    public WmsInventory queryInventoryById(@Param("id") String id);
}
