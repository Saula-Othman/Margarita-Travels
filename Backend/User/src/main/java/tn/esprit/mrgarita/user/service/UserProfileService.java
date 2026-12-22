package tn.esprit.mrgarita.user.service;

import tn.esprit.mrgarita.user.dto.CurrentUser;
import tn.esprit.mrgarita.user.dto.UserProfileRequest;
import tn.esprit.mrgarita.user.dto.UserProfileResponse;

import java.util.List;

public interface UserProfileService {

    /** Profile of the connected user. It is created from the token on the first call. */
    UserProfileResponse getMe(CurrentUser user);

    UserProfileResponse updateMe(CurrentUser user, UserProfileRequest request);

    List<UserProfileResponse> findAll();

    UserProfileResponse findByUserId(String userId);
}
