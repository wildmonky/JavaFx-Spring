package com.zhuofan.validator.spring.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.zhuofan.validator.spring.entity.DeviceInfo;
import com.zhuofan.validator.spring.entity.DeviceInfoSignal;
import com.zhuofan.validator.spring.entity.SignalTemplate;
import com.zhuofan.validator.spring.entity.SignalTemplateDetail;
import com.zhuofan.validator.spring.mapper.*;
import com.zhuofan.validator.spring.model.SignalModel;
import com.zhuofan.validator.spring.model.TreeNode;
import com.zhuofan.validator.spring.utils.TreeNodeUtils;
import jakarta.annotation.Resource;
import javafx.collections.FXCollections;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.apache.poi.xssf.usermodel.XSSFRow;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
public class DeviceInfoSignalService {

    @Resource
    private DeviceInfoMapper deviceInfoMapper;

    @Resource
    private DeviceInfoSignalMapper mapper;

    @Resource
    private DeviceInfoSignalMapper signalMapper;

    @Resource
    private SignalTemplateMapper signalTemplateMapper;

    @Resource
    private SignalTemplateDetailMapper signalTemplateDetailMapper;

    @Value("${common.temporary_path}")
    private String temporaryDirectory;

    public List<TreeNode<SignalModel>> searchSignalTreeByDeviceInfoIds(List<String> deviceInfoIds) {
        if (CollectionUtils.isEmpty(deviceInfoIds)) {
            return Collections.emptyList();
        }

        Map<String, DeviceInfo> deviceInfoMap = deviceInfoMapper.selectList(Wrappers.<DeviceInfo>lambdaQuery()
                .in(DeviceInfo::getId, deviceInfoIds)).stream()
                .collect(Collectors.toMap(DeviceInfo::getId, e -> e, (e1,e2) -> e2));
        List<DeviceInfoSignal> deviceInfoSignals = mapper.selectList(Wrappers.<DeviceInfoSignal>lambdaQuery().in(DeviceInfoSignal::getDeviceInfoId, deviceInfoIds));

        return buildTree(deviceInfoMap, deviceInfoSignals);
    }

    public List<TreeNode<SignalModel>> searchSignalTreeByDeviceInfoIdsAndSignal(List<String> deviceInfoIds, SignalModel deviceInfoSignal) {
        if (CollectionUtils.isEmpty(deviceInfoIds)) {
            return Collections.emptyList();
        }

        Map<String, DeviceInfo> deviceInfoMap = deviceInfoMapper.selectList(Wrappers.<DeviceInfo>lambdaQuery()
                .in(DeviceInfo::getId, deviceInfoIds)).stream()
                .collect(Collectors.toMap(DeviceInfo::getId, e -> e, (e1,e2) -> e2));
        List<DeviceInfoSignal> deviceInfoSignals;
        if (deviceInfoSignal == null) {
            deviceInfoSignals = mapper.selectList(Wrappers.<DeviceInfoSignal>lambdaQuery().in(DeviceInfoSignal::getDeviceInfoId, deviceInfoIds));
        } else {
            deviceInfoSignals = mapper.selectList(Wrappers.<DeviceInfoSignal>lambdaQuery()
                    .in(DeviceInfoSignal::getDeviceInfoId, deviceInfoIds)
                    .like(StringUtils.isNotBlank(deviceInfoSignal.getSignalType()), DeviceInfoSignal::getSignalType, deviceInfoSignal.getSignalType())
                    .like(StringUtils.isNotBlank(deviceInfoSignal.getSignalTemplate()), DeviceInfoSignal::getSignalTemplate, deviceInfoSignal.getSignalTemplate())
            );
        }

        return buildTree(deviceInfoMap, deviceInfoSignals);
    }

