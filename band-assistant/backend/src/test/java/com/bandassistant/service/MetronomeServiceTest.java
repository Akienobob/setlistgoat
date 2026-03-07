package com.bandassistant.service;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class MetronomeServiceTest {

    @Test
    void defaultConfig_has120Bpm_4beats_quarterSubdivision() {
        var config = MetronomeService.MetronomeConfig.defaults();
        assertEquals(120, config.bpm());
        assertEquals(4, config.beatsPerBar());
        assertEquals(MetronomeService.Subdivision.QUARTER, config.subdivision());
    }

    @Test
    void tickIntervalMs_at120Bpm_is500ms() {
        var config = MetronomeService.MetronomeConfig.defaults();
        assertEquals(500.0, config.tickIntervalMs(), 0.001);
    }

    @Test
    void tickIntervalMs_at120BpmEighth_is250ms() {
        var config = MetronomeService.MetronomeConfig.defaults().withSubdivision(MetronomeService.Subdivision.EIGHTH);
        assertEquals(250.0, config.tickIntervalMs(), 0.001);
    }

    @Test
    void withBpm_outOfRange_throws() {
        assertThrows(IllegalArgumentException.class, () ->
            MetronomeService.MetronomeConfig.defaults().withBpm(10));
    }

    @Test
    void tapTempo_singleTap_returnsNegativeOne() {
        var svc = new MetronomeService();
        assertEquals(-1, svc.recordTap());
    }

    @Test
    void tapTempo_twoTaps_returnsBpm() throws InterruptedException {
        var svc = new MetronomeService();
        svc.recordTap();
        Thread.sleep(500);
        int bpm = svc.recordTap();
        assertTrue(bpm >= 80 && bpm <= 160, "Expected BPM near 120, got " + bpm);
    }

    @Test
    void tapTempo_reset_clearsHistory() {
        var svc = new MetronomeService();
        svc.recordTap();
        svc.resetTapTempo();
        assertEquals(-1, svc.recordTap());
    }
}
