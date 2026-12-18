package cn.campusmate.profile;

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
}
