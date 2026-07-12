package com.personalshop.mapper;

import org.apache.ibatis.annotations.Mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.personalshop.entity.Payment;

@Mapper
public interface PaymentMapper extends BaseMapper<Payment> {
}
