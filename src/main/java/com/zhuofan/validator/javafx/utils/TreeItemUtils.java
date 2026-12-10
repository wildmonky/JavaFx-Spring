package com.zhuofan.validator.javafx.utils;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.scene.control.SelectionModel;
import javafx.scene.control.TreeItem;

import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Function;

public class TreeItemUtils {


    /**
     * 根据条件选中树中所有的元素
     */
    public static <T> void selectEveryMatchConditionInTreeView(TreeItem<T> treeItem, Consumer<TreeItem<T>> selectConsumer) {
        if (selectConsumer == null) {
            return;
        }

        selectConsumer.accept(treeItem);

        ObservableList<TreeItem<T>> children = Optional.ofNullable(treeItem.getChildren()).orElseGet(FXCollections::emptyObservableList);
        for (TreeItem<T> child : children) {
            selectEveryMatchConditionInTreeView(child, selectConsumer);
        }
    }

    /**
     * 根据条件选中树中所有的元素
     */
    public static <T> void selectEveryMatchConditionInTree(TreeItem<T> treeItem, SelectionModel<TreeItem<T>> selector, Function<T, Boolean> isMatch) {
        if (isMatch == null) {
            return;
        }

        T value = treeItem.getValue();
        if (isMatch.apply(value)) {
            expandParents(treeItem);
            selector.select(treeItem);
        }

        ObservableList<TreeItem<T>> children = Optional.ofNullable(treeItem.getChildren()).orElseGet(FXCollections::emptyObservableList);
        for (TreeItem<T> child : children) {
            selectEveryMatchConditionInTree(child, selector, isMatch);
        }
    }

    /**
     * 展开节点
     * @param item 目标节点
     */
    public static <T> void expandParents(TreeItem<T> item) {
        for (TreeItem<T> parent = item.getParent(); parent != null; parent = parent.getParent()) {
            parent.setExpanded(true);
        }
    }

}
