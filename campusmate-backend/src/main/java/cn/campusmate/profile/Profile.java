package cn.campusmate.profile;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record Profile(
        @NotBlank(message = "请填写昵称") @Size(max = 48) String nickname,
        @Size(max = 512) String avatarUrl,
        @Size(max = 300) String bio,
        @Size(max = 64) String preferredArea) {}
