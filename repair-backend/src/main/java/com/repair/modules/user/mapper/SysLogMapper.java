package com.repair.modules.user.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.repair.modules.user.entity.SysLog;
import org.apache.ibatis.annotations.Mapper;

/**
 * 操作日志 Mapper
 */
@Mapper
public interface SysLogMapper extends BaseMapper<SysLog> {
}
