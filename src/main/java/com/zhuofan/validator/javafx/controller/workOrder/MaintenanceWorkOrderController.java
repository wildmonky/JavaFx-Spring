package com.zhuofan.validator.javafx.controller.workOrder;

import com.dlsc.gemsfx.ExpandingTextArea;
import com.zhuofan.validator.javafx.utils.JavaFxUiUtils;
import com.zhuofan.validator.spring.model.AutomaticMaintenanceWorkOrderModel;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Control;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.stage.FileChooser;
import javafx.util.Duration;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.config.ConfigurableBeanFactory;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Controller;

import java.io.File;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Slf4j
@Scope(ConfigurableBeanFactory.SCOPE_PROTOTYPE)
@Controller
public class MaintenanceWorkOrderController extends Control {

    public GridPane mainGrid;
    /**
     * 执行调度
     */
    public TextField dispatchingAuthority;
    /**
     * 检修设备类型
     */
    public TextField maintenanceEquipType;
    /**
     * 申请单号
     */
    public TextField orderCode;
    /**
     * 申请单位
     */
    public TextField orderUnit;
    /**
     * 申请提交时间
     */
    public TextField orderCommitTime;
    /**
     * 申请负责人
     */
    public ComboBox<String> orderRequester;
    /**
     * 联系电话
     */
    public TextField orderRequestPhone;
    /**
     * 检修类型
     */
    public TextField maintenanceType;
    /**
     * 许可方式
     */
    public TextField allowType;
    /**
     * 值班员
     */
    public TextField dutyOperator;
    /**
     * 值班员联系电话
     */
    public TextField dutyOperatorPhone;
    /**
     * 工作地点
     */
    public ComboBox<String> workLocation;
    /**
     * 停电/检修设备
     */
    public TextField maintenanceEquipments;
    /**
     * 工作内容
     */
    public ExpandingTextArea workContent;
    /**
     * 安自要求
     */
    public ExpandingTextArea azRequirement;
    /**
     * 保护要求
     */
    public ExpandingTextArea protectRequirement;
    /**
     * 通信要求
     */
    public ExpandingTextArea communicateRequirement;
    /**
     * 自动化要求
     */
    public ExpandingTextArea automaticRequirement;
    /**
     * 其它要求
     */
    public ExpandingTextArea otherRequirement;
    /**
     * 申请工作开始时间
     */
    public TextField workStartTime;
    /**
     * 申请工作结束时间
     */
    public TextField workEndTime;
    /**
     * 申请工作时长
     */
    public TextField workDuration;
    /**
     * 是否影响自动化
     */
    public TextField isImpactAuto;
    /**
     * 使用移动介质
     */
    public TextField isUsingMobileMedia;
    /**
     * 远程拨号登录
     */
    public TextField remoteCallLogin;
    /**
     * 外来设备接入
     */
    public TextField externalMediaAccess;
    /**
     * 自动化并网新设备
     */
    public TextField autoNewEquip;
    /**
     * 自动化定检设备
     */
    public TextField autoMaintenanceEquip;
    /**
     * 自动化反措设备
     */
    public TextField autoAntiAccidentEquip;
    /**
     * 自动化消缺设备
     */
    public TextField autoEliminationEquip;
    /**
     * 涉及供电可靠性的影响
     */
    public ExpandingTextArea impact;
    /**
     * 其他影响
     */
    public ExpandingTextArea otherImpact;
    /**
     * 附件
     */
    public TextField file;
    /**
     * 申请备注
     */
    public ExpandingTextArea comment;

    @Getter
    private File selectedFile;

    /**
     * {@link IndexController#contentParam}
     */
    public String contentType;

    private final Pattern VOLTAGE_PATTERN = Pattern.compile("(\\d+)(?<unit>[kK])?[vV]");

