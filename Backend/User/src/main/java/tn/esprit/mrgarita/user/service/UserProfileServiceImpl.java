package tn.esprit.mrgarita.user.service;

import tn.esprit.mrgarita.user.config.ResourceNotFoundException;
import tn.esprit.mrgarita.user.dto.CurrentUser;
import tn.esprit.mrgarita.user.dto.UserProfileRequest;
import tn.esprit.mrgarita.user.dto.UserProfileResponse;
import tn.esprit.mrgarita.user.entity.UserProfile;
import tn.esprit.mrgarita.user.repository.UserProfileRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Objects;

/**
 * No @Transactional here: each repository call is its own transaction, so create() can
 * recover when two first requests of the same user arrive together.
 */
@Service
@RequiredArgsConstructor
public class UserProfileServiceImpl implements UserProfileService {

    private final UserProfileRepository userProfileRepository;

    @Override
    public UserProfileResponse getMe(CurrentUser user) {
        UserProfile profile = getOrCreate(user);
        // the email can change in Keycloak: keep our copy up to date
        if (user.email() != null && !Objects.equals(user.email(), profile.getEmail())) {
            profile.setEmail(user.email());
            profile = userProfileRepository.save(profile);
        }
        return toResponse(profile);
    }

    @Override
    public UserProfileResponse updateMe(CurrentUser user, UserProfileRequest request) {
        UserProfile profile = getOrCreate(user);
        profile.setFirstName(request.firstName());
        profile.setLastName(request.lastName());
        profile.setPhone(request.phone());
        profile.setAddress(request.address());
        return toResponse(userProfileRepository.save(profile));
    }

    @Override
    public List<UserProfileResponse> findAll() {
        return userProfileRepository.findAll(Sort.by("id")).stream()
                .map(UserProfileServiceImpl::toResponse).toList();
    }

    @Override
    public UserProfileResponse findByUserId(String userId) {
        return userProfileRepository.findByUserId(userId)
                .map(UserProfileServiceImpl::toResponse)
                .orElseThrow(() -> new ResourceNotFoundException("User", userId));
    }

    private UserProfile getOrCreate(CurrentUser user) {
        return userProfileRepository.findByUserId(user.userId()).orElseGet(() -> create(user));
    }

    private UserProfile create(CurrentUser user) {
        try {
            return userProfileRepository.saveAndFlush(UserProfile.builder()
                    .userId(user.userId())
                    .email(user.email())
                    .firstName(user.firstName())
                    .lastName(user.lastName())
                    .build());
        } catch (DataIntegrityViolationException ex) {
            // another request created it at the same moment
            return userProfileRepository.findByUserId(user.userId()).orElseThrow(() -> ex);
        }
    }

    private static UserProfileResponse toResponse(UserProfile p) {
        return new UserProfileResponse(p.getId(), p.getUserId(), p.getEmail(), p.getFirstName(),
                p.getLastName(), p.getPhone(), p.getAddress(), p.getCreatedAt());
    }
}
