package com.zhuofan.validator.javafx.properties;

import com.zhuofan.validator.spring.model.SignalModel;
import javafx.beans.property.IntegerProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;

@Getter
@Slf4j
public class SignalNodeProp extends SignalModel {

    private IntegerProperty sortIndexProp = new SimpleIntegerProperty();

    private StringProperty deviceNameProp = new SimpleStringProperty();

    private StringProperty typeProp = new SimpleStringProperty();

    private StringProperty templateProp = new SimpleStringProperty();

    private StringProperty signalProp = new SimpleStringProperty();

    private StringProperty bayNameProp = new SimpleStringProperty();

    private StringProperty normalStatusProp = new SimpleStringProperty();

    private StringProperty remoteSignalingTypeProp = new SimpleStringProperty();

    public SignalNodeProp() {
        super();
        // 变更监听
        typeProp.addListener((observable, oldValue, newValue) -> {
            log.info("name changed: {} ---> {}", oldValue, newValue);
        });
    }

    public SignalNodeProp(SignalModel signalModel) {
        super();
        BeanUtils.copyProperties(signalModel, this);

        deviceNameProp.set(signalModel.getDeviceName());
        typeProp.set(signalModel.getSignalType());
        templateProp.set(signalModel.getSignalTemplate());
        signalProp.set(signalModel.getSignal());
        bayNameProp.set(signalModel.getBayName());
        normalStatusProp.set(signalModel.getNormalStatus());
        remoteSignalingTypeProp.set(signalModel.getRemoteSignalingType());
    }

    // ==================== setter：属性 + 父类字段 双写 ====================

    @Override
    public void setDeviceName(String deviceName) {
        super.setDeviceName(deviceName);
        this.deviceNameProp.set(deviceName);
    }

    @Override
    public void setSignalType(String signalType) {
        super.setSignalType(signalType);
        this.typeProp.set(signalType);
    }

    @Override
    public void setSignalTemplate(String signalTemplate) {
        super.setSignalTemplate(signalTemplate);
        this.templateProp.set(signalTemplate);
    }

    @Override
    public void setSignal(String signal) {
        super.setSignal(signal);
        this.signalProp.set(signal);
    }

    @Override
    public void setBayName(String bayName) {
        super.setBayName(bayName);
        this.bayNameProp.set(bayName);
    }

    @Override
    public void setNormalStatus(String normalStatus) {
        super.setNormalStatus(normalStatus);
        this.normalStatusProp.set(normalStatus);
    }

    @Override
    public void setRemoteSignalingType(String remoteSignalingType) {
        super.setRemoteSignalingType(remoteSignalingType);
        this.remoteSignalingTypeProp.set(remoteSignalingType);
    }

    @Override
    public void setSortIndex(Integer sortIndex) {
        super.setSortIndex(sortIndex);
        this.sortIndexProp.setValue(sortIndex);
    }
}
