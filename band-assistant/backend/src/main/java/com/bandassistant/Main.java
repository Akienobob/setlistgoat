package com.bandassistant;

import com.bandassistant.infrastructure.di.ApplicationContext;

public class Main {
    public static void main(String[] args) {
        // Просто проверяем, что база данных инициализируется и работает
        var ctx = ApplicationContext.create("band-assistant.db");
        var songs = ctx.songService().getAllSongs();
        
        System.out.println("База данных инициализирована. Найдено песен: " + songs.size());
        for (var song : songs) {
            System.out.println("- " + song.title() + " by " + song.artist());
        }
    }
}
