package cn.campusmate.activity;

import java.time.Instant;

public record ActivityView(long id, long ownerId, String nickname, String title, String description,
        String coverUrl, long categoryId, String category, String area, String location,
        Instant signupDeadline, Instant startsAt, Instant endsAt, int capacity, int joinedCount,
        String joinMode, String state, String myStatus, String tags, int commonTags) {}
