package cn.campusmate.profile;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

// 周一为 1，时间为从当天零点开始的分钟数。
public record TimeSlot(
        @NotNull @Min(1) @Max(7) Integer dayOfWeek,
        @NotNull @Min(0) @Max(1439) Integer startMinute,
        @NotNull @Min(1) @Max(1440) Integer endMinute) {}
