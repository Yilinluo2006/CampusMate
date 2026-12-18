package cn.campusmate.profile;

import java.util.Comparator;

import java.util.List;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import org.springframework.stereotype.Service;

@Service
public class ProfileService {
    private final ProfileMapper mapper;

    public ProfileService(ProfileMapper mapper) {
        this.mapper = mapper;
    }

    public Profile find(long id) {
        return mapper.find(id);
    }

    public Profile save(long id, Profile input) {
        Profile profile = new Profile(input.nickname().strip(), input.avatarUrl(), input.bio(), input.preferredArea());
        mapper.update(id, profile);
        return profile;
    }

    public List<Interest> interests(long id) {
        return mapper.interests(id);
    }

    @Transactional
    public List<Interest> saveTags(long id, Set<Long> tags) {
        mapper.lockProfile(id);
        if (!interests(id).stream().map(Interest::id).toList().containsAll(tags)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "兴趣标签不存在");
        }
        mapper.clearTags(id);
        for (long tag : tags) {
            mapper.addTag(id, tag);
        }
        return interests(id);
    }

    public List<TimeSlot> availability(long id) {
        return mapper.availability(id);
    }

    @Transactional
    public List<TimeSlot> saveSlots(long id, List<TimeSlot> input) {
        var slots = input.stream().sorted(Comparator.comparing(TimeSlot::dayOfWeek)
                .thenComparing(TimeSlot::startMinute)).toList();
        int[] lastEnd = new int[8];
        for (var slot : slots) {
            if (slot.startMinute() >= slot.endMinute() || slot.startMinute() < lastEnd[slot.dayOfWeek()]) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "起始时间须早于结束时间，且时段不能重叠");
            }
            lastEnd[slot.dayOfWeek()] = slot.endMinute();
        }
        mapper.lockProfile(id);
        mapper.clearSlots(id);
        for (var slot : slots) {
            mapper.addSlot(id, slot);
        }
        return slots;
    }
}
