package babyshop.dto.mail;

public record MailProcessingData(

    Long id,

    String recipient,

    String subject,

    String content,

    String processingToken

) {

    @Override
    public String toString() {

        return "MailProcessingData[id=" + id + "]";
    }
}