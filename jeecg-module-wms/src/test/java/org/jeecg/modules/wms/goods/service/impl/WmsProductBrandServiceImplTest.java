package org.jeecg.modules.wms.goods.service.impl;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import org.jeecg.modules.wms.goods.entity.WmsProductBrand;
import org.jeecg.modules.wms.goods.mapper.WmsProductBrandMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class WmsProductBrandServiceImplTest {

    private final WmsProductBrandMapper baseMapper = mock(WmsProductBrandMapper.class);
    private final WmsProductBrandServiceImpl service = new WmsProductBrandServiceImpl();

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(service, "baseMapper", baseMapper);
    }

    @Test
    void saveShouldRejectDuplicateBrandName() {
        WmsProductBrand brand = new WmsProductBrand().setName("Apple");
        when(baseMapper.selectCount(any(Wrapper.class))).thenReturn(1L);

        RuntimeException exception = assertThrows(RuntimeException.class, () -> service.save(brand));

        assertEquals("品牌名称已存在", exception.getMessage());
        verify(baseMapper, never()).insert(any(WmsProductBrand.class));
    }

    @Test
    void updateByIdShouldRejectDuplicateBrandNameFromAnotherRecord() {
        WmsProductBrand brand = new WmsProductBrand().setId("brand-1").setName("Apple");
        when(baseMapper.selectCount(any(Wrapper.class))).thenReturn(1L);

        RuntimeException exception = assertThrows(RuntimeException.class, () -> service.updateById(brand));

        assertEquals("品牌名称已存在", exception.getMessage());
        verify(baseMapper, never()).updateById(any(WmsProductBrand.class));
    }

    @Test
    void updateByIdShouldExcludeCurrentRecordWhenCheckingDuplicateName() {
        WmsProductBrand brand = new WmsProductBrand().setId("brand-1").setName("Apple");
        when(baseMapper.selectCount(any(Wrapper.class))).thenReturn(0L);
        when(baseMapper.updateById(brand)).thenReturn(1);

        service.updateById(brand);

        ArgumentCaptor<Wrapper> wrapperCaptor = ArgumentCaptor.forClass(Wrapper.class);
        verify(baseMapper).selectCount(wrapperCaptor.capture());
        assertEquals("name = #{ew.paramNameValuePairs.MPGENVAL1} AND id <> #{ew.paramNameValuePairs.MPGENVAL2}",
                wrapperCaptor.getValue().getCustomSqlSegment());
        verify(baseMapper).updateById(brand);
    }
}
