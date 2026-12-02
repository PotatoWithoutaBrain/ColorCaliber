package com.colorcaliber.backend.service;

import com.colorcaliber.backend.model.Weapon;
import com.colorcaliber.backend.repository.WeaponRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class WeaponService {

    private final WeaponRepository weaponRepository;

    public WeaponService(WeaponRepository weaponRepository) {
        this.weaponRepository = weaponRepository;
    }

    public List<Weapon> getAllWeapons() {
        return weaponRepository.findAll();
    }

    public Weapon getWeaponByCode(String code) {
        return weaponRepository.findByCodeIgnoreCase(code)
                .orElseThrow(() -> new IllegalArgumentException("Weapon not found: " + code));
    }

    public Weapon createWeapon(Weapon weapon) {
        if (weapon.getCode() == null || weapon.getCode().isBlank()) {
            throw new IllegalArgumentException("Weapon code cannot be empty");
        }
        if (weaponRepository.findByCodeIgnoreCase(weapon.getCode()).isPresent()) {
            throw new IllegalArgumentException("Weapon code already exists: " + weapon.getCode());
        }
        weapon.setCode(weapon.getCode().trim().toUpperCase());
        return weaponRepository.save(weapon);
    }
}
