package org.jeecg.modules.wms.goods.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.jeecg.modules.wms.goods.entity.WmsProductBrand;
import org.jeecg.modules.wms.goods.mapper.WmsProductBrandMapper;
import org.jeecg.modules.wms.goods.service.IWmsProductBrandService;
import org.springframework.stereotype.Service;

/**
 * @Description: 商品品牌
 * @Author: jeecg-boot
 * @Date:   2026-05-14
 * @Version: V1.0
 */
@Service
public class WmsProductBrandServiceImpl extends ServiceImpl<WmsProductBrandMapper, WmsProductBrand> implements IWmsProductBrandService {

    @Override
    public boolean save(WmsProductBrand entity) {
        validateNameUnique(entity.getName(), null);
        return super.save(entity);
    }

    @Override
    public boolean updateById(WmsProductBrand entity) {
        validateNameUnique(entity.getName(), entity.getId());
        return super.updateById(entity);
    }

    private void validateNameUnique(String name, String excludeId) {
        LambdaQueryWrapper<WmsProductBrand> queryWrapper = new LambdaQueryWrapper<WmsProductBrand>()
                .eq(WmsProductBrand::getName, name);
        if (excludeId != null) {
            queryWrapper.ne(WmsProductBrand::getId, excludeId);
        }
        if (this.count(queryWrapper) > 0) {
            throw new RuntimeException("品牌名称已存在");
        }
    }
}
