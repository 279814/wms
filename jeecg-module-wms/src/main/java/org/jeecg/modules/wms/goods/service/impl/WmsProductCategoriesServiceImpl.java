package org.jeecg.modules.wms.goods.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.jeecg.common.exception.JeecgBootException;
import org.jeecg.common.system.vo.SelectTreeModel;
import org.jeecg.common.util.oConvertUtils;
import org.jeecg.modules.wms.goods.entity.WmsProductCategories;
import org.jeecg.modules.wms.goods.mapper.WmsProductCategoriesMapper;
import org.jeecg.modules.wms.goods.service.IWmsProductCategoriesService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * @Description: 商品类别
 * @Author: jeecg-boot
 * @Date:   2026-05-14
 * @Version: V1.0
 */
@Service
public class WmsProductCategoriesServiceImpl extends ServiceImpl<WmsProductCategoriesMapper, WmsProductCategories> implements IWmsProductCategoriesService {
    private static final String STATUS_DISABLED = "0";
    private static final int CODE_SEGMENT_LENGTH = 2;

	@Override
    @Transactional(rollbackFor = Exception.class)
	public void addWmsProductCategories(WmsProductCategories wmsProductCategories) {
        String parentId = normalizeParentId(wmsProductCategories.getParentId());
        wmsProductCategories.setParentId(parentId);
        wmsProductCategories.setCategoryCode(generateCategoryCode(parentId));
	     wmsProductCategories.setHasChild(IWmsProductCategoriesService.NOCHILD);
		if(!IWmsProductCategoriesService.ROOT_PID_VALUE.equals(parentId)){
			//如果当前节点父ID不为空 则设置父节点的hasChildren 为1
			WmsProductCategories parent = getRequiredCategory(parentId);
			if(!IWmsProductCategoriesService.HASCHILD.equals(parent.getHasChild())){
				parent.setHasChild(IWmsProductCategoriesService.HASCHILD);
				baseMapper.updateById(parent);
			}
		}
		baseMapper.insert(wmsProductCategories);
	}
	
	@Override
    @Transactional(rollbackFor = Exception.class)
	public void updateWmsProductCategories(WmsProductCategories wmsProductCategories) {
		WmsProductCategories entity = this.getById(wmsProductCategories.getId());
		if(entity==null) {
			throw new JeecgBootException("未找到对应实体");
		}
        if (oConvertUtils.isNotEmpty(wmsProductCategories.getCategoryCode())
                && !Objects.equals(entity.getCategoryCode(), wmsProductCategories.getCategoryCode())) {
            throw new JeecgBootException("修改时不允许修改编码");
        }

		String old_pid = normalizeParentId(entity.getParentId());
		String new_pid = normalizeParentId(wmsProductCategories.getParentId());
        wmsProductCategories.setParentId(new_pid);
        if(!Objects.equals(old_pid, new_pid)) {
            validateParentChange(entity.getId(), new_pid);
			updateOldParentNode(old_pid);
            String newCode = generateCategoryCode(new_pid);
            wmsProductCategories.setCategoryCode(newCode);
			if(!IWmsProductCategoriesService.ROOT_PID_VALUE.equals(new_pid)) {
				baseMapper.updateTreeNodeStatus(new_pid, IWmsProductCategoriesService.HASCHILD);
			}
            updateChildrenCategoryCodes(entity.getId(), entity.getCategoryCode(), newCode);
        } else {
            wmsProductCategories.setCategoryCode(entity.getCategoryCode());
		}
		baseMapper.updateById(wmsProductCategories);
	}
	
