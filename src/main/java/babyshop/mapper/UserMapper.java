package babyshop.mapper;

import org.springframework.stereotype.Component;

import babyshop.dto.auth.UserResponse;
import babyshop.entity.User;

@Component
public class UserMapper {

    public UserResponse toResponse(User user) {

        return new UserResponse(
                user.getId(),
                user.getFirstName(),
                user.getLastName(),
                user.getEmail(),
                user.getPhone(),
                user.getRole(),
                user.isEmailVerified(),
                user.getCreatedAt()
        );
    }
}