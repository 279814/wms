package org.jeecg.modules.wms.warehouse.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import org.apache.commons.lang3.StringUtils;
import org.jeecg.common.exception.JeecgBootException;
import org.jeecg.modules.wms.config.WarehouseDictEnum;
import org.jeecg.modules.wms.warehouse.entity.WmsWarehouses;
import org.jeecg.modules.wms.warehouse.mapper.WmsWarehousesMapper;
import org.jeecg.modules.wms.warehouse.service.IWmsWarehousesService;
import org.springframework.stereotype.Service;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;

/**
 * @Description: 仓库表
 * @Author: jeecg-boot
 * @Date:   2026-05-14
 * @Version: V1.0
 */
@Service
public class WmsWarehousesServiceImpl extends ServiceImpl<WmsWarehousesMapper, WmsWarehouses> implements IWmsWarehousesService {

    @Override
    public void add(WmsWarehouses wmsWarehouses) {
        LambdaQueryWrapper<WmsWarehouses> ne = new LambdaQueryWrapper<WmsWarehouses>()
                .eq(WmsWarehouses::getWarehouseCode, wmsWarehouses.getWarehouseCode());
        if(this.count(ne) > 0){
            throw new RuntimeException("仓库代码已存在");
        }
        wmsWarehouses.setStatus(WarehouseDictEnum.STATUS_CREATED.getCode());
        save(wmsWarehouses);
    }

    @Override
    public void edit(WmsWarehouses wmsWarehouses) {
        LambdaQueryWrapper<WmsWarehouses> ne = new LambdaQueryWrapper<WmsWarehouses>()
                .eq(WmsWarehouses::getWarehouseCode, wmsWarehouses.getWarehouseCode())
                .ne(WmsWarehouses::getId, wmsWarehouses.getId());
        if(this.count(ne) > 0){
            throw new RuntimeException("仓库代码已存在");
        }
        updateById(wmsWarehouses);
    }

    @Override
    public void enable(String id) {
        if(StringUtils.isEmpty(id)){
            throw new JeecgBootException("参数为空");
        }
        WmsWarehouses warehouse = getById(id);
        if(warehouse == null){
            throw new JeecgBootException("仓库不存在");
        }

        if(warehouse.getStatus().equals(WarehouseDictEnum.STATUS_ACTIVE.getCode())){
            throw new JeecgBootException("仓库状态为“创建”或禁用时方可启用");
        }

        warehouse.setStatus(WarehouseDictEnum.STATUS_ACTIVE.getCode());
        updateById(warehouse);
    }

    @Override
    public void disable(String id) {

        if(StringUtils.isEmpty(id)){
            throw new JeecgBootException("参数为空");
        }
        WmsWarehouses warehouse = getById(id);
        if(warehouse == null){
            throw new JeecgBootException("仓库不存在");
        }

        if(!warehouse.getStatus().equals(WarehouseDictEnum.STATUS_ACTIVE.getCode())){
            throw new JeecgBootException("仓库状态为“启用”时方可禁用");
        }

        warehouse.setStatus(WarehouseDictEnum.STATUS_INACTIVE.getCode());
        updateById(warehouse);
    }
}
