package org.jeecg.modules.wms.warehouse.service;

import org.jeecg.modules.wms.warehouse.entity.WmsStorageLocations;
import com.baomidou.mybatisplus.extension.service.IService;

/**
 * @Description: 储位表
 * @Author: jeecg-boot
 * @Date:   2026-05-14
 * @Version: V1.0
 */
public interface IWmsStorageLocationsService extends IService<WmsStorageLocations> {

    /**
     * 添加
     *
     * @param wmsStorageLocations 储位
     */
    void add(WmsStorageLocations wmsStorageLocations);

    /**
     * 编辑
     *
     * @param wmsStorageLocations 储位
     */
    void edit(WmsStorageLocations wmsStorageLocations);

    /**
     * 启用储位
     *
     * @param id 主键
     */
    void enable(String id);

    /**
     * 禁用储位
     *
     * @param id 主键
     */
    void disable(String id);
}
