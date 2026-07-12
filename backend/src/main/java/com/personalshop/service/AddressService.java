package com.personalshop.service;

import java.util.List;

import com.personalshop.dto.AddressRequest;
import com.personalshop.vo.AddressVO;

public interface AddressService {

    List<AddressVO> listCurrentUserAddresses();

    AddressVO createAddress(AddressRequest request);

    AddressVO updateAddress(Long id, AddressRequest request);

    void deleteAddress(Long id);

    AddressVO setDefaultAddress(Long id);
}
