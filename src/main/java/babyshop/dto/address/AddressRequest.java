package babyshop.dto.address;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record AddressRequest(

    @NotBlank(message = "Adres başlığı zorunludur.")
    @Size(max = 50)
    String title,

    @NotBlank(message = "Alıcı adı zorunludur.")
    @Size(max = 50)
    String firstName,

    @NotBlank(message = "Alıcı soyadı zorunludur.")
    @Size(max = 50)
    String lastName,

    @NotBlank(message = "Telefon numarası zorunludur.")
    @Size(max = 20)
    @Pattern(
        regexp = "^(\\+90|0)?5[0-9]{9}$",
        message = "Geçerli bir cep telefonu numarası giriniz."
    )
    String phone,

    @NotBlank(message = "İl bilgisi zorunludur.")
    @Size(max = 100)
    String city,

    @NotBlank(message = "İlçe bilgisi zorunludur.")
    @Size(max = 100)
    String district,

    @Size(max = 150)
    String neighborhood,

    @NotBlank(message = "Açık adres zorunludur.")
    @Size(max = 500)
    String addressLine,

    @Pattern(
        regexp = "^[0-9]{5}$",
        message = "Posta kodu 5 rakamdan oluşmalıdır."
    )
    String postalCode,

    Boolean defaultShipping,

    Boolean defaultBilling

) {}