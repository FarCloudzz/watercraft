package com.watercraft.api.controller;

import com.watercraft.common.result.Result;
import com.watercraft.service.ProfileService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 站点资料接口。
 *
 * <p>读是匿名的（关于页要用），写需要 {@code site:profile:update}。
 */
@RestController
@RequestMapping("/profile")
public class ProfileController {

    private final ProfileService profileService;

    public ProfileController(ProfileService profileService) {
        this.profileService = profileService;
    }

    @GetMapping
    public Result<ProfileService.ProfileView> get() {
        return Result.ok(profileService.get());
    }

    @PutMapping
    @PreAuthorize("hasAuthority('site:profile:update')")
    public Result<Void> update(@RequestBody ProfileService.ProfileCommand command) {
        profileService.update(command);
        return Result.ok();
    }
}