	@Override
	@Transactional(rollbackFor = Exception.class)
	public void deleteWmsProductCategories(String id) throws JeecgBootException {
        List<String> allIds = Arrays.asList(this.queryTreeChildIds(id).split(","));
        validateDeleteStatus(allIds);
		//查询选中节点下所有子节点一并删除
        id = this.queryTreeChildIds(id);
        if(id.indexOf(",")>0) {
            StringBuffer sb = new StringBuffer();
            String[] idArr = id.split(",");
            for (String idVal : idArr) {
                if(idVal != null){
                    WmsProductCategories wmsProductCategories = this.getById(idVal);
                    String pidVal = wmsProductCategories.getParentId();
                    //查询此节点上一级是否还有其他子节点
                    List<WmsProductCategories> dataList = baseMapper.selectList(new QueryWrapper<WmsProductCategories>().eq("parent_id", pidVal).notIn("id",Arrays.asList(idArr)));
                    boolean flag = (dataList == null || dataList.size() == 0) && !Arrays.asList(idArr).contains(pidVal) && !sb.toString().contains(pidVal);
                    if(flag){
                        //如果当前节点原本有子节点 现在木有了，更新状态
                        sb.append(pidVal).append(",");
                    }
                }
            }
            //批量删除节点
            baseMapper.deleteBatchIds(Arrays.asList(idArr));
            //修改已无子节点的标识
            String[] pidArr = sb.toString().split(",");
            for(String pid : pidArr){
                this.updateOldParentNode(pid);
            }
        }else{
            WmsProductCategories wmsProductCategories = this.getById(id);
            if(wmsProductCategories==null) {
                throw new JeecgBootException("未找到对应实体");
            }
            updateOldParentNode(wmsProductCategories.getParentId());
            baseMapper.deleteById(id);
        }
	}
	
	@Override
    public List<WmsProductCategories> queryTreeListNoPage(QueryWrapper<WmsProductCategories> queryWrapper) {
        List<WmsProductCategories> dataList = baseMapper.selectList(queryWrapper);
        List<WmsProductCategories> mapList = new ArrayList<>();
        for(WmsProductCategories data : dataList){
            String pidVal = data.getParentId();
            //递归查询子节点的根节点
            if(pidVal != null && !IWmsProductCategoriesService.NOCHILD.equals(pidVal)){
                WmsProductCategories rootVal = this.getTreeRoot(pidVal);
                if(rootVal != null && !mapList.contains(rootVal)){
                    mapList.add(rootVal);
                }
            }else{
                if(!mapList.contains(data)){
                    mapList.add(data);
                }
            }
        }
        return mapList;
    }

    @Override
    public List<SelectTreeModel> queryListByCode(String parentCode) {
        String pid = ROOT_PID_VALUE;
        if (oConvertUtils.isNotEmpty(parentCode)) {
            LambdaQueryWrapper<WmsProductCategories> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.eq(WmsProductCategories::getCategoryCode, parentCode);
            List<WmsProductCategories> list = baseMapper.selectList(queryWrapper);
            if (list == null || list.size() == 0) {
                throw new JeecgBootException("该编码【" + parentCode + "】不存在，请核实!");
            }
            if (list.size() > 1) {
                throw new JeecgBootException("该编码【" + parentCode + "】存在多个，请核实!");
            }
            pid = list.get(0).getId();
        }
        return baseMapper.queryListByPid(pid, null);
    }

    @Override
    public List<SelectTreeModel> queryListByPid(String pid) {
        if (oConvertUtils.isEmpty(pid)) {
            pid = ROOT_PID_VALUE;
        }
        return baseMapper.queryListByPid(pid, null);
    }

	/**
	 * 根据所传pid查询旧的父级节点的子节点并修改相应状态值
	 * @param pid
	 */
	private void updateOldParentNode(String pid) {
		if(!IWmsProductCategoriesService.ROOT_PID_VALUE.equals(pid)) {
			Long count = baseMapper.selectCount(new QueryWrapper<WmsProductCategories>().eq("parent_id", pid));
			if(count==null || count<=1) {
				baseMapper.updateTreeNodeStatus(pid, IWmsProductCategoriesService.NOCHILD);
			}
		}
	}

	/**
     * 递归查询节点的根节点
     * @param pidVal
     * @return
     */
    private WmsProductCategories getTreeRoot(String pidVal){
        WmsProductCategories data =  baseMapper.selectById(pidVal);
        if(data != null && !IWmsProductCategoriesService.ROOT_PID_VALUE.equals(data.getParentId())){
            return this.getTreeRoot(data.getParentId());
        }else{
            return data;
        }
    }

    /**
     * 根据id查询所有子节点id
     * @param ids
     * @return
     */
    private String queryTreeChildIds(String ids) {
        //获取id数组
        String[] idArr = ids.split(",");
        StringBuffer sb = new StringBuffer();
        for (String pidVal : idArr) {
            if(pidVal != null){
                if(!sb.toString().contains(pidVal)){
                    if(sb.toString().length() > 0){
                        sb.append(",");
                    }
                    sb.append(pidVal);
                    this.getTreeChildIds(pidVal,sb);
                }
            }
        }
        return sb.toString();
    }

