package com.example.defibrillatorlocator;

import androidx.work.Worker;

import com.example.defibrillatorlocator.worker.SyncAedWorker;

import org.junit.Test;

import static org.junit.Assert.*;

public class SyncAedWorkerTest {

    @Test
    public void testSyncAedWorkerClassStructure() {
        assertNotNull(SyncAedWorker.class);
        assertTrue(Worker.class.isAssignableFrom(SyncAedWorker.class));
        assertEquals("SyncAedWorkerPeriodic", SyncAedWorker.SYNC_WORK_NAME);
    }
}
