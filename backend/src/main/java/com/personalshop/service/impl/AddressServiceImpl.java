package com.personalshop.service.impl;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.personalshop.dto.AddressRequest;
import com.personalshop.entity.UserAddress;
import com.personalshop.exception.BusinessException;
import com.personalshop.mapper.UserAddressMapper;
import com.personalshop.service.AddressService;
import com.personalshop.util.SecurityUtils;
import com.personalshop.vo.AddressVO;

@Service
public class AddressServiceImpl implements AddressService {

    private final UserAddressMapper addressMapper;

    public AddressServiceImpl(UserAddressMapper addressMapper) {
        this.addressMapper = addressMapper;
    }

    @Override
    public List<AddressVO> listCurrentUserAddresses() {
        Long userId = SecurityUtils.getCurrentUserId();
        return addressMapper.selectList(Wrappers.<UserAddress>lambdaQuery()
                        .eq(UserAddress::getUserId, userId)
                        .orderByDesc(UserAddress::getIsDefault)
                        .orderByDesc(UserAddress::getUpdatedAt)
                        .orderByDesc(UserAddress::getId))
                .stream()
                .map(this::toAddressVO)
                .toList();
    }

    @Override
    @Transactional
    public AddressVO createAddress(AddressRequest request) {
        Long userId = SecurityUtils.getCurrentUserId();
        boolean firstAddress = addressMapper.selectCount(Wrappers.<UserAddress>lambdaQuery()
                .eq(UserAddress::getUserId, userId)) == 0;
        boolean makeDefault = firstAddress || Boolean.TRUE.equals(request.isDefault());
        if (makeDefault) {
            clearDefaultAddress(userId);
        }

        UserAddress address = new UserAddress();
        address.setUserId(userId);
        applyFields(address, request);
        address.setIsDefault(makeDefault ? 1 : 0);
        address.setDeleted(0);
        addressMapper.insert(address);
        return toAddressVO(addressMapper.selectById(address.getId()));
    }

    @Override
    @Transactional
    public AddressVO updateAddress(Long id, AddressRequest request) {
        Long userId = SecurityUtils.getCurrentUserId();
        UserAddress address = getOwnedAddress(id, userId);
        if (Boolean.TRUE.equals(request.isDefault())) {
            clearDefaultAddress(userId);
            address.setIsDefault(1);
        } else if (Boolean.FALSE.equals(request.isDefault())) {
            address.setIsDefault(0);
        }

        applyFields(address, request);
        addressMapper.updateById(address);
        return toAddressVO(addressMapper.selectById(id));
    }

    @Override
    @Transactional
    public void deleteAddress(Long id) {
        Long userId = SecurityUtils.getCurrentUserId();
        UserAddress address = getOwnedAddress(id, userId);
        boolean wasDefault = address.getIsDefault() == 1;
        addressMapper.deleteById(address.getId());

        if (wasDefault) {
            UserAddress replacement = addressMapper.selectOne(Wrappers.<UserAddress>lambdaQuery()
                    .eq(UserAddress::getUserId, userId)
                    .orderByDesc(UserAddress::getUpdatedAt)
                    .orderByDesc(UserAddress::getId)
                    .last("LIMIT 1"));
            if (replacement != null) {
                replacement.setIsDefault(1);
                addressMapper.updateById(replacement);
            }
        }
    }

    @Override
    @Transactional
    public AddressVO setDefaultAddress(Long id) {
        Long userId = SecurityUtils.getCurrentUserId();
        UserAddress address = getOwnedAddress(id, userId);
        clearDefaultAddress(userId);
        address.setIsDefault(1);
        addressMapper.updateById(address);
        return toAddressVO(addressMapper.selectById(id));
    }

    private UserAddress getOwnedAddress(Long id, Long userId) {
        UserAddress address = addressMapper.selectOne(Wrappers.<UserAddress>lambdaQuery()
                .eq(UserAddress::getId, id)
                .eq(UserAddress::getUserId, userId));
        if (address == null) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "收货地址不存在");
        }
        return address;
    }

    private void clearDefaultAddress(Long userId) {
        addressMapper.update(null, Wrappers.<UserAddress>lambdaUpdate()
                .eq(UserAddress::getUserId, userId)
                .eq(UserAddress::getIsDefault, 1)
                .set(UserAddress::getIsDefault, 0));
    }

    private void applyFields(UserAddress address, AddressRequest request) {
        address.setReceiverName(request.receiverName().trim());
        address.setReceiverPhone(request.receiverPhone().trim());
        address.setProvince(request.province().trim());
        address.setCity(request.city().trim());
        address.setDistrict(request.district().trim());
        address.setDetailAddress(request.detailAddress().trim());
    }

    private AddressVO toAddressVO(UserAddress address) {
        return new AddressVO(
                address.getId(),
                address.getReceiverName(),
                address.getReceiverPhone(),
                address.getProvince(),
                address.getCity(),
                address.getDistrict(),
                address.getDetailAddress(),
                address.getIsDefault() == 1
        );
    }
}
