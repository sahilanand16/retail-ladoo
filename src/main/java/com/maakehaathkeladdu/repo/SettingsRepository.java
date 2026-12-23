package com.maakehaathkeladdu.repo;

import com.maakehaathkeladdu.model.ShopSettings;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SettingsRepository extends JpaRepository<ShopSettings, Long> {
}
