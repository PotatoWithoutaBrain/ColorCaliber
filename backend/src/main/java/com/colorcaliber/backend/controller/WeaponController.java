package com.colorcaliber.backend.controller;

import com.colorcaliber.backend.model.Weapon;
import com.colorcaliber.backend.service.WeaponService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/weapons")
@CrossOrigin(origins = "*")
public class WeaponController {

    private final WeaponService weaponService;

    public WeaponController(WeaponService weaponService) {
        this.weaponService = weaponService;
    }

    @GetMapping
    public List<Weapon> getAllWeapons() {
        return weaponService.getAllWeapons();
    }

    @GetMapping("/{code}")
    public Weapon getWeaponByCode(@PathVariable String code) {
        return weaponService.getWeaponByCode(code);
    }

    @PostMapping
    public ResponseEntity<Weapon> createWeapon(@RequestBody Weapon weapon) {
        return ResponseEntity.status(HttpStatus.CREATED).body(weaponService.createWeapon(weapon));
    }
}
