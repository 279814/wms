package org.jeecg.modules.iot.manage.service.impl;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.jeecg.modules.iot.base.mqtt.constant.CRUD;
import org.jeecg.modules.iot.base.mqtt.constant.EnableEnum;
import org.jeecg.modules.iot.base.mqtt.constant.IgnoreDurationEnum;
import lombok.extern.slf4j.Slf4j;
import org.jeecg.common.config.TenantContext;
import org.jeecg.modules.iot.manage.entity.IotAlertRule;
import org.jeecg.modules.iot.manage.entity.IotDevice;
import org.jeecg.modules.iot.manage.mapper.IotAlertRuleMapper;
import org.jeecg.modules.iot.manage.service.CacheService;
import org.jeecg.modules.iot.manage.service.IIotAlertRuleService;
import org.jeecg.modules.iot.manage.service.IIotDeviceService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.io.Serializable;
import java.util.Collection;
import java.util.List;
import java.util.Objects;

/**
 *
 * @Description: 报警规则表
 * @Author: jeecg-boot
 * @Date: 2025-05-03
 * @Version: V1.0
 */
@Slf4j
@Service
public class IotAlertRuleServiceImpl extends ServiceImpl<IotAlertRuleMapper, IotAlertRule> implements IIotAlertRuleService {

    @Autowired
    private CacheService cacheService;

    @Autowired
    private IIotDeviceService deviceService;

    @Override
    public <E extends IPage<IotAlertRule>> E page(E page, Wrapper<IotAlertRule> queryWrapper) {
        E pageRes = super.page(page, queryWrapper);
        List<IotAlertRule> records = pageRes.getRecords();
        records.stream().forEach(record ->
                record.setIgnoreDuration(IgnoreDurationEnum.getIdxBySec(record.getIgnoreDuration())));
        return pageRes;
    }

    @Override
    public IotAlertRule getById(Serializable id) {
        IotAlertRule rule = super.getById(id);
        rule.setIgnoreDuration(IgnoreDurationEnum.getIdxBySec(rule.getIgnoreDuration()));
        return rule;
    }

    @Override
    public boolean save(IotAlertRule entity) {
        entity.setTenantId(Integer.valueOf(TenantContext.getTenant()));
        entity.setIsEnable(EnableEnum.YES.getValue());
        entity.setIgnoreDuration(IgnoreDurationEnum.getSecByIdx(entity.getIgnoreDuration()));
        IotDevice device = deviceService.getOne(new LambdaQueryWrapper<IotDevice>().eq(IotDevice::getDeviceCode, entity.getDeviceCode()));
        entity.setSysOrgCode(device.getWarehouseCode());
        entity.setWarehouseName(device.getWarehouseName());

        boolean saveRes = super.save(entity);
        if (saveRes) {
            IotAlertRule savedRule = super.getById(entity.getId());
            cacheService.processAlertRuleCache(CRUD.CREATE, savedRule);
        }
        return saveRes;
    }

    @Override
    public boolean updateById(IotAlertRule entity) {
        IotAlertRule oldRule = super.getById(entity.getId());
        boolean updated;
        // 开关更新的情况
        if (!StringUtils.hasText(entity.getAlertName())) {
            updated = this.switchEnable(entity);
        } else {
            entity.setIgnoreDuration(IgnoreDurationEnum.getSecByIdx(entity.getIgnoreDuration()));
            updated = super.updateById(entity);
        }
        if (updated && oldRule != null) {
            if (!Objects.equals(oldRule.getDeviceCode(), entity.getDeviceCode())) {
                cacheService.processAlertRuleCache(CRUD.DELETE, oldRule);
            }
            IotAlertRule latestRule = super.getById(entity.getId());
            cacheService.processAlertRuleCache(CRUD.UPDATE, latestRule);
        }
        return updated;
    }

    @Override
    public boolean removeById(Serializable id) {
        IotAlertRule rule = super.getById(id);
        if (rule == null) {
            return false;
        }
        boolean removed = super.removeById(id);
        if (removed) {
            cacheService.processAlertRuleCache(CRUD.DELETE, rule);
        }
        return removed;
    }

    @Override
    public boolean removeByIds(Collection<?> idList) {
        List<IotAlertRule> rules = super.listByIds((Collection<? extends Serializable>) idList);
        boolean removed = super.removeByIds(idList);
        if (removed) {
            rules.forEach(rule -> cacheService.processAlertRuleCache(CRUD.DELETE, rule));
        }
        return removed;
    }

    /**
     * 开关更新的场景
     *
     * @return
     */
    private boolean switchEnable(IotAlertRule entity) {
        IotAlertRule rule = super.getById(entity.getId());
        rule.setIsEnable(entity.getIsEnable());
        return super.updateById(entity);
    }
}
