package babyshop.dto.auth;

import jakarta.validation.constraints.*;

public record RegisterRequest(

    @NotBlank(message = "Ad zorunludur.")
    @Size(max = 50)
    String firstName,

    @NotBlank(message = "Soyad zorunludur.")
    @Size(max = 50)
    String lastName,

    @NotBlank(message = "E-posta zorunludur.")
    @Email(message = "Geçerli bir e-posta giriniz.")
    @Size(max = 255)
    String email,

    @NotBlank(message = "Şifre zorunludur.")
    @Size(min = 8, max = 72,
          message = "Şifre 8-72 karakter arasında olmalıdır.")
    String password,

    @Size(max = 20)
    String phone

) {}