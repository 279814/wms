package org.jeecg.modules.wms.goods.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.jeecg.common.exception.JeecgBootException;
import org.jeecg.common.util.RedisUtil;
import org.jeecg.common.util.oConvertUtils;
import org.jeecg.modules.wms.goods.entity.WmsCargoOwners;
import org.jeecg.modules.wms.goods.entity.WmsProductCategories;
import org.jeecg.modules.wms.goods.entity.WmsProducts;
import org.jeecg.modules.wms.goods.mapper.WmsProductsMapper;
import org.jeecg.modules.wms.goods.service.IWmsCargoOwnersService;
import org.jeecg.modules.wms.goods.service.IWmsProductCategoriesService;
import org.jeecg.modules.wms.goods.service.IWmsProductsService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

/**
 * @Description: 商品信息表
 * @Author: jeecg-boot
 * @Date:   2026-05-14
 * @Version: V1.0
 */
@Service
public class WmsProductsServiceImpl extends ServiceImpl<WmsProductsMapper, WmsProducts> implements IWmsProductsService {
    private static final String BARCODE_SEQ_KEY = "WMS_PRODUCTS_BARCODE_SEQ";
    private static final int OWNER_CODE_LENGTH = 6;
    private static final int CATEGORY_CODE_LENGTH = 4;
    private static final int BARCODE_SEQ_LENGTH = 6;

    @Autowired
    private IWmsCargoOwnersService wmsCargoOwnersService;
    @Autowired
    private IWmsProductCategoriesService wmsProductCategoriesService;
    @Autowired
    private RedisUtil redisUtil;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean save(WmsProducts entity) {
        validateRequired(entity);
        validateProductCodeUnique(entity.getOwnerId(), entity.getProductCode(), null);
        entity.setProductBarcode(generateProductBarcode(entity.getOwnerId(), entity.getCategoryId()));
        validateProductBarcodeUnique(entity.getProductBarcode(), null);
        return super.save(entity);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean updateById(WmsProducts entity) {
        validateRequired(entity);
        WmsProducts oldEntity = this.getById(entity.getId());
        if (oldEntity == null) {
            throw new JeecgBootException("未找到对应商品");
        }
        validateProductCodeUnique(entity.getOwnerId(), entity.getProductCode(), entity.getId());
        if (oConvertUtils.isNotEmpty(oldEntity.getProductBarcode())) {
            entity.setProductBarcode(oldEntity.getProductBarcode());
        }
        if (oConvertUtils.isEmpty(entity.getProductBarcode())) {
            entity.setProductBarcode(generateProductBarcode(entity.getOwnerId(), entity.getCategoryId()));
        }
        if (!Objects.equals(oldEntity.getProductBarcode(), entity.getProductBarcode())) {
            validateProductBarcodeUnique(entity.getProductBarcode(), entity.getId());
        }
        return super.updateById(entity);
    }

    private void validateRequired(WmsProducts entity) {
        if (entity == null) {
            throw new JeecgBootException("商品信息不能为空");
        }
        if (oConvertUtils.isEmpty(entity.getProductName())) {
            throw new JeecgBootException("商品名称不能为空");
        }
        if (oConvertUtils.isEmpty(entity.getOwnerId())) {
            throw new JeecgBootException("货主不能为空");
        }
        if (oConvertUtils.isEmpty(entity.getProductCode())) {
            throw new JeecgBootException("商品编码不能为空");
        }
        if (oConvertUtils.isEmpty(entity.getCategoryId())) {
            throw new JeecgBootException("商品分类不能为空");
        }
    }

    private void validateProductCodeUnique(String ownerId, String productCode, String excludeId) {
        LambdaQueryWrapper<WmsProducts> queryWrapper = new LambdaQueryWrapper<WmsProducts>()
                .eq(WmsProducts::getOwnerId, ownerId)
                .eq(WmsProducts::getProductCode, productCode);
        if (oConvertUtils.isNotEmpty(excludeId)) {
            queryWrapper.ne(WmsProducts::getId, excludeId);
        }
        if (this.count(queryWrapper) > 0) {
            throw new JeecgBootException("同一货主下商品编码已存在");
        }
    }

    private void validateProductBarcodeUnique(String productBarcode, String excludeId) {
        LambdaQueryWrapper<WmsProducts> queryWrapper = new LambdaQueryWrapper<WmsProducts>()
                .eq(WmsProducts::getProductBarcode, productBarcode);
        if (oConvertUtils.isNotEmpty(excludeId)) {
            queryWrapper.ne(WmsProducts::getId, excludeId);
        }
        if (this.count(queryWrapper) > 0) {
            throw new JeecgBootException("商品条码已存在");
        }
    }

    private String generateProductBarcode(String ownerId, String categoryId) {
        WmsCargoOwners owner = wmsCargoOwnersService.getById(ownerId);
        if (owner == null || oConvertUtils.isEmpty(owner.getOwnerCode())) {
            throw new JeecgBootException("货主编码不存在，无法生成商品条码");
        }
        WmsProductCategories category = wmsProductCategoriesService.getById(categoryId);
        if (category == null || oConvertUtils.isEmpty(category.getCategoryCode())) {
            throw new JeecgBootException("商品分类编码不存在，无法生成商品条码");
        }

        String prefix = formatOwnerCode(owner.getOwnerCode()) + formatCategoryCode(category.getCategoryCode());
        for (int i = 0; i < 100; i++) {
            String barcode = prefix + String.format("%0" + BARCODE_SEQ_LENGTH + "d", nextBarcodeSequence());
            if (this.count(new LambdaQueryWrapper<WmsProducts>().eq(WmsProducts::getProductBarcode, barcode)) == 0) {
                return barcode;
            }
        }
        throw new JeecgBootException("生成商品条码失败");
    }

    private long nextBarcodeSequence() {
        try {
            long seq = redisUtil.incr(BARCODE_SEQ_KEY, 1);
            if (seq > 999999) {
                throw new JeecgBootException("商品条码序号已超过6位");
            }
            return seq;
        } catch (JeecgBootException e) {
            throw e;
        } catch (Exception e) {
            throw new JeecgBootException("生成商品条码序号出错");
        }
    }

    private String formatOwnerCode(String ownerCode) {
        String normalized = ownerCode.trim();
        if (normalized.length() != OWNER_CODE_LENGTH) {
            throw new JeecgBootException("货主编码必须为6位");
        }
        return normalized;
    }

    private String formatCategoryCode(String categoryCode) {
        String normalized = categoryCode.trim();
        if (normalized.length() >= CATEGORY_CODE_LENGTH) {
            return normalized.substring(0, CATEGORY_CODE_LENGTH);
        }
        return String.format("%-" + CATEGORY_CODE_LENGTH + "s", normalized).replace(' ', '0');
    }
}
