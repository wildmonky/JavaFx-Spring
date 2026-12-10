package com.zhuofan.validator.spring.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.zhuofan.validator.javafx.properties.SignalNodeProp;
import com.zhuofan.validator.spring.entity.DeviceInfoSignal;
import com.zhuofan.validator.spring.mapper.DeviceInfoMapper;
import com.zhuofan.validator.spring.mapper.DeviceInfoSignalMapper;
import com.zhuofan.validator.spring.model.SignalModel;
import com.zhuofan.validator.spring.model.TreeNode;
import jakarta.annotation.Resource;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.scene.control.TreeItem;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class SignalService {

    @Resource
    private DeviceInfoMapper deviceInfoMapper;

    @Resource
    private DeviceInfoSignalMapper mapper;

    @Resource
    private DeviceInfoSignalService service;

    public void removeById(String id) {
        if (StringUtils.isBlank(id)) {
            return;
        }

        mapper.deleteById(id);
    }

    public void clearSignalByDeviceInfoId(String deviceInfoId) {
        if (StringUtils.isBlank(deviceInfoId)) {
            return;
        }

        mapper.delete(Wrappers.<DeviceInfoSignal>lambdaQuery().eq(DeviceInfoSignal::getDeviceInfoId, deviceInfoId));
    }

    public void recreate(List<String> deviceInfoIds) {
        service.checkSignalAndBuildSignalWhenNonExisted(deviceInfoIds);
    }

    public TreeItem<SignalNodeProp> searchDeviceSignalTree(List<String> deviceInfoIds, SignalModel param) {
        List<TreeNode<SignalModel>> treeNodes = service.searchSignalTreeByDeviceInfoIdsAndSignal(deviceInfoIds, param);
        TreeItem<SignalNodeProp> root = new TreeItem<>();
        iterateToTreeItem(root, treeNodes);
        ObservableList<TreeItem<SignalNodeProp>> children = root.getChildren();
        if (CollectionUtils.isNotEmpty(children)) {
            FXCollections.sort(children, (e1,e2) -> {
                SignalNodeProp v1 = e1.getValue();
                SignalNodeProp v2 = e2.getValue();

                int s1 = v1 == null || v1.getSortIndex() == null ? Integer.MAX_VALUE : v1.getSortIndex();
                int s2 = v2 == null || v2.getSortIndex() == null ? Integer.MAX_VALUE : v2.getSortIndex();
                return s1 - s2;
            });
        }

        return root;
    }

    public static TreeItem<SignalNodeProp> iterateToTreeItem(TreeItem<SignalNodeProp> rootItem, List<TreeNode<SignalModel>> children) {
        if (CollectionUtils.isEmpty(children)) {
            return rootItem;
        }

        for (TreeNode<SignalModel> child : children) {
            TreeItem<SignalNodeProp> treeChildItem = new TreeItem<>();
//            List<TreeNode<SignalModel>> childChildren = child.getChildren();
//            SignalModel self = child.getSelf();
//            if (self != null && CollectionUtils.isNotEmpty(childChildren)) {
//                if (self.getSortIndex() == null) {
//                    self.setSortIndex(childChildren.get(0).getSelf().getSortIndex());
//                }
//            }

            treeChildItem.setValue(new SignalNodeProp(child.getSelf()));
            List<TreeNode<SignalModel>> childChildren = child.getChildren();
            TreeItem<SignalNodeProp> treeItem = iterateToTreeItem(treeChildItem, childChildren);
            rootItem.getChildren().add(treeItem);
        }

        return rootItem;
    }

}