    public List<TreeNode<SignalModel>> buildTree(Map<String, DeviceInfo> deviceInfoMap, List<DeviceInfoSignal> deviceInfoSignals) {
        List<TreeNode<SignalModel>> reList = new ArrayList<>();

        Map<String, List<DeviceInfoSignal>> deviceSignalMap = deviceInfoSignals.stream().collect(Collectors.groupingBy(DeviceInfoSignal::getDeviceInfoId));

        for (Map.Entry<String, DeviceInfo> entry : deviceInfoMap.entrySet()) {
            String deviceId = entry.getKey();
            List<DeviceInfoSignal> signals = deviceSignalMap.get(deviceId);

            TreeNode<SignalModel> child = new TreeNode<>();

            SignalModel deviceNode = new SignalModel();
            deviceNode.setDeviceInfoId(entry.getKey());
            DeviceInfo deviceInfo = entry.getValue();
            deviceNode.setDeviceName(deviceInfo.getName());
            deviceNode.setSortIndex(deviceInfo.getSortIndex());
            child.setSelf(deviceNode);
            child.setChildren(FXCollections.observableArrayList());

            if (signals != null) {
                for (DeviceInfoSignal deviceInfoSignal : signals) {
                    TreeNode<SignalModel> node = new TreeNode<>();
                    node.setParent(child);
                    node.setSelf(new SignalModel(deviceInfoSignal));
                    child.getChildren().add(node);
                }
            }

            reList.add(child);
        }

        return reList;
    }

    /**
     * 检查设备对应的信号是否存在，如果不存在则创建
     *
     * @param deviceIdCheckList 待检查的设备信息id
     * @return 创建的设备信号列表
     */
    public List<DeviceInfoSignal> checkSignalAndBuildSignalWhenNonExisted(List<String> deviceIdCheckList) {
        if (CollectionUtils.isEmpty(deviceIdCheckList)) {
            return Collections.emptyList();
        }

        // 删除旧信号
        signalMapper.delete(Wrappers.<DeviceInfoSignal>lambdaQuery().in(DeviceInfoSignal::getDeviceInfoId, deviceIdCheckList));

        List<String> existedSignalDeviceIds = signalMapper.selectList(Wrappers.<DeviceInfoSignal>lambdaQuery()
                .select(DeviceInfoSignal::getDeviceInfoId)
                .in(DeviceInfoSignal::getDeviceInfoId, deviceIdCheckList)
                .groupBy(DeviceInfoSignal::getDeviceInfoId)
        ).stream().map(DeviceInfoSignal::getDeviceInfoId).toList();

        List<String> deviceIdsWithoutSignal = deviceIdCheckList.stream().filter(id -> !existedSignalDeviceIds.contains(id)).toList();
        if (CollectionUtils.isEmpty(deviceIdsWithoutSignal)) {
            return Collections.emptyList();
        }

        List<DeviceInfo> deviceInfos = deviceInfoMapper.selectList(Wrappers.<DeviceInfo>lambdaQuery().in(DeviceInfo::getId, deviceIdsWithoutSignal));
        if (deviceInfos.isEmpty()) {
            return Collections.emptyList();
        }

        List<DeviceInfoSignal> reList = new ArrayList<>();
        for (DeviceInfo deviceInfo : deviceInfos) {
            reList.addAll(buildSignalWithDevice(deviceInfo));
        }

        List<List<DeviceInfoSignal>> split = com.zhuofan.validator.spring.utils.CollectionUtils.split(reList, 300);
        if (!split.isEmpty()) {
            for (List<DeviceInfoSignal> signals : split) {
                signalMapper.insertBatchSomeColumn(signals);
            }
        }

        return reList;
    }

