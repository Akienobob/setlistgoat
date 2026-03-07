package com.bandassistant.domain;

public record SetlistItem(
        long id,
        long setlistId,
        long songId,
        Long variantId,
        int orderIndex,
        String performanceNotes,
        Integer transitionSeconds
) {
    public static SetlistItem create(long setlistId, long songId, int orderIndex) {
        return new SetlistItem(0, setlistId, songId, null, orderIndex, null, null);
    }

    public SetlistItem withVariant(Long variantId)             { return new SetlistItem(id, setlistId, songId, variantId, orderIndex, performanceNotes, transitionSeconds); }
    public SetlistItem withOrderIndex(int orderIndex)          { return new SetlistItem(id, setlistId, songId, variantId, orderIndex, performanceNotes, transitionSeconds); }
    public SetlistItem withNotes(String notes)                 { return new SetlistItem(id, setlistId, songId, variantId, orderIndex, notes, transitionSeconds); }
    public SetlistItem withTransition(Integer transitionSecs)  { return new SetlistItem(id, setlistId, songId, variantId, orderIndex, performanceNotes, transitionSecs); }
}
