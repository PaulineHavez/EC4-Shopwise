package com.shopwise.app.service;

import java.util.List;

import org.springframework.stereotype.Service;

import com.shopwise.app.dto.request.CreateMerchantRequest;
import com.shopwise.app.dto.request.UpdateMerchantRequest;
import com.shopwise.app.dto.response.MerchantResponse;
import com.shopwise.app.entity.Merchant;
import com.shopwise.app.entity.User;
import com.shopwise.app.exception.NotFoundException;
import com.shopwise.app.mapper.MerchantMapper;
import com.shopwise.app.repository.MerchantRepository;
import com.shopwise.app.repository.UserRepository;

import jakarta.transaction.Transactional;

@Service
@Transactional
public class MerchantServiceImpl implements MerchantService {

    private final MerchantRepository merchantRepository;
    private final UserRepository userRepository;
    private final MerchantMapper merchantMapper;

    public MerchantServiceImpl(MerchantRepository merchantRepository, UserRepository userRepository,
            MerchantMapper merchantMapper) {
        this.merchantRepository = merchantRepository;
        this.userRepository = userRepository;
        this.merchantMapper = merchantMapper;
    }

    @Override
    public MerchantResponse create(CreateMerchantRequest request) {
        User user = userRepository.findById(request.getUserId())
                .orElseThrow(() -> new NotFoundException("User not found"));

        Merchant merchant = merchantMapper.toEntity(request);
        merchant.setUser(user);

        Merchant saved = merchantRepository.save(merchant);
        return merchantMapper.toResponse(saved);
    }

    @Override
    public MerchantResponse getById(Long id) {
        Merchant merchant = merchantRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Merchant not found"));
        return merchantMapper.toResponse(merchant);
    }

    @Override
    public List<MerchantResponse> getAll() {
        List<Merchant> merchants = merchantRepository.findAll();
        return merchantMapper.toResponseList(merchants);
    }

    @Override
    public MerchantResponse update(Long id, UpdateMerchantRequest request) {
        Merchant merchant = merchantRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Merchant not found"));
        merchantMapper.updateEntity(request, merchant);
        Merchant updated = merchantRepository.save(merchant);
        return merchantMapper.toResponse(updated);
    }

    @Override
    public void delete(Long id) {
        if (!merchantRepository.existsById(id)) {
            throw new NotFoundException("Merchant not found");
        }
        merchantRepository.deleteById(id);
    }

}
