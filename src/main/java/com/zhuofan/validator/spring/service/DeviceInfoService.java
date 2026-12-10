package com.zhuofan.validator.spring.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.zhuofan.validator.javafx.properties.DeviceInfoNodeProp;
import com.zhuofan.validator.spring.entity.DeviceInfo;
import com.zhuofan.validator.spring.entity.SignalTemplate;
import com.zhuofan.validator.spring.mapper.DeviceInfoMapper;
import com.zhuofan.validator.spring.mapper.SignalTemplateMapper;
import com.zhuofan.validator.spring.model.DeviceInfoModel;
import com.zhuofan.validator.spring.model.TreeNode;
import com.zhuofan.validator.spring.utils.TreeNodeUtils;
import jakarta.annotation.Resource;
import javafx.scene.control.CheckBoxTreeItem;
import javafx.scene.control.TreeItem;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class DeviceInfoService {

    @Resource
    private DeviceInfoMapper deviceInfoMapper;

    @Resource
    private SignalTemplateMapper templateMapper;

    public List<TreeNode<DeviceInfoModel>> findDevices(DeviceInfoModel deviceInfoModel) {

        List<DeviceInfoModel> devices = deviceInfoMapper.selectDeviceInfos(deviceInfoModel);
        if (CollectionUtils.isEmpty(devices)) {
            return Collections.emptyList();
        }

        List<String> rootIds = devices.stream().filter(e -> StringUtils.isBlank(e.getParentId())).map(DeviceInfo::getId).toList();
        Map<String, List<DeviceInfoModel>> parentIdMap = devices.stream().filter(e -> StringUtils.isNotBlank(e.getParentId())).collect(Collectors.groupingBy(DeviceInfo::getParentId));
        Map<String, DeviceInfoModel> idMap = devices.stream().collect(Collectors.toMap(DeviceInfo::getId, e -> e, (e1, e2) -> e2));

        List<TreeNode<DeviceInfoModel>> list = new ArrayList<>();

        for (String rootId : rootIds) {
            DeviceInfoModel deviceInfo = idMap.get(rootId);
            TreeNode<DeviceInfoModel> root = new TreeNode<>();
            root.setSelf(deviceInfo);
            TreeNode<DeviceInfoModel> node = buildTree(root, d -> {
                String id = d.getId();
                return Optional.ofNullable(parentIdMap.get(id)).orElse(Collections.emptyList());
            });
            if (node == null) {
                continue;
            }
            list.add(node);
        }

        return list;
    }

    public static <T> TreeNode<T> buildTree(TreeNode<T> root, Function<T, List<T>> childrenFunc) {
        if (childrenFunc == null) {
            return root;
        }

        List<T> children = childrenFunc.apply(root.getSelf());

        if (children == null) {
            return root;
        }

        for (T child : children) {
            TreeNode<T> childNode = new TreeNode<>();
            childNode.setParent(root);
            childNode.setSelf(child);
            childNode = buildTree(childNode, childrenFunc);
            List<TreeNode<T>> rootChildren = root.getChildren();
            if (rootChildren == null) {
                root.setChildren(new ArrayList<>());
                rootChildren = root.getChildren();
            }
            rootChildren.add(childNode);
        }

        return root;
    }

    /**
     * 保存
     * @param deviceInfo
     */
    public boolean save(DeviceInfo deviceInfo) {
        if (deviceInfo == null) {
            return false;
        }

        return deviceInfoMapper.insertOrUpdate(deviceInfo);
    }

    public List<DeviceInfo> searchDeviceInfo(DeviceInfo deviceInfo) {
        if (deviceInfo == null) {
            return deviceInfoMapper.selectList(Wrappers.emptyWrapper());
        }

        return deviceInfoMapper.selectList(Wrappers.<DeviceInfo>lambdaQuery()
                .eq(deviceInfo.getId() != null, DeviceInfo::getId, deviceInfo.getId())
                .like(StringUtils.isNotBlank(deviceInfo.getName()), DeviceInfo::getName, deviceInfo.getName())
        );
    }

    public TreeItem<DeviceInfoNodeProp> searchDeviceInfoTree(DeviceInfoModel param) {
        CheckBoxTreeItem<DeviceInfoNodeProp> root = new CheckBoxTreeItem<>();

        if (param == null) {
            param = new DeviceInfoModel();
        }

        List<TreeNode<DeviceInfoModel>> devices = findDevices(param);
        root.getChildren().clear();
        return iterateToTreeItem(root, devices);
    }

    public static CheckBoxTreeItem<DeviceInfoNodeProp> iterateToTreeItem(CheckBoxTreeItem<DeviceInfoNodeProp> rootItem, List<TreeNode<DeviceInfoModel>> children) {
        if (CollectionUtils.isEmpty(children)) {
            return rootItem;
        }

        for (TreeNode<DeviceInfoModel> child : children) {
            CheckBoxTreeItem<DeviceInfoNodeProp> treeChildItem = new CheckBoxTreeItem<>();
            treeChildItem.setIndependent(true);
            treeChildItem.setValue(new DeviceInfoNodeProp(child.getSelf()));
            List<TreeNode<DeviceInfoModel>> childChildren = child.getChildren();
            CheckBoxTreeItem<DeviceInfoNodeProp> treeItem = iterateToTreeItem(treeChildItem, childChildren);
            rootItem.getChildren().add(treeItem);
        }

        return rootItem;
    }

    public List<SignalTemplate> findSignalTemplates(SignalTemplate param) {
        if (param == null) {
            return templateMapper.selectList(Wrappers.emptyWrapper());
        }
        return templateMapper.selectList(Wrappers.<SignalTemplate>lambdaQuery()
                .eq(param.getId() != null, SignalTemplate::getId, param.getId())
                .like(StringUtils.isNotBlank(param.getName()), SignalTemplate::getName, param.getName())
        );
    }

    /**
     * 移动到固定位置
     * @param deviceInfoId 设备信息id
     * @param targetSortIndex 目标索引位置
     */
    public void moveTo(String deviceInfoId, Integer targetSortIndex) {
        if (StringUtils.isBlank(deviceInfoId)) {
            return;
        }

        if (targetSortIndex != null) {
            // 已存在对应的sortIndex
            boolean existsSame = deviceInfoMapper.exists(Wrappers.<DeviceInfo>lambdaQuery().eq(DeviceInfo::getSortIndex, targetSortIndex));
            if (existsSame) {
                // 所有 >= targetSortIndex的值加一
                deviceInfoMapper.sortIndexEqualOrAfterWhichPlusOne(targetSortIndex);
            }
        }

        deviceInfoMapper.update(Wrappers.<DeviceInfo>lambdaUpdate()
                .set(DeviceInfo::getSortIndex, targetSortIndex)
                .eq(DeviceInfo::getId, deviceInfoId)
        );
    }

    /**
     * 上移/下移
     *
     * @param deviceInfoId 设备信息id
     * @param originSortIndex 原索引id
     * @param up true-上移；false-下移
     */
    public void moveUpOrDown(String deviceInfoId, int originSortIndex, boolean up) {
        DeviceInfo target = up ? deviceInfoMapper.searchPreviousOne(originSortIndex) : deviceInfoMapper.searchLastOne(originSortIndex);

        if (target == null) {
            return;
        }

        List<SortIndexResetModel> list = new ArrayList<>();
        list.add(new SortIndexResetModel(target.getId(), originSortIndex));
        list.add(new SortIndexResetModel(deviceInfoId, target.getSortIndex()));
        deviceInfoMapper.updateSortIndex(list);
    }

    /**
     * 重计算所有的排序
     */
    public void recalcSortIndex() {
        List<TreeNode<DeviceInfoModel>> deviceTrees = findDevices(null);
        List<DeviceInfo> devices = new ArrayList<>();

        for (TreeNode<DeviceInfoModel> deviceTree : deviceTrees) {
            List<DeviceInfoModel> deviceInfos = TreeNodeUtils.extractNodeFromTree(deviceTree);
            deviceInfos = deviceInfos.stream().filter(e -> e != null && e.getSignalTemplateId() != null)
                    .sorted((e1,e2) -> {
                        Integer index1 = e1.getSortIndex();
                        Integer index2 = e2.getSortIndex();

                        // null last
                        if (index1 == null && index2 == null) {
                            return 0;
                        }

                        if (index1 == null) {
                            return 1;
                        }

                        if (index2 == null) {
                            return -1;
                        }

                        return Integer.compare(index1, index2);
                    }).toList();
            devices.addAll(deviceInfos);
        }

        int start = 1;
        for (DeviceInfo device : devices) {
            device.setSortIndex(start++);
        }

        deviceInfoMapper.updateById(devices, 500);
    }

    @Getter
    @Setter
    @AllArgsConstructor
    public static class SortIndexResetModel {

        private String id;

        private Integer sortIndex;

    }

}
