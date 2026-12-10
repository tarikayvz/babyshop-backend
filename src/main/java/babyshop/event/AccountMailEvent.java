package babyshop.event;

public record AccountMailEvent(

    String email,

    String subject,

    String content

) {

    @Override
    public String toString() {

        return "AccountMailEvent[REDACTED]";
    }
}