    public List<DeviceInfoSignal> buildSignalWithDevice(DeviceInfo deviceInfo) {

        String signalTemplateId = deviceInfo.getSignalTemplateId();
        if (StringUtils.isBlank(signalTemplateId)) {
            return Collections.emptyList();
        }

        SignalTemplate signalTemplate = signalTemplateMapper.selectById(signalTemplateId);
        if (signalTemplate == null) {
            return Collections.emptyList();
        }

        List<SignalTemplateDetail> signalTemplateDetails = signalTemplateDetailMapper.selectList(Wrappers.<SignalTemplateDetail>lambdaQuery().eq(SignalTemplateDetail::getTemplateId, signalTemplateId));
        if (signalTemplateDetails.isEmpty()) {
            return Collections.emptyList();
        }

        List<DeviceInfoSignal> reList = new ArrayList<>();
        for (SignalTemplateDetail template : signalTemplateDetails) {
            DeviceInfoSignal signal = new DeviceInfoSignal();
            signal.setDeviceNameInSignal(deviceInfo.getName());
            signal.setSignalType(template.getType());
            signal.setDeviceInfoId(deviceInfo.getId());
            signal.setSignalTemplate(template.getDesc());

            String templateContent = template.getContent();
            if (templateContent.contains("xx")) {
                String name = deviceInfo.getName();
                String[] args = name.split("_");
                int startIndex = 0;
                int argIndex = 0;
                while(templateContent.indexOf("xx", startIndex) != -1) {
                    if (argIndex >= args.length) {
                        break;
                    }
                    templateContent = templateContent.replaceFirst("xx", args[argIndex]);
                    argIndex++;
                }
                signal.setSignal(templateContent);
            } else {
                signal.setSignal((StringUtils.isNotBlank(deviceInfo.getVoltage()) ? deviceInfo.getVoltage() : "") + deviceInfo.getName() + templateContent);
            }

            signal.setBayName(deviceInfo.getBayName());
            signal.setNormalStatus(template.getNormalStatus());
            signal.setRemoteSignalingType(template.getRemoteSignalingType());
            reList.add(signal);
        }

        return reList;
    }

    public boolean saveDeviceInfoSignal(DeviceInfoSignal deviceInfoSignal) {
        if (deviceInfoSignal == null) {
            return false;
        }

        return signalMapper.insertOrUpdate(deviceInfoSignal);
    }

//    public void exportDeviceSignals(Collection<String> deviceInfoIds, OutputStream outputStream) {
//
//        if (CollectionUtils.isEmpty(deviceInfoIds)) {
//            return;
//        }
//
//        List<DeviceInfo> deviceInfos = deviceInfoMapper.selectList(Wrappers.<DeviceInfo>lambdaQuery().in(DeviceInfo::getId, deviceInfoIds));
//        if (CollectionUtils.isEmpty(deviceInfoIds)) {
//            return;
//        }
//        Map<String, DeviceInfo> deviceInfoIdMap = deviceInfos.stream().collect(Collectors.toMap(DeviceInfo::getId, e -> e));
//
//        List<DeviceInfoSignal> deviceInfoSignals = signalMapper.selectList(Wrappers.<DeviceInfoSignal>lambdaQuery().in(DeviceInfoSignal::getDeviceInfoId, deviceInfoIds));
//        Map<String, List<DeviceInfoSignal>> deviceSignalMap = deviceInfoSignals.stream().collect(Collectors.groupingBy(DeviceInfoSignal::getDeviceInfoId));
//
//        try (XSSFWorkbook workbook = new XSSFWorkbook()){
//            for (Map.Entry<String, DeviceInfo> entry : deviceInfoIdMap.entrySet()) {
//                DeviceInfo deviceInfo = entry.getValue();
//                XSSFSheet sheet = workbook.createSheet(deviceInfo.getName());
//
//                int rowIndex = 0;
//                // 首行
//                XSSFRow row = sheet.createRow(rowIndex++);
//                row.createCell(0, CellType.STRING).setCellValue("点号");
//                row.createCell(1, CellType.STRING).setCellValue("信号名称");
//                row.createCell(2, CellType.STRING).setCellValue("间隔");
//                row.createCell(3, CellType.STRING).setCellValue("信号常态");
//                row.createCell(4, CellType.STRING).setCellValue("遥信类型");
//
//                // 设置列宽
//                sheet.setColumnWidth(0, 8 * 256);
//                sheet.setColumnWidth(1, 90 * 256);
//                sheet.setColumnWidth(2, 30 * 256);
//                sheet.setColumnWidth(3, 15 * 256);
//                sheet.setColumnWidth(4, 20 * 256);
//
//                List<DeviceInfoSignal> signals = deviceSignalMap.get(entry.getKey());
//                if (CollectionUtils.isEmpty(signals)) {
//                    continue;
//                }
//
//                int num = 1;
//                for (DeviceInfoSignal signal : signals) {
//                    XSSFRow dataRow = sheet.createRow(rowIndex++);
//                    dataRow.createCell(0).setCellValue(num++);
//                    dataRow.createCell(1).setCellValue(signal.getSignal());
//                    dataRow.createCell(2).setCellValue(signal.getBayName());
//                    dataRow.createCell(3).setCellValue(signal.getNormalStatus());
//                    dataRow.createCell(4).setCellValue(signal.getRemoteSignalingType());
//                }
//            }
//
//            workbook.write(outputStream);
//        } catch (Exception ignore) {}
//    }

