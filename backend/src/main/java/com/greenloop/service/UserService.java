package com.greenloop.service;

import com.greenloop.common.BizException;
import com.greenloop.domain.Address;
import com.greenloop.domain.User;
import com.greenloop.repository.AddressRepository;
import com.greenloop.repository.UserRepository;
import com.greenloop.web.Dtos;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class UserService {
    private final UserRepository userRepository;
    private final AddressRepository addressRepository;

    public UserService(UserRepository userRepository, AddressRepository addressRepository) {
        this.userRepository = userRepository;
        this.addressRepository = addressRepository;
    }

    public Dtos.UserView me(Long userId) {
        User user = userRepository.findById(userId).orElseThrow(() -> BizException.notFound("用户不存在"));
        return new Dtos.UserView(user.getId(), user.getUsername(), user.getNickname(),
                user.getPhone(), user.getRole(), user.getRegionCode());
    }

    @Transactional
    public Dtos.UserView updateProfile(Long userId, Dtos.ProfileRequest request) {
        User user = userRepository.findById(userId).orElseThrow(() -> BizException.notFound("用户不存在"));
        if (request.nickname() != null && !request.nickname().isBlank()) {
            user.setNickname(request.nickname().trim());
        }
        if (request.phone() != null) {
            user.setPhone(request.phone().trim());
        }
        userRepository.save(user);
        return new Dtos.UserView(user.getId(), user.getUsername(), user.getNickname(),
                user.getPhone(), user.getRole(), user.getRegionCode());
    }

    public List<Dtos.AddressView> addresses(Long userId) {
        return addressRepository.findByUserIdOrderByIsDefaultDescIdDesc(userId).stream()
                .map(this::toView).toList();
    }

    @Transactional
    public Dtos.AddressView createAddress(Long userId, Dtos.AddressRequest request) {
        boolean first = addressRepository.findByUserIdOrderByIsDefaultDescIdDesc(userId).isEmpty();
        boolean makeDefault = first || Boolean.TRUE.equals(request.isDefault());
        if (makeDefault) {
            clearDefault(userId);
        }
        Address address = new Address();
        address.setUserId(userId);
        address.setContactName(request.contactName());
        address.setPhone(request.phone());
        address.setDetail(request.detail());
        address.setIsDefault(makeDefault);
        return toView(addressRepository.save(address));
    }

    @Transactional
    public Dtos.AddressView updateAddress(Long userId, Long id, Dtos.AddressRequest request) {
        Address address = addressRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> BizException.notFound("地址不存在"));
        if (Boolean.TRUE.equals(request.isDefault())) {
            clearDefault(userId);
            address.setIsDefault(true);
        }
        address.setContactName(request.contactName());
        address.setPhone(request.phone());
        address.setDetail(request.detail());
        return toView(addressRepository.save(address));
    }

    @Transactional
    public void deleteAddress(Long userId, Long id) {
        Address address = addressRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> BizException.notFound("地址不存在"));
        addressRepository.delete(address);
    }

    private void clearDefault(Long userId) {
        List<Address> all = addressRepository.findByUserIdOrderByIsDefaultDescIdDesc(userId);
        all.forEach(a -> {
            if (Boolean.TRUE.equals(a.getIsDefault())) {
                a.setIsDefault(false);
                addressRepository.save(a);
            }
        });
    }

    public Address requireOwnedAddress(Long userId, Long addressId) {
        return addressRepository.findByIdAndUserId(addressId, userId)
                .orElseThrow(() -> BizException.notFound("收货地址不存在"));
    }

    private Dtos.AddressView toView(Address a) {
        return new Dtos.AddressView(a.getId(), a.getContactName(), a.getPhone(), a.getDetail(), a.getIsDefault());
    }
}
