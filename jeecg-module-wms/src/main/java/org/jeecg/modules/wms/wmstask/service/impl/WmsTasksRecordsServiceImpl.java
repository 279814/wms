package org.jeecg.modules.wms.wmstask.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.PageDTO;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.github.pagehelper.Page;
import com.github.pagehelper.PageHelper;
import org.jeecg.modules.wms.wmstask.entity.WmsTasksRecords;
import org.jeecg.modules.wms.wmstask.mapper.WmsTasksRecordsMapper;
import org.jeecg.modules.wms.wmstask.service.IWmsTasksRecordsService;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * @Description: 任务执行记录表
 * @Author: jeecg-boot
 * @Date:   2026-05-15
 * @Version: V1.0
 */
@Service
public class WmsTasksRecordsServiceImpl extends ServiceImpl<WmsTasksRecordsMapper, WmsTasksRecords> implements IWmsTasksRecordsService {


    @Override
    public IPage<WmsTasksRecords> pageList(WmsTasksRecords wmsTasksRecords, Integer pageNo, Integer pageSize) {
        Page<WmsTasksRecords> page = PageHelper.startPage(pageNo, pageSize);
        WmsTasksRecordsMapper wmsTasksRecordsMapper = this.getBaseMapper();
        List<WmsTasksRecords> wmsTasksRecordsList = wmsTasksRecordsMapper.queryList(wmsTasksRecords);
        PageDTO<WmsTasksRecords> wmsTasksRecordsPageDTO = new PageDTO<>();
        wmsTasksRecordsPageDTO.setRecords(wmsTasksRecordsList);
        wmsTasksRecordsPageDTO.setTotal(page.getTotal());
        wmsTasksRecordsPageDTO.setCurrent(page.getPageNum());
        wmsTasksRecordsPageDTO.setSize(page.getPageSize());
        wmsTasksRecordsPageDTO.setPages(page.getPages());
        return wmsTasksRecordsPageDTO;
    }

}
