package com.bandassistant.domain;

import java.time.Instant;
import java.time.LocalDate;

public record Setlist(
        long id,
        String name,
        LocalDate eventDate,
        String venue,
        String notes,
        Instant createdAt,
        Instant updatedAt
) {
    public Setlist {
        if (name == null || name.isBlank()) throw new IllegalArgumentException("Setlist name must not be blank");
    }

    public static Setlist create(String name, LocalDate eventDate, String venue) {
        var now = Instant.now();
        return new Setlist(0, name, eventDate, venue, null, now, now);
    }

    public Setlist withName(String name)        { return new Setlist(id, name, eventDate, venue, notes, createdAt, Instant.now()); }
    public Setlist withEventDate(LocalDate date){ return new Setlist(id, name, date, venue, notes, createdAt, Instant.now()); }
    public Setlist withVenue(String venue)      { return new Setlist(id, name, eventDate, venue, notes, createdAt, Instant.now()); }
    public Setlist withNotes(String notes)      { return new Setlist(id, name, eventDate, venue, notes, createdAt, Instant.now()); }
}
