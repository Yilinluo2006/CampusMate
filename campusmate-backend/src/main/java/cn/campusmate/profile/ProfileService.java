package cn.campusmate.profile;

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
}
