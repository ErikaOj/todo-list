package model;

public record PasswordHash(String encoded) {
    public PasswordHash {
        if (encoded == null || encoded.isBlank()) throw new DomainException.ValidationException("Invalid password hash.");
    }
}
