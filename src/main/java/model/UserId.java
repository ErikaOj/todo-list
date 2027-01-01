package model;

public record UserId(long value) {
    public UserId {
        if (value <= 0) throw new DomainException.ValidationException("ID must be positive.");
    }
}
