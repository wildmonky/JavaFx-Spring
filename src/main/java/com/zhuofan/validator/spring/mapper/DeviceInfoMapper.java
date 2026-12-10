package com.zhuofan.validator.spring.mapper;

import com.baomidou.mybatisplus.core.toolkit.CollectionUtils;
import com.zhuofan.validator.spring.entity.DeviceInfo;
import com.zhuofan.validator.spring.model.DeviceInfoModel;
import com.zhuofan.validator.spring.service.DeviceInfoService;

import java.util.List;

public interface DeviceInfoMapper extends CommonMapper<DeviceInfo> {

   List<DeviceInfoModel> selectDeviceInfos(DeviceInfoModel deviceInfoModel);

   void updateSortIndex(List<DeviceInfoService.SortIndexResetModel> list);
   default void updateSortIndexBatch(List<DeviceInfoService.SortIndexResetModel> list) {
      List<List<DeviceInfoService.SortIndexResetModel>> split = CollectionUtils.split(list, 500);
      for (List<DeviceInfoService.SortIndexResetModel> models : split) {
         updateSortIndex(models);
      }
   }

   DeviceInfo searchPreviousOne(int sortIndex);

   DeviceInfo searchLastOne(int sortIndex);

   void sortIndexEqualOrAfterWhichPlusOne(int sortIndex);

}
