package tn.esprit.mrgarita.user.controller;

import tn.esprit.mrgarita.user.dto.CurrentUser;
import tn.esprit.mrgarita.user.dto.UserProfileRequest;
import tn.esprit.mrgarita.user.dto.UserProfileResponse;
import tn.esprit.mrgarita.user.service.UserProfileService;
import io.swagger.v3.oas.annotations.Parameter;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Who can call what is defined in SecurityConfig. */
@RestController
@RequestMapping("/users")
@RequiredArgsConstructor
public class UserProfileController {

    private final UserProfileService userProfileService;

    @GetMapping("/me")
    public UserProfileResponse me(@Parameter(hidden = true) @AuthenticationPrincipal Jwt jwt) {
        return userProfileService.getMe(CurrentUser.from(jwt));
    }

    @PutMapping("/me")
    public UserProfileResponse updateMe(@Parameter(hidden = true) @AuthenticationPrincipal Jwt jwt,
                                        @Valid @RequestBody UserProfileRequest request) {
        return userProfileService.updateMe(CurrentUser.from(jwt), request);
    }

    @GetMapping
    public List<UserProfileResponse> list() {
        return userProfileService.findAll();
    }

    @GetMapping("/{userId}")
    public UserProfileResponse get(@PathVariable String userId) {
        return userProfileService.findByUserId(userId);
    }
}