    /**
     * 递归查询所有子节点
     * @param pidVal
     * @param sb
     * @return
     */
    private StringBuffer getTreeChildIds(String pidVal,StringBuffer sb){
        List<WmsProductCategories> dataList = baseMapper.selectList(new QueryWrapper<WmsProductCategories>().eq("parent_id", pidVal));
        if(dataList != null && dataList.size()>0){
            for(WmsProductCategories tree : dataList) {
                if(!sb.toString().contains(tree.getId())){
                    sb.append(",").append(tree.getId());
                }
                this.getTreeChildIds(tree.getId(),sb);
            }
        }
        return sb;
    }

    private String normalizeParentId(String parentId) {
        return oConvertUtils.isEmpty(parentId) ? IWmsProductCategoriesService.ROOT_PID_VALUE : parentId;
    }

    private WmsProductCategories getRequiredCategory(String id) {
        WmsProductCategories category = baseMapper.selectById(id);
        if (category == null) {
            throw new JeecgBootException("父节点不存在");
        }
        return category;
    }

    private String generateCategoryCode(String parentId) {
        String parentCode = "";
        if (!IWmsProductCategoriesService.ROOT_PID_VALUE.equals(parentId)) {
            parentCode = getRequiredCategory(parentId).getCategoryCode();
            if (oConvertUtils.isEmpty(parentCode)) {
                throw new JeecgBootException("父节点编码不存在");
            }
        }

        LambdaQueryWrapper<WmsProductCategories> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(WmsProductCategories::getParentId, parentId);
        List<WmsProductCategories> siblings = baseMapper.selectList(queryWrapper);

        int maxSuffix = 0;
        for (WmsProductCategories sibling : siblings) {
            String code = sibling.getCategoryCode();
            if (oConvertUtils.isEmpty(code) || code.length() < CODE_SEGMENT_LENGTH) {
                continue;
            }
            String suffix = code.substring(code.length() - CODE_SEGMENT_LENGTH);
            if (suffix.matches("\\d{2}")) {
                maxSuffix = Math.max(maxSuffix, Integer.parseInt(suffix));
            }
        }

        int next = maxSuffix + 1;
        if (next > 99) {
            throw new JeecgBootException("同级分类编码已超过99个，无法继续生成");
        }
        return parentCode + String.format("%02d", next);
    }

    private void validateParentChange(String currentId, String newParentId) {
        if (IWmsProductCategoriesService.ROOT_PID_VALUE.equals(newParentId)) {
            return;
        }
        if (Objects.equals(currentId, newParentId)) {
            throw new JeecgBootException("父节点不能选择自己");
        }
        Set<String> childIds = new HashSet<>(Arrays.asList(queryTreeChildIds(currentId).split(",")));
        if (childIds.contains(newParentId)) {
            throw new JeecgBootException("父节点不能选择当前节点或其子节点");
        }
        getRequiredCategory(newParentId);
    }

    private void updateChildrenCategoryCodes(String parentId, String oldParentCode, String newParentCode) {
        List<WmsProductCategories> children = baseMapper.selectList(new QueryWrapper<WmsProductCategories>().eq("parent_id", parentId));
        if (children == null || children.isEmpty()) {
            return;
        }
        for (WmsProductCategories child : children) {
            String oldChildCode = child.getCategoryCode();
            if (oConvertUtils.isEmpty(oldChildCode) || oConvertUtils.isEmpty(oldParentCode) || !oldChildCode.startsWith(oldParentCode)) {
                continue;
            }
            String newChildCode = newParentCode + oldChildCode.substring(oldParentCode.length());
            child.setCategoryCode(newChildCode);
            baseMapper.updateById(child);
            updateChildrenCategoryCodes(child.getId(), oldChildCode, newChildCode);
        }
    }

    private void validateDeleteStatus(List<String> ids) {
        List<WmsProductCategories> categories = baseMapper.selectBatchIds(ids);
        for (WmsProductCategories category : categories) {
            if (!STATUS_DISABLED.equals(category.getStatus())) {
                throw new JeecgBootException("状态为“未启用”方可删除");
            }
        }
    }

}
