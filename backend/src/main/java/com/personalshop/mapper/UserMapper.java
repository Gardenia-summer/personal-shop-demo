package com.personalshop.mapper;

import org.apache.ibatis.annotations.Mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.personalshop.entity.User;

@Mapper
public interface UserMapper extends BaseMapper<User> {
}