    @FXML
    public void initialize() {

        file.setOnMouseClicked(event -> {
            FileChooser fileChooser = new FileChooser();
            fileChooser.setTitle("文件列表");
            FileChooser.ExtensionFilter excelExtensionFilter = new FileChooser.ExtensionFilter("Excel Files", "*.xlsx");
            fileChooser.getExtensionFilters().add(excelExtensionFilter);
            this.selectedFile = fileChooser.showOpenDialog(file.getScene().getWindow());
            if (selectedFile == null) {
                file.setText(null);
                return;
            }

            int maxLength = 28;
            String name = selectedFile.getName();
            if (name.length() >= maxLength) {
                name = name.substring(0, maxLength + 1) + "...";
            }
            file.setText(name);
        });

        // 判断与 IndexController.contentParam 中是否存在电压冲突
        workLocation.valueProperty().addListener((obs, oldVal, newVal) -> {
            contentTypeAndWorkLocationVoltageCheck(newVal);
//            if (StringUtils.isBlank(newVal)) {
//                return;
//            }
//
//            Integer voltage1 = parseVoltage(newVal);
//            Integer voltage2 = parseVoltage(contentType);
//
//            if (voltage1 == null || voltage2 == null || Objects.equals(voltage1, voltage2)) {
//                return;
//            }
//
//            Platform.runLater(() -> {
//                // ★ 避免在同一次选择事件里改另一个 ComboBox
//                workLocation.getSelectionModel().clearSelection();
//                JavaFxUiUtils.alertMessage(Alert.AlertType.WARNING, contentType + "中电压与" + newVal + "中电压要保持一致", Duration.seconds(5));
//                workLocation.setValue(null);
//            });
        });
    }

    public boolean contentTypeAndWorkLocationVoltageCheck(String location) {
        if (StringUtils.isBlank(location)) {
            return false;
        }

        Integer voltage1 = parseVoltage(location);
        Integer voltage2 = parseVoltage(contentType);

        if (voltage1 == null || voltage2 == null || Objects.equals(voltage1, voltage2)) {
            return true;
        }

        Platform.runLater(() -> {
            // ★ 避免在同一次选择事件里改另一个 ComboBox
            workLocation.getSelectionModel().clearSelection();
            JavaFxUiUtils.alertMessage(Alert.AlertType.WARNING, contentType + "中电压与" + location + "中的电压要保持一致", Duration.seconds(5));
            workLocation.setValue(null);
        });

        return false;
    }

    /**
     * 解析出文本中的第一个电压
     * @param text
     * @return 电压 单位 v
     */
    public Integer parseVoltage(String text) {
        if (text == null) {
            return null;
        }
        Matcher matcher = VOLTAGE_PATTERN.matcher(text);
        if (matcher.find()) {
            String num = matcher.group(1);
            String unit = matcher.group("unit");
            return Integer.parseInt(num) * (StringUtils.isNotBlank(unit) ? 1000 : 1);
        }

        return null;
    }

    public AutomaticMaintenanceWorkOrderModel getData() {
        AutomaticMaintenanceWorkOrderModel model = new AutomaticMaintenanceWorkOrderModel();
        model.setDispatchingAuthority(dispatchingAuthority.getText());
        model.setMaintenanceEquipType(maintenanceEquipType.getText());
        model.setOrderCode(orderCode.getText());
        model.setOrderUnit(orderUnit.getText());
        model.setOrderCommitTime(orderCommitTime.getText());
        model.setOrderRequester(orderRequester.getValue());
        model.setOrderRequestPhone(orderRequestPhone.getText());
        model.setMaintenanceType(maintenanceType.getText());
        model.setAllowType(allowType.getText());
        model.setDutyOperator(dutyOperator.getText());
        model.setDutyOperatorPhone(dutyOperatorPhone.getText());
        model.setWorkLocation(workLocation.getValue());
        model.setMaintenanceEquipments(maintenanceEquipments.getText());
        model.setWorkContent(workContent.getText());
        model.setAzRequirement(azRequirement.getText());
        model.setProtectRequirement(protectRequirement.getText());
        model.setCommunicateRequirement(communicateRequirement.getText());
        model.setAutomaticRequirement(automaticRequirement.getText());
        model.setOtherRequirement(otherRequirement.getText());
        model.setWorkStartTime(workStartTime.getText());
        model.setWorkEndTime(workEndTime.getText());
        model.setWorkDuration(workDuration.getText());
        model.setIsImpactAuto(isImpactAuto.getText());
        model.setIsUsingMobileMedia(isUsingMobileMedia.getText());
        model.setRemoteCallLogin(remoteCallLogin.getText());
        model.setExternalMediaAccess(externalMediaAccess.getText());
        model.setAutoNewEquip(autoNewEquip.getText());
        model.setAutoMaintenanceEquip(autoMaintenanceEquip.getText());
        model.setAutoAntiAccidentEquip(autoAntiAccidentEquip.getText());
        model.setAutoEliminationEquip(autoEliminationEquip.getText());
        model.setImpact(impact.getText());
        model.setOtherImpact(otherImpact.getText());
        model.setFile(selectedFile);
        model.setComment(comment.getText());
        return model;
    }

}
