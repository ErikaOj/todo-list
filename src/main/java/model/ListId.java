package model;

public record ListId(long value) {
    public ListId {
        if (value <= 0) throw new DomainException.ValidationException("ID must be positive.");
    }
}
