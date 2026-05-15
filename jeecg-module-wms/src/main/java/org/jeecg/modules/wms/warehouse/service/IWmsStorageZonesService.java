package org.jeecg.modules.wms.warehouse.service;

import org.jeecg.modules.wms.warehouse.entity.WmsStorageZones;
import com.baomidou.mybatisplus.extension.service.IService;

/**
 * @Description: 储区表
 * @Author: jeecg-boot
 * @Date:   2026-05-14
 * @Version: V1.0
 */
public interface IWmsStorageZonesService extends IService<WmsStorageZones> {

    /**
     *  启用
     *
     * @param id
     * @return
     */
    void enable(String id);

    /**
     *  禁用
     *
     * @param id
     * @return
     */
    void disable(String id);

    /**
     *  添加
     *
     * @param wmsStorageZones
     * @return
     */
    void add(WmsStorageZones wmsStorageZones);


    /**
     *  编辑
     *
     * @param wmsStorageZones
     * @return
     */
    void edit(WmsStorageZones wmsStorageZones);

}
