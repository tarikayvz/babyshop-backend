package babyshop.dto.auth;

import jakarta.validation.constraints.*;

public record LoginRequest(

    @NotBlank(message = "E-posta zorunludur.")
    @Email(message = "Geçerli bir e-posta giriniz.")
    @Size(max = 255)
    String email,

    @NotBlank(message = "Şifre zorunludur.")
    @Size(max = 72)
    String password

) {}