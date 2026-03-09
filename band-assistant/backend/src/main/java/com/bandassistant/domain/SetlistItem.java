package com.bandassistant.domain;

public record SetlistItem(
        long id,
        long setlistId,
        long songId,
        Long variantId,
        int orderIndex,
        String performanceNotes,
        Integer transitionSeconds,
        ItemType itemType
) {
    public enum ItemType {
        SONG,
        HEADER
    }

    public static SetlistItem create(long setlistId, long songId, int orderIndex) {
        return new SetlistItem(0, setlistId, songId, null, orderIndex, null, null, ItemType.SONG);
    }

    public static SetlistItem createHeader(long setlistId, String title, int orderIndex) {
        return new SetlistItem(0, setlistId, 0, null, orderIndex, title, null, ItemType.HEADER);
    }

    public SetlistItem withVariant(Long variantId)             { return new SetlistItem(id, setlistId, songId, variantId, orderIndex, performanceNotes, transitionSeconds, itemType); }
    public SetlistItem withOrderIndex(int orderIndex)          { return new SetlistItem(id, setlistId, songId, variantId, orderIndex, performanceNotes, transitionSeconds, itemType); }
    public SetlistItem withNotes(String notes)                 { return new SetlistItem(id, setlistId, songId, variantId, orderIndex, notes, transitionSeconds, itemType); }
    public SetlistItem withTransition(Integer transitionSecs)  { return new SetlistItem(id, setlistId, songId, variantId, orderIndex, performanceNotes, transitionSecs, itemType); }
}
