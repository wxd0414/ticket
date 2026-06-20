package com.example.baseservice.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.baseservice.entity.User;
import org.apache.ibatis.annotations.Mapper;

/**
 * 用户Mapper接口
 */
@Mapper
public interface UserMapper extends BaseMapper<User> {
    // BaseMapper已经提供了常用的CRUD方法
}