    public void exportDeviceSignals(Collection<String> deviceInfoIds, OutputStream outputStream) {

        if (CollectionUtils.isEmpty(deviceInfoIds)) {
            return;
        }

        List<SignalModel> signalExportlList = new ArrayList<>();
        List<TreeNode<SignalModel>> treeNodes = searchSignalTreeByDeviceInfoIdsAndSignal(deviceInfoIds.stream().toList(), null);

        for (TreeNode<SignalModel> treeNode : treeNodes) {
            signalExportlList.addAll(TreeNodeUtils.extractNodeFromTree(treeNode));
        }

        // 按序号排序
        signalExportlList = signalExportlList.stream().filter(e -> e != null && StringUtils.isNotBlank(e.getId())).sorted((e1,e2) -> {
            int s1 = e1.getSortIndex() == null ? Integer.MAX_VALUE : e1.getSortIndex();
            int s2 = e2.getSortIndex() == null ? Integer.MAX_VALUE : e2.getSortIndex();
            return s1 - s2;
        }).toList();

        ClassPathResource templateExcel = new ClassPathResource("exportTemplate/device_signal_template.xlsx");
        DateTimeFormatter dateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH-mm-ss");
        File tempDirectory = Paths.get(temporaryDirectory).toFile();
        if (!tempDirectory.exists()) {
            try {
                if (tempDirectory.mkdirs()) {
                    log.info("{}，临时文件夹创建失败", tempDirectory);
                } else {
                    throw new RuntimeException(temporaryDirectory + "，临时文件夹创建失败");
                }
            } catch (Exception e) {
                throw new RuntimeException(temporaryDirectory + "，临时文件夹创建失败", e);
            }
        }
        Path targetPath = Paths.get(temporaryDirectory, LocalDateTime.now().format(dateTimeFormatter) + ".xlsx");
        try {
            Files.copy(templateExcel.getInputStream(), targetPath);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }

        int dataStartRow = 2;
        int num = 1;
        try (XSSFWorkbook workbook = new XSSFWorkbook(targetPath.toFile())){
            XSSFSheet sheet = workbook.getSheetAt(0);
//            // 设置列宽
//            sheet.setColumnWidth(0, 8 * 256);
//            sheet.setColumnWidth(1, 90 * 256);
//            sheet.setColumnWidth(2, 30 * 256);
//            sheet.setColumnWidth(3, 15 * 256);
//            sheet.setColumnWidth(4, 20 * 256);

            for (SignalModel signal : signalExportlList) {
                XSSFRow dataRow = sheet.createRow(dataStartRow++);
                dataRow.createCell(0).setCellValue(num++);
                dataRow.createCell(1).setCellValue(signal.getSignal());
                dataRow.createCell(2).setCellValue(signal.getBayName());
                dataRow.createCell(3).setCellValue(signal.getNormalStatus());
                dataRow.createCell(4).setCellValue(signal.getRemoteSignalingType());
            }

            workbook.write(outputStream);
        } catch (Exception ignore) {}
    }

}
