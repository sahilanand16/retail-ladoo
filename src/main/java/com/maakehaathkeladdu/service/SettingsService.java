package com.maakehaathkeladdu.service;

import com.maakehaathkeladdu.dto.Dtos.SettingsDto;
import com.maakehaathkeladdu.dto.Dtos.SettingsRequest;
import com.maakehaathkeladdu.model.ShopSettings;
import com.maakehaathkeladdu.repo.SettingsRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class SettingsService {

    private final SettingsRepository repo;
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

    @Transactional(readOnly = true)
    public ShopSettings get() {
        return repo.findById(ShopSettings.SINGLETON_ID)
                .orElseThrow(() -> new IllegalStateException("Shop settings have not been initialised"));
    }

    @Transactional(readOnly = true)
    public SettingsDto getDto() {
        return toDto(get());
    }

    @Transactional
    public SettingsDto update(SettingsRequest r) {
        ShopSettings s = get();
        s.setWhatsappNumber(r.whatsappNumber());
        s.setUpiId(r.upiId());
        s.setFreeDeliveryThreshold(r.freeDeliveryThreshold());
        s.setDeliveryFee(r.deliveryFee());
        if (r.newPin() != null && !r.newPin().isBlank()) {
            s.setAdminPinHash(encoder.encode(r.newPin()));
        }
        return toDto(repo.save(s));
    }

    public String hashPin(String pin) {
        return encoder.encode(pin);
    }

    public boolean pinMatches(String pin) {
        return pin != null && encoder.matches(pin, get().getAdminPinHash());
    }

    private SettingsDto toDto(ShopSettings s) {
        return new SettingsDto(s.getShopName(), s.getWhatsappNumber(), s.getUpiId(),
                s.getFreeDeliveryThreshold(), s.getDeliveryFee());
    }
}